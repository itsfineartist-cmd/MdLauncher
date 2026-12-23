package com.example.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.apps.InstalledAppsLoader
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import com.example.ui.theme.NoorLauncherTheme
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDrawerScreen(
    state: LauncherUiState,
    onSelectFilter: (DrawerFilter) -> Unit = {},
    onToggleSearch: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    onResetFilters: () -> Unit = {},
    onAppLaunch: (String) -> Unit = {},
    onToggleFavoriteApp: (String) -> Unit = {},
    onMoveFavoriteApp: (String, Int) -> Unit = { _, _ -> },
    onResetFavorites: () -> Unit = {},
    onOpenLauncherSettings: () -> Unit = {},
    onDrawerDragDelta: (Float) -> Unit = {},
    onDrawerDragEnd: (Float) -> Unit = {},
    onDrawerSwipeRightDelta: (Float) -> Unit = {},
    onDrawerSwipeRightEnd: (Float) -> Unit = {},
    drawerProgressProvider: () -> Float = { 1f },
    swipeRightProgressProvider: () -> Float = { 0f },
    onSwipeDownClose: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    var showFavoritesSheet by remember { mutableStateOf(false) }

    val bgBrush = remember(theme.screenBgTop, theme.screenBgBottom) {
        Brush.verticalGradient(colors = listOf(theme.screenBgTop, theme.screenBgBottom))
    }
    val sheetBrush = remember(theme.drawerSheetTop, theme.drawerSheetBottom) {
        Brush.verticalGradient(colors = listOf(theme.drawerSheetTop, theme.drawerSheetBottom))
    }

    // Keep typing state local so every keystroke stays instant and never recomposes
    // MainActivity, WorkspaceScreen, or LauncherHomeScreen through the root uiState flow.
    var localSearchQuery by remember { mutableStateOf(state.drawerSearchQuery) }
    LaunchedEffect(state.drawerSearchQuery) {
        if (state.drawerSearchQuery != localSearchQuery) {
            localSearchQuery = state.drawerSearchQuery
        }
    }
    LaunchedEffect(state.isDrawerSearchActive) {
        if (!state.isDrawerSearchActive && localSearchQuery.isNotEmpty()) {
            localSearchQuery = ""
        }
    }

    val trimmedSearchQuery = remember(localSearchQuery) { localSearchQuery.trim() }
    val filteredApps = remember(
        state.drawerApps,
        state.drawerFilter,
        trimmedSearchQuery,
    ) {
        state.drawerApps.filter { app ->
            val matchesFilter = state.drawerFilter == DrawerFilter.ALL || app.category == state.drawerFilter
            val matchesQuery = trimmedSearchQuery.isEmpty() ||
                app.name.contains(trimmedSearchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val allCatalogApps = remember(state.dockCatalogApps, state.drawerApps) {
        val seenKeys = mutableSetOf<String>()
        buildList {
            state.dockCatalogApps.forEach { if (seenKeys.add(it.key)) add(it) }
            state.drawerApps.forEach { if (seenKeys.add(it.key)) add(it) }
        }
    }

    val favoriteKeysSet = remember(state.favoriteAppKeys) { state.favoriteAppKeys.toSet() }
    val favoriteApps = remember(state.favoriteAppKeys, allCatalogApps) {
        val byKey = allCatalogApps.associateBy { it.key }
        state.favoriteAppKeys.mapNotNull { byKey[it] }
    }

    fun handleAppClick(app: DrawerAppItem) {
        if (app.id == AppIconId.MD_SETTINGS) {
            onOpenLauncherSettings()
            return
        }
        onAppLaunch(app.key)
        val launched = InstalledAppsLoader.launchApp(context, app)
        if (!launched) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.app_not_installed_msg, app.name),
                )
            }
        }
    }

    fun handleAppLongClick(app: DrawerAppItem) {
        if (app.id == AppIconId.MD_SETTINGS) {
            onOpenLauncherSettings()
            return
        }
        if (state.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val wasFavorite = app.key in favoriteKeysSet
        if (wasFavorite && state.favoriteAppKeys.size <= 1) return
        onToggleFavoriteApp(app.key)
        scope.launch {
            val msgRes = if (wasFavorite) R.string.removed_from_favorites_msg else R.string.added_to_favorites_msg
            snackbarHostState.showSnackbar(context.getString(msgRes, app.name))
        }
    }

    val gridState = rememberLazyGridState()
    LaunchedEffect(state.drawerFilter, trimmedSearchQuery) {
        if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
            gridState.scrollToItem(0)
        }
    }

    var drawerHeightPx by remember { androidx.compose.runtime.mutableFloatStateOf(1600f) }
    var drawerWidthPx by remember { androidx.compose.runtime.mutableFloatStateOf(1080f) }
    var isScrubbingNested by remember { mutableStateOf(false) }

    val drawerNestedScroll = remember(gridState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isScrubbingNested || drawerProgressProvider() < 0.999f) {
                    val h = drawerHeightPx.coerceAtLeast(300f)
                    onDrawerDragDelta(-available.y / h)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    isScrubbingNested = true
                    val h = drawerHeightPx.coerceAtLeast(300f)
                    onDrawerDragDelta(-available.y / h)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (isScrubbingNested || drawerProgressProvider() < 0.999f) {
                    isScrubbingNested = false
                    onDrawerDragEnd(available.y)
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                isScrubbingNested = false
                return Velocity.Zero
            }
        }
    }

    // Stored in a plain holder so keyboard resize layout passes never trigger full recomposition.
    val gridBoundsHolder = remember { object { var rect: Rect = Rect.Zero } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged {
                if (it.height > 0) drawerHeightPx = it.height.toFloat()
                if (it.width > 0) drawerWidthPx = it.width.toFloat()
            }
            // Hit-test shield + whole-screen 1:1 connected downward or rightward swipe to return Home
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {}
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val startedInsideGrid = gridBoundsHolder.rect.contains(startPos)

                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var lastX = startPos.x
                    var lastY = startPos.y
                    var isDraggingDown = false
                    var isDraggingRight = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        if (!change.pressed) {
                            if (isDraggingRight) {
                                val vx = velocityTracker.calculateVelocity().x
                                onDrawerSwipeRightEnd(vx)
                            } else if (isDraggingDown) {
                                val vy = velocityTracker.calculateVelocity().y
                                onDrawerDragEnd(vy)
                            } else if (isScrubbingNested) {
                                scope.launch {
                                    kotlinx.coroutines.delay(64L)
                                    if (isScrubbingNested) {
                                        isScrubbingNested = false
                                        onDrawerDragEnd(0f)
                                    }
                                }
                            }
                            break
                        }

                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y

                        if (!isDraggingDown && !isDraggingRight && !change.isConsumed) {
                            if (dx > touchSlop && dx > abs(dy) * 1.15f) {
                                isDraggingRight = true
                                lastX = startPos.x
                            } else if (
                                !(startedInsideGrid && (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0 || isScrubbingNested)) &&
                                dy > touchSlop &&
                                dy > abs(dx) * 1.05f
                            ) {
                                isDraggingDown = true
                                lastY = startPos.y
                            }
                        }

                        if (isDraggingRight) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val stepDx = change.position.x - lastX
                            lastX = change.position.x
                            val w = drawerWidthPx.coerceAtLeast(300f)
                            onDrawerSwipeRightDelta(stepDx / w)
                            change.consume()
                        } else if (isDraggingDown) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            val stepDy = change.position.y - lastY
                            lastY = change.position.y
                            val h = drawerHeightPx.coerceAtLeast(300f)
                            onDrawerDragDelta(-stepDy / h)
                            change.consume()
                        } else if (startedInsideGrid && (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0 || isScrubbingNested)) {
                            // Handled smoothly by drawerNestedScroll when inside grid
                            lastY = change.position.y
                        }
                    }
                }
            }
            .testTag("app_drawer_screen"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rx = swipeRightProgressProvider().coerceIn(0f, 1f)
                    alpha = (1f - rx).coerceIn(0f, 1f)
                }
                .background(bgBrush),
        )
        val sheetCorner = theme.cardCornerRadius.coerceAtLeast(8.dp)
        val sheetShape = RoundedCornerShape(topStart = sheetCorner, topEnd = sheetCorner)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rx = swipeRightProgressProvider().coerceIn(0f, 1f)
                    translationX = rx * size.width
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .widthIn(max = 560.dp)
                .padding(top = 6.dp)
                .clip(sheetShape)
                .background(sheetBrush)
                .border(theme.borderWidth, theme.drawerSheetBorder, sheetShape)
                .padding(horizontal = 14.dp),
        ) {
            // Top Handle Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSwipeDownClose)
                    .padding(top = 10.dp, bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(theme.drawerHandle),
                )
            }

            // Header: 2x2 Grid Logo + "All Apps" + Search, MD Settings & Overflow Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("drawer_header"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val logoCd = stringResource(R.string.cd_drawer_logo)
                DrawerGridLogoIcon(modifier = Modifier.semantics { contentDescription = logoCd })
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.drawer_title),
                    fontFamily = fontFamily,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                DrawerCircleActionButton(
                    testTag = "drawer_settings_button",
                    contentDescriptionText = stringResource(R.string.cd_drawer_settings),
                    isHighlighted = false,
                    onClick = onOpenLauncherSettings,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DrawerCircleActionButton(
                    testTag = "drawer_search_button",
                    contentDescriptionText = stringResource(R.string.cd_drawer_search),
                    isHighlighted = state.isDrawerSearchActive,
                    onClick = onToggleSearch,
                ) {
                    Icon(
                        imageVector = if (state.isDrawerSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = null,
                        tint = theme.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Box {
                    DrawerCircleActionButton(
                        testTag = "drawer_menu_button",
                        contentDescriptionText = stringResource(R.string.cd_drawer_menu),
                        isHighlighted = false,
                        onClick = { showMenu = true },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = theme.textPrimary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        containerColor = theme.workspaceContainerBg,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.menu_launcher_settings),
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accent,
                                )
                            },
                            onClick = {
                                showMenu = false
                                onOpenLauncherSettings()
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.menu_manage_favorites),
                                    fontFamily = fontFamily,
                                    color = theme.textPrimary,
                                )
                            },
                            onClick = {
                                showMenu = false
                                showFavoritesSheet = true
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(R.string.menu_clear_filters),
                                    fontFamily = fontFamily,
                                    color = theme.textPrimary,
                                )
                            },
                            onClick = {
                                showMenu = false
                                localSearchQuery = ""
                                onResetFilters()
                            },
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = state.isDrawerSearchActive,
                enter = fadeIn(tween(170, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(200, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                    shrinkVertically(tween(160, easing = FastOutSlowInEasing)),
            ) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = localSearchQuery,
                        onValueChange = { localSearchQuery = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_apps_hint),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = theme.textMuted,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(theme.innerCornerRadius),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = theme.accent,
                            unfocusedBorderColor = theme.surfaceBorder,
                            focusedTextColor = theme.textPrimary,
                            unfocusedTextColor = theme.textPrimary,
                            focusedContainerColor = theme.surfaceElevated,
                            unfocusedContainerColor = theme.surfaceElevated,
                            cursorColor = theme.accent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("drawer_search_input"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter Pills: All | Work | Personal | Tools
            DrawerFilterRow(
                selectedFilter = state.drawerFilter,
                onSelectFilter = onSelectFilter,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Middle: Full-width 5-Column App Grid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.no_apps_match),
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                color = theme.textMuted,
                            )
                            if (state.drawerFilter != DrawerFilter.ALL || localSearchQuery.isNotBlank()) {
                                Text(
                                    text = "Show All Apps",
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(theme.surfaceElevated)
                                        .border(1.dp, theme.accent.copy(alpha = 0.6f), RoundedCornerShape(50))
                                        .clickable {
                                            localSearchQuery = ""
                                            onResetFilters()
                                        }
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { gridBoundsHolder.rect = it.boundsInRoot() }
                            .nestedScroll(drawerNestedScroll),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = filteredApps,
                            key = { it.key },
                        ) { app ->
                            DrawerAppTile(
                                app = app,
                                isFavorite = app.key in favoriteKeysSet,
                                onClick = { handleAppClick(app) },
                                onLongClick = { handleAppLongClick(app) },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp),
        )
    }

    if (showFavoritesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFavoritesSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = theme.workspaceContainerBg,
            contentColor = theme.textPrimary,
        ) {
            FavoritesManagerSheetContent(
                favoriteApps = favoriteApps,
                allAvailableApps = allCatalogApps,
                favoriteKeys = favoriteKeysSet,
                onToggleFavorite = onToggleFavoriteApp,
                onMoveFavorite = onMoveFavoriteApp,
                onResetDefaults = onResetFavorites,
                onClose = { showFavoritesSheet = false },
            )
        }
    }
}

