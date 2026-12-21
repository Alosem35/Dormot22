package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClinicalImageItem
import com.example.data.SpotterSessionState
import com.example.data.TocTopic
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.RoseAccent
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun ClinicalAtlasTab(
    topics: List<TocTopic>,
    images: List<ClinicalImageItem>,
    totalPhotoCount: Int,
    masteredPhotoIds: Set<String>,
    selectedTopic: String,
    searchQuery: String,
    spotterSession: SpotterSessionState?,
    isCompactPhone: Boolean = false,
    isChromeHidden: Boolean = false,
    onChromeHiddenChange: (Boolean) -> Unit = {},
    onSelectTopic: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenPhoto: (ClinicalImageItem) -> Unit,
    onStartSpotter: (Boolean) -> Unit,
    onRevealSpotter: () -> Unit,
    onGradeSpotter: (Boolean) -> Unit,
    onExitSpotter: () -> Unit,
    onJumpToNotes: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (spotterSession != null) {
        SpotterQuizView(
            session = spotterSession,
            topics = topics,
            onReveal = onRevealSpotter,
            onGrade = onGradeSpotter,
            onRestart = { onStartSpotter(false) },
            onJumpToNotes = { secId ->
                onExitSpotter()
                onJumpToNotes(secId)
            },
            onExit = onExitSpotter,
            modifier = modifier
        )
        return
    }

    val topicLabelMap = remember(topics) { topics.associate { it.id to it.shortTitle } }
    val gridState = rememberLazyGridState()
    val density = LocalDensity.current
    val topHideThresholdPx = with(density) { 96.dp.toPx() }
    val downwardTriggerPx = with(density) { 40.dp.toPx() }
    val nearTopThresholdPx = with(density) { 36.dp.toPx() }

    var isSearchFocused by remember { mutableStateOf(false) }
    var lastTransitionAtMs by remember { mutableLongStateOf(0L) }
    var downwardAccumPx by remember { mutableFloatStateOf(0f) }

    val effectiveChromeHidden = isCompactPhone && isChromeHidden && !isSearchFocused && images.isNotEmpty()
    val latestIsCompactPhone by rememberUpdatedState(isCompactPhone)
    val latestEffectiveHidden by rememberUpdatedState(effectiveChromeHidden)
    val latestIsSearchFocused by rememberUpdatedState(isSearchFocused)
    val latestHasImages by rememberUpdatedState(images.isNotEmpty())
    val latestOnChromeHiddenChange by rememberUpdatedState(onChromeHiddenChange)

    LaunchedEffect(images.isEmpty(), isSearchFocused) {
        if ((images.isEmpty() || isSearchFocused) && isChromeHidden) {
            downwardAccumPx = 0f
            lastTransitionAtMs = SystemClock.uptimeMillis()
            latestOnChromeHiddenChange(false)
        }
    }

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                if (index == 0 && offset <= nearTopThresholdPx) {
                    downwardAccumPx = 0f
                    if (latestEffectiveHidden) {
                        lastTransitionAtMs = SystemClock.uptimeMillis()
                        latestOnChromeHiddenChange(false)
                    }
                }
            }
    }

    val atlasScrollConnection = remember(gridState, topHideThresholdPx, downwardTriggerPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                if (!latestIsCompactPhone || latestIsSearchFocused || !latestHasImages) return Offset.Zero

                val downwardDelta = -available.y
                val elapsed = SystemClock.uptimeMillis() - lastTransitionAtMs
                if (elapsed < 320L) return Offset.Zero

                if (downwardDelta > 0f) {
                    downwardAccumPx += downwardDelta
                    val pastTopThreshold = gridState.firstVisibleItemIndex > 0 ||
                        gridState.firstVisibleItemScrollOffset >= topHideThresholdPx
                    if (!latestEffectiveHidden && pastTopThreshold && downwardAccumPx >= downwardTriggerPx) {
                        lastTransitionAtMs = SystemClock.uptimeMillis()
                        downwardAccumPx = 0f
                        latestOnChromeHiddenChange(true)
                    }
                } else if (downwardDelta < -4f) {
                    // User scrolled upward mid-grid: reset downward accumulator but keep chrome hidden
                    downwardAccumPx = 0f
                }
                return Offset.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Safe status-bar backdrop when the dark gradient header collapses on phones
            AnimatedVisibility(
                visible = effectiveChromeHidden,
                enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
                exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(animationSpec = tween(150))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .statusBarsPadding()
                )
            }

            // Collapsible Gradient Header + Search & Topic Filter Bar
            AnimatedVisibility(
                visible = !effectiveChromeHidden,
                enter = expandVertically(animationSpec = tween(240), expandFrom = Alignment.Bottom) +
                    fadeIn(animationSpec = tween(200)),
                exit = shrinkVertically(animationSpec = tween(220), shrinkTowards = Alignment.Bottom) +
                    fadeOut(animationSpec = tween(160))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Clinical Luxury Gradient Header
                    LuxuryGradientHeader(
                        eyebrow = "Dermatology Visual Archive",
                        title = stringResource(R.string.atlas_title),
                        subtitle = "${images.size} photos • ${masteredPhotoIds.size}/$totalPhotoCount mastered",
                        trailingAction = {
                            Button(
                                onClick = { onStartSpotter(false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF064E3B)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("start_spotter_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.atlas_start_spotter),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    )

                    // Search & Topic Filter Bar
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.atlas_search_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchChange("") }) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = stringResource(R.string.nav_clear_search_desc)
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { isSearchFocused = it.isFocused }
                                    .testTag("atlas_search_input")
                            )

                            // Topic Filter Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item(key = "all") {
                                    FilterChip(
                                        selected = selectedTopic == "all",
                                        onClick = { onSelectTopic("all") },
                                        label = { Text(stringResource(R.string.all_topics)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                                items(topics, key = { it.id }) { topic ->
                                    FilterChip(
                                        selected = selectedTopic == topic.id,
                                        onClick = { onSelectTopic(topic.id) },
                                        label = { Text(topic.shortTitle, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (images.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.atlas_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.atlas_empty_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottomGridPadding = if (effectiveChromeHidden) {
                    navBarBottom + 76.dp
                } else {
                    12.dp
                }
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        top = 12.dp,
                        end = 12.dp,
                        bottom = bottomGridPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(atlasScrollConnection)
                ) {
                    items(images, key = { it.id }) { photo ->
                        val isMastered = photo.id in masteredPhotoIds
                        AtlasPhotoCard(
                            photo = photo,
                            topicLabel = topicLabelMap[photo.topicId] ?: photo.topicId.uppercase(),
                            isMastered = isMastered,
                            onClick = { onOpenPhoto(photo) }
                        )
                    }
                }
            }
        }

        // Floating Reveal Button when Atlas header, filters, and bottom navigation are hidden on phones
        val revealContentDesc = stringResource(R.string.atlas_show_controls_desc)
        AnimatedVisibility(
            visible = effectiveChromeHidden,
            enter = slideInVertically(animationSpec = tween(220)) { it / 2 } + fadeIn(animationSpec = tween(180)),
            exit = slideOutVertically(animationSpec = tween(180)) { it / 2 } + fadeOut(animationSpec = tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Surface(
                onClick = {
                    lastTransitionAtMs = SystemClock.uptimeMillis()
                    downwardAccumPx = 0f
                    onChromeHiddenChange(false)
                },
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 4.dp,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = revealContentDesc }
                    .testTag("atlas_reveal_chrome_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.atlas_show_controls),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun AtlasPhotoCard(
    photo: ClinicalImageItem,
    topicLabel: String,
    isMastered: Boolean,
    onClick: () -> Unit
) {
    val imageBitmap = rememberAssetImage(photo.assetPath, maxDimPx = 420)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("atlas_card_${photo.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.32f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (imageBitmap != null) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = photo.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (isMastered) {
                    Surface(
                        color = EmeraldAccent,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Mastered",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = photo.topicId.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = photo.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = topicLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AtlasPhotoLightboxOverlay(
    photo: ClinicalImageItem,
    topicTitle: String,
    isMastered: Boolean,
    onReadInNotes: () -> Unit,
    onClose: () -> Unit
) {
    val imageBitmap = rememberAssetImage(photo.assetPath, maxDimPx = 1400)
    var scale by remember(photo.id) { mutableFloatStateOf(1f) }
    var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A0E))
            .statusBarsPadding()
    ) {
        // Pinch-to-Zoom Photo Viewport
        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(top = 60.dp, bottom = 188.dp)
                .pointerInput(photo.id) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4.5f)
                        scale = nextScale
                        offset = if (nextScale <= 1.02f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                y = (offset.y + pan.y).coerceIn(-600f, 600f)
                            )
                        }
                    }
                }
                .pointerInput(photo.id) {
                    detectTapGestures(
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = photo.caption,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            }
        }

        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = if (isMastered) "$topicTitle • Mastered" else topicTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_atlas_lightbox_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close photo viewer",
                    tint = Color.White
                )
            }
        }

        // Bottom Caption + Jump to Notes
        Surface(
            color = Color(0xFF0F172A),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = photo.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (photo.detail.isNotBlank() && photo.detail != photo.title) {
                    Text(
                        text = photo.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Pinch or double-tap to zoom",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8)
                )
                Button(
                    onClick = onReadInNotes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("atlas_read_in_notes_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.atlas_read_in_notes),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotterQuizView(
    session: SpotterSessionState,
    topics: List<TocTopic>,
    onReveal: () -> Unit,
    onGrade: (Boolean) -> Unit,
    onRestart: () -> Unit,
    onJumpToNotes: (String) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val topicMap = remember(topics) { topics.associate { it.id to it.shortTitle } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExit,
                modifier = Modifier.testTag("exit_spotter_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit Spotter Quiz"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val step = (session.currentIndex + 1).coerceAtMost(session.queue.size)
                Text(
                    text = if (session.isFinished) {
                        "Got it: ${session.gotItCount} • Re-queued: ${session.reviewAgainCount}"
                    } else {
                        "Card $step of ${session.queue.size} • Identify the lesion before revealing"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val progress = if (session.queue.isNotEmpty()) {
            (session.currentIndex.toFloat() / session.queue.size).coerceIn(0f, 1f)
        } else 1f
        LinearProgressIndicator(
            progress = { if (session.isFinished) 1f else progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            strokeCap = StrokeCap.Round
        )

        if (session.isFinished || session.currentPhoto == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = EmeraldAccent,
                            modifier = Modifier.size(56.dp)
                        )
                        Text(
                            text = stringResource(R.string.spotter_complete_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Mastered ${session.gotItCount} clinical images • Repeated ${session.reviewAgainCount} cards",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExit,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Back to Atlas",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = onRestart,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "New Deck",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val photo = session.currentPhoto!!
            val imageBitmap = rememberAssetImage(photo.assetPath, maxDimPx = 1100)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .then(if (!session.isRevealed) Modifier.navigationBarsPadding() else Modifier),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.25f)
                            .background(Color(0xFF0F172A)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (imageBitmap != null) {
                            Image(
                                bitmap = imageBitmap,
                                contentDescription = "Clinical Spotter Image",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                if (!session.isRevealed) {
                    Button(
                        onClick = onReveal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("spotter_reveal_button")
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.spotter_reveal),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                AnimatedVisibility(visible = session.isRevealed) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = topicMap[photo.topicId] ?: photo.topicId.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = photo.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (photo.detail.isNotBlank() && photo.detail != photo.title) {
                                Text(
                                    text = photo.detail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Section: ${photo.sectionTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            FilledTonalButton(
                                onClick = { onJumpToNotes(photo.sectionId) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.atlas_read_in_notes))
                            }
                        }
                    }
                }
            }

            if (session.isRevealed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onGrade(false) },
                        border = BorderStroke(1.5.dp, RoseAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("spotter_review_again_button")
                    ) {
                        Text(
                            text = stringResource(R.string.spotter_review_again),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { onGrade(true) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccent),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("spotter_got_it_button")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.spotter_got_it),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
