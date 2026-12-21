package com.example.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AppTab
import com.example.ui.components.AtlasPhotoLightboxOverlay
import com.example.ui.components.BookmarksBottomSheet
import com.example.ui.components.ClinicalAtlasTab
import com.example.ui.components.OfflineStudyWebView
import com.example.ui.components.PersonalNoteBottomSheet
import com.example.ui.components.ProgressHubTab
import com.example.ui.components.QuizSimulatorTab
import com.example.ui.components.ReadingComfortBottomSheet
import com.example.ui.components.StudyDrawerContent
import com.example.ui.theme.EmeraldAccent
import kotlinx.coroutines.launch

private data class NavDestinationItem(
    val tab: AppTab,
    val labelRes: Int,
    val icon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(AppTab.NOTES, R.string.tab_notes, Icons.AutoMirrored.Filled.MenuBook, "nav_tab_notes"),
    NavDestinationItem(AppTab.ATLAS, R.string.tab_atlas, Icons.Filled.PhotoLibrary, "nav_tab_atlas"),
    NavDestinationItem(AppTab.QUIZZES, R.string.tab_quizzes, Icons.Filled.Quiz, "nav_tab_quizzes"),
    NavDestinationItem(AppTab.PROGRESS, R.string.tab_progress, Icons.Filled.Insights, "nav_tab_progress")
)