@Composable
private fun DrawerCircleActionButton(
    testTag: String,
    contentDescriptionText: String,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(theme.surfaceElevated)
                .border(
                    width = 1.dp,
                    color = if (isHighlighted) theme.accent else theme.surfaceBorder,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
    }
}

@Composable
private fun DrawerFilterRow(
    selectedFilter: DrawerFilter,
    onSelectFilter: (DrawerFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DrawerFilterChip(
            label = stringResource(R.string.filter_all),
            selected = selectedFilter == DrawerFilter.ALL,
            testTag = "drawer_filter_all",
            onClick = { onSelectFilter(DrawerFilter.ALL) },
            modifier = Modifier.weight(0.75f),
        )
        DrawerFilterChip(
            label = stringResource(R.string.filter_work),
            selected = selectedFilter == DrawerFilter.WORK,
            testTag = "drawer_filter_work",
            onClick = { onSelectFilter(DrawerFilter.WORK) },
            modifier = Modifier.weight(0.95f),
            leadingIcon = { tint -> SmallBriefcaseIcon(sizeDp = 15.dp, tint = tint) },
        )
        DrawerFilterChip(
            label = stringResource(R.string.filter_personal),
            selected = selectedFilter == DrawerFilter.PERSONAL,
            testTag = "drawer_filter_personal",
            onClick = { onSelectFilter(DrawerFilter.PERSONAL) },
            modifier = Modifier.weight(1.18f),
            leadingIcon = { tint -> SmallHomeIcon(sizeDp = 15.dp, tint = tint) },
        )
        DrawerFilterChip(
            label = stringResource(R.string.filter_tools),
            selected = selectedFilter == DrawerFilter.TOOLS,
            testTag = "drawer_filter_tools",
            onClick = { onSelectFilter(DrawerFilter.TOOLS) },
            modifier = Modifier.weight(0.95f),
            leadingIcon = { tint -> SmallWrenchIcon(sizeDp = 15.dp, tint = tint) },
        )
    }
}

