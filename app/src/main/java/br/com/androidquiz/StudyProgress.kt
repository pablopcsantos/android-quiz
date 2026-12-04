package br.com.androidquiz

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import java.util.GregorianCalendar

/** Stable independently of a bank's import order, position or answer-key corrections. */
object QuestionIdentity {
    fun forContent(prompt: String, options: List<String>): String {
        fun normalized(s: String) = s.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        val canonical = (listOf(normalized(prompt)) + options.map(::normalized)).joinToString("\u001F")
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return "q_" + digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }.take(32)
    }

    fun fromImport(explicitId: String?, prompt: String, options: List<String>): String =
        explicitId?.trim()?.takeIf { it.isNotEmpty() && it.length <= 160 && it.none(Char::isISOControl) }
            ?: forContent(prompt, options)
}

/**
 * Finds the next unanswered item in the active study selection.
 *
 * Position is based on the original question ordinals, while the answered set is
 * read from SQLite. The last confirmed attempt takes precedence when available;
 * older installations fall back to the highest answered ordinal.
 * When every candidate has been answered, study starts at position zero again.
 */
object StudyResume {
    fun nextPosition(
        candidateOrdinals: List<Int>,
        answeredOrdinals: Set<Int>,
        lastAnsweredOrdinal: Int? = null,
        shuffled: Boolean = false,
    ): Int {
        if (candidateOrdinals.isEmpty()) return 0
        if (candidateOrdinals.all { it in answeredOrdinals }) return 0
        // A new randomized order has no stable successor from a previous session.
        // Prefer an unanswered question rather than repeating an already answered one.
        if (shuffled) return candidateOrdinals.indexOfFirst { it !in answeredOrdinals }.coerceAtLeast(0)

        val last = lastAnsweredOrdinal ?: answeredOrdinals.maxOrNull()
        if (last != null) {
            val lastPosition = candidateOrdinals.indexOf(last)
            if (lastPosition >= 0) {
                for (offset in 1..candidateOrdinals.size) {
                    val position = (lastPosition + offset) % candidateOrdinals.size
                    if (candidateOrdinals[position] !in answeredOrdinals) return position
                }
            } else {
                // Last answered item can be outside the current topic/filter selection.
                val following = candidateOrdinals.indexOfFirst { it > last && it !in answeredOrdinals }
                if (following >= 0) return following
            }
        }
        return candidateOrdinals.indexOfFirst { it !in answeredOrdinals }.coerceAtLeast(0)
    }
}

data class AnswerAttempt(
    val token: String,
    val bankId: Long,
    val questionId: String,
    val ordinal: Int,
    val selected: Int,
    val correct: Boolean,
    val answeredAt: Long,
    val elapsedSeconds: Int = 0,
    val mode: String = "STUDY",
)

data class ReviewSchedule(
    val questionId: String,
    val repetitions: Int,
    val intervalDays: Int,
    val dueAt: Long,
    val lastAnsweredAt: Long,
)

object SpacedRepetition {
    private val intervals = intArrayOf(1, 3, 7, 14, 30, 60, 120)
    private const val DAY_MILLIS = 86_400_000L

    fun next(previous: ReviewSchedule?, correct: Boolean, now: Long, questionId: String): ReviewSchedule {
        val repetitions = if (correct) (previous?.repetitions ?: 0).plus(1).coerceAtMost(intervals.size) else 0
        val days = if (correct) intervals[(repetitions - 1).coerceAtLeast(0)] else 1
        return ReviewSchedule(questionId, repetitions, days, now + days * DAY_MILLIS, now)
    }
}

data class DailyStudyStat(
    val day: String,
    val attempts: Int,
    val correct: Int,
    val totalSeconds: Long,
) {
    val accuracyPercent: Int get() = if (attempts == 0) 0 else 100 * correct / attempts
    val averageSeconds: Int get() = if (attempts == 0) 0 else (totalSeconds / attempts).toInt()
}

data class WeeklyStudyStat(
    val week: String,
    val attempts: Int,
    val correct: Int,
) {
    val accuracyPercent: Int get() = if (attempts == 0) 0 else 100 * correct / attempts
}

data class TopicStudyStat(
    val subject: String,
    val attempts: Int,
    val correct: Int,
    val totalSeconds: Long,
) {
    val accuracyPercent: Int get() = if (attempts == 0) 0 else 100 * correct / attempts
    val averageSeconds: Int get() = if (attempts == 0) 0 else (totalSeconds / attempts).toInt()
}

object StudyHistoryAnalytics {
    fun daily(attempts: List<AnswerAttempt>): List<DailyStudyStat> {
        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        return attempts.groupBy { format.format(Date(it.answeredAt)) }
            .map { (day, items) -> DailyStudyStat(day, items.size, items.count { it.correct }, items.sumOf { it.elapsedSeconds.toLong() }) }
            .sortedByDescending { it.day }
    }

    fun weekly(attempts: List<AnswerAttempt>): List<WeeklyStudyStat> =
        attempts.groupBy { attempt ->
            val calendar = GregorianCalendar(Locale.ROOT).apply {
                firstDayOfWeek = Calendar.MONDAY
                minimalDaysInFirstWeek = 4
                timeInMillis = attempt.answeredAt
            }
            "%04d-S%02d".format(Locale.ROOT, calendar.weekYear, calendar.get(Calendar.WEEK_OF_YEAR))
        }.map { (week, items) ->
            WeeklyStudyStat(week, items.size, items.count { it.correct })
        }.sortedByDescending { it.week }

    fun byTopic(attempts: List<AnswerAttempt>, subjectsByBankAndId: Map<Pair<Long, String>, List<String>>): List<TopicStudyStat> {
        val buckets = mutableMapOf<String, MutableList<AnswerAttempt>>()
        attempts.forEach { attempt ->
            val subjects = subjectsByBankAndId[attempt.bankId to attempt.questionId].orEmpty().ifEmpty { listOf("Sem tema") }
            subjects.distinct().forEach { subject -> buckets.getOrPut(subject) { mutableListOf() }.add(attempt) }
        }
        return buckets.map { (subject, items) ->
            TopicStudyStat(subject, items.size, items.count { it.correct }, items.sumOf { it.elapsedSeconds.toLong() })
        }.sortedWith(compareByDescending<TopicStudyStat> { it.attempts }.thenBy { it.subject })
    }
}
