package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AppTab
import com.example.data.CardDensityOption
import com.example.data.ClinicalImageItem
import com.example.data.ImageDisplayMode
import com.example.data.McqQuestion
import com.example.data.QuizSessionMode
import com.example.data.QuizSessionState
import com.example.data.ReadingTheme
import com.example.data.SpotterSessionState
import com.example.data.StudyPreferences
import com.example.data.StudyPreferencesRepository
import com.example.data.TextSizeOption
import com.example.data.TocSection
import com.example.data.TocTopic
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActiveSheet {
    NONE,
    APPEARANCE,
    BOOKMARKS,
    PERSONAL_NOTE
}

sealed interface WebViewCommand {
    data class ApplyAllPreferences(val prefs: StudyPreferences, val restoreScrollYDp: Float = 0f) : WebViewCommand
    data class SetTheme(val theme: ReadingTheme) : WebViewCommand
    data class SetTextSize(val size: TextSizeOption) : WebViewCommand
    data class SetDensity(val density: CardDensityOption) : WebViewCommand
    data class SetImageMode(val mode: ImageDisplayMode) : WebViewCommand
    data class SetTopic(val topicId: String, val restoreScrollYDp: Float = 0f) : WebViewCommand
    data class SetSearch(val query: String) : WebViewCommand
    data class JumpSearchMatch(val delta: Int) : WebViewCommand
    data class JumpToSection(val sectionId: String) : WebViewCommand
    data object ScrollToTop : WebViewCommand
    data object CloseLightbox : WebViewCommand
}

data class DermStudyUiState(
    val activeTab: AppTab = AppTab.NOTES,
    val preferences: StudyPreferences = StudyPreferences(),
    val topics: List<TocTopic> = emptyList(),
    val atlasImages: List<ClinicalImageItem> = emptyList(),
    val mcqBank: List<McqQuestion> = emptyList(),
    val isContentReady: Boolean = false,
    val showResumeBanner: Boolean = false,
    val resumeTargetSectionId: String? = null,
    // Notes Search & Scroll
    val isSearchActive: Boolean = false,
    val searchQuery: String = "",
    val searchMatchCount: Int = 0,
    val activeSearchMatchIdx: Int = -1,
    val totalSearchMatches: Int = 0,
    val activeSectionId: String = "t1-intro",
    val readingProgress: Float = 0f,
    val showScrollToTop: Boolean = false,
    val isLightboxOpen: Boolean = false,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val noteEditorSectionId: String = "t1-intro",
    val expandedTopics: Set<String> = emptySet(),
    // Atlas & Spotter
    val atlasTopicFilter: String = "all",
    val atlasSearchQuery: String = "",
    val selectedAtlasPhoto: ClinicalImageItem? = null,
    val spotterSession: SpotterSessionState? = null,
    // Unified Exam Simulator
    val quizTimedEnabled: Boolean = false,
    val quizInstantFeedback: Boolean = true,
    val activeQuizSession: QuizSessionState? = null,
    // Smartphone Scroll-Responsive Immersive Chrome
    val isNotesChromeHidden: Boolean = false,
    val isAtlasChromeHidden: Boolean = false,
    val snackbarMessage: String? = null
) {
    val isNotesChromeEffectivelyHidden: Boolean
        get() = isNotesChromeHidden && !isSearchActive && activeSheet == ActiveSheet.NONE && !isLightboxOpen

    val isAtlasChromeEffectivelyHidden: Boolean
        get() = isAtlasChromeHidden && spotterSession == null && selectedAtlasPhoto == null

    val isActiveTabChromeHidden: Boolean
        get() = when (activeTab) {
            AppTab.NOTES -> isNotesChromeEffectivelyHidden
            AppTab.ATLAS -> isAtlasChromeEffectivelyHidden
            else -> false
        }
    val orderedSections: List<TocSection>
        get() = topics.flatMap { it.sections }

    val allSectionsById: Map<String, TocSection>
        get() = orderedSections.associateBy { it.id }

    val currentSection: TocSection?
        get() = allSectionsById[activeSectionId]

    val isCurrentSectionBookmarked: Boolean
        get() = activeSectionId in preferences.bookmarks

    val isCurrentSectionMastered: Boolean
        get() = activeSectionId in preferences.masteredSections

    val hasCurrentSectionNote: Boolean
        get() = !preferences.sectionNotes[activeSectionId].isNullOrBlank()

    val totalSectionCount: Int
        get() = orderedSections.size

    val totalMcqCount: Int
        get() = if (mcqBank.isNotEmpty()) mcqBank.size else topics.sumOf { it.mcqCount }

    val totalBestCorrect: Int
        get() {
            val validTopicIds = topics.mapTo(HashSet()) { it.id }
            val sum = if (validTopicIds.isEmpty()) {
                preferences.quizScores.values.sumOf { it.correct }
            } else {
                preferences.quizScores
                    .filterKeys { it in validTopicIds }
                    .values
                    .sumOf { it.correct }
            }
            return sum.coerceAtMost(totalMcqCount)
        }

    val filteredAtlasImages: List<ClinicalImageItem>
        get() {
            val q = atlasSearchQuery.trim().lowercase()
            return atlasImages.filter { item ->
                val topicOk = atlasTopicFilter == "all" || item.topicId == atlasTopicFilter
                val queryOk = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.detail.lowercase().contains(q) ||
                    item.caption.lowercase().contains(q) ||
                    item.sectionTitle.lowercase().contains(q)
                topicOk && queryOk
            }
        }
}