@Composable
private fun DrawerFilterChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable (Color) -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(50)
    val contentColor = if (selected) theme.onAccent else theme.textPrimary
    Row(
        modifier = modifier
            .height(48.dp)
            .padding(vertical = 5.dp)
            .clip(shape)
            .background(if (selected) theme.accent else theme.chipBg)
            .border(
                width = 1.dp,
                color = if (selected) theme.accent else theme.chipBorder,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (leadingIcon != null) {
            leadingIcon(contentColor)
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppTile(
    app: DrawerAppItem,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val tileShape = RoundedCornerShape(theme.tileCornerRadius)
    Column(
        modifier = modifier
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .testTag("drawer_app_${app.key}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(tileShape)
                .background(theme.drawerAppTileBg)
                .border(
                    width = theme.borderWidth,
                    color = if (app.id == AppIconId.MD_SETTINGS) theme.accent.copy(alpha = 0.65f) else theme.drawerAppTileBorder,
                    shape = tileShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            AppTileIconView(
                app = app,
                iconSizeDp = 36.dp,
                preferRealIcon = true,
            )
            if (isFavorite) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = theme.accent.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(10.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = app.name,
            fontFamily = fontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = theme.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 820)
@Composable
private fun AppDrawerScreenPreview() {
    NoorLauncherTheme {
        AppDrawerScreen(state = LauncherUiState())
    }
}
