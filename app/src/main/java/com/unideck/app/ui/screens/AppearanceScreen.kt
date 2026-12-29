package com.unideck.app.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.unideck.app.data.prefs.ThemeMode
import com.unideck.app.data.prefs.UserPreferences
import com.unideck.app.system.AppIconCategory
import com.unideck.app.system.AppIconManager
import com.unideck.app.system.AppIconOption
import com.unideck.app.system.ConservationStatus
import kotlinx.coroutines.launch
import com.unideck.app.ui.components.AnimalCompanionSpecies
import com.unideck.app.ui.components.excludeFromDragBack
import com.unideck.app.ui.components.AnimalCompanionView
import com.unideck.app.ui.components.ExpressiveSegmentedPillGroup
import com.unideck.app.ui.components.ExpressiveSwitch
import com.unideck.app.ui.components.IconAnimationType
import com.unideck.app.ui.components.MorphingOrganicBadgeShape
import com.unideck.app.ui.components.expressiveConnectedCardShape
import com.unideck.app.ui.components.expressiveIconTap
import com.unideck.app.ui.components.rememberUniDeckHaptics
import com.unideck.app.ui.theme.LocalUniDeckColors
import com.unideck.app.ui.theme.TABULAR_NUMS
import com.unideck.app.ui.theme.UniDeckFontCategory
import com.unideck.app.ui.theme.UniDeckFontOption
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPalette
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.buildDarkScheme
import com.unideck.app.ui.theme.buildLightScheme
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.resolveUniDeckPalette
import com.unideck.app.ui.theme.uniDeckFontOptionsForCategory
import com.unideck.app.ui.theme.uniDeckFontScale