class DermStudyViewModel(
    private val repository: StudyPreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DermStudyUiState())
    val uiState: StateFlow<DermStudyUiState> = _uiState.asStateFlow()

    private val _commands = MutableSharedFlow<WebViewCommand>(extraBufferCapacity = 24)
    val commands: SharedFlow<WebViewCommand> = _commands.asSharedFlow()

    private var quizTimerJob: Job? = null
    private var initialResumeChecked = false
    private var hasLoadedPreferences = false
    private var hasAppliedInitialPreferences = false
    private var allowScrollToPersistSection = false
    private var pendingJumpSectionId: String? = null
    // Session-only per-topic scroll position memory (resets on app restart)
    private val topicScrollPositionsDp = mutableMapOf<String, Float>()
    private var currentNotesScrollYDp: Float = 0f
    private var suppressTopicScrollSaveUntilMs: Long = 0L

    private fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

    init {
        viewModelScope.launch {
            val loadedTopics = repository.loadTableOfContents()
            val loadedAtlas = repository.loadClinicalAtlas()
            val loadedMcqs = repository.loadMcqBank()
            _uiState.update { state ->
                state.copy(
                    topics = loadedTopics,
                    atlasImages = loadedAtlas,
                    mcqBank = loadedMcqs,
                    expandedTopics = loadedTopics.map { it.id }.toSet()
                )
            }
        }
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                val isFirstLoad = !hasLoadedPreferences
                hasLoadedPreferences = true
                _uiState.update { state ->
                    val shouldShowResume = if (!initialResumeChecked) {
                        initialResumeChecked = true
                        val hasPrevious = prefs.lastSectionId != "t1-intro" && prefs.lastSectionId.isNotBlank()
                        allowScrollToPersistSection = !hasPrevious
                        hasPrevious
                    } else {
                        state.showResumeBanner
                    }
                    state.copy(
                        preferences = prefs,
                        quizTimedEnabled = if (isFirstLoad) prefs.quizTimedDefault else state.quizTimedEnabled,
                        quizInstantFeedback = if (isFirstLoad) prefs.quizInstantFeedbackDefault else state.quizInstantFeedback,
                        showResumeBanner = shouldShowResume,
                        resumeTargetSectionId = if (isFirstLoad) prefs.lastSectionId else (state.resumeTargetSectionId ?: prefs.lastSectionId)
                    )
                }
                if (_uiState.value.isContentReady && !hasAppliedInitialPreferences) {
                    applyInitialPreferencesToWebView(prefs)
                }
            }
        }
    }

    private fun applyInitialPreferencesToWebView(prefs: StudyPreferences) {
        hasAppliedInitialPreferences = true
        val savedTopicY = topicScrollPositionsDp[prefs.activeTopic] ?: 0f
        if (savedTopicY > 0f) {
            suppressTopicScrollSaveUntilMs = monotonicNowMs() + 450L
        }
        _commands.tryEmit(WebViewCommand.ApplyAllPreferences(prefs, savedTopicY))
        val queuedJump = pendingJumpSectionId
        if (queuedJump != null) {
            pendingJumpSectionId = null
            _commands.tryEmit(WebViewCommand.JumpToSection(queuedJump))
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isNotesChromeHidden = false,
                isAtlasChromeHidden = false
            )
        }
    }

    fun setNotesChromeHidden(hidden: Boolean) {
        _uiState.update { state ->
            val next = hidden && !state.isSearchActive && state.activeSheet == ActiveSheet.NONE && !state.isLightboxOpen
            if (state.isNotesChromeHidden == next) state else state.copy(isNotesChromeHidden = next)
        }
    }

    fun setAtlasChromeHidden(hidden: Boolean) {
        _uiState.update { state ->
            val next = hidden && state.spotterSession == null && state.selectedAtlasPhoto == null
            if (state.isAtlasChromeHidden == next) state else state.copy(isAtlasChromeHidden = next)
        }
    }

    fun revealChrome() {
        _uiState.update { state ->
            if (!state.isNotesChromeHidden && !state.isAtlasChromeHidden) {
                state
            } else {
                state.copy(isNotesChromeHidden = false, isAtlasChromeHidden = false)
            }
        }
    }

    fun onWebContentReady() {
        val state = _uiState.value
        val prefs = state.preferences
        _uiState.update {
            it.copy(
                isContentReady = true,
                activeSectionId = pendingJumpSectionId ?: prefs.lastSectionId
            )
        }
        if (hasLoadedPreferences) {
            applyInitialPreferencesToWebView(prefs)
        }
    }

    fun onNotesVerticalScrollChanged(scrollYDp: Float) {
        val safeY = scrollYDp.coerceAtLeast(0f)
        currentNotesScrollYDp = safeY
        val state = _uiState.value
        if (
            state.isContentReady &&
            !state.isSearchActive &&
            state.searchQuery.isBlank() &&
            monotonicNowMs() >= suppressTopicScrollSaveUntilMs
        ) {
            topicScrollPositionsDp[state.preferences.activeTopic] = safeY
        }
    }

    fun onScrollProgress(progress: Float, activeSectionId: String, showTop: Boolean) {
        val clampedProgress = progress.coerceIn(0f, 1f)
        val state = _uiState.value
        val prevSection = state.activeSectionId

        if (!allowScrollToPersistSection && clampedProgress > 0.01f) {
            allowScrollToPersistSection = true
        }

        val shouldIgnoreInitialTopSpy = !allowScrollToPersistSection && clampedProgress <= 0.01f
        val nextSectionId = if (shouldIgnoreInitialTopSpy) {
            prevSection
        } else {
            activeSectionId.ifBlank { prevSection }
        }

        _uiState.update {
            it.copy(
                readingProgress = clampedProgress,
                activeSectionId = nextSectionId,
                showScrollToTop = showTop
            )
        }
        if (allowScrollToPersistSection && activeSectionId.isNotBlank() && activeSectionId != prevSection) {
            viewModelScope.launch { repository.setLastSection(activeSectionId) }
        }
    }

    fun onSearchCountChanged(count: Int) {
        _uiState.update { it.copy(searchMatchCount = count) }
    }

    fun onSearchMatchPosition(activeIdx: Int, totalMatches: Int) {
        _uiState.update {
            it.copy(
                activeSearchMatchIdx = activeIdx,
                totalSearchMatches = totalMatches
            )
        }
    }

    fun onWebSearchCleared() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                isSearchActive = false,
                activeSearchMatchIdx = -1,
                totalSearchMatches = 0,
                searchMatchCount = 0
            )
        }
    }

    fun onWebTopicChanged(topicId: String) {
        val normalized = topicId.ifBlank { "all" }
        val state = _uiState.value
        val previousTopic = state.preferences.activeTopic
        if (
            previousTopic != normalized &&
            !state.isSearchActive &&
            state.searchQuery.isBlank() &&
            monotonicNowMs() >= suppressTopicScrollSaveUntilMs
        ) {
            topicScrollPositionsDp[previousTopic] = currentNotesScrollYDp.coerceAtLeast(0f)
        }
        suppressTopicScrollSaveUntilMs = monotonicNowMs() + 360L
        _uiState.update {
            it.copy(preferences = it.preferences.copy(activeTopic = normalized))
        }
        viewModelScope.launch { repository.setActiveTopic(normalized) }
    }

    fun jumpSearchMatch(delta: Int) {
        _commands.tryEmit(WebViewCommand.JumpSearchMatch(delta))
    }

    fun onLightboxStateChanged(isOpen: Boolean) {
        _uiState.update { it.copy(isLightboxOpen = isOpen) }
    }

    fun onQuizScored(topicId: String, correct: Int, total: Int) {
        viewModelScope.launch {
            repository.recordQuizScore(topicId, correct, total)
        }
        val pct = if (total > 0) ((correct * 100f) / total).toInt() else 0
        _uiState.update {
            it.copy(snackbarMessage = "Quiz saved: $correct / $total ($pct%)")
        }
    }

    fun resumeLastSection() {
        val target = _uiState.value.resumeTargetSectionId ?: _uiState.value.preferences.lastSectionId
        allowScrollToPersistSection = true
        _uiState.update { it.copy(showResumeBanner = false) }
        jumpToSection(target)
    }

    fun dismissResumeBanner() {
        allowScrollToPersistSection = true
        _uiState.update { it.copy(showResumeBanner = false) }
    }

    fun setTheme(theme: ReadingTheme) {
        viewModelScope.launch { repository.setTheme(theme) }
        _commands.tryEmit(WebViewCommand.SetTheme(theme))
    }

    fun setTextSize(size: TextSizeOption) {
        viewModelScope.launch { repository.setTextSize(size) }
        _commands.tryEmit(WebViewCommand.SetTextSize(size))
    }

    fun setDensity(density: CardDensityOption) {
        viewModelScope.launch { repository.setDensity(density) }
        _commands.tryEmit(WebViewCommand.SetDensity(density))
    }

    fun setImageMode(mode: ImageDisplayMode) {
        viewModelScope.launch { repository.setImageMode(mode) }
        _commands.tryEmit(WebViewCommand.SetImageMode(mode))
    }

    fun selectTopic(topicId: String) {
        val normalized = topicId.ifBlank { "all" }
        val state = _uiState.value
        val currentTopic = state.preferences.activeTopic

        if (normalized == currentTopic) {
            // Re-tapping the currently selected topic scrolls smoothly back to the top of that topic
            topicScrollPositionsDp[normalized] = 0f
            currentNotesScrollYDp = 0f
            suppressTopicScrollSaveUntilMs = monotonicNowMs() + 360L
            scrollToTop()
            return
        }

        if (
            !state.isSearchActive &&
            state.searchQuery.isBlank() &&
            monotonicNowMs() >= suppressTopicScrollSaveUntilMs
        ) {
            topicScrollPositionsDp[currentTopic] = currentNotesScrollYDp.coerceAtLeast(0f)
        }

        val targetScrollY = topicScrollPositionsDp[normalized] ?: 0f
        currentNotesScrollYDp = targetScrollY
        suppressTopicScrollSaveUntilMs = monotonicNowMs() + 360L

        _uiState.update {
            it.copy(preferences = it.preferences.copy(activeTopic = normalized))
        }
        viewModelScope.launch { repository.setActiveTopic(normalized) }
        _commands.tryEmit(WebViewCommand.SetTopic(normalized, targetScrollY))
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(
                isSearchActive = active,
                isNotesChromeHidden = if (active) false else it.isNotesChromeHidden
            )
        }
        if (!active && _uiState.value.searchQuery.isNotEmpty()) {
            updateSearchQuery("")
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                activeSearchMatchIdx = if (query.length < 2) -1 else it.activeSearchMatchIdx,
                totalSearchMatches = if (query.length < 2) 0 else it.totalSearchMatches
            )
        }
        _commands.tryEmit(WebViewCommand.SetSearch(query))
    }

    fun jumpToSection(sectionId: String) {
        if (sectionId.isBlank()) return
        val state = _uiState.value
        val sec = state.allSectionsById[sectionId]
        val currentTopic = state.preferences.activeTopic
        if (sec != null && currentTopic != "all" && sec.topicId != currentTopic) {
            if (
                !state.isSearchActive &&
                state.searchQuery.isBlank() &&
                monotonicNowMs() >= suppressTopicScrollSaveUntilMs
            ) {
                topicScrollPositionsDp[currentTopic] = currentNotesScrollYDp.coerceAtLeast(0f)
            }
            suppressTopicScrollSaveUntilMs = monotonicNowMs() + 450L
            _uiState.update {
                it.copy(preferences = it.preferences.copy(activeTopic = "all"))
            }
            viewModelScope.launch { repository.setActiveTopic("all") }
        }
        if (_uiState.value.searchQuery.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    searchQuery = "",
                    isSearchActive = false,
                    activeSearchMatchIdx = -1,
                    totalSearchMatches = 0,
                    searchMatchCount = 0
                )
            }
        }
        allowScrollToPersistSection = true
        viewModelScope.launch { repository.setLastSection(sectionId) }
        _uiState.update {
            it.copy(
                activeTab = AppTab.NOTES,
                activeSheet = ActiveSheet.NONE,
                selectedAtlasPhoto = null,
                showResumeBanner = false,
                activeSectionId = sectionId
            )
        }
        if (_uiState.value.isContentReady && hasAppliedInitialPreferences) {
            _commands.tryEmit(WebViewCommand.JumpToSection(sectionId))
        } else {
            pendingJumpSectionId = sectionId
        }
    }

    fun stepToAdjacentSection(delta: Int) {
        val state = _uiState.value
        val activeTopic = state.preferences.activeTopic
        val scopedSections = if (activeTopic != "all") {
            state.topics.firstOrNull { it.id == activeTopic }?.sections.orEmpty()
                .ifEmpty { state.orderedSections }
        } else {
            state.orderedSections
        }
        if (scopedSections.isEmpty()) return
        val currentIdx = scopedSections.indexOfFirst { it.id == state.activeSectionId }.coerceAtLeast(0)
        val targetIdx = (currentIdx + delta).coerceIn(0, scopedSections.lastIndex)
        if (targetIdx != currentIdx) {
            jumpToSection(scopedSections[targetIdx].id)
        }
    }

    fun scrollToTop() {
        val currentTopic = _uiState.value.preferences.activeTopic
        topicScrollPositionsDp[currentTopic] = 0f
        currentNotesScrollYDp = 0f
        suppressTopicScrollSaveUntilMs = monotonicNowMs() + 360L
        _uiState.update { it.copy(isNotesChromeHidden = false) }
        _commands.tryEmit(WebViewCommand.ScrollToTop)
    }

    fun closeLightbox() {
        _commands.tryEmit(WebViewCommand.CloseLightbox)
        _uiState.update { it.copy(isLightboxOpen = false) }
    }

    // Bookmarks, Section Mastery & Personal Margin Notes
    fun toggleBookmark(sectionId: String) {
        val wasBookmarked = sectionId in _uiState.value.preferences.bookmarks
        viewModelScope.launch { repository.toggleBookmark(sectionId) }
        val title = _uiState.value.allSectionsById[sectionId]?.title ?: "Section"
        _uiState.update {
            it.copy(snackbarMessage = if (wasBookmarked) "Removed bookmark: $title" else "Bookmarked: $title")
        }
    }

    fun toggleCurrentSectionBookmark() = toggleBookmark(_uiState.value.activeSectionId)

    fun toggleSectionMastered(sectionId: String) {
        val wasMastered = sectionId in _uiState.value.preferences.masteredSections
        viewModelScope.launch { repository.toggleSectionMastered(sectionId) }
        val title = _uiState.value.allSectionsById[sectionId]?.title ?: "Section"
        _uiState.update {
            it.copy(snackbarMessage = if (wasMastered) "Unmarked mastered: $title" else "Marked mastered: $title")
        }
    }

    fun toggleCurrentSectionMastered() = toggleSectionMastered(_uiState.value.activeSectionId)

    fun openNoteEditor(sectionId: String = _uiState.value.activeSectionId) {
        _uiState.update {
            it.copy(
                noteEditorSectionId = sectionId,
                activeSheet = ActiveSheet.PERSONAL_NOTE
            )
        }
    }

    fun saveSectionNote(sectionId: String, text: String) {
        viewModelScope.launch { repository.saveSectionNote(sectionId, text) }
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.NONE,
                snackbarMessage = if (text.isBlank()) "Personal note deleted" else "Personal note saved"
            )
        }
    }

    // Atlas & OSCE Spotter Quiz
    fun setAtlasTopicFilter(topicId: String) {
        _uiState.update { it.copy(atlasTopicFilter = topicId, isAtlasChromeHidden = false) }
    }

    fun setAtlasSearchQuery(query: String) {
        _uiState.update { it.copy(atlasSearchQuery = query, isAtlasChromeHidden = false) }
    }

    fun openAtlasPhoto(photo: ClinicalImageItem) {
        _uiState.update { it.copy(selectedAtlasPhoto = photo) }
    }

    fun closeAtlasPhoto() {
        _uiState.update { it.copy(selectedAtlasPhoto = null) }
    }

    fun startSpotterQuiz(unmasteredOnly: Boolean = false) {
        val state = _uiState.value
        val basePool = state.filteredAtlasImages.ifEmpty { state.atlasImages }
        val pool = if (unmasteredOnly) {
            basePool.filter { it.id !in state.preferences.masteredPhotoIds }.ifEmpty { basePool }
        } else {
            basePool
        }
        if (pool.isEmpty()) return
        val deck = pool.shuffled().take(15)
        val label = if (state.atlasTopicFilter == "all") {
            if (unmasteredOnly) "Unmastered Spotter (${deck.size})" else "Mixed OSCE Spotter (${deck.size})"
        } else {
            val short = state.topics.firstOrNull { it.id == state.atlasTopicFilter }?.shortTitle ?: "Topic"
            "$short Spotter (${deck.size})"
        }
        _uiState.update {
            it.copy(
                spotterSession = SpotterSessionState(
                    title = label,
                    queue = deck,
                    currentIndex = 0,
                    isRevealed = false
                )
            )
        }
    }

    fun revealSpotterAnswer() {
        _uiState.update { state ->
            val session = state.spotterSession ?: return@update state
            state.copy(spotterSession = session.copy(isRevealed = true))
        }
    }

    fun gradeSpotterPhoto(gotIt: Boolean) {
        val session = _uiState.value.spotterSession ?: return
        val photo = session.currentPhoto ?: return
        viewModelScope.launch { repository.setPhotoMastered(photo.id, gotIt) }

        val updatedQueue = if (gotIt) session.queue else session.queue + photo
        val nextIndex = session.currentIndex + 1
        val finished = nextIndex >= updatedQueue.size

        _uiState.update { state ->
            state.copy(
                spotterSession = session.copy(
                    queue = updatedQueue,
                    currentIndex = nextIndex,
                    isRevealed = false,
                    gotItCount = session.gotItCount + if (gotIt) 1 else 0,
                    reviewAgainCount = session.reviewAgainCount + if (!gotIt) 1 else 0,
                    isFinished = finished
                )
            )
        }
    }

    fun exitSpotterQuiz() {
        _uiState.update { it.copy(spotterSession = null) }
    }

    // Unified Exam Simulator & Mistake Bank
    fun setQuizTimedEnabled(enabled: Boolean) {
        _uiState.update { it.copy(quizTimedEnabled = enabled) }
        viewModelScope.launch { repository.setQuizTimedDefault(enabled) }
    }

    fun setQuizInstantFeedback(enabled: Boolean) {
        _uiState.update { it.copy(quizInstantFeedback = enabled) }
        viewModelScope.launch { repository.setQuizInstantFeedbackDefault(enabled) }
    }

    fun startMcqQuiz(mode: QuizSessionMode, topicId: String? = null) {
        val state = _uiState.value
        val bank = state.mcqBank
        if (bank.isEmpty()) return

        val (title, questions) = when (mode) {
            QuizSessionMode.QUICK_DRILL ->
                "Quick 10-MCQ Drill" to bank.shuffled().take(10)
            QuizSessionMode.FULL_MOCK ->
                "Full ${bank.size}-MCQ Mock Exam" to bank.shuffled()
            QuizSessionMode.MISTAKE_BANK -> {
                val missed = bank.filter { it.id in state.preferences.missedMcqIds }.shuffled()
                "Mistake Bank Review" to missed
            }
            QuizSessionMode.TOPIC -> {
                val tid = topicId ?: "t1"
                val topicName = state.topics.firstOrNull { it.id == tid }?.shortTitle ?: tid.uppercase()
                "$topicName Quiz" to bank.filter { it.topicId == tid }
            }
        }

        if (questions.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "No questions available in this mode") }
            return
        }

        quizTimerJob?.cancel()
        val isTimed = state.quizTimedEnabled
        val totalSecs = if (isTimed) questions.size * 60 else 0

        _uiState.update {
            it.copy(
                activeQuizSession = QuizSessionState(
                    mode = mode,
                    title = title,
                    topicId = topicId,
                    questions = questions,
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    instantFeedback = state.quizInstantFeedback,
                    isTimed = isTimed,
                    remainingSeconds = totalSecs,
                    isSubmitted = false
                )
            )
        }

        if (isTimed) {
            startQuizTimer()
        }
    }

    private fun startQuizTimer() {
        quizTimerJob?.cancel()
        quizTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val session = _uiState.value.activeQuizSession ?: break
                if (session.isSubmitted) break
                val next = session.remainingSeconds - 1
                if (next <= 0) {
                    _uiState.update { st ->
                        st.copy(activeQuizSession = st.activeQuizSession?.copy(remainingSeconds = 0))
                    }
                    submitMcqQuiz()
                    break
                } else {
                    _uiState.update { st ->
                        st.copy(activeQuizSession = st.activeQuizSession?.copy(remainingSeconds = next))
                    }
                }
            }
        }
    }

    fun selectMcqAnswer(questionId: String, option: String) {
        _uiState.update { state ->
            val session = state.activeQuizSession ?: return@update state
            if (session.isSubmitted) return@update state
            // In instant feedback mode, lock answer once selected so user sees immediate grading cleanly
            if (session.instantFeedback && questionId in session.selectedAnswers) return@update state
            state.copy(
                activeQuizSession = session.copy(
                    selectedAnswers = session.selectedAnswers + (questionId to option)
                )
            )
        }
    }

    fun stepMcqQuestion(delta: Int) {
        _uiState.update { state ->
            val session = state.activeQuizSession ?: return@update state
            if (session.questions.isEmpty()) return@update state
            val next = (session.currentIndex + delta).coerceIn(0, session.questions.lastIndex)
            state.copy(activeQuizSession = session.copy(currentIndex = next))
        }
    }

    fun submitMcqQuiz() {
        quizTimerJob?.cancel()
        val session = _uiState.value.activeQuizSession ?: return
        if (session.isSubmitted) return

        val newlyMissed = mutableSetOf<String>()
        val newlyCorrect = mutableSetOf<String>()
        session.questions.forEach { q ->
            val picked = session.selectedAnswers[q.id]
            if (picked == q.correctAnswer) {
                newlyCorrect.add(q.id)
            } else {
                newlyMissed.add(q.id)
            }
        }

        viewModelScope.launch {
            repository.updateMissedMcqs(newlyMissed = newlyMissed, newlyCorrect = newlyCorrect)
            if (session.mode == QuizSessionMode.TOPIC && session.topicId != null) {
                repository.recordQuizScore(
                    topicId = session.topicId,
                    correct = newlyCorrect.size,
                    total = session.questions.size
                )
            }
        }

        _uiState.update { state ->
            state.copy(
                activeQuizSession = session.copy(isSubmitted = true)
            )
        }
    }

    fun retryMissedFromSession() {
        val state = _uiState.value
        val session = state.activeQuizSession ?: return
        val missed = session.missedInSession
        if (missed.isEmpty()) {
            exitMcqQuiz()
            return
        }
        quizTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeQuizSession = QuizSessionState(
                    mode = QuizSessionMode.MISTAKE_BANK,
                    title = "Retry Missed (${missed.size})",
                    questions = missed.shuffled(),
                    currentIndex = 0,
                    selectedAnswers = emptyMap(),
                    instantFeedback = state.quizInstantFeedback,
                    isTimed = false,
                    remainingSeconds = 0,
                    isSubmitted = false
                )
            )
        }
    }

    fun exitMcqQuiz() {
        quizTimerJob?.cancel()
        _uiState.update { it.copy(activeQuizSession = null) }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet, isNotesChromeHidden = false) }
    }

    fun dismissSheet() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun toggleTopicGroupExpanded(topicId: String) {
        _uiState.update { state ->
            val updated = if (topicId in state.expandedTopics) {
                state.expandedTopics - topicId
            } else {
                state.expandedTopics + topicId
            }
            state.copy(expandedTopics = updated)
        }
    }

    fun toggleExpandCollapseAllTopics() {
        _uiState.update { state ->
            val allIds = state.topics.map { it.id }.toSet()
            val next = if (state.expandedTopics.isNotEmpty()) emptySet() else allIds
            state.copy(expandedTopics = next)
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        quizTimerJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun provideFactory(repository: StudyPreferencesRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DermStudyViewModel(repository) as T
                }
            }
    }
}
