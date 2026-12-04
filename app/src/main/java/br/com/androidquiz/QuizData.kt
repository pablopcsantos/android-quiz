package br.com.androidquiz

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Base64

data class QuizQuestion(
    val number: Int,
    val title: String,
    val subjects: List<String>,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val images: List<String>,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("numero", number)
        put("pergunta", title)
        put("temas", JSONArray(subjects))
        put("opcoes", JSONArray(options))
        put("gabarito", answer)
        put("explicacao", explanation)
        put("imagens", JSONArray(images))
    }
}

data class QuestionBank(val id: Long, val name: String, val count: Int)
data class SavedAnswer(val selected: Int, val correct: Boolean)

class BankFormatException(message: String) : IllegalArgumentException(message)

/** Importação local, sem serviços ou permissões de Internet. */
object QuestionParser {
    private fun JSONObject.firstText(vararg names: String): String =
        names.firstNotNullOfOrNull { key ->
            if (!isNull(key)) optString(key).trim().takeIf { it.isNotEmpty() } else null
        }.orEmpty()

    private fun JSONArray.strings(): List<String> = (0 until length()).mapNotNull {
        optString(it).trim().takeIf(String::isNotEmpty)
    }

    private fun JSONObject.firstArray(vararg names: String): JSONArray? =
        names.firstNotNullOfOrNull { optJSONArray(it) }

    fun parse(input: String): List<QuizQuestion> {
        val trimmed = input.trimStart('\uFEFF', ' ', '\n', '\t', '\r')
        val array = try {
            if (trimmed.startsWith("[")) JSONArray(trimmed)
            else {
                val root = JSONObject(trimmed)
                root.optJSONArray("questoes") ?: root.optJSONArray("questions")
                    ?: root.optJSONArray("items")
                    ?: throw BankFormatException("Objeto JSON sem campo questoes, questions ou items")
            }
        } catch (e: BankFormatException) {
            throw e
        } catch (e: Exception) {
            throw BankFormatException("JSON inválido: ${e.message}")
        }
        if (array.length() == 0) throw BankFormatException("Banco vazio")
        if (array.length() > 50000) throw BankFormatException("Máximo de 50.000 questões por arquivo")
        val parsed = ArrayList<QuizQuestion>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: throw BankFormatException("Questão ${i + 1}: objeto inválido")
            val number = obj.optInt("numero", obj.optInt("number", i + 1))
            val prompt = obj.firstText("pergunta", "enunciado", "question", "text")
            val options = obj.firstArray("opcoes", "alternativas", "options")?.strings()
                ?: throw BankFormatException("Questão ${i + 1}: sem alternativas")
            if (prompt.isEmpty() || options.size < 2 || options.size > 10) {
                throw BankFormatException("Questão ${i + 1}: enunciado vazio ou alternativas inválidas (2 a 10)")
            }
            val subjects = obj.firstArray("temas", "subjects", "topics")?.strings()
                ?: listOfNotNull(obj.firstText("tema", "assunto", "subject").takeIf(String::isNotEmpty))
            val raw = obj.firstText("gabarito", "resposta", "answer", "correctAnswer")
            val answer = parseAnswer(raw, options)
            if (answer !in options.indices) throw BankFormatException("Questão ${i + 1}: gabarito '${raw}' não reconhecido")
            val images = obj.firstArray("imagens", "images")?.strings().orEmpty()
            images.forEach {
                if (!it.startsWith("data:image/png;base64,") && !it.startsWith("data:image/jpeg;base64,") &&
                    !it.startsWith("data:image/webp;base64,")) {
                    throw BankFormatException("Questão ${i + 1}: imagem deve ser Base64 PNG, JPEG ou WebP")
                }
                val encoded = it.substringAfter(",")
                if (encoded.length > 8_000_000) throw BankFormatException("Questão ${i + 1}: imagem muito grande")
                try { Base64.getMimeDecoder().decode(encoded) }
                catch (_: Exception) { throw BankFormatException("Questão ${i + 1}: Base64 inválido") }
            }
            parsed.add(QuizQuestion(number, prompt, subjects, options, answer,
                obj.firstText("explicacao", "comentario", "explanation", "comment"), images))
        }
        return parsed
    }

    private fun parseAnswer(value: String, options: List<String>): Int {
        val cleaned = value.trim()
        val letter = Regex("^(?:op[cç][aã]o|alternativa|option)?\\s*([A-J])\\s*[).]?$", RegexOption.IGNORE_CASE)
            .matchEntire(cleaned)?.groupValues?.get(1)?.uppercase()
        if (letter != null) return letter[0] - 'A'
        cleaned.toIntOrNull()?.let { return if (it in 1..options.size) it - 1 else -1 }
        return options.indexOfFirst { it.equals(cleaned, ignoreCase = true) }
    }
}