@Composable
internal fun FlatSettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
internal fun FlatSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP,
    trailing: (@Composable () -> Unit)? = null
) {
    val haptics = rememberUniDeckHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .size(22.dp)
                .expressiveIconTap(
                    type = iconAnimationType,
                    interactionSource = interactionSource,
                    enabled = enabled
                )
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
internal fun FlatSettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconAnimationType: IconAnimationType = IconAnimationType.CHECK_POP
) {
    val haptics = rememberUniDeckHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val contentAlpha = if (enabled) 1f else 0.45f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.tick()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
            modifier = Modifier
                .size(22.dp)
                .expressiveIconTap(
                    type = iconAnimationType,
                    interactionSource = interactionSource,
                    tapTrigger = checked
                )
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        ExpressiveSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(switchTestTag)
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetPitchBlack: (Boolean) -> Unit,
    onSetDynamicMonet: (Boolean) -> Unit,
    onSetAccentKey: (String) -> Unit,
    onSelectAppIcon: (String) -> Unit,
    onSetUseSystemFont: (Boolean) -> Unit = {},
    onSetDefaultAttendanceTab: (Int) -> Unit,
    onSetCutCorners: (Boolean) -> Unit = {},
    onSetPaletteStyle: (String) -> Unit = {},
    onSetCompanionEnabled: (Boolean) -> Unit = {},
    onSetSelectedCompanion: (String) -> Unit = {},
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    onSetFontFamily: (String) -> Unit = {}
) {
    var showIconSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showCompanionSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val haptics = rememberUniDeckHaptics()
    val ext = LocalUniDeckColors.current
    val systemDark = isSystemInDarkTheme()
    val isDarkPreview = when (preferences.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val activePalette = remember(preferences.accentKey) {
        resolveUniDeckPalette(preferences.accentKey)
    }
    val activeIcon = remember(preferences.activeIconKey) {
        AppIconManager.resolveIcon(preferences.activeIconKey)
    }

    val activeFontOption = remember(preferences.fontFamily) {
        resolveUniDeckFontOption(preferences.fontFamily)
    }
    val activeCompanion = remember(preferences.selectedCompanion) {
        AnimalCompanionSpecies.fromKey(preferences.selectedCompanion)
    }

    if (showIconSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showIconSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets.statusBars },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            AppIconPickerSheet(
                activeKey = activeIcon.key,
                hasUnlockedSecretIcon = preferences.hasUnlockedSecretIcon,
                onDismiss = { showIconSheet = false },
                onApply = { key ->
                    val resolved = AppIconManager.resolveIcon(key)
                    if (resolved.key != activeIcon.key) {
                        haptics.confirm()
                        onSelectAppIcon(resolved.key)
                        showIconSheet = false
                        coroutineScope.launch {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar("App icon updated - launcher may take a moment to refresh")
                        }
                    }
                }
            )
        }
    }

    if (showFontSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets.statusBars },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            FontFamilyPickerSheet(
                activeFontKey = activeFontOption.key,
                onSelectFont = { chosenKey ->
                    haptics.confirm()
                    onSetFontFamily(chosenKey)
                },
                onDismiss = { showFontSheet = false }
            )
        }
    }

    if (showCompanionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCompanionSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 0.dp,
            contentWindowInsets = { WindowInsets.statusBars },
            dragHandle = { BottomSheetDefaults.DragHandle() }
        ) {
            EmptyStateCompanionPickerSheet(
                activeCompanion = activeCompanion,
                companionEnabled = preferences.companionEnabled,
                onToggleEnabled = { enabled ->
                    haptics.tick()
                    onSetCompanionEnabled(enabled)
                },
                onSelect = { species ->
                    haptics.confirm()
                    if (!preferences.companionEnabled) {
                        onSetCompanionEnabled(true)
                    }
                    onSetSelectedCompanion(species.key)
                    showCompanionSheet = false
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Look & Feel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    val backInteraction = remember { MutableInteractionSource() }
                    IconButton(
                        onClick = onBack,
                        interactionSource = backInteraction,
                        modifier = Modifier.testTag("appearance_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            modifier = Modifier.expressiveIconTap(
                                type = IconAnimationType.BACK_NUDGE,
                                interactionSource = backInteraction
                            )
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val swatchListState = rememberLazyListState()
        val pageCount = ((UniDeckPalettes.size + 3) / 4).coerceAtLeast(1)
        val activePage by remember {
            derivedStateOf {
                (swatchListState.firstVisibleItemIndex / 4).coerceIn(0, pageCount - 1)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(top = 4.dp, bottom = 48.dp)
        ) {
            // 1. Curated Color Swatches with 3-Tone Split Circle Previews & Morphing Page Indicator
            item(key = "header_curated_themes") {
                FlatSettingsSectionHeader(
                    title = if (preferences.dynamicMonetEnabled) {
                        "Curated Color Swatches"
                    } else {
                        "Curated Color Swatches • ${activePalette.name}"
                    }
                )
            }

            item(key = "quadrant_swatch_carousel") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    LazyRow(
                        state = swatchListState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .excludeFromDragBack("appearance_tonal_swatch_carousel")
                            .testTag("tonal_swatch_carousel")
                    ) {
                        items(
                            items = UniDeckPalettes,
                            key = { it.key },
                            contentType = { "tonal_swatch" }
                        ) { pal ->
                            val selected = !preferences.dynamicMonetEnabled && activePalette.key == pal.key
                            FourQuadrantTonalSwatch(
                                palette = pal,
                                isDark = isDarkPreview,
                                pureTheme = preferences.pitchBlackEnabled,
                                paletteStyle = preferences.paletteStyle,
                                selected = selected,
                                onClick = {
                                    haptics.tick()
                                    onSetAccentKey(pal.key)
                                }
                            )
                        }
                    }

                    // Morphing pill page-indicator row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(pageCount) { pageIdx ->
                            val isCurrent = pageIdx == activePage
                            val pillWidth by animateDpAsState(
                                targetValue = if (isCurrent) 22.dp else 6.dp,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "swatchPageIndicatorWidth_$pageIdx"
                            )
                            val pillColor by animateColorAsState(
                                targetValue = if (isCurrent) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(durationMillis = 180),
                                label = "swatchPageIndicatorColor_$pageIdx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(6.dp)
                                    .width(pillWidth.coerceAtLeast(6.dp))
                                    .clip(CircleShape)
                                    .background(pillColor)
                            )
                        }
                    }
                }
            }

            // 2. Dynamic Colors Single Card
            item(key = "header_dynamic_colors") {
                FlatSettingsSectionHeader("Dynamic Colors")
            }

            item(key = "dynamic_colors_card") {
                val dynamicShape = expressiveConnectedCardShape(0, 1)
                Surface(
                    shape = dynamicShape,
                    color = ext.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(dynamicShape)
                ) {
                    FlatSettingsSwitchRow(
                        icon = Icons.Filled.ColorLens,
                        title = "Dynamic colors",
                        subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            "Automatically set the app theme according to the device wallpaper"
                        } else {
                            "Requires Android 12 or newer"
                        },
                        checked = preferences.dynamicMonetEnabled,
                        onCheckedChange = onSetDynamicMonet,
                        switchTestTag = "dynamic_monet_switch",
                        iconAnimationType = IconAnimationType.PALETTE_TILT
                    )
                }
            }

            // 3. Additional Settings Connected Card Stack
            item(key = "header_additional_settings") {
                FlatSettingsSectionHeader("Additional settings")
            }

            item(key = "grouped_additional_settings_cards") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Card 0: Theme (System / Light / Dark + opt-in Pure AMOLED black)
                    val themeCardShape = expressiveConnectedCardShape(0, 7)
                    Surface(
                        shape = themeCardShape,
                        color = ext.cardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(themeCardShape)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("appearance_theme_row")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .expressiveIconTap(
                                                type = IconAnimationType.PALETTE_TILT,
                                                tapTrigger = preferences.themeMode
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Theme",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = when (preferences.themeMode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val modes = listOf(
                                ThemeMode.SYSTEM to "System",
                                ThemeMode.LIGHT to "Light",
                                ThemeMode.DARK to "Dark"
                            )
                            val selectedModeIndex = modes.indexOfFirst { it.first == preferences.themeMode }.coerceAtLeast(0)
                            ExpressiveSegmentedPillGroup(
                                items = modes.map { it.second },
                                selectedIndex = selectedModeIndex,
                                onSelect = { idx -> onSetThemeMode(modes[idx].first) },
                                testTags = modes.map { "theme_segment_${it.first.name.lowercase()}" },
                                showCheckmarkOnSelected = false,
                                icons = listOf(
                                    Icons.Outlined.Contrast,
                                    Icons.Filled.LightMode,
                                    Icons.Filled.DarkMode
                                ),
                                iconAnimationTypes = listOf(
                                    IconAnimationType.CHECK_POP,
                                    IconAnimationType.CHECK_POP,
                                    IconAnimationType.CHECK_POP
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            val pitchBlackInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(interactionSource = pitchBlackInteraction, indication = LocalIndication.current) {
                                        haptics.tick()
                                        onSetPitchBlack(!preferences.pitchBlackEnabled)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Contrast,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .expressiveIconTap(
                                            type = IconAnimationType.CHECK_POP,
                                            interactionSource = pitchBlackInteraction,
                                            tapTrigger = preferences.pitchBlackEnabled
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pure AMOLED black",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Pure #000000 background in dark mode",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                ExpressiveSwitch(
                                    checked = preferences.pitchBlackEnabled,
                                    onCheckedChange = { enabled ->
                                        haptics.tick()
                                        onSetPitchBlack(enabled)
                                    },
                                    modifier = Modifier.testTag("pitch_black_switch")
                                )
                            }
                        }
                    }

                    // Card 1: Palette style (TonalSpot / Expressive / Vibrant)
                    Surface(
                        shape = expressiveConnectedCardShape(1, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val styles = listOf(
                            "TonalSpot" to "Tonal Spot",
                            "Expressive" to "Expressive",
                            "Vibrant" to "Vibrant"
                        )
                        val activeStyleKey = if (preferences.paletteStyle == "Neutral") "Vibrant" else preferences.paletteStyle
                        val selectedStyleIndex = styles.indexOfFirst { it.first == activeStyleKey }.coerceAtLeast(0)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("open_palette_style_dialog")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .expressiveIconTap(
                                            type = IconAnimationType.SLIDERS_NUDGE,
                                            interactionSource = remember { MutableInteractionSource() },
                                            tapTrigger = preferences.paletteStyle
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Palette style",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Adjust color vibrancy",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveSegmentedPillGroup(
                                items = styles.map { it.second },
                                selectedIndex = selectedStyleIndex,
                                onSelect = { idx -> onSetPaletteStyle(styles[idx].first) },
                                testTags = styles.map { "palette_style_${it.first.lowercase()}" },
                                showCheckmarkOnSelected = false,
                                icons = listOf(
                                    Icons.Filled.Palette,
                                    Icons.Filled.AutoAwesome,
                                    Icons.Filled.Bolt
                                ),
                                iconAnimationTypes = listOf(
                                    IconAnimationType.PALETTE_TILT,
                                    IconAnimationType.STAR_TWINKLE,
                                    IconAnimationType.BOLT_ZAP
                                )
                            )
                        }
                    }

                    // Card 2: Haptics & Vibration
                    Surface(
                        shape = expressiveConnectedCardShape(2, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlatSettingsSwitchRow(
                            icon = Icons.Filled.Vibration,
                            title = "Haptics & Vibration",
                            subtitle = "Tactile feedback on taps, pills, and toggles",
                            checked = preferences.hapticsEnabled,
                            onCheckedChange = onSetHapticsEnabled,
                            switchTestTag = "haptics_enabled_switch",
                            iconAnimationType = IconAnimationType.VIBRATE_SHAKE
                        )
                    }

                    // Card 3: Typography (opens interactive ModalBottomSheet)
                    Surface(
                        shape = expressiveConnectedCardShape(3, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlatSettingsRow(
                            icon = Icons.Filled.FontDownload,
                            title = "Typography",
                            subtitle = activeFontOption.pairingLabel?.let { "$it - ${activeFontOption.subtitle}" }
                                ?: activeFontOption.subtitle,
                            onClick = { showFontSheet = true },
                            modifier = Modifier.testTag("appearance_font_row"),
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = activeFontOption.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = activeFontOption.displayFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }

                    // Card 4: App icon
                    Surface(
                        shape = expressiveConnectedCardShape(4, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlatSettingsRow(
                            icon = Icons.Filled.Apps,
                            title = "App Icon",
                            subtitle = "${activeIcon.label} • ${AppIconManager.allIcons.size} adaptive icons",
                            onClick = { showIconSheet = true },
                            iconAnimationType = IconAnimationType.PALETTE_TILT,
                            modifier = Modifier.testTag("open_icon_switcher"),
                            trailing = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AdaptiveIconPreview(
                                        option = activeIcon,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        )
                    }

                    // Card 5: Empty State Companion
                    Surface(
                        shape = expressiveConnectedCardShape(5, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlatSettingsRow(
                            icon = Icons.Filled.Pets,
                            title = "Empty State Companion",
                            subtitle = if (preferences.companionEnabled) {
                                "${activeCompanion.label} • Shown on free days"
                            } else {
                                "Hidden • Tap to choose companion"
                            },
                            onClick = { showCompanionSheet = true },
                            iconAnimationType = IconAnimationType.CHECK_POP,
                            modifier = Modifier.testTag("appearance_companion_row"),
                            trailing = {
                                AnimalCompanionView(
                                    species = activeCompanion.key,
                                    modifier = Modifier.size(34.dp),
                                    interactive = false,
                                    showBackdrop = true
                                )
                            }
                        )
                    }

                    // Card 6: Attendance default view
                    Surface(
                        shape = expressiveConnectedCardShape(6, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val viewOptions = listOf(0 to "Today", 1 to "Courses")
                        val selectedViewIdx = preferences.defaultAttendanceTab.coerceIn(0, 1)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("appearance_default_view_row")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.ViewAgenda,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .expressiveIconTap(
                                            type = IconAnimationType.SLIDERS_NUDGE,
                                            interactionSource = remember { MutableInteractionSource() },
                                            tapTrigger = preferences.defaultAttendanceTab
                                        )
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Attendance default view",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ExpressiveSegmentedPillGroup(
                                items = viewOptions.map { it.second },
                                selectedIndex = selectedViewIdx,
                                onSelect = { idx -> onSetDefaultAttendanceTab(viewOptions[idx].first) },
                                testTags = listOf("attendance_default_view_0", "attendance_default_view_1")
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * 66.dp × 66.dp rounded-square swatch tile containing a bold 3-tone split circle preview
 * (primary top half, secondary bottom-left quarter, tertiary bottom-right quarter).
 */
@Composable
internal fun FourQuadrantTonalSwatch(
    palette: UniDeckPalette,
    isDark: Boolean,
    pureTheme: Boolean,
    paletteStyle: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val previewScheme = remember(palette, isDark, pureTheme, paletteStyle) {
        if (isDark) buildDarkScheme(palette, pureTheme, paletteStyle)
        else buildLightScheme(palette, pureTheme, paletteStyle)
    }
    val tileRadius by animateDpAsState(
        targetValue = if (selected) 22.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swatchCornerRadius"
    )
    val badgeScallop by animateFloatAsState(
        targetValue = if (selected) 0.09f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swatchOrganicScallop"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            previewScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "swatchBorderColor"
    )
    val tileBg by animateColorAsState(
        targetValue = if (selected) {
            previewScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "swatchTileBg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        label = "swatchLabelColor"
    )
    val outerShape = RoundedCornerShape(tileRadius.coerceAtLeast(0.dp))

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(2.dp)
            .testTag("quadrant_swatch_${palette.key}")
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(outerShape)
                .background(tileBg)
                .border(if (selected) 2.5.dp else 1.dp, borderColor, outerShape)
                .padding(9.dp),
            contentAlignment = Alignment.Center
        ) {
            // Bold 3-tone split circle preview: primary top half, secondary & tertiary bottom quarters
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(previewScheme.primary)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(previewScheme.secondary)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(previewScheme.tertiary)
                    )
                }
            }

            if (selected) {
                val badgeShape = MorphingOrganicBadgeShape(lobes = 9, scallopDepth = badgeScallop)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(badgeShape)
                        .background(previewScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = palette.name,
                        tint = previewScheme.onPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = palette.name,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = labelColor,
            maxLines = 1
        )
    }
}

@Composable
private fun AccentsPickerSheet(
    activeKey: String,
    dynamicMonetEnabled: Boolean,
    onSelect: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp)
    ) {
        Text(
            text = "Accents",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (dynamicMonetEnabled) "Picking an accent switches off Dynamic colors" else "Choose an accent color",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.height(340.dp)
        ) {
            items(UniDeckPalettes, key = { it.key }) { pal ->
                val selected = !dynamicMonetEnabled && activeKey == pal.key
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(pal.key) }
                        .padding(vertical = 4.dp)
                        .testTag("accent_swatch_${pal.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(pal.swatchColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = pal.name,
                                tint = pal.onDarkPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = pal.name,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FontFamilyPickerSheet(
    activeFontKey: String,
    onSelectFont: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    var selectedCategory by remember { mutableStateOf<UniDeckFontCategory?>(null) }

    val selectedOption = remember(activeFontKey) { resolveUniDeckFontOption(activeFontKey) }
    val filteredOptions = remember(selectedCategory) {
        uniDeckFontOptionsForCategory(selectedCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: Typography + N styles pill + top-right X button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Typography",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = selectedOption.displayFamily,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.25).sp
                    ),
                    color = cs.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "${UniDeckFontOptions.size} styles",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            IconButton(
                onClick = {
                    haptics.tick()
                    onDismiss()
                },
                modifier = Modifier.testTag("typography_sheet_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Typography picker",
                    tint = cs.onSurfaceVariant
                )
            }
        }

        // Live UniDeck Mini-Card Preview
        val previewScale = uniDeckFontScale(selectedOption.key, isHeading = false)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("font_preview_text")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "UniDeck",
                        style = TextStyle(
                            fontFamily = selectedOption.displayFamily,
                            fontWeight = FontWeight.Bold,
                            fontSynthesis = FontSynthesis.All,
                            fontSize = (18f * previewScale).sp,
                            lineHeight = (22f * previewScale).sp,
                            letterSpacing = (-0.4).sp
                        ),
                        color = cs.onSurface,
                        maxLines = 1
                    )
                    Text(
                        text = "Today · 3 classes",
                        style = TextStyle(
                            fontFamily = selectedOption.family,
                            fontWeight = FontWeight.Medium,
                            fontSynthesis = FontSynthesis.All,
                            fontSize = (11.5f * previewScale).sp,
                            lineHeight = (15f * previewScale).sp,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Data Structures",
                            style = TextStyle(
                                fontFamily = selectedOption.family,
                                fontWeight = FontWeight.SemiBold,
                                fontSynthesis = FontSynthesis.All,
                                fontSize = (13.5f * previewScale).sp,
                                lineHeight = (18f * previewScale).sp
                            ),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "18/21 · +3 buffer",
                            style = TextStyle(
                                fontFamily = selectedOption.family,
                                fontWeight = FontWeight.Normal,
                                fontSynthesis = FontSynthesis.All,
                                fontSize = (11.5f * previewScale).sp,
                                lineHeight = (15.5f * previewScale).sp,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer
                    ) {
                        Text(
                            text = "85.7%",
                            style = TextStyle(
                                fontFamily = selectedOption.displayFamily,
                                fontWeight = FontWeight.Bold,
                                fontSynthesis = FontSynthesis.All,
                                fontSize = (13f * previewScale).sp,
                                lineHeight = (16.5f * previewScale).sp,
                                letterSpacing = (-0.25).sp,
                                fontFeatureSettings = TABULAR_NUMS
                            ),
                            color = cs.onPrimaryContainer,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Category Filter Chips: All, Pairings, Modern UI, Expressive
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .excludeFromDragBack("typography_category_chips")
        ) {
            item(key = "cat_all") {
                val selected = selectedCategory == null
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        selectedCategory = null
                    },
                    label = {
                        Text(
                            text = "All",
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primaryContainer,
                        selectedLabelColor = cs.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("typography_filter_all")
                )
            }
            items(
                items = UniDeckFontCategory.entries,
                key = { it.name }
            ) { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        selectedCategory = category
                    },
                    label = {
                        Text(
                            text = category.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primaryContainer,
                        selectedLabelColor = cs.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("typography_filter_${category.name.lowercase()}")
                )
            }
        }

        // Style Cards List (instant tap-to-apply)
        val fontListNestedScroll = rememberConsumeDownwardOverscrollConnection()
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .nestedScroll(fontListNestedScroll),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            items(
                items = filteredOptions,
                key = { it.key }
            ) { option ->
                FontPickerOptionCard(
                    option = option,
                    isSelected = option.key == activeFontKey,
                    onClick = { onSelectFont(option.key) }
                )
            }
        }
    }
}

@Composable
private fun FontPickerOptionCard(
    option: UniDeckFontOption,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) cs.primaryContainer else cs.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fontOptionBg_${option.key}"
    )
    val cardFg by animateColorAsState(
        targetValue = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "fontOptionFg_${option.key}"
    )
    val subFg = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.82f) else cs.onSurfaceVariant
    val cornerRadius by animateDpAsState(
        targetValue = if (isSelected) 22.dp else 18.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fontOptionRadius_${option.key}"
    )
    val shape = RoundedCornerShape(cornerRadius.coerceAtLeast(12.dp))
    val optionScale = uniDeckFontScale(option.key, isHeading = false)

    Surface(
        shape = shape,
        color = cardBg,
        border = if (isSelected) BorderStroke(1.5.dp, cs.primary) else BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("font_option_${option.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = option.label,
                        style = TextStyle(
                            fontFamily = option.displayFamily,
                            fontSize = (14.5f * optionScale).sp,
                            lineHeight = (18.5f * optionScale).sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp,
                            fontSynthesis = FontSynthesis.All
                        ),
                        color = cardFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (option.pairingLabel != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) cs.primary.copy(alpha = 0.16f) else cs.surfaceContainerLowest
                        ) {
                            Text(
                                text = option.pairingLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = option.family,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = if (isSelected) cs.primary else cs.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${option.subtitle} · Aa · 85%",
                    style = TextStyle(
                        fontFamily = option.family,
                        fontSize = (11.5f * optionScale).sp,
                        lineHeight = (15f * optionScale).sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = TABULAR_NUMS,
                        fontSynthesis = FontSynthesis.All
                    ),
                    color = subFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = cs.primary,
                    modifier = Modifier.size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = cs.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdaptiveIconPreview(
    option: AppIconOption,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    cropScale: Float = 1.0f
) {
    Box(
        modifier = modifier.clip(shape),
        contentAlignment = Alignment.Center
    ) {
        if (option.previewRes != 0) {
            Image(
                painter = painterResource(id = option.previewRes),
                contentDescription = option.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = cropScale
                        scaleY = cropScale
                    }
            )
        } else {
            Image(
                painter = painterResource(id = option.bgDrawable),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(id = option.fgDrawable),
                contentDescription = option.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private enum class LauncherIconShape(val label: String) {
    SQUIRCLE("Squircle"),
    CIRCLE("Circle"),
    ROUNDED("Rounded")
}

private fun LauncherIconShape.toShape(large: Boolean): Shape = when (this) {
    LauncherIconShape.SQUIRCLE -> RoundedCornerShape(if (large) 24.dp else 18.dp)
    LauncherIconShape.CIRCLE -> CircleShape
    LauncherIconShape.ROUNDED -> RoundedCornerShape(if (large) 16.dp else 12.dp)
}

@Composable
private fun ConservationBadgeColors(status: ConservationStatus): Pair<Color, Color> {
    val cs = MaterialTheme.colorScheme
    val isDark = LocalUniDeckColors.current.isDark
    return when (status) {
        ConservationStatus.CRITICALLY_ENDANGERED ->
            // Muted rose/terracotta tonal pair
            if (isDark) Color(0xFF4B2D2B) to Color(0xFFEDBFA9) else Color(0xFFF3E2DE) to Color(0xFF703B34)
        ConservationStatus.ENDANGERED ->
            // Soft amber tonal pair
            if (isDark) Color(0xFF473721) to Color(0xFFEED3A1) else Color(0xFFF6EBD5) to Color(0xFF6B4C1B)
        ConservationStatus.VULNERABLE,
        ConservationStatus.NEAR_THREATENED ->
            // Gentle sage/teal tonal pair
            if (isDark) Color(0xFF213C36) to Color(0xFFB4DDD2) else Color(0xFFDCECE7) to Color(0xFF215247)
        ConservationStatus.CLASSIC,
        ConservationStatus.COMPANION ->
            cs.secondaryContainer to cs.onSecondaryContainer
    }
}

@Composable
private fun rememberConsumeDownwardOverscrollConnection(): NestedScrollConnection = remember {
    object : NestedScrollConnection {
        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            // Consume leftover downward overscroll so scrolling up to the top doesn't drag-dismiss the sheet.
            return if (available.y > 0f) Offset(x = 0f, y = available.y) else Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            // Consume unconsumed downward fling velocity so quick upward scrolls don't fling-dismiss the sheet.
            return if (available.y > 0f) Velocity(x = 0f, y = available.y) else Velocity.Zero
        }
    }
}

@Composable
private fun AppIconPickerSheet(
    activeKey: String,
    hasUnlockedSecretIcon: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    val icons = remember(hasUnlockedSecretIcon, activeKey) {
        AppIconManager.visibleIcons(includeSecret = hasUnlockedSecretIcon, activeKey = activeKey)
    }
    var previewKey by remember(activeKey) { mutableStateOf(activeKey) }
    var selectedCategory by remember { mutableStateOf<AppIconCategory?>(null) }
    var launcherShape by remember { mutableStateOf(LauncherIconShape.SQUIRCLE) }

    val previewOption = remember(previewKey, icons) {
        icons.firstOrNull { it.key == previewKey } ?: AppIconManager.resolveIcon(previewKey)
    }
    val isPreviewActive = previewOption.key == activeKey
    val classicIcons = remember(icons) { icons.filter { it.category == AppIconCategory.CLASSIC } }
    val wildlifeIcons = remember(icons) { icons.filter { it.category != AppIconCategory.CLASSIC } }
    val filteredIcons = remember(selectedCategory, icons) {
        if (selectedCategory == null) icons else icons.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: App Icon + 29 icons pill + close X
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "App Icon",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.25).sp
                    ),
                    color = cs.onSurface
                )
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer
                ) {
                    Text(
                        text = "${AppIconManager.showcaseIcons.size} icons",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = TABULAR_NUMS
                        ),
                        color = cs.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            IconButton(
                onClick = {
                    haptics.tick()
                    onDismiss()
                },
                modifier = Modifier.testTag("app_icon_sheet_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close App Icon picker",
                    tint = cs.onSurfaceVariant
                )
            }
        }

        // Live Hero Preview Card (pinned above the grid)
        val (badgeBg, badgeFg) = ConservationBadgeColors(previewOption.status)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: cohesive preview tile with icon, label, and integrated compact shape chip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tick()
                                val nextIdx = (launcherShape.ordinal + 1) % LauncherIconShape.entries.size
                                launcherShape = LauncherIconShape.entries[nextIdx]
                            }
                            .testTag("app_icon_shape_cycle")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            AdaptiveIconPreview(
                                option = previewOption,
                                shape = launcherShape.toShape(large = true),
                                cropScale = 1.0f,
                                modifier = Modifier.size(68.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "UniDeck",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.5.sp,
                                    lineHeight = 12.sp
                                ),
                                color = cs.onSurface,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cs.secondaryContainer.copy(alpha = 0.72f),
                                border = BorderStroke(0.5.dp, cs.outlineVariant.copy(alpha = 0.3f))
                            ) {
                                Text(
                                    text = launcherShape.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp
                                    ),
                                    color = cs.onSecondaryContainer,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Right: Full icon name + status badge + wildlife fact/style blurb
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = previewOption.label,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp
                            ),
                            color = cs.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            Text(
                                text = previewOption.status.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        if (previewOption.description.isNotBlank()) {
                            Text(
                                text = previewOption.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }

                // Apply Icon / Active pill button
                Button(
                    onClick = { onApply(previewOption.key) },
                    enabled = !isPreviewActive,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .testTag("app_icon_apply_button")
                ) {
                    if (isPreviewActive) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    } else {
                        Text(
                            text = "Apply Icon",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }

        // Category Filter Chips: All, Classic, Rare & Endangered, Companions
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .excludeFromDragBack("app_icon_category_chips")
        ) {
            item(key = "icon_cat_all") {
                val selected = selectedCategory == null
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        selectedCategory = null
                    },
                    label = {
                        Text(
                            text = "All",
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primaryContainer,
                        selectedLabelColor = cs.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("app_icon_filter_all")
                )
            }
            items(
                items = AppIconCategory.entries,
                key = { it.name }
            ) { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = {
                        haptics.tick()
                        selectedCategory = category
                    },
                    label = {
                        Text(
                            text = category.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = cs.primaryContainer,
                        selectedLabelColor = cs.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("app_icon_filter_${category.name.lowercase()}")
                )
            }
        }

        // 4-Column Showcase Grid
        val iconGridNestedScroll = rememberConsumeDownwardOverscrollConnection()
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier
                .heightIn(max = 340.dp)
                .nestedScroll(iconGridNestedScroll)
        ) {
            if (selectedCategory == null) {
                item(key = "hdr_classic", span = { GridItemSpan(4) }) {
                    Text(
                        text = "Classic (${classicIcons.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                    )
                }
                items(classicIcons, key = { it.key }) { option ->
                    IconShowcaseTile(
                        option = option,
                        isPreviewed = option.key == previewKey,
                        isActive = option.key == activeKey,
                        onClick = {
                            haptics.tick()
                            previewKey = option.key
                        }
                    )
                }
                item(key = "hdr_wildlife", span = { GridItemSpan(4) }) {
                    Text(
                        text = "Wildlife & Companions (${wildlifeIcons.size})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                    )
                }
                items(wildlifeIcons, key = { it.key }) { option ->
                    IconShowcaseTile(
                        option = option,
                        isPreviewed = option.key == previewKey,
                        isActive = option.key == activeKey,
                        onClick = {
                            haptics.tick()
                            previewKey = option.key
                        }
                    )
                }
            } else {
                items(filteredIcons, key = { it.key }) { option ->
                    IconShowcaseTile(
                        option = option,
                        isPreviewed = option.key == previewKey,
                        isActive = option.key == activeKey,
                        onClick = {
                            haptics.tick()
                            previewKey = option.key
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun IconShowcaseTile(
    option: AppIconOption,
    isPreviewed: Boolean,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val tileShape = RoundedCornerShape(18.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag("icon_option_${option.key}")
    ) {
        Box(modifier = Modifier.size(60.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(tileShape)
                    .then(
                        when {
                            isPreviewed -> Modifier.border(2.5.dp, cs.primary, tileShape)
                            isActive -> Modifier.border(1.5.dp, cs.primary.copy(alpha = 0.65f), tileShape)
                            else -> Modifier.border(1.dp, cs.outlineVariant.copy(alpha = 0.45f), tileShape)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                AdaptiveIconPreview(
                    option = option,
                    shape = tileShape,
                    cropScale = 1.0f,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (isActive) {
                Surface(
                    shape = CircleShape,
                    color = cs.primary,
                    border = BorderStroke(1.5.dp, cs.surfaceContainerLow),
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active icon",
                            tint = cs.onPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = option.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isPreviewed || isActive) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 11.sp,
                lineHeight = 13.sp
            ),
            color = if (isPreviewed || isActive) cs.primary else cs.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun EmptyStateCompanionPickerSheet(
    activeCompanion: AnimalCompanionSpecies,
    companionEnabled: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onSelect: (AnimalCompanionSpecies) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val ext = LocalUniDeckColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Empty State Companion",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "Choose who keeps you company on free days",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            ExpressiveSwitch(
                checked = companionEnabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("companion_enabled_switch")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimalCompanionSpecies.entries.forEachIndexed { idx, species ->
                val isSelected = companionEnabled && species == activeCompanion
                val shape = expressiveConnectedCardShape(idx, AnimalCompanionSpecies.entries.size)
                Surface(
                    shape = shape,
                    color = if (isSelected) cs.primaryContainer.copy(alpha = 0.45f) else ext.cardSurface,
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, cs.primary)
                    } else {
                        BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable { onSelect(species) }
                        .testTag("companion_option_${species.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimalCompanionView(
                            species = species.key,
                            modifier = Modifier.size(52.dp),
                            interactive = false,
                            showBackdrop = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = species.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = cs.onSurface
                            )
                            Text(
                                text = species.propLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Surface(
                                shape = CircleShape,
                                color = cs.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Active",
                                        tint = cs.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Active",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
