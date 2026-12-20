package com.example

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.QuizScore
import com.example.data.QuizSessionMode
import com.example.data.StudyPreferences
import com.example.data.StudyPreferencesRepository
import com.example.data.TocSection
import com.example.data.TocTopic
import com.example.ui.DermStudyUiState
import com.example.ui.DermStudyViewModel
import com.example.ui.WebViewCommand
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DormotStudyTest {

    private lateinit var context: Context
    private lateinit var dataStoreScope: CoroutineScope
    private lateinit var dataStoreFile: File
    private lateinit var repository: StudyPreferencesRepository
    private lateinit var viewModelStore: ViewModelStore

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        context = ApplicationProvider.getApplicationContext()
        dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        dataStoreFile = File(context.cacheDir, "dormot_test_${UUID.randomUUID()}.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { dataStoreFile }
        )
        repository = StudyPreferencesRepository(context, testDataStore)
        viewModelStore = ViewModelStore()
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        dataStoreScope.cancel()
        dataStoreFile.delete()
        Dispatchers.resetMain()
    }

    private fun createViewModel(): DermStudyViewModel {
        return ViewModelProvider(
            viewModelStore,
            DermStudyViewModel.provideFactory(repository)
        )[DermStudyViewModel::class.java]
    }

    @Test
    fun `bundled offline assets load with valid cross references`() = runBlocking {
        withTimeout(10_000) {
            val topics = repository.loadTableOfContents()
            val atlas = repository.loadClinicalAtlas()
            val mcqs = repository.loadMcqBank()

            assertEquals(11, topics.size)
            assertEquals(108, topics.sumOf { it.sections.size })
            assertEquals(215, atlas.size)
            assertEquals(80, mcqs.size)

            val allSectionIds = topics.flatMap { it.sections }.mapTo(HashSet()) { it.id }
            assertTrue(atlas.all { it.sectionId in allSectionIds })
            assertTrue(mcqs.all { it.sectionId in allSectionIds && it.correctAnswer in it.options })
        }
    }

    @Test
    fun `recordQuizScore keeps best percentage and clamps invalid values`() = runBlocking {
        withTimeout(10_000) {
            repository.recordQuizScore("t1", correct = 6, total = 10)
            assertEquals(QuizScore(6, 10), repository.preferencesFlow.first().quizScores["t1"])

            // Lower score should not overwrite
            repository.recordQuizScore("t1", correct = 4, total = 10)
            assertEquals(QuizScore(6, 10), repository.preferencesFlow.first().quizScores["t1"])

            // Higher percentage should overwrite and clamp above total
            repository.recordQuizScore("t1", correct = 12, total = 10)
            assertEquals(QuizScore(10, 10), repository.preferencesFlow.first().quizScores["t1"])
        }
    }

    @Test
    fun `initial top scroll does not clobber saved lastSectionId while resume banner is shown`() = runBlocking {
        withTimeout(10_000) {
            repository.setLastSection("t5-sec-3")

            val viewModel = createViewModel()
            viewModel.uiState.first { it.showResumeBanner && it.resumeTargetSectionId == "t5-sec-3" }

            viewModel.onWebContentReady()
            // Simulate initial handleScroll() at y = 0 emitted right after onContentReady
            viewModel.onScrollProgress(progress = 0f, activeSectionId = "t1-intro", showTop = false)

            assertEquals("t5-sec-3", viewModel.uiState.value.activeSectionId)
            assertEquals("t5-sec-3", repository.preferencesFlow.first().lastSectionId)
        }
    }

    @Test
    fun `jumpToSection before WebView ready queues command and flushes on ready`() = runBlocking {
        withTimeout(10_000) {
            val viewModel = createViewModel()
            viewModel.uiState.first { it.topics.isNotEmpty() }

            val received = mutableListOf<WebViewCommand>()
            val collectJob = launch(Dispatchers.Unconfined) { viewModel.commands.collect { received.add(it) } }

            viewModel.jumpToSection("t4-sec-1")
            assertTrue(received.none { it is WebViewCommand.JumpToSection })

            viewModel.onWebContentReady()

            assertTrue(received.any { it is WebViewCommand.ApplyAllPreferences })
            assertTrue(received.any { it is WebViewCommand.JumpToSection && it.sectionId == "t4-sec-1" })
            collectJob.cancel()
        }
    }

    @Test
    fun `stepToAdjacentSection stays within active topic filter`() = runBlocking {
        withTimeout(10_000) {
            repository.setActiveTopic("t2")
            val viewModel = createViewModel()
            val loaded = viewModel.uiState.first { it.topics.isNotEmpty() && it.preferences.activeTopic == "t2" }
            viewModel.onWebContentReady()

            val t2Sections = loaded.topics.first { it.id == "t2" }.sections
            val lastT2 = t2Sections.last().id
            viewModel.jumpToSection(lastT2)

            // Stepping forward at the end of Topic 2 should stay on lastT2 instead of jumping to Topic 3
            viewModel.stepToAdjacentSection(1)

            assertEquals(lastT2, viewModel.uiState.value.activeSectionId)
            assertEquals("t2", viewModel.uiState.value.preferences.activeTopic)
        }
    }

    @Test
    fun `web search clear callback resets native search bar state`() = runBlocking {
        withTimeout(10_000) {
            val viewModel = createViewModel()

            viewModel.setSearchActive(true)
            viewModel.updateSearchQuery("psoriasis")
            assertTrue(viewModel.uiState.value.isSearchActive)
            assertEquals("psoriasis", viewModel.uiState.value.searchQuery)

            viewModel.onWebSearchCleared()
            assertFalse(viewModel.uiState.value.isSearchActive)
            assertEquals("", viewModel.uiState.value.searchQuery)
            assertEquals(0, viewModel.uiState.value.searchMatchCount)
        }
    }

    @Test
    fun `quiz toggles persist and question stepping works safely`() = runBlocking {
        withTimeout(10_000) {
            val viewModel = createViewModel()
            viewModel.uiState.first { it.mcqBank.isNotEmpty() }

            viewModel.setQuizTimedEnabled(true)
            viewModel.setQuizInstantFeedback(false)

            val saved = repository.preferencesFlow.first { it.quizTimedDefault && !it.quizInstantFeedbackDefault }
            assertTrue(saved.quizTimedDefault)
            assertFalse(saved.quizInstantFeedbackDefault)

            viewModel.startMcqQuiz(QuizSessionMode.QUICK_DRILL)
            viewModel.stepMcqQuestion(1)
            assertEquals(1, viewModel.uiState.value.activeQuizSession?.currentIndex)
            viewModel.exitMcqQuiz()
        }
    }

    @Test
    fun `totalBestCorrect ignores unknown topic keys and caps at totalMcqCount`() {
        val sampleTopics = listOf(
            TocTopic(
                id = "t1",
                shortTitle = "T1",
                fullTitle = "Topic 1",
                quizSectionId = "t1-quiz",
                mcqCount = 5,
                sections = listOf(TocSection("t1-intro", "Intro", "t1", false))
            )
        )
        val state = DermStudyUiState(
            topics = sampleTopics,
            preferences = StudyPreferences(
                quizScores = mapOf(
                    "t1" to QuizScore(4, 5),
                    "stale_removed_topic" to QuizScore(10, 10)
                )
            )
        )
        assertEquals(4, state.totalBestCorrect)
    }
}
