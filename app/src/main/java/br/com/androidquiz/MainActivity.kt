package br.com.androidquiz

import android.content.Context
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = QuizStore(applicationContext)
        setContent {
            MaterialTheme(colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme())
                darkColorScheme() else lightColorScheme()) {
                QuizScreen(store)
            }
        }
    }
}

private data class SessionQuestion(val ordinal: Int, val question: QuizQuestion)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuizScreen(store: QuizStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bundledTestBanks = remember(context) { TestBankAssets.listAvailable(context) }

    var banks by remember { mutableStateOf(store.banks()) }
    var bank by remember { mutableStateOf<QuestionBank?>(null) }
    var allQuestions by remember { mutableStateOf(emptyList<QuizQuestion>()) }
    var answers by remember { mutableStateOf(emptyMap<Int, SavedAnswer>()) }
    var topic by remember { mutableStateOf("Todos") }
    var onlyMissed by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var session by remember { mutableStateOf(emptyList<SessionQuestion>()) }
    var position by remember { mutableIntStateOf(0) }
    var currentSelection by remember { mutableIntStateOf(-1) }
    var revealed by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var showTestBanksDialog by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var pasteBankName by remember { mutableStateOf("") }
    var pasteJsonText by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }
    var importing by remember { mutableStateOf(false) }

    fun importFromJsonText(name: String, text: String, onSuccess: (() -> Unit)? = null) {
        if (importing) return
        importing = true
        scope.launch {
            try {
                if (text.length > 50_000_000) error("Limite de 50 MB por arquivo")
                val importedCount = withContext(Dispatchers.IO) {
                    val imported = QuestionParser.parse(text)
                    store.importBank(name, imported)
                    imported.size
                }
                banks = withContext(Dispatchers.IO) { store.banks() }
                message = "Importadas $importedCount questões de $name."
                onSuccess?.invoke()
            } catch (e: Exception) {
                message = "Importação não concluída: ${e.message}"
            } finally {
                importing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("android_quiz_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("initial_test_bank_seeded", false)) {
            if (banks.isEmpty()) {
                val defaultBank = bundledTestBanks.firstOrNull { it.assetPath.startsWith("HRPP-2024") }
                    ?: bundledTestBanks.firstOrNull()
                if (defaultBank != null) {
                    runCatching {
                        val text = withContext(Dispatchers.IO) {
                            TestBankAssets.readText(context, defaultBank.assetPath)
                        }
                        val imported = withContext(Dispatchers.IO) {
                            val parsed = QuestionParser.parse(text)
                            store.importBank(defaultBank.displayName, parsed)
                            parsed.size
                        }
                        banks = withContext(Dispatchers.IO) { store.banks() }
                        message = "Banco de teste ${defaultBank.displayName} ($imported questões) pronto para uso."
                    }
                }
            }
            prefs.edit().putBoolean("initial_test_bank_seeded", true).apply()
        }
    }

    BackHandler(enabled = session.isNotEmpty() || bank != null) {
        if (session.isNotEmpty()) session = emptyList()
        else bank = null
        message = null
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                if (importing) return@launch
                importing = true
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                        } ?: error("Não foi possível abrir o arquivo")
                    }
                    if (text.length > 50_000_000) error("Limite de 50 MB por arquivo")
                    val name = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':')
                        ?.ifBlank { "Banco importado" } ?: "Banco importado"
                    val importedCount = withContext(Dispatchers.IO) {
                        val imported = QuestionParser.parse(text)
                        store.importBank(name, imported)
                        imported.size
                    }
                    banks = withContext(Dispatchers.IO) { store.banks() }
                    message = "Importadas $importedCount questões de $name."
                } catch (e: Exception) {
                    message = "Importação não concluída: ${e.message}"
                } finally {
                    importing = false
                }
            }
        }
    }

    Scaffold(topBar = {
        TopAppBar(title = { Text(if (session.isNotEmpty()) "Resolver questões" else if (bank != null) "Preparar estudo" else "Android Quiz") },
            navigationIcon = {
                if (session.isNotEmpty() || bank != null)
                    TextButton(
                        onClick = {
                            if (session.isNotEmpty()) session = emptyList()
                            else bank = null
                            message = null
                        },
                        modifier = Modifier.testTag("back_button")
                    ) { Text("Voltar") }
            })
    }) { insets ->
        Column(Modifier.fillMaxSize().padding(insets).padding(horizontal = 16.dp)) {
            if (importing) {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
            if (message != null) {
                Text(message.orEmpty(), color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
            }
            when {
                session.isNotEmpty() -> {
                    val item = session[position]
                    val question = item.question
                    val previous = answers[item.ordinal]
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text("Questão ${position + 1} de ${session.size} · Nº ${question.number}",
                            style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(12.dp))
                        Text(question.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        question.images.forEach { source -> QuestionImage(source) }
                        Spacer(Modifier.height(12.dp))
                        question.options.forEachIndexed { index, option ->
                            val chosen = currentSelection == index
                            val letter = ('A' + index).toString()
                            Card(
                                Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(enabled = !revealed) { currentSelection = index },
                                colors = CardDefaults.cardColors(containerColor =
                                    if (chosen) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(selected = chosen, onClick = { if (!revealed) currentSelection = index }, enabled = !revealed)
                                    Spacer(Modifier.width(8.dp))
                                    Text("$letter) $option")
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        if (!revealed) {
                            Button(onClick = {
                                store.record(bank!!.id, item.ordinal, currentSelection, currentSelection == question.answer)
                                answers = store.answers(bank!!.id)
                                revealed = true
                            }, enabled = currentSelection >= 0, modifier = Modifier.fillMaxWidth().testTag("confirm_answer_button")) { Text("Confirmar resposta") }
                        } else {
                            Text(if (currentSelection == question.answer) "Resposta correta" else "Resposta incorreta",
                                fontWeight = FontWeight.Bold,
                                color = if (currentSelection == question.answer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                            Text("Gabarito: ${'A' + question.answer} — ${question.options[question.answer]}")
                            if (question.explanation.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text("Comentário", fontWeight = FontWeight.SemiBold)
                                Text(question.explanation)
                            }
                            Spacer(Modifier.height(16.dp))
                            Button(onClick = {
                                if (position < session.lastIndex) {
                                    position++
                                    currentSelection = -1
                                    revealed = false
                                } else {
                                    session = emptyList()
                                    message = "Sessão concluída. Seu histórico foi salvo no aparelho."
                                }
                            }, modifier = Modifier.fillMaxWidth()) {
                                Text(if (position == session.lastIndex) "Concluir sessão" else "Próxima questão")
                            }
                        }
                        if (previous != null && !revealed) {
                            Spacer(Modifier.height(8.dp))
                            Text("Já respondida anteriormente · ${if (previous.correct) "acerto" else "erro"}",
                                style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.height(30.dp))
                    }
                }
                bank != null -> {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text(bank!!.name, style = MaterialTheme.typography.headlineSmall)
                        Text("${allQuestions.size} questões · ${answers.size} respondidas · ${answers.values.count { it.correct }} acertos")
                        Spacer(Modifier.height(12.dp))
                        val topics = remember(allQuestions) {
                            listOf("Todos") + allQuestions.flatMap { it.subjects }.distinct().sorted()
                        }
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                            OutlinedTextField(
                                topic, onValueChange = {}, readOnly = true,
                                label = { Text("Filtrar por tema") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                topics.forEach {
                                    DropdownMenuItem(text = { Text(it) }, onClick = { topic = it; expanded = false })
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = onlyMissed, onCheckedChange = { onlyMissed = it })
                            Text("Revisar apenas questões erradas")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = shuffle, onCheckedChange = { shuffle = it })
                            Text("Embaralhar ordem das questões")
                        }
                        val candidates = allQuestions.withIndex().filter { (i, q) ->
                            (topic == "Todos" || topic in q.subjects) &&
                            (!onlyMissed || answers[i]?.correct == false)
                        }.map { SessionQuestion(it.index, it.value) }
                        Text("${candidates.size} questões disponíveis", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = {
                            session = if (shuffle) candidates.shuffled() else candidates
                            position = 0
                            currentSelection = -1
                            revealed = false
                            message = null
                        }, enabled = candidates.isNotEmpty(), modifier = Modifier.fillMaxWidth().testTag("start_study_button")) { Text("Começar estudo") }
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(onClick = { deleting = true }, modifier = Modifier.fillMaxWidth().testTag("delete_bank_button")) { Text("Excluir banco") }
                        if (deleting) {
                            AlertDialog(onDismissRequest = { deleting = false },
                                title = { Text("Excluir ${bank!!.name}?") },
                                text = { Text("As questões e respostas deste banco serão apagadas permanentemente.") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        store.removeBank(bank!!.id)
                                        banks = store.banks()
                                        bank = null
                                        deleting = false
                                    }, modifier = Modifier.testTag("confirm_delete_button")) { Text("Excluir") }
                                },
                                dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancelar") } })
                        }
                    }
                }
                else -> {
                    Button(
                        onClick = { importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*")) },
                        enabled = !importing,
                        modifier = Modifier.fillMaxWidth().testTag("import_device_button")
                    ) { Text("Importar banco JSON do dispositivo") }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (bundledTestBanks.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showTestBanksDialog = true },
                                enabled = !importing,
                                modifier = Modifier.weight(1f).testTag("import_test_bank_button")
                            ) { Text("Banco de teste") }
                        }
                        OutlinedButton(
                            onClick = {
                                pasteError = null
                                showPasteJsonDialog = true
                            },
                            enabled = !importing,
                            modifier = Modifier.weight(1f).testTag("paste_json_button")
                        ) { Text("Colar JSON") }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Sem conta e sem Internet. Selecione um arquivo .json do aparelho, use um banco de teste incluído ou cole um JSON diretamente no simulador.",
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(18.dp))
                    Text("Meus bancos", style = MaterialTheme.typography.titleMedium)
                    if (banks.isEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Nenhum banco importado. Use os botões acima para adicionar uma prova.")
                    } else {
                        LazyColumn {
                            items(banks, key = { it.id }) { entry ->
                                ElevatedCard(onClick = {
                                    bank = entry
                                    allQuestions = store.questions(entry.id)
                                    answers = store.answers(entry.id)
                                    topic = "Todos"
                                    onlyMissed = false
                                    message = null
                                }, modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag("bank_card_${entry.id}")) {
                                    Column(Modifier.padding(16.dp)) {
                                        Text(entry.name, fontWeight = FontWeight.SemiBold)
                                        Text("${entry.count} questões")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTestBanksDialog) {
        AlertDialog(
            onDismissRequest = { showTestBanksDialog = false },
            title = { Text("Carregar banco de teste") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Escolha um banco incluído para testar no simulador:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    bundledTestBanks.forEach { item ->
                        OutlinedCard(
                            onClick = {
                                showTestBanksDialog = false
                                scope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) {
                                            TestBankAssets.readText(context, item.assetPath)
                                        }
                                    }.onSuccess { text ->
                                        importFromJsonText(item.displayName, text)
                                    }.onFailure { e ->
                                        message = "Não foi possível ler o banco de teste: ${e.message}"
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("bundled_bank_${item.assetPath}")
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(item.displayName, fontWeight = FontWeight.SemiBold)
                                Text(item.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTestBanksDialog = false }) { Text("Fechar") }
            }
        )
    }

    if (showPasteJsonDialog) {
        AlertDialog(
            onDismissRequest = { showPasteJsonDialog = false },
            title = { Text("Colar banco JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pasteBankName,
                        onValueChange = { pasteBankName = it },
                        label = { Text("Nome do banco (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("paste_bank_name_input")
                    )
                    OutlinedTextField(
                        value = pasteJsonText,
                        onValueChange = {
                            pasteJsonText = it
                            pasteError = null
                        },
                        label = { Text("Conteúdo JSON") },
                        minLines = 5,
                        maxLines = 10,
                        modifier = Modifier.fillMaxWidth().testTag("paste_json_input")
                    )
                    if (pasteError != null) {
                        Text(pasteError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = pasteJsonText.trim()
                        if (trimmed.isEmpty()) {
                            pasteError = "Cole o conteúdo JSON antes de importar."
                            return@TextButton
                        }
                        val name = pasteBankName.trim().ifEmpty { "Banco colado" }
                        scope.launch {
                            try {
                                val count = withContext(Dispatchers.IO) {
                                    val parsed = QuestionParser.parse(trimmed)
                                    store.importBank(name, parsed)
                                    parsed.size
                                }
                                banks = withContext(Dispatchers.IO) { store.banks() }
                                message = "Importadas $count questões de $name."
                                pasteBankName = ""
                                pasteJsonText = ""
                                pasteError = null
                                showPasteJsonDialog = false
                            } catch (e: Exception) {
                                pasteError = e.message ?: "JSON inválido"
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_paste_json_button")
                ) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteJsonDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun QuestionImage(source: String) {
    val bitmap = remember(source) {
        runCatching {
            val raw = Base64.decode(source.substringAfter(','), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(raw, 0, raw.size)?.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Spacer(Modifier.height(12.dp))
        Image(bitmap, "Imagem da questão", modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
            contentScale = ContentScale.Fit)
    } else {
        Text("Não foi possível exibir a imagem.", color = MaterialTheme.colorScheme.error)
    }
}
