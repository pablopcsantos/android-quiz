package br.com.androidquiz

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class HomeTab { BANKS, STATS, FAVORITES, BACKUP }

enum class AppScreen { HOME, BANK_DETAIL, SESSION, SESSION_SUMMARY }

enum class StudyMode { STUDY, TIMED_EXAM, REVIEW }

enum class QuestionFilter(val label: String) {
    ALL("Todas"),
    UNANSWERED("Não respondidas"),
    WRONG("Erradas"),
    FAVORITES("Favoritas")
}

data class SessionQuestion(val ordinal: Int, val question: QuizQuestion)

data class ActiveSessionState(
    val bankId: Long,
    val bankName: String,
    val mode: StudyMode,
    val questions: List<SessionQuestion>,
    val position: Int = 0,
    val draftSelections: Map<Int, Int> = emptyMap(),
    val confirmedOrdinals: Set<Int> = emptySet(),
    val durationSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val timedOut: Boolean = false,
)

data class SessionSummaryState(
    val bankId: Long,
    val bankName: String,
    val mode: StudyMode,
    val questions: List<SessionQuestion>,
    val sessionSelections: Map<Int, Int>,
    val correctCount: Int,
    val wrongCount: Int,
    val unansweredCount: Int,
    val elapsedSeconds: Int,
    val durationSeconds: Int,
    val timedOut: Boolean,
    val specialtyBreakdown: List<SpecialtyStat>,
)

data class QuizUiState(
    val currentTab: HomeTab = HomeTab.BANKS,
    val currentScreen: AppScreen = AppScreen.HOME,
    val banks: List<QuestionBank> = emptyList(),
    val bankSummaries: Map<Long, BankProgressSummary> = emptyMap(),
    val selectedBank: QuestionBank? = null,
    val bankQuestions: List<QuizQuestion> = emptyList(),
    val bankAnswers: Map<Int, SavedAnswer> = emptyMap(),
    val bankFavorites: Set<Int> = emptySet(),
    val selectedTopic: String = "Todos",
    val questionFilter: QuestionFilter = QuestionFilter.ALL,
    val shuffleQuestions: Boolean = false,
    val selectedMode: StudyMode = StudyMode.STUDY,
    val examDurationMinutes: Int = 60,
    val bankBrowserPage: Int = 0,
    val bankBrowserPageSize: Int = 10,
    val activeSession: ActiveSessionState? = null,
    val sessionSummary: SessionSummaryState? = null,
    val statsBankFilterId: Long? = null,
    val specialtyStats: List<SpecialtyStat> = emptyList(),
    val examHistory: List<ExamSessionRecord> = emptyList(),
    val allFavorites: List<FavoriteQuestionItem> = emptyList(),
    val bundledTestBanks: List<BundledTestBank> = emptyList(),
    val importing: Boolean = false,
    val message: String? = null,
    val isErrorMessage: Boolean = false,
)

