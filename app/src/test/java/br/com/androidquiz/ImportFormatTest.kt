package br.com.androidquiz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ImportFormatTest {
    @Test fun legacyHrppFormat() {
        val q = QuestionParser.parse("""[{"numero":1,"temas":["Neurologia"],"tipo":"objetiva","pergunta":"Pergunta","opcoes":["A","B","C"],"gabarito":"Opção C"}]""")
        assertEquals(1, q.size)
        assertEquals(2, q[0].answer)
        assertEquals("Neurologia", q[0].subjects.single())
    }
    @Test fun supportedVariants() {
        val q = QuestionParser.parse("""{"questions":[{"question":"Example","options":["First","Second"],"answer":2}]}""")
        assertEquals(1, q[0].answer)
    }
    @Test fun invalidAnswerRejected() {
        assertThrows(BankFormatException::class.java) {
            QuestionParser.parse("""[{"pergunta":"P","opcoes":["A","B"],"gabarito":"D"}]""")
        }
    }
    @Test fun emptyOptionDoesNotShiftAnswerKey() {
        assertThrows(BankFormatException::class.java) {
            QuestionParser.parse("""[{"pergunta":"P","opcoes":["A","","C"],"gabarito":"Opção B"}]""")
        }
    }

    @Test fun commentsAreOptionalAndLegacySingularCommentIsAccepted() {
        val plain = QuestionParser.parse("""[{"pergunta":"Pergunta","opcoes":["A","B"],"gabarito":"A"}]""").single()
        assertTrue(plain.comments.isEmpty())
        assertEquals("", plain.explanation)

        val legacy = QuestionParser.parse(
            """[{"pergunta":"P","opcoes":["A","B"],"gabarito":"B","comentario":"Comentário do professor"}]"""
        ).single()
        assertEquals("Comentário do professor", legacy.comments.single().text)
        assertEquals(null, legacy.comments.single().author)
    }

    @Test fun attributedMultipleCommentsSurviveExportAndStorage() {
        val input = """[{
            "numero":1,
            "pergunta":"Questão com comentários",
            "temas":["Pediatria"],
            "opcoes":["A","B","C"],
            "gabarito":"Opção C",
            "explicacao":"Justificativa do gabarito",
            "comentarios":[
                {"texto":"Interpretação do caso", "autor":"Professora A"},
                {"text":"Outra perspectiva", "professor":"Professor B"},
                "Observação sem autor"
            ]
        }]"""
        val q = QuestionParser.parse(input).single()
        assertEquals("Justificativa do gabarito", q.explanation)
        assertEquals(3, q.comments.size)
        assertEquals("Professora A", q.comments[0].author)
        assertEquals("Professor B", q.comments[1].author)
        assertEquals(null, q.comments[2].author)
        assertEquals(q.comments, QuizQuestion.fromStoredJson(q.toJson()).comments)

        val exported = QuestionParser.parse(BackupCodec.encodeQuestionsOnly(listOf(q))).single()
        assertEquals(q.comments, exported.comments)
        assertEquals(q.explanation, exported.explanation)

        val backup = BackupCodec.encodeFullBackup(
            BackupPayload(
                version = 1, exportedAt = 0,
                banks = listOf(
                    BackupBankEntry(
                        "Teste", 0, listOf(q), emptyList(), emptyList(), emptyList()
                    )
                )
            )
        )
        val restored = BackupCodec.decodeFullBackup(backup).banks.single().questions.single()
        assertEquals(q.comments, restored.comments)
        assertEquals(q.explanation, restored.explanation)
    }

    @Test fun commentsAllowSingularAndPluralForms() {
        val variants = listOf(
            """[{"pergunta":"P","opcoes":["A","B"],"gabarito":"A","comentarios":"Observação"}]""",
            """[{"pergunta":"P","opcoes":["A","B"],"gabarito":"A","comments":["Nota um","Nota dois"]}]""",
            """[{"pergunta":"P","opcoes":["A","B"],"gabarito":"A","comment":{"body":"Nota assinada","author":"Dr. C"}}]"""
        )
        val counts = listOf(1, 2, 1)
        variants.forEachIndexed { index, json ->
            val q = QuestionParser.parse(json).single()
            assertEquals(counts[index], q.comments.size)
        }
    }

    @Test fun malformedCommentsAreRejectedWithQuestionNumber() {
        val invalid = """[{"pergunta":"P","opcoes":["A","B"],"gabarito":"A","comentarios":[{"autor":"Sem texto"}]}]"""
        val error = assertThrows(BankFormatException::class.java) { QuestionParser.parse(invalid) }
        assertTrue(error.message.orEmpty().contains("Questão 1"))
    }

    @Test fun userImportSampleParsesCleanly() {
        val file = listOf(
            File("samples/exemplo-ficticio.json"),
            File("../samples/exemplo-ficticio.json")
        ).firstOrNull { it.exists() }
        assertTrue("User-import sample file should exist", file != null)
        val questions = QuestionParser.parse(file!!.readText(Charsets.UTF_8))
        assertEquals(2, questions.size)
        assertTrue(questions.all { it.options.size >= 2 })
        assertTrue(questions.none { it.images.isNotEmpty() })
    }

    @Test fun bundledSampleHrppBankParsesCleanly() {
        val file = listOf(
            File("public/assets/aistudio/${SampleBankAssets.DEFAULT_SAMPLE_ASSET}"),
            File("../public/assets/aistudio/${SampleBankAssets.DEFAULT_SAMPLE_ASSET}")
        ).firstOrNull { it.exists() }
        assertTrue("Bundled sample HRPP-2024 test bank file should exist", file != null)
        val questions = QuestionParser.parse(file!!.readText(Charsets.UTF_8))
        assertEquals(50, questions.size)
        assertEquals(3, questions.count { it.images.isNotEmpty() })
        assertTrue(questions.all { it.options.size == 5 })
    }

    @Test fun backupCodecRoundTripAndValidation() {
        val q1 = QuizQuestion(
            number = 1,
            title = "Qual o tratamento inicial?",
            subjects = listOf("Cardiologia", "Clínica Médica"),
            options = listOf("Opção 1", "Opção 2", "Opção 3"),
            answer = 1,
            explanation = "Explicação clínica",
            images = emptyList()
        )
        val q2 = QuizQuestion(
            number = 2,
            title = "Diagnóstico provável?",
            subjects = listOf("Neurologia"),
            options = listOf("AVC", "Enxaqueca"),
            answer = 0,
            explanation = "",
            images = emptyList()
        )
        val payload = BackupPayload(
            version = 1,
            exportedAt = 1_700_000_000_000L,
            banks = listOf(
                BackupBankEntry(
                    name = "Simulado Teste",
                    createdAt = 1_699_000_000_000L,
                    questions = listOf(q1, q2),
                    answers = listOf(
                        BackupAnswerEntry(ordinal = 0, selected = 1, correct = true),
                        BackupAnswerEntry(ordinal = 1, selected = 1, correct = false)
                    ),
                    favorites = listOf(1, 1),
                    examSessions = listOf(
                        BackupExamEntry(
                            totalQuestions = 2,
                            answeredCount = 2,
                            correctCount = 1,
                            durationSeconds = 900,
                            elapsedSeconds = 240,
                            completedAt = 1_700_000_000_000L
                        )
                    )
                )
            )
        )
        val json = BackupCodec.encodeFullBackup(payload)
        assertTrue(BackupCodec.isBackupJson(json))
        assertFalse(BackupCodec.isBackupJson("""[{"pergunta":"P","opcoes":["A","B"],"gabarito":"A"}]"""))

        val decoded = BackupCodec.decodeFullBackup(json)
        assertEquals(1, decoded.version)
        assertEquals(1, decoded.banks.size)
        val bank = decoded.banks.single()
        assertEquals("Simulado Teste", bank.name)
        assertEquals(2, bank.questions.size)
        assertEquals(1, bank.questions[0].answer)
        assertEquals("Explicação clínica", bank.questions[0].explanation)
        assertEquals(2, bank.answers.size)
        assertEquals(listOf(1), bank.favorites)
        assertEquals(1, bank.examSessions.size)
        assertEquals(240, bank.examSessions.single().elapsedSeconds)

        assertThrows(BankFormatException::class.java) {
            BackupCodec.decodeFullBackup("""{"format":"outro","banks":[]}""")
        }
    }

    @Test fun specialtyStatsAggregatesCorrectly() {
        val questions = listOf(
            QuizQuestion(1, "Q1", listOf("Neurologia", "Pediatria"), listOf("A", "B"), 0, "", emptyList()),
            QuizQuestion(2, "Q2", listOf("Neurologia"), listOf("A", "B"), 1, "", emptyList()),
            QuizQuestion(3, "Q3", emptyList(), listOf("A", "B"), 0, "", emptyList())
        )
        val answers = mapOf(
            0 to SavedAnswer(selected = 0, correct = true),
            1 to SavedAnswer(selected = 0, correct = false)
        )
        val stats = QuizStatisticsCalculator.computeSpecialtyStats(listOf(questions to answers))
        val neuro = stats.first { it.subject == "Neurologia" }
        assertEquals(2, neuro.totalCount)
        assertEquals(2, neuro.answeredCount)
        assertEquals(1, neuro.correctCount)
        assertEquals(1, neuro.wrongCount)
        assertEquals(50, neuro.accuracyPercent)

        val ped = stats.first { it.subject == "Pediatria" }
        assertEquals(1, ped.totalCount)
        assertEquals(1, ped.answeredCount)
        assertEquals(1, ped.correctCount)
        assertEquals(100, ped.accuracyPercent)

        val semTema = stats.first { it.subject == "Sem tema" }
        assertEquals(1, semTema.totalCount)
        assertEquals(0, semTema.answeredCount)
        assertEquals(0, semTema.accuracyPercent)
    }
}
