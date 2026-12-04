package br.com.androidquiz

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyProgressTest {
    private val options = listOf("Primeira", "Segunda", "Terceira")

    @Test fun stableQuestionIdDoesNotDependOnBankOrderOrAnswerKey() {
        val id = QuestionIdentity.forContent("Como resolver?", options)
        assertEquals(id, QuestionIdentity.forContent("  Como  resolver?  ", options))
        assertNotEquals(id, QuestionIdentity.forContent("Outra pergunta?", options))
        assertNotEquals(id, QuestionIdentity.forContent("Como resolver?", options.reversed()))
        val first = QuizQuestion(1, "Como resolver?", listOf("Tema"), options, 0, "", emptyList())
        val correctedKey = first.copy(answer = 2, number = 7)
        assertEquals(first.id, correctedKey.id)
        assertEquals(first.id, QuizQuestion.fromStoredJson(first.toJson()).id)
        assertEquals(first.id, QuestionParser.parse("[${first.toPortableJson()}]").single().id)
    }

    @Test fun spacedReviewAdvancesOnCorrectAndResetsOnError() {
        val day = 86_400_000L
        val a = SpacedRepetition.next(null, true, 0L, "q1")
        assertEquals(1, a.intervalDays)
        val b = SpacedRepetition.next(a, true, day, "q1")
        assertEquals(3, b.intervalDays)
        val c = SpacedRepetition.next(b, true, 4 * day, "q1")
        assertEquals(7, c.intervalDays)
        val wrong = SpacedRepetition.next(c, false, 5 * day, "q1")
        assertEquals(0, wrong.repetitions)
        assertEquals(1, wrong.intervalDays)
        assertEquals(6 * day, wrong.dueAt)
        val correctAgain = SpacedRepetition.next(wrong, true, 6 * day, "q1")
        assertEquals(1, correctAgain.intervalDays)
    }

    @Test fun attemptsProduceDailyAndPerTopicAnalyticsWithoutOverwritingHistory() {
        val attempts = listOf(
            AnswerAttempt("a", 1, "q1", 0, 0, false, 0, 12, "STUDY"),
            AnswerAttempt("b", 1, "q1", 0, 1, true, 1000, 8, "STUDY"),
            AnswerAttempt("c", 1, "q2", 1, 1, true, 2000, 10, "TIMED_EXAM")
        )
        val daily = StudyHistoryAnalytics.daily(attempts)
        assertEquals(1, daily.size)
        assertEquals(3, daily.single().attempts)
        assertEquals(2, daily.single().correct)
        assertEquals(10, daily.single().averageSeconds)
        val topics = StudyHistoryAnalytics.byTopic(attempts, mapOf(
            (1L to "q1") to listOf("Pediatria", "Medicina"),
            (1L to "q2") to listOf("Medicina")
        ))
        assertEquals(2, topics.size)
        assertEquals(3, topics.first { it.subject == "Medicina" }.attempts)
        assertEquals(2, topics.first { it.subject == "Pediatria" }.attempts)
    }

    @Test fun backupVersion2CarriesIdentityAttemptsAndSchedules() {
        val question = QuizQuestion(8, "Pergunta", listOf("Matemática"), options, 1, "Comentário", emptyList())
        val id = question.id
        val bank = BackupBankEntry("Banco", 5, listOf(question),
            listOf(BackupAnswerEntry(0, 1, true)), listOf(0), emptyList(),
            attempts = listOf(BackupAttemptEntry("attempt-1", id, 0, 1, true, 100L, 9, "STUDY")),
            reviewSchedules = listOf(ReviewSchedule(id, 1, 1, 86_400_100L, 100L))
        )
        val backup = BackupCodec.encodeFullBackup(BackupPayload(2, 200, listOf(bank)))
        val restored = BackupCodec.decodeFullBackup(backup)
        assertEquals(id, restored.banks.single().questions.single().id)
        assertEquals(9, restored.banks.single().attempts.single().elapsedSeconds)
        assertEquals(1, restored.banks.single().reviewSchedules.single().intervalDays)
    }

    @Test fun fiveImportedBanksRemainDistinctAcrossBackupRoundTrip() {
        val banks = (1..5).map { number ->
            val question = QuizQuestion(
                number, "Questão do banco $number", listOf("Assunto"),
                listOf("Alternativa A", "Alternativa B"), 1, "Comentário", emptyList()
            )
            BackupBankEntry(
                "Banco $number.json", number.toLong(), listOf(question),
                listOf(BackupAnswerEntry(0, 1, true)), emptyList(), emptyList()
            )
        }
        val restored = BackupCodec.decodeFullBackup(
            BackupCodec.encodeFullBackup(BackupPayload(2, 123L, banks))
        )
        assertEquals(5, restored.banks.size)
        assertEquals(5, restored.banks.map { it.name }.toSet().size)
        assertEquals(5, restored.banks.sumOf { it.questions.size })
        assertEquals(5, restored.banks.sumOf { it.answers.size })
        assertTrue(restored.banks.all { it.questions.single().explanation == "Comentário" })
    }

    @Test fun studyResumesAtNextUnansweredAfterLastAttempt() {
        val candidates = (0..9).toList()
        assertEquals(3, StudyResume.nextPosition(candidates, setOf(0, 1, 2), lastAnsweredOrdinal = 2))
        assertEquals(7, StudyResume.nextPosition(candidates, setOf(0, 1, 2, 3, 4, 5, 6), lastAnsweredOrdinal = 6))
    }

    @Test fun completedStudyStartsAtBeginningAgain() {
        val candidates = (0..4).toList()
        assertEquals(0, StudyResume.nextPosition(candidates, candidates.toSet(), lastAnsweredOrdinal = 4))
        assertEquals(0, StudyResume.nextPosition(candidates, emptySet()))
        assertEquals(0, StudyResume.nextPosition(emptyList(), emptySet()))
    }

    @Test fun studySkipsPreviouslyAnsweredItemsAndWrapsAround() {
        val candidates = (0..5).toList()
        assertEquals(1, StudyResume.nextPosition(candidates, setOf(0, 2, 3, 4, 5), lastAnsweredOrdinal = 5))
        assertEquals(4, StudyResume.nextPosition(candidates, setOf(0, 2, 3, 5), lastAnsweredOrdinal = 3))
        assertEquals(0, StudyResume.nextPosition(candidates, setOf(1, 2, 3, 4, 5), lastAnsweredOrdinal = 5))
    }

    @Test fun mostRecentAttemptTakesPrecedenceOverHighestOrdinal() {
        val candidates = (0..8).toList()
        // Question 7 was answered earlier, followed by question 3.
        assertEquals(4, StudyResume.nextPosition(candidates, setOf(0, 1, 2, 3, 7), lastAnsweredOrdinal = 3))
        // Legacy installs without attempt timestamps use highest answered ordinal.
        assertEquals(0, StudyResume.nextPosition(candidates, setOf(1, 2, 3, 4, 5, 6, 7, 8)))
    }

    @Test fun studyRespectsFilteredCandidatesAndShuffledOrder() {
        val topicOnly = listOf(1, 3, 5, 7)
        assertEquals(2, StudyResume.nextPosition(topicOnly, setOf(1, 3), lastAnsweredOrdinal = 4))
        assertEquals(0, StudyResume.nextPosition(topicOnly, setOf(1, 3, 5, 7), lastAnsweredOrdinal = 7))
        assertEquals(2, StudyResume.nextPosition(listOf(7, 1, 5, 3), setOf(7, 1), lastAnsweredOrdinal = 7, shuffled = true))
    }

    @Test fun annulledQuestionsCanBeImportedAndExportedWithoutInventedAnswer() {
        val q = QuestionParser.parse(
            """[{"numero":2,"pergunta":"Anulada","opcoes":["A","B"],"gabarito":"ANULADA","comentario":"Questão cancelada"}]"""
        ).single()
        assertTrue(q.annulled)
        assertEquals(-1, q.answer)
        val exported = QuestionParser.parse(BackupCodec.encodeQuestionsOnly(listOf(q))).single()
        assertTrue(exported.annulled)
        assertEquals(-1, exported.answer)
        assertEquals("Questão cancelada", exported.explanation)
        val valid = QuestionParser.parse(
            """[{"pergunta":"Válida","opcoes":["A","B"],"gabarito":"B"}]"""
        ).single()
        assertFalse(valid.annulled)
    }
}