@Composable
fun DermStudyScreen(viewModel: DermStudyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    val isFullScreenOverlayActive = uiState.isLightboxOpen ||
        uiState.selectedAtlasPhoto != null ||
        uiState.spotterSession != null ||
        uiState.activeQuizSession != null

    val shouldInterceptBack = uiState.selectedAtlasPhoto != null ||
        uiState.isLightboxOpen ||
        uiState.activeSheet != ActiveSheet.NONE ||
        uiState.spotterSession != null ||
        uiState.activeQuizSession != null ||
        uiState.isSearchActive ||
        drawerState.isOpen ||
        uiState.activeTab != AppTab.NOTES

    BackHandler(enabled = shouldInterceptBack) {
        when {
            uiState.selectedAtlasPhoto != null -> viewModel.closeAtlasPhoto()
            uiState.isLightboxOpen -> viewModel.closeLightbox()
            uiState.activeSheet != ActiveSheet.NONE -> viewModel.dismissSheet()
            uiState.spotterSession != null -> viewModel.exitSpotterQuiz()
            uiState.activeQuizSession != null -> viewModel.exitMcqQuiz()
            uiState.isSearchActive -> viewModel.setSearchActive(false)
            drawerState.isOpen -> scope.launch { drawerState.close() }
            uiState.activeTab != AppTab.NOTES -> viewModel.selectTab(AppTab.NOTES)
        }
    }

    var notesChromeTransitionAtMs by remember { mutableLongStateOf(0L) }
    var notesDownwardScrollAccumDp by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen && uiState.isNotesChromeHidden) {
            notesDownwardScrollAccumDp = 0f
            notesChromeTransitionAtMs = SystemClock.uptimeMillis()
            viewModel.setNotesChromeHidden(false)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpandedScreen = maxWidth >= 840.dp
        val isCompactPhone = !isExpandedScreen
        val drawerWidth = minOf(maxWidth * 0.86f, 316.dp)
        val isBottomBarVisible = isCompactPhone && !isFullScreenOverlayActive && !uiState.isActiveTabChromeHidden

        LaunchedEffect(isExpandedScreen) {
            if (isExpandedScreen) {
                notesDownwardScrollAccumDp = 0f
                viewModel.revealChrome()
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                StudyDrawerContent(
                    topics = uiState.topics,
                    expandedTopics = uiState.expandedTopics,
                    activeSectionId = uiState.activeSectionId,
                    bookmarks = uiState.preferences.bookmarks,
                    masteredSections = uiState.preferences.masteredSections,
                    sectionNotes = uiState.preferences.sectionNotes,
                    quizScores = uiState.preferences.quizScores,
                    onToggleTopicExpanded = viewModel::toggleTopicGroupExpanded,
                    onToggleExpandCollapseAll = viewModel::toggleExpandCollapseAllTopics,
                    onSelectSection = { sectionId ->
                        viewModel.jumpToSection(sectionId)
                        scope.launch { drawerState.close() }
                    },
                    onToggleBookmark = viewModel::toggleBookmark,
                    drawerWidth = drawerWidth
                )
            }
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Tablet / Foldable Navigation Rail
                if (isExpandedScreen && !isFullScreenOverlayActive) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = NavigationRailDefaults.windowInsets,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "DX",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    NavTabIcon(
                                        item = item,
                                        missedCount = uiState.preferences.missedMcqIds.size
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = if (!isBottomBarVisible) {
                                Modifier.navigationBarsPadding()
                            } else {
                                Modifier
                            }
                        )
                    },
                    bottomBar = {
                        if (isCompactPhone && !isFullScreenOverlayActive) {
                            AnimatedVisibility(
                                visible = !uiState.isActiveTabChromeHidden,
                                enter = slideInVertically(animationSpec = tween(240)) { it } +
                                    expandVertically(animationSpec = tween(240), expandFrom = Alignment.Top) +
                                    fadeIn(animationSpec = tween(200)),
                                exit = slideOutVertically(animationSpec = tween(220)) { it } +
                                    shrinkVertically(animationSpec = tween(220), shrinkTowards = Alignment.Top) +
                                    fadeOut(animationSpec = tween(160))
                            ) {
                                Column {
                                    HorizontalDivider(
                                        thickness = 0.75.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant
                                    )
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 0.dp,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        NAV_ITEMS.forEach { item ->
                                            val selected = uiState.activeTab == item.tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { viewModel.selectTab(item.tab) },
                                                icon = {
                                                    NavTabIcon(
                                                        item = item,
                                                        missedCount = uiState.preferences.missedMcqIds.size
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(item.labelRes),
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.testTag(item.testTag)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        // LAYER 1: Persistent Notes Reader (kept alive so WebView never reloads on tab switch)
                        val notesVisible = uiState.activeTab == AppTab.NOTES
                        val isNotesHeaderCollapsed = isCompactPhone && uiState.isNotesChromeEffectivelyHidden
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (notesVisible) 1f else 0f)
                                .alpha(if (notesVisible) 1f else 0f)
                        ) {
                            StudyTopChrome(
                                uiState = uiState,
                                isHeaderCollapsed = isNotesHeaderCollapsed,
                                onRevealChrome = {
                                    notesDownwardScrollAccumDp = 0f
                                    notesChromeTransitionAtMs = SystemClock.uptimeMillis()
                                    viewModel.setNotesChromeHidden(false)
                                },
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                onToggleSearch = { viewModel.setSearchActive(!uiState.isSearchActive) },
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onJumpSearchMatch = viewModel::jumpSearchMatch,
                                onOpenBookmarks = { viewModel.openSheet(ActiveSheet.BOOKMARKS) },
                                onOpenAppearance = { viewModel.openSheet(ActiveSheet.APPEARANCE) },
                                onSelectTopic = { topicId ->
                                    notesDownwardScrollAccumDp = 0f
                                    notesChromeTransitionAtMs = SystemClock.uptimeMillis()
                                    viewModel.selectTopic(topicId)
                                }
                            )

                            // Optional Resume Reading Banner
                            AnimatedVisibility(
                                visible = uiState.showResumeBanner && uiState.isContentReady && !isNotesHeaderCollapsed
                            ) {
                                val targetTitle = uiState.allSectionsById[uiState.resumeTargetSectionId]?.title
                                if (targetTitle != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Resume: $targetTitle",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            TextButton(
                                                onClick = viewModel::resumeLastSection,
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("resume_reading_button")
                                            ) {
                                                Text("Jump", fontWeight = FontWeight.Bold)
                                            }
                                            IconButton(
                                                onClick = viewModel::dismissResumeBanner
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Dismiss resume banner",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f)) {
                                OfflineStudyWebView(
                                    readingTheme = uiState.preferences.theme,
                                    isVisible = notesVisible,
                                    commands = viewModel.commands,
                                    onContentReady = viewModel::onWebContentReady,
                                    onScrollProgress = viewModel::onScrollProgress,
                                    onSearchCountChanged = viewModel::onSearchCountChanged,
                                    onSearchMatchPosition = viewModel::onSearchMatchPosition,
                                    onSearchCleared = viewModel::onWebSearchCleared,
                                    onTopicChanged = viewModel::onWebTopicChanged,
                                    onLightboxStateChanged = viewModel::onLightboxStateChanged,
                                    onQuizScored = viewModel::onQuizScored,
                                    onVerticalScrollChanged = { scrollYDp, deltaYDp ->
                                        if (notesVisible && uiState.isContentReady) {
                                            viewModel.onNotesVerticalScrollChanged(scrollYDp)
                                        }
                                        if (
                                            isCompactPhone &&
                                            notesVisible &&
                                            uiState.isContentReady &&
                                            !uiState.isSearchActive &&
                                            !drawerState.isOpen &&
                                            uiState.activeSheet == ActiveSheet.NONE &&
                                            !uiState.isLightboxOpen
                                        ) {
                                            if (scrollYDp <= 36f) {
                                                notesDownwardScrollAccumDp = 0f
                                                if (uiState.isNotesChromeHidden) {
                                                    notesChromeTransitionAtMs = SystemClock.uptimeMillis()
                                                    viewModel.setNotesChromeHidden(false)
                                                }
                                            } else {
                                                val elapsed = SystemClock.uptimeMillis() - notesChromeTransitionAtMs
                                                if (elapsed >= 320L) {
                                                    if (deltaYDp > 0f) {
                                                        notesDownwardScrollAccumDp += deltaYDp
                                                        if (
                                                            !uiState.isNotesChromeHidden &&
                                                            scrollYDp >= 96f &&
                                                            notesDownwardScrollAccumDp >= 40f
                                                        ) {
                                                            notesChromeTransitionAtMs = SystemClock.uptimeMillis()
                                                            notesDownwardScrollAccumDp = 0f
                                                            viewModel.setNotesChromeHidden(true)
                                                        }
                                                    } else if (deltaYDp < -4f) {
                                                        // Keep chrome hidden on mid-page upward scroll until near top or reveal tap
                                                        notesDownwardScrollAccumDp = 0f
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (!uiState.isContentReady) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.background),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = stringResource(R.string.loading_notes),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                // Compact Floating Bottom Action Dock (stays visible on scroll; smoothly clears system nav bar)
                                if (notesVisible && !uiState.isLightboxOpen && uiState.isContentReady) {
                                    val navBarBottomDp = WindowInsets.navigationBars
                                        .asPaddingValues()
                                        .calculateBottomPadding()
                                    val dockExtraBottomPadding by animateDpAsState(
                                        targetValue = if (!isBottomBarVisible) navBarBottomDp else 0.dp,
                                        animationSpec = tween(220),
                                        label = "dockNavBarClearance"
                                    )
                                    NotesFloatingActionDock(
                                        hasNote = uiState.hasCurrentSectionNote,
                                        isMastered = uiState.isCurrentSectionMastered,
                                        isBookmarked = uiState.isCurrentSectionBookmarked,
                                        showScrollToTop = uiState.showScrollToTop,
                                        onPrevSection = { viewModel.stepToAdjacentSection(-1) },
                                        onOpenNote = { viewModel.openNoteEditor(uiState.activeSectionId) },
                                        onToggleMastered = viewModel::toggleCurrentSectionMastered,
                                        onToggleBookmark = viewModel::toggleCurrentSectionBookmark,
                                        onScrollToTop = {
                                            notesDownwardScrollAccumDp = 0f
                                            notesChromeTransitionAtMs = SystemClock.uptimeMillis()
                                            viewModel.scrollToTop()
                                        },
                                        onNextSection = { viewModel.stepToAdjacentSection(1) },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(
                                                start = 8.dp,
                                                top = 12.dp,
                                                end = 8.dp,
                                                bottom = 12.dp + dockExtraBottomPadding
                                            )
                                    )
                                }
                            }
                        }

                        // LAYER 2: Active Native Feature Tabs (rendered on top without destroying WebView)
                        when (uiState.activeTab) {
                            AppTab.NOTES -> Unit
                            AppTab.ATLAS -> {
                                ClinicalAtlasTab(
                                    topics = uiState.topics,
                                    images = uiState.filteredAtlasImages,
                                    totalPhotoCount = uiState.atlasImages.size,
                                    masteredPhotoIds = uiState.preferences.masteredPhotoIds,
                                    selectedTopic = uiState.atlasTopicFilter,
                                    searchQuery = uiState.atlasSearchQuery,
                                    spotterSession = uiState.spotterSession,
                                    isCompactPhone = isCompactPhone,
                                    isChromeHidden = uiState.isAtlasChromeHidden,
                                    onChromeHiddenChange = viewModel::setAtlasChromeHidden,
                                    onSelectTopic = viewModel::setAtlasTopicFilter,
                                    onSearchChange = viewModel::setAtlasSearchQuery,
                                    onOpenPhoto = viewModel::openAtlasPhoto,
                                    onStartSpotter = viewModel::startSpotterQuiz,
                                    onRevealSpotter = viewModel::revealSpotterAnswer,
                                    onGradeSpotter = viewModel::gradeSpotterPhoto,
                                    onExitSpotter = viewModel::exitSpotterQuiz,
                                    onJumpToNotes = viewModel::jumpToSection,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(2f)
                                )
                            }
                            AppTab.QUIZZES -> {
                                QuizSimulatorTab(
                                    topics = uiState.topics,
                                    quizScores = uiState.preferences.quizScores,
                                    missedCount = uiState.preferences.missedMcqIds.size,
                                    totalMcqCount = uiState.totalMcqCount,
                                    timedEnabled = uiState.quizTimedEnabled,
                                    instantFeedback = uiState.quizInstantFeedback,
                                    activeSession = uiState.activeQuizSession,
                                    onToggleTimed = viewModel::setQuizTimedEnabled,
                                    onToggleInstantFeedback = viewModel::setQuizInstantFeedback,
                                    onStartQuiz = viewModel::startMcqQuiz,
                                    onSelectAnswer = viewModel::selectMcqAnswer,
                                    onStepQuestion = viewModel::stepMcqQuestion,
                                    onSubmitQuiz = viewModel::submitMcqQuiz,
                                    onRetryMissed = viewModel::retryMissedFromSession,
                                    onExitQuiz = viewModel::exitMcqQuiz,
                                    onJumpToNotes = viewModel::jumpToSection,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(2f)
                                )
                            }
                            AppTab.PROGRESS -> {
                                ProgressHubTab(
                                    topics = uiState.topics,
                                    allSectionsById = uiState.allSectionsById,
                                    lastSectionId = uiState.preferences.lastSectionId,
                                    masteredSections = uiState.preferences.masteredSections,
                                    bookmarks = uiState.preferences.bookmarks,
                                    sectionNotes = uiState.preferences.sectionNotes,
                                    quizScores = uiState.preferences.quizScores,
                                    totalBestCorrect = uiState.totalBestCorrect,
                                    totalMcqCount = uiState.totalMcqCount,
                                    masteredPhotoCount = uiState.preferences.masteredPhotoIds.size,
                                    totalPhotoCount = uiState.atlasImages.size,
                                    onJumpToSection = viewModel::jumpToSection,
                                    onRemoveBookmark = viewModel::toggleBookmark,
                                    onEditNote = viewModel::openNoteEditor,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(2f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Native Clinical Photo Lightbox
        uiState.selectedAtlasPhoto?.let { photo ->
            val topicTitle = uiState.topics.firstOrNull { it.id == photo.topicId }?.shortTitle
                ?: photo.topicId.uppercase()
            AtlasPhotoLightboxOverlay(
                photo = photo,
                topicTitle = topicTitle,
                isMastered = photo.id in uiState.preferences.masteredPhotoIds,
                onReadInNotes = { viewModel.jumpToSection(photo.sectionId) },
                onClose = viewModel::closeAtlasPhoto
            )
        }
    }

    // Bottom Sheets
    when (uiState.activeSheet) {
        ActiveSheet.APPEARANCE -> {
            ReadingComfortBottomSheet(
                preferences = uiState.preferences,
                onSelectTheme = viewModel::setTheme,
                onSelectTextSize = viewModel::setTextSize,
                onSelectDensity = viewModel::setDensity,
                onSelectImageMode = viewModel::setImageMode,
                onDismiss = viewModel::dismissSheet
            )
        }
        ActiveSheet.BOOKMARKS -> {
            BookmarksBottomSheet(
                topics = uiState.topics,
                bookmarkedIds = uiState.preferences.bookmarks,
                onSelectSection = viewModel::jumpToSection,
                onRemoveBookmark = viewModel::toggleBookmark,
                onDismiss = viewModel::dismissSheet
            )
        }
        ActiveSheet.PERSONAL_NOTE -> {
            val secId = uiState.noteEditorSectionId
            val title = uiState.allSectionsById[secId]?.title ?: "Current Section"
            val existing = uiState.preferences.sectionNotes[secId].orEmpty()
            PersonalNoteBottomSheet(
                sectionTitle = title,
                initialText = existing,
                onSave = { updated -> viewModel.saveSectionNote(secId, updated) },
                onDismiss = viewModel::dismissSheet
            )
        }
        ActiveSheet.NONE -> Unit
    }
}

@Composable
private fun NavTabIcon(
    item: NavDestinationItem,
    missedCount: Int
) {
    if (item.tab == AppTab.QUIZZES && missedCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ) {
                    Text(missedCount.toString())
                }
            }
        ) {
            Icon(imageVector = item.icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = item.icon, contentDescription = null)
    }
}

@Composable
private fun StudyTopChrome(
    uiState: DermStudyUiState,
    isHeaderCollapsed: Boolean,
    onRevealChrome: () -> Unit,
    onOpenDrawer: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onJumpSearchMatch: (Int) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSelectTopic: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            AnimatedVisibility(
                visible = !isHeaderCollapsed,
                enter = expandVertically(animationSpec = tween(240), expandFrom = Alignment.Bottom) +
                    fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(220), shrinkTowards = Alignment.Bottom) +
                    fadeOut(animationSpec = tween(160))
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val showBrandBadge = maxWidth >= 400.dp

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    if (uiState.isSearchActive) {
                        SearchBarRow(
                            query = uiState.searchQuery,
                            activeMatchIdx = uiState.activeSearchMatchIdx,
                            totalMatches = uiState.totalSearchMatches,
                            sectionMatchCount = uiState.searchMatchCount,
                            onQueryChange = onSearchQueryChange,
                            onJumpMatch = onJumpSearchMatch,
                            onCloseSearch = onToggleSearch
                        )
                    } else {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.nav_menu_desc),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (showBrandBadge) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(0xFF064E3B), Color(0xFF0F766E))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "DX",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                        } else {
                            Spacer(modifier = Modifier.width(2.dp))
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = if (showBrandBadge) {
                                    MaterialTheme.typography.titleLarge
                                } else {
                                    MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 19.sp,
                                        lineHeight = 23.sp
                                    )
                                },
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.currentSection?.title ?: stringResource(R.string.app_subtitle, uiState.topics.size.coerceAtLeast(1)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = onToggleSearch,
                            modifier = Modifier.testTag("search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = stringResource(R.string.nav_search_desc),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = onOpenBookmarks,
                            modifier = Modifier.testTag("bookmarks_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    val count = uiState.preferences.bookmarks.size
                                    if (count > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ) {
                                            Text(count.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkBorder,
                                    contentDescription = stringResource(R.string.nav_bookmarks_desc),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = onOpenAppearance,
                            modifier = Modifier.testTag("appearance_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TextFields,
                                contentDescription = stringResource(R.string.nav_appearance_desc),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    }
                }
            }

            // Pinned Topic Filter Chips Strip (+ Reveal Button when top header & bottom nav are hidden on phones)
            if (uiState.topics.isNotEmpty() || isHeaderCollapsed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedVisibility(
                        visible = isHeaderCollapsed,
                        enter = expandHorizontally(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                        exit = shrinkHorizontally(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140))
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onRevealChrome,
                                modifier = Modifier.testTag("notes_reveal_chrome_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.nav_show_bars_desc),
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            VerticalDivider(
                                modifier = Modifier.height(22.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }

                    if (uiState.topics.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(
                                start = if (isHeaderCollapsed) 8.dp else 12.dp,
                                top = 3.dp,
                                end = 12.dp,
                                bottom = 3.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "all") {
                                val selected = uiState.preferences.activeTopic == "all"
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectTopic("all") },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.all_topics),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("topic_chip_all")
                                )
                            }

                            items(uiState.topics, key = { it.id }) { topic ->
                                val selected = uiState.preferences.activeTopic == topic.id
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectTopic(topic.id) },
                                    label = {
                                        Text(
                                            text = topic.shortTitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("topic_chip_${topic.id}")
                                )
                            }
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { uiState.readingProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun RowScope.SearchBarRow(
    query: String,
    activeMatchIdx: Int,
    totalMatches: Int,
    sectionMatchCount: Int,
    onQueryChange: (String) -> Unit,
    onJumpMatch: (Int) -> Unit,
    onCloseSearch: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    IconButton(
        onClick = onCloseSearch,
        modifier = Modifier.testTag("close_search_button")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = stringResource(R.string.nav_close_search_desc),
            tint = MaterialTheme.colorScheme.onSurface
        )
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (query.isEmpty()) {
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .testTag("search_input")
        )
    }

    if (query.isNotBlank()) {
        Spacer(modifier = Modifier.width(4.dp))
        val pillText = when {
            totalMatches > 0 -> "${(activeMatchIdx + 1).coerceAtLeast(1)}/$totalMatches"
            else -> "$sectionMatchCount sec"
        }
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = pillText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        if (totalMatches > 1) {
            IconButton(
                onClick = { onJumpMatch(-1) },
                modifier = Modifier.testTag("prev_match_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.nav_prev_match_desc),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = { onJumpMatch(1) },
                modifier = Modifier.testTag("next_match_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.nav_next_match_desc),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        IconButton(
            onClick = { onQueryChange("") },
            modifier = Modifier.testTag("clear_search_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.nav_clear_search_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun NotesFloatingActionDock(
    hasNote: Boolean,
    isMastered: Boolean,
    isBookmarked: Boolean,
    showScrollToTop: Boolean,
    onPrevSection: () -> Unit,
    onOpenNote: () -> Unit,
    onToggleMastered: () -> Unit,
    onToggleBookmark: () -> Unit,
    onScrollToTop: () -> Unit,
    onNextSection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val noteTint by animateColorAsState(
        targetValue = if (hasNote) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dockNoteTint"
    )
    val masteredTint by animateColorAsState(
        targetValue = if (isMastered) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dockMasteredTint"
    )
    val bookmarkTint by animateColorAsState(
        targetValue = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "dockBookmarkTint"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.9f)),
        tonalElevation = 4.dp,
        shadowElevation = 10.dp,
        modifier = modifier.testTag("notes_floating_dock")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            IconButton(
                onClick = onPrevSection,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("prev_section_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.nav_prev_section),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            VerticalDivider(
                modifier = Modifier.height(22.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            )

            IconButton(
                onClick = onOpenNote,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("note_current_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (hasNote) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        )
                    }
                    Icon(
                        imageVector = if (hasNote) Icons.Filled.EditNote else Icons.Outlined.EditNote,
                        contentDescription = stringResource(R.string.nav_note_current_desc),
                        tint = noteTint,
                        modifier = Modifier.size(21.dp)
                    )
                    if (hasNote) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 2.dp, end = 2.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondary)
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleMastered,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("master_current_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isMastered) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(EmeraldAccent.copy(alpha = 0.16f))
                        )
                    }
                    Icon(
                        imageVector = if (isMastered) Icons.Filled.CheckCircle else Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(R.string.nav_master_current_desc),
                        tint = masteredTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("bookmark_current_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isBookmarked) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                        )
                    }
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.nav_bookmark_current_desc),
                        tint = bookmarkTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showScrollToTop,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                IconButton(
                    onClick = onScrollToTop,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("scroll_top_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.nav_scroll_top_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            VerticalDivider(
                modifier = Modifier.height(22.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
            )

            IconButton(
                onClick = onNextSection,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("next_section_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.nav_next_section),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