/** SQLite privado ao aplicativo; respostas persistem após encerrar o processo. */
class QuizStore(context: Context) : SQLiteOpenHelper(context, "android_quiz.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE banks(id INTEGER PRIMARY KEY, name TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE questions(bank_id INTEGER NOT NULL, ordinal INTEGER NOT NULL, payload TEXT NOT NULL, PRIMARY KEY(bank_id, ordinal), FOREIGN KEY(bank_id) REFERENCES banks(id))")
        db.execSQL("CREATE TABLE answers(bank_id INTEGER NOT NULL, ordinal INTEGER NOT NULL, selected INTEGER NOT NULL, correct INTEGER NOT NULL, PRIMARY KEY(bank_id, ordinal))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Futuras versões devem introduzir migrações sem apagar o histórico.
    }

    fun importBank(name: String, questions: List<QuizQuestion>): Long {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val values = android.content.ContentValues().apply {
                put("name", name.take(200))
                put("created_at", System.currentTimeMillis())
            }
            val id = db.insertOrThrow("banks", null, values)
            questions.forEachIndexed { index, question ->
                val row = android.content.ContentValues().apply {
                    put("bank_id", id)
                    put("ordinal", index)
                    put("payload", question.toJson().toString())
                }
                db.insertOrThrow("questions", null, row)
            }
            db.setTransactionSuccessful()
            id
        } finally { db.endTransaction() }
    }

    fun banks(): List<QuestionBank> {
        val result = mutableListOf<QuestionBank>()
        readableDatabase.rawQuery(
            "SELECT b.id, b.name, COUNT(q.ordinal) FROM banks b LEFT JOIN questions q ON q.bank_id=b.id GROUP BY b.id ORDER BY b.id DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(QuestionBank(cursor.getLong(0), cursor.getString(1), cursor.getInt(2)))
        }
        return result
    }

    fun questions(bankId: Long): List<QuizQuestion> {
        val result = mutableListOf<QuizQuestion>()
        readableDatabase.rawQuery(
            "SELECT payload FROM questions WHERE bank_id=? ORDER BY ordinal",
            arrayOf(bankId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val obj = JSONObject(cursor.getString(0))
                result.add(QuizQuestion(
                    obj.getInt("numero"), obj.getString("pergunta"),
                    obj.getJSONArray("temas").let { a -> (0 until a.length()).map(a::getString) },
                    obj.getJSONArray("opcoes").let { a -> (0 until a.length()).map(a::getString) },
                    obj.getInt("gabarito"), obj.optString("explicacao"),
                    obj.getJSONArray("imagens").let { a -> (0 until a.length()).map(a::getString) }
                ))
            }
        }
        return result
    }

    fun answers(bankId: Long): Map<Int, SavedAnswer> {
        val result = mutableMapOf<Int, SavedAnswer>()
        readableDatabase.rawQuery(
            "SELECT ordinal, selected, correct FROM answers WHERE bank_id=?", arrayOf(bankId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) result[cursor.getInt(0)] =
                SavedAnswer(cursor.getInt(1), cursor.getInt(2) == 1)
        }
        return result
    }

    fun record(bankId: Long, ordinal: Int, selected: Int, correct: Boolean) {
        val row = android.content.ContentValues().apply {
            put("bank_id", bankId); put("ordinal", ordinal)
            put("selected", selected); put("correct", if (correct) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("answers", null, row, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removeBank(id: Long) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("answers", "bank_id=?", arrayOf(id.toString()))
            writableDatabase.delete("questions", "bank_id=?", arrayOf(id.toString()))
            writableDatabase.delete("banks", "id=?", arrayOf(id.toString()))
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
}

data class BundledTestBank(val assetPath: String, val displayName: String, val subtitle: String)

object TestBankAssets {
    private val knownBanks = mapOf(
        "HRPP-2024_e074d6e6.json" to ("HRPP 2024" to "50 questões (Neurologia e Pediatria, com imagens)"),
        "exemplo-ficticio.json" to ("Exemplo fictício" to "2 questões de demonstração")
    )

    fun listAvailable(context: Context): List<BundledTestBank> {
        val assetFiles = runCatching { context.assets.list("").orEmpty().toList() }.getOrDefault(emptyList())
        return assetFiles
            .filter { it.endsWith(".json", ignoreCase = true) }
            .sortedBy { if (it.startsWith("HRPP-2024")) 0 else 1 }
            .map { fileName ->
                val meta = knownBanks[fileName]
                BundledTestBank(
                    assetPath = fileName,
                    displayName = meta?.first ?: fileName.removeSuffix(".json"),
                    subtitle = meta?.second ?: "Banco JSON incluído para teste"
                )
            }
    }

    fun readText(context: Context, assetPath: String): String =
        context.assets.open(assetPath).use { input ->
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
        }
}
