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
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import com.unideck.app.system.AppIconManager
import com.unideck.app.system.AppIconOption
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
import com.unideck.app.ui.theme.UniDeckFontOptions
import com.unideck.app.ui.theme.UniDeckPalette
import com.unideck.app.ui.theme.UniDeckPalettes
import com.unideck.app.ui.theme.buildDarkScheme
import com.unideck.app.ui.theme.buildLightScheme
import com.unideck.app.ui.theme.resolveUniDeckFontOption
import com.unideck.app.ui.theme.resolveUniDeckPalette
import com.unideck.app.ui.theme.uniDeckFontScale

@Composable
internal fun FlatSettingsSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 6.dp)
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
            .defaultMinSize(minHeight = 64.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .size(24.dp)
                .expressiveIconTap(
                    type = iconAnimationType,
                    interactionSource = interactionSource,
                    enabled = enabled
                )
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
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
            .defaultMinSize(minHeight = 64.dp)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                haptics.tick()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
            modifier = Modifier
                .size(24.dp)
                .expressiveIconTap(
                    type = iconAnimationType,
                    interactionSource = interactionSource,
                    tapTrigger = checked
                )
        )
        Spacer(modifier = Modifier.width(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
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
    var pendingIconCloseKey by remember { mutableStateOf<String?>(null) }
    var closeCountdown by remember { mutableIntStateOf(3) }
    var isClosingForIcon by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    fun performIconClose(targetKey: String) {
        if (isClosingForIcon) return
        isClosingForIcon = true
        val activity = context as? android.app.Activity
        val result = if (activity != null) {
            AppIconManager.applyAndClose(activity, targetKey)
        } else {
            AppIconManager.applyAppIcon(context, targetKey)
        }
        result.onFailure {
            pendingIconCloseKey = null
            isClosingForIcon = false
            android.widget.Toast.makeText(
                context,
                "Icon saved. Your launcher may take a moment to refresh.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(pendingIconCloseKey) {
        val targetKey = pendingIconCloseKey ?: return@LaunchedEffect
        closeCountdown = 3
        while (closeCountdown > 0 && pendingIconCloseKey == targetKey && !isClosingForIcon) {
            kotlinx.coroutines.delay(1_000L)
            closeCountdown -= 1
        }
        if (pendingIconCloseKey == targetKey && !isClosingForIcon) {
            performIconClose(targetKey)
        }
    }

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
                onSelect = { key ->
                    haptics.tick()
                    val resolved = AppIconManager.resolveIcon(key)
                    val changed = resolved.key != activeIcon.key
                    onSelectAppIcon(resolved.key)
                    showIconSheet = false
                    if (changed) {
                        isClosingForIcon = false
                        pendingIconCloseKey = resolved.key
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
                initialFontKey = activeFontOption.key,
                onDismiss = { showFontSheet = false },
                onConfirm = { chosenKey ->
                    haptics.confirm()
                    onSetFontFamily(chosenKey)
                    showFontSheet = false
                }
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
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Look & Feel",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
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
                                .padding(14.dp)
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
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Theme",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = when (preferences.themeMode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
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
                            Spacer(modifier = Modifier.height(8.dp))
                            val pitchBlackInteraction = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(interactionSource = pitchBlackInteraction, indication = LocalIndication.current) {
                                        haptics.tick()
                                        onSetPitchBlack(!preferences.pitchBlackEnabled)
                                    }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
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
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Pure AMOLED black",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Pure #000000 background in dark mode",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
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
                                .padding(14.dp)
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
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Palette style",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Adjust color vibrancy",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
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

                    // Card 3: Font family (opens interactive ModalBottomSheet)
                    Surface(
                        shape = expressiveConnectedCardShape(3, 7),
                        color = ext.cardSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FlatSettingsRow(
                            icon = Icons.Filled.FontDownload,
                            title = "Font family",
                            subtitle = activeFontOption.label,
                            onClick = { showFontSheet = true },
                            modifier = Modifier.testTag("appearance_font_row")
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
                                .padding(14.dp)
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
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Attendance default view",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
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

        pendingIconCloseKey?.let { targetKey ->
            val pendingOption = remember(targetKey) { AppIconManager.resolveIcon(targetKey) }
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("app_icon_close_notice")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = "Icon set to ${pendingOption.label}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (closeCountdown > 0) {
                                "Closing in $closeCountdown..."
                            } else {
                                "Closing..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    androidx.compose.material3.Button(
                        onClick = { performIconClose(targetKey) },
                        enabled = !isClosingForIcon,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("app_icon_close_now_button")
                    ) {
                        Text(
                            text = "Close now",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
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
    initialFontKey: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val haptics = rememberUniDeckHaptics()
    val cs = MaterialTheme.colorScheme
    var draftFontKey by remember(initialFontKey) { mutableStateOf(initialFontKey) }
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var isUnderline by remember { mutableStateOf(false) }

    val selectedOption = remember(draftFontKey) { resolveUniDeckFontOption(draftFontKey) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Font family",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = cs.onSurface
        )

        // Live Preview Box
        val previewScale = uniDeckFontScale(selectedOption.key, isHeading = false)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLowest,
            border = BorderStroke(1.dp, cs.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "75% attendance, +3 buffer - UniDeck keeps every class on track.",
                style = TextStyle(
                    fontFamily = selectedOption.family,
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                    textDecoration = if (isUnderline) TextDecoration.Underline else TextDecoration.None,
                    fontSynthesis = FontSynthesis.All,
                    fontSize = (16f * previewScale).sp,
                    lineHeight = (23f * previewScale).sp,
                    fontFeatureSettings = TABULAR_NUMS
                ),
                color = cs.onSurface,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("font_preview_text")
            )
        }

        // Segmented formatting toggles (Aa, B, I, U, Reset)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isRegular = !isBold && !isItalic && !isUnderline
            FontFormatTogglePill(
                active = isRegular,
                onClick = {
                    haptics.tick()
                    isBold = false
                    isItalic = false
                    isUnderline = false
                },
                modifier = Modifier.weight(1f)
            ) { tint ->
                Text(
                    text = "Aa",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = tint
                )
            }
            FontFormatTogglePill(
                active = isBold,
                onClick = {
                    haptics.tick()
                    isBold = !isBold
                },
                modifier = Modifier.weight(1f)
            ) { tint ->
                Icon(
                    imageVector = Icons.Filled.FormatBold,
                    contentDescription = "Bold",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            FontFormatTogglePill(
                active = isItalic,
                onClick = {
                    haptics.tick()
                    isItalic = !isItalic
                },
                modifier = Modifier.weight(1f)
            ) { tint ->
                Icon(
                    imageVector = Icons.Filled.FormatItalic,
                    contentDescription = "Italic",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            FontFormatTogglePill(
                active = isUnderline,
                onClick = {
                    haptics.tick()
                    isUnderline = !isUnderline
                },
                modifier = Modifier.weight(1f)
            ) { tint ->
                Icon(
                    imageVector = Icons.Filled.FormatUnderlined,
                    contentDescription = "Underline",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
            FontFormatTogglePill(
                active = false,
                onClick = {
                    haptics.tick()
                    isBold = false
                    isItalic = false
                    isUnderline = false
                },
                modifier = Modifier.weight(1f)
            ) { tint ->
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Reset style",
                    tint = tint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Selectable Font List (connected vertical stack)
        val fontListNestedScroll = rememberConsumeDownwardOverscrollConnection()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp)
                .nestedScroll(fontListNestedScroll)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            UniDeckFontOptions.forEachIndexed { idx, option ->
                val isSelected = option.key == draftFontKey
                val cardBg by animateColorAsState(
                    targetValue = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "fontOptionBg_${option.key}"
                )
                val cardFg by animateColorAsState(
                    targetValue = if (isSelected) cs.onPrimary else cs.onSurface,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    label = "fontOptionFg_${option.key}"
                )
                val cornerRadius by animateDpAsState(
                    targetValue = if (isSelected) 28.dp else 14.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "fontOptionRadius_${option.key}"
                )
                val shape = if (isSelected) {
                    RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))
                } else {
                    expressiveConnectedCardShape(idx, UniDeckFontOptions.size)
                }

                Surface(
                    shape = shape,
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .clickable {
                            haptics.tick()
                            draftFontKey = option.key
                        }
                        .testTag("font_option_${option.key}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val optionScale = uniDeckFontScale(option.key, isHeading = false)
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = option.family,
                                fontSize = (13.5f * optionScale).sp,
                                lineHeight = (18f * optionScale).sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                fontSynthesis = FontSynthesis.All
                            ),
                            color = cardFg
                        )
                        RadioButton(
                            selected = isSelected,
                            onClick = null,
                            colors = RadioButtonDefaults.colors(
                                selectedColor = cs.onPrimary,
                                unselectedColor = cs.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }

        // Bottom Action Row: Cancel & Confirm
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    haptics.tick()
                    onDismiss()
                },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("font_sheet_cancel")
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Button(
                onClick = { onConfirm(draftFontKey) },
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("font_sheet_confirm")
            ) {
                Text(
                    text = "Confirm",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun FontFormatTogglePill(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (androidx.compose.ui.graphics.Color) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (active) cs.primaryContainer else cs.surfaceContainerHigh,
        animationSpec = tween(durationMillis = 160),
        label = "fontFormatBg"
    )
    val fg by animateColorAsState(
        targetValue = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
        animationSpec = tween(durationMillis = 160),
        label = "fontFormatFg"
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content(fg)
        }
    }
}

@Composable
internal fun AdaptiveIconPreview(
    option: AppIconOption,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = option.bgDrawable),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )
        Image(
            painter = painterResource(id = option.fgDrawable),
            contentDescription = option.label,
            modifier = Modifier.fillMaxSize()
        )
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
    onSelect: (String) -> Unit
) {
    val icons = remember(hasUnlockedSecretIcon) {
        AppIconManager.visibleIcons(hasUnlockedSecretIcon)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 28.dp)
    ) {
        Text(
            text = "Choose App Icon",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "${icons.size} adaptive launcher icons",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        val iconGridNestedScroll = rememberConsumeDownwardOverscrollConnection()
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .height(440.dp)
                .nestedScroll(iconGridNestedScroll)
        ) {
            items(icons, key = { it.key }) { option ->
                val isSelected = option.key == activeKey
                val iconCorner by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 16.dp,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "iconOptionCorner_${option.key}"
                )
                val safeIconShape = RoundedCornerShape(iconCorner.coerceAtLeast(0.dp))
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelect(option.key) }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("icon_option_${option.key}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(safeIconShape)
                            .then(
                                if (isSelected) {
                                    Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, safeIconShape)
                                } else {
                                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), safeIconShape)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AdaptiveIconPreview(option = option, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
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
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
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