class QuizViewModel(application: Application) : AndroidViewModel(application) {
    private val store = QuizStore(application.applicationContext)
    private val _uiState = MutableStateFlow(
        QuizUiState(bundledTestBanks = TestBankAssets.listAvailable(application.applicationContext))
    )
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            refreshAllData()
            seedInitialTestBankIfFirstLaunch()
        }
    }

    private suspend fun seedInitialTestBankIfFirstLaunch() {
        val context = getApplication<Application>().applicationContext
        val prefs = context.getSharedPreferences("android_quiz_prefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("initial_test_bank_seeded", false)) return

        val currentBanks = withContext(Dispatchers.IO) { store.banks() }
        if (currentBanks.isEmpty()) {
            val bundled = _uiState.value.bundledTestBanks
            val defaultBank = bundled.firstOrNull { it.assetPath.startsWith("HRPP-2024") }
                ?: bundled.firstOrNull()
            if (defaultBank != null) {
                runCatching {
                    val count = withContext(Dispatchers.IO) {
                        val text = TestBankAssets.readText(context, defaultBank.assetPath)
                        val parsed = QuestionParser.parse(text)
                        store.importBank(defaultBank.displayName, parsed)
                        parsed.size
                    }
                    refreshAllData()
                    _uiState.update {
                        it.copy(
                            message = "Banco de teste ${defaultBank.displayName} ($count questões) pronto para uso.",
                            isErrorMessage = false
                        )
                    }
                }
            }
        }
        prefs.edit().putBoolean("initial_test_bank_seeded", true).apply()
    }

    private suspend fun refreshAllData() {
        val statsFilter = _uiState.value.statsBankFilterId
        val selectedId = _uiState.value.selectedBank?.id
        val snapshot = withContext(Dispatchers.IO) {
            val banks = store.banks()
            val summaries = store.bankProgressSummaries()
            val stats = store.specialtyStats(statsFilter)
            val exams = store.examSessions(statsFilter)
            val favs = store.allFavorites()
            val updatedSelected = selectedId?.let { id -> banks.firstOrNull { it.id == id } }
            val qList = updatedSelected?.let { store.questions(it.id) }.orEmpty()
            val aMap = updatedSelected?.let { store.answers(it.id) }.orEmpty()
            val fSet = updatedSelected?.let { store.favorites(it.id) }.orEmpty()
            Triple(
                Triple(banks, summaries, stats),
                Triple(exams, favs, updatedSelected),
                Triple(qList, aMap, fSet)
            )
        }
        _uiState.update {
            it.copy(
                banks = snapshot.first.first,
                bankSummaries = snapshot.first.second,
                specialtyStats = snapshot.first.third,
                examHistory = snapshot.second.first,
                allFavorites = snapshot.second.second,
                selectedBank = snapshot.second.third ?: it.selectedBank,
                bankQuestions = if (snapshot.second.third != null) snapshot.third.first else it.bankQuestions,
                bankAnswers = if (snapshot.second.third != null) snapshot.third.second else it.bankAnswers,
                bankFavorites = if (snapshot.second.third != null) snapshot.third.third else it.bankFavorites
            )
        }
    }

    fun selectTab(tab: HomeTab) {
        _uiState.update { it.copy(currentTab = tab, message = null) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null, isErrorMessage = false) }
    }

    fun openBank(bank: QuestionBank) {
        viewModelScope.launch {
            val (questions, answers, favorites) = withContext(Dispatchers.IO) {
                Triple(
                    store.questions(bank.id),
                    store.answers(bank.id),
                    store.favorites(bank.id)
                )
            }
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.BANK_DETAIL,
                    selectedBank = bank,
                    bankQuestions = questions,
                    bankAnswers = answers,
                    bankFavorites = favorites,
                    selectedTopic = "Todos",
                    questionFilter = QuestionFilter.ALL,
                    bankBrowserPage = 0,
                    message = null
                )
            }
        }
    }

    fun navigateBack() {
        val state = _uiState.value
        when (state.currentScreen) {
            AppScreen.SESSION -> {
                stopTimer()
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.BANK_DETAIL,
                        activeSession = null,
                        message = null
                    )
                }
            }
            AppScreen.SESSION_SUMMARY -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.BANK_DETAIL,
                        sessionSummary = null,
                        message = null
                    )
                }
            }
            AppScreen.BANK_DETAIL -> {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.HOME,
                        selectedBank = null,
                        bankQuestions = emptyList(),
                        bankAnswers = emptyMap(),
                        bankFavorites = emptySet(),
                        message = null
                    )
                }
            }
            AppScreen.HOME -> Unit
        }
    }

    fun setTopicFilter(topic: String) {
        _uiState.update { it.copy(selectedTopic = topic, bankBrowserPage = 0) }
    }

    fun setQuestionFilter(filter: QuestionFilter) {
        _uiState.update { it.copy(questionFilter = filter, bankBrowserPage = 0) }
    }

    fun setShuffle(shuffle: Boolean) {
        _uiState.update { it.copy(shuffleQuestions = shuffle) }
    }

    fun setStudyMode(mode: StudyMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun setExamDurationMinutes(minutes: Int) {
        _uiState.update { it.copy(examDurationMinutes = minutes.coerceIn(1, 360)) }
    }

    fun setBrowserPage(page: Int) {
        _uiState.update { it.copy(bankBrowserPage = page.coerceAtLeast(0)) }
    }

    fun filteredCandidates(state: QuizUiState = _uiState.value): List<SessionQuestion> {
        return state.bankQuestions.withIndex().filter { (index, q) ->
            val topicOk = state.selectedTopic == "Todos" || state.selectedTopic in q.subjects
            val filterOk = when (state.questionFilter) {
                QuestionFilter.ALL -> true
                QuestionFilter.UNANSWERED -> state.bankAnswers[index] == null
                QuestionFilter.WRONG -> state.bankAnswers[index]?.correct == false
                QuestionFilter.FAVORITES -> index in state.bankFavorites
            }
            topicOk && filterOk
        }.map { SessionQuestion(it.index, it.value) }
    }

    fun startConfiguredSession() {
        val state = _uiState.value
        val bank = state.selectedBank ?: return
        val base = filteredCandidates(state)
        if (base.isEmpty()) return
        val ordered = if (state.shuffleQuestions) base.shuffled() else base
        val mode = if (state.selectedMode == StudyMode.TIMED_EXAM) StudyMode.TIMED_EXAM else StudyMode.STUDY
        launchSession(
            bankId = bank.id,
            bankName = bank.name,
            mode = mode,
            questions = ordered,
            startIndex = 0,
            durationSeconds = if (mode == StudyMode.TIMED_EXAM) state.examDurationMinutes * 60 else 0
        )
    }

    fun openSingleQuestionInSession(
        bankId: Long,
        bankName: String,
        questions: List<SessionQuestion>,
        startIndex: Int,
        mode: StudyMode
    ) {
        viewModelScope.launch {
            val (allQ, answers, favs) = withContext(Dispatchers.IO) {
                Triple(store.questions(bankId), store.answers(bankId), store.favorites(bankId))
            }
            val bank = _uiState.value.banks.firstOrNull { it.id == bankId }
            _uiState.update {
                it.copy(
                    selectedBank = bank ?: QuestionBank(bankId, bankName, allQ.size),
                    bankQuestions = allQ,
                    bankAnswers = answers,
                    bankFavorites = favs
                )
            }
            launchSession(
                bankId = bankId,
                bankName = bankName,
                mode = mode,
                questions = questions,
                startIndex = startIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)),
                durationSeconds = 0
            )
        }
    }

    fun practiceSpecialty(subject: String, onlyWrong: Boolean) {
        viewModelScope.launch {
            val targetBankId = _uiState.value.statsBankFilterId ?: _uiState.value.banks.firstOrNull()?.id
            val candidateBanks = if (targetBankId != null) {
                _uiState.value.banks.filter { it.id == targetBankId }
            } else {
                _uiState.value.banks
            }
            for (bank in candidateBanks) {
                val (questions, answers, favs) = withContext(Dispatchers.IO) {
                    Triple(store.questions(bank.id), store.answers(bank.id), store.favorites(bank.id))
                }
                val matching = questions.withIndex().filter { (idx, q) ->
                    val subjMatch = if (subject == "Sem tema") q.subjects.isEmpty() else subject in q.subjects
                    val wrongMatch = !onlyWrong || answers[idx]?.correct == false
                    subjMatch && wrongMatch
                }.map { SessionQuestion(it.index, it.value) }
                if (matching.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            selectedBank = bank,
                            bankQuestions = questions,
                            bankAnswers = answers,
                            bankFavorites = favs,
                            selectedTopic = subject,
                            questionFilter = if (onlyWrong) QuestionFilter.WRONG else QuestionFilter.ALL
                        )
                    }
                    launchSession(
                        bankId = bank.id,
                        bankName = bank.name,
                        mode = StudyMode.STUDY,
                        questions = matching,
                        startIndex = 0,
                        durationSeconds = 0
                    )
                    return@launch
                }
            }
            _uiState.update {
                it.copy(
                    message = if (onlyWrong) "Nenhuma questão errada para revisar em $subject." else "Nenhuma questão encontrada em $subject.",
                    isErrorMessage = false
                )
            }
        }
    }

    private fun launchSession(
        bankId: Long,
        bankName: String,
        mode: StudyMode,
        questions: List<SessionQuestion>,
        startIndex: Int,
        durationSeconds: Int
    ) {
        stopTimer()
        val initialSelections = if (mode == StudyMode.REVIEW) {
            val saved = _uiState.value.bankAnswers
            questions.mapNotNull { sq -> saved[sq.ordinal]?.selected?.let { sq.ordinal to it } }.toMap()
        } else {
            emptyMap()
        }
        val initialConfirmed = if (mode == StudyMode.REVIEW) {
            questions.map { it.ordinal }.toSet()
        } else {
            emptySet()
        }

        _uiState.update {
            it.copy(
                currentScreen = AppScreen.SESSION,
                sessionSummary = null,
                message = null,
                activeSession = ActiveSessionState(
                    bankId = bankId,
                    bankName = bankName,
                    mode = mode,
                    questions = questions,
                    position = startIndex,
                    draftSelections = initialSelections,
                    confirmedOrdinals = initialConfirmed,
                    durationSeconds = durationSeconds,
                    remainingSeconds = durationSeconds,
                    elapsedSeconds = 0,
                    timedOut = false
                )
            )
        }
        startTimer(mode)
    }

    private fun startTimer(mode: StudyMode) {
        timerJob?.cancel()
        if (mode == StudyMode.REVIEW) return
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _uiState.value.activeSession ?: break
                if (current.mode == StudyMode.TIMED_EXAM) {
                    val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    val nextElapsed = current.elapsedSeconds + 1
                    _uiState.update { state ->
                        val s = state.activeSession ?: return@update state
                        state.copy(
                            activeSession = s.copy(
                                remainingSeconds = nextRemaining,
                                elapsedSeconds = nextElapsed
                            )
                        )
                    }
                    if (nextRemaining == 0) {
                        finishSession(timedOut = true)
                        break
                    }
                } else {
                    _uiState.update { state ->
                        val s = state.activeSession ?: return@update state
                        state.copy(activeSession = s.copy(elapsedSeconds = s.elapsedSeconds + 1))
                    }
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    fun selectOption(optionIndex: Int) {
        _uiState.update { state ->
            val session = state.activeSession ?: return@update state
            val item = session.questions.getOrNull(session.position) ?: return@update state
            if (session.mode != StudyMode.TIMED_EXAM && item.ordinal in session.confirmedOrdinals) {
                return@update state
            }
            state.copy(
                activeSession = session.copy(
                    draftSelections = session.draftSelections + (item.ordinal to optionIndex)
                )
            )
        }
    }

    fun confirmCurrentQuestion() {
        val session = _uiState.value.activeSession ?: return
        val item = session.questions.getOrNull(session.position) ?: return
        val selected = session.draftSelections[item.ordinal] ?: return
        val isCorrect = selected == item.question.answer

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                store.record(session.bankId, item.ordinal, selected, isCorrect)
            }
            _uiState.update { state ->
                val cur = state.activeSession ?: return@update state
                state.copy(
                    activeSession = cur.copy(confirmedOrdinals = cur.confirmedOrdinals + item.ordinal)
                )
            }
            refreshAllData()
        }
    }

    fun goToSessionPosition(newPosition: Int) {
        _uiState.update { state ->
            val session = state.activeSession ?: return@update state
            val bounded = newPosition.coerceIn(0, (session.questions.size - 1).coerceAtLeast(0))
            state.copy(activeSession = session.copy(position = bounded))
        }
    }

    fun finishSession(timedOut: Boolean = false) {
        val session = _uiState.value.activeSession ?: return
        stopTimer()
        viewModelScope.launch {
            val summary = withContext(Dispatchers.IO) {
                var correct = 0
                var wrong = 0
                var unanswered = 0
                val sessionAnswersMap = mutableMapOf<Int, SavedAnswer>()

                session.questions.forEachIndexed { idx, sq ->
                    val chosen = session.draftSelections[sq.ordinal]
                    if (chosen != null) {
                        val isCorrect = chosen == sq.question.answer
                        if (isCorrect) correct++ else wrong++
                        sessionAnswersMap[idx] = SavedAnswer(chosen, isCorrect)
                        if (session.mode == StudyMode.TIMED_EXAM) {
                            store.record(session.bankId, sq.ordinal, chosen, isCorrect)
                        }
                    } else {
                        unanswered++
                    }
                }

                if (session.mode == StudyMode.TIMED_EXAM) {
                    store.recordExamSession(
                        bankId = session.bankId,
                        bankName = session.bankName,
                        totalQuestions = session.questions.size,
                        answeredCount = correct + wrong,
                        correctCount = correct,
                        durationSeconds = session.durationSeconds,
                        elapsedSeconds = session.elapsedSeconds
                    )
                }

                val breakdown = QuizStatisticsCalculator.computeSpecialtyStats(
                    listOf(session.questions.map { it.question } to sessionAnswersMap)
                )

                SessionSummaryState(
                    bankId = session.bankId,
                    bankName = session.bankName,
                    mode = session.mode,
                    questions = session.questions,
                    sessionSelections = session.draftSelections,
                    correctCount = correct,
                    wrongCount = wrong,
                    unansweredCount = unanswered,
                    elapsedSeconds = session.elapsedSeconds,
                    durationSeconds = session.durationSeconds,
                    timedOut = timedOut,
                    specialtyBreakdown = breakdown
                )
            }

            refreshAllData()

            _uiState.update {
                it.copy(
                    currentScreen = if (session.mode == StudyMode.REVIEW) AppScreen.BANK_DETAIL else AppScreen.SESSION_SUMMARY,
                    activeSession = null,
                    sessionSummary = if (session.mode == StudyMode.REVIEW) null else summary
                )
            }
        }
    }

    fun reviewSummary(onlyWrong: Boolean) {
        val summary = _uiState.value.sessionSummary ?: return
        val filtered = if (onlyWrong) {
            summary.questions.filter { sq ->
                val chosen = summary.sessionSelections[sq.ordinal]
                chosen == null || chosen != sq.question.answer
            }
        } else {
            summary.questions
        }
        if (filtered.isEmpty()) return

        stopTimer()
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.SESSION,
                activeSession = ActiveSessionState(
                    bankId = summary.bankId,
                    bankName = summary.bankName,
                    mode = StudyMode.REVIEW,
                    questions = filtered,
                    position = 0,
                    draftSelections = summary.sessionSelections,
                    confirmedOrdinals = filtered.map { sq -> sq.ordinal }.toSet()
                )
            )
        }
    }

    fun toggleFavorite(bankId: Long, ordinal: Int) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                store.toggleFavorite(bankId, ordinal)
            }
            refreshAllData()
        }
    }

    fun removeSelectedBank() {
        val bank = _uiState.value.selectedBank ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.removeBank(bank.id) }
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.HOME,
                    selectedBank = null,
                    bankQuestions = emptyList(),
                    bankAnswers = emptyMap(),
                    bankFavorites = emptySet(),
                    message = "Banco '${bank.name}' excluído."
                )
            }
            refreshAllData()
        }
    }

    fun setStatsBankFilter(bankId: Long?) {
        viewModelScope.launch {
            _uiState.update { it.copy(statsBankFilterId = bankId) }
            refreshAllData()
        }
    }

    fun importBundledBank(asset: BundledTestBank) {
        val context = getApplication<Application>().applicationContext
        viewModelScope.launch {
            if (_uiState.value.importing) return@launch
            _uiState.update { it.copy(importing = true, message = null) }
            try {
                val count = withContext(Dispatchers.IO) {
                    val text = TestBankAssets.readText(context, asset.assetPath)
                    val parsed = QuestionParser.parse(text)
                    store.importBank(asset.displayName, parsed)
                    parsed.size
                }
                refreshAllData()
                _uiState.update {
                    it.copy(
                        message = "Importadas $count questões de ${asset.displayName}.",
                        isErrorMessage = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        message = "Erro ao carregar banco de teste: ${e.message}",
                        isErrorMessage = true
                    )
                }
            } finally {
                _uiState.update { it.copy(importing = false) }
            }
        }
    }

    fun importFromJsonText(
        name: String,
        text: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (_uiState.value.importing) return@launch
            _uiState.update { it.copy(importing = true, message = null) }
            try {
                if (text.length > 50_000_000) error("Limite de 50 MB por arquivo")
                if (BackupCodec.isBackupJson(text)) {
                    val result = withContext(Dispatchers.IO) { store.restoreFullBackupJson(text) }
                    refreshAllData()
                    _uiState.update {
                        it.copy(
                            message = "Backup restaurado: ${result.banksImported} banco(s), ${result.questionsImported} questões, ${result.answersRestored} respostas e ${result.favoritesRestored} favoritos.",
                            isErrorMessage = false
                        )
                    }
                } else {
                    val count = withContext(Dispatchers.IO) {
                        val parsed = QuestionParser.parse(text)
                        store.importBank(name, parsed)
                        parsed.size
                    }
                    refreshAllData()
                    _uiState.update {
                        it.copy(
                            message = "Importadas $count questões de $name.",
                            isErrorMessage = false
                        )
                    }
                }
                onSuccess?.invoke()
            } catch (e: Exception) {
                val err = e.message ?: "Erro na importação"
                _uiState.update {
                    it.copy(
                        message = "Importação não concluída: $err",
                        isErrorMessage = true
                    )
                }
                onError?.invoke(err)
            } finally {
                _uiState.update { it.copy(importing = false) }
            }
        }
    }

    suspend fun buildFullBackupJson(): String = withContext(Dispatchers.IO) {
        store.exportFullBackupJson()
    }

    suspend fun buildSingleBankJson(bankId: Long, includeProgress: Boolean): String = withContext(Dispatchers.IO) {
        store.exportSingleBankJson(bankId, includeProgress)
    }

    fun restoreBackupText(
        text: String,
        onSuccess: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            if (_uiState.value.importing) return@launch
            _uiState.update { it.copy(importing = true, message = null) }
            try {
                val result = withContext(Dispatchers.IO) {
                    store.restoreFullBackupJson(text)
                }
                refreshAllData()
                _uiState.update {
                    it.copy(
                        message = "Backup restaurado: ${result.banksImported} banco(s), ${result.questionsImported} questões, ${result.answersRestored} respostas, ${result.favoritesRestored} favoritos.",
                        isErrorMessage = false
                    )
                }
                onSuccess?.invoke()
            } catch (e: Exception) {
                val err = e.message ?: "Backup inválido"
                _uiState.update {
                    it.copy(
                        message = "Falha ao restaurar backup: $err",
                        isErrorMessage = true
                    )
                }
                onError?.invoke(err)
            } finally {
                _uiState.update { it.copy(importing = false) }
            }
        }
    }

    override fun onCleared() {
        stopTimer()
        super.onCleared()
    }
}
