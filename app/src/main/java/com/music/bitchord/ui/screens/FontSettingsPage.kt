package com.music.bitchord.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppFont
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.FontTrackingMode
import com.music.bitchord.data.settings.HeaderFont
import com.music.bitchord.data.settings.HeaderWeightMode
import com.music.bitchord.ui.components.SearchField
import com.music.bitchord.ui.icons.SfIcons
import com.music.bitchord.ui.theme.AnekLatinFontFamily
import com.music.bitchord.ui.theme.AnekLatinWideFontFamily
import com.music.bitchord.ui.theme.DeviceFontFamily
import com.music.bitchord.ui.theme.DeviceSystemFonts
import com.music.bitchord.ui.theme.GeistFontFamily
import com.music.bitchord.ui.theme.SFProDisplay
import com.music.bitchord.ui.theme.SFProDisplayLegacy
import com.music.bitchord.ui.theme.SatoshiFontFamily
import com.music.bitchord.ui.theme.VibeTokens
import kotlin.math.roundToInt

private enum class DeviceFontTarget { BODY, HEADER }

/**
 * Rich typography studio rendered when clicking Appearance -> Font:
 * live preview, quick vibe pairings, Geist / Satoshi / Anek Latin / SF Pro presets,
 * separate header font selector, Android system font scanner, and fine scale/spacing/weight knobs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FontSettingsContent() {
    val haptics = LocalHapticFeedback.current
    val appFont by AppSettings.appFont.collectAsStateWithLifecycle()
    val customBodyName by AppSettings.appCustomFontName.collectAsStateWithLifecycle()
    val headerFont by AppSettings.headerFont.collectAsStateWithLifecycle()
    val customHeaderName by AppSettings.headerCustomFontName.collectAsStateWithLifecycle()
    val fontScale by AppSettings.fontScale.collectAsStateWithLifecycle()
    val trackingMode by AppSettings.fontTrackingMode.collectAsStateWithLifecycle()
    val headerWeightMode by AppSettings.headerWeightMode.collectAsStateWithLifecycle()

    var deviceFamilies by remember { mutableStateOf(DeviceSystemFonts.cachedSnapshot().orEmpty()) }
    var scanningDeviceFonts by remember { mutableStateOf(deviceFamilies.isEmpty()) }
    var devicePickerTarget by remember { mutableStateOf<DeviceFontTarget?>(null) }

    LaunchedEffect(Unit) {
        if (deviceFamilies.isEmpty()) {
            scanningDeviceFonts = true
            deviceFamilies = DeviceSystemFonts.discover()
            scanningDeviceFonts = false
        }
    }

    // 1. Live Preview Specimen
    FontPreviewCard(
        bodyLabel = appFont.localizedLabel(customBodyName),
        headerLabel = headerFont.localizedLabel(customHeaderName, appFont.localizedLabel(customBodyName)),
        fontScale = fontScale,
    )

    // 2. Quick Curated Pairings (Gen Z presets: Vibe Studio, Soft Minimal, Classic, System + Anek)
    QuickFontPairingsRow(
        selectedBody = appFont,
        selectedHeader = headerFont,
        onApply = { body, header ->
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            AppSettings.setAppFont(body)
            AppSettings.setHeaderFont(header)
        },
    )

    // 3. Body & Interface Font
    SettingsGroup(
        header = stringResource(R.string.font_body_section),
        footer = stringResource(R.string.font_footer),
    ) {
        val bodyOptions = listOf(
            AppFont.GEIST,
            AppFont.SATOSHI,
            AppFont.DEFAULT,
            AppFont.LEGACY,
            AppFont.ANEK_LATIN,
            AppFont.SYSTEM_DEFAULT,
            AppFont.SYSTEM_SERIF,
            AppFont.SYSTEM_MONO,
        )
        bodyOptions.forEachIndexed { index, option ->
            if (index > 0) SettingsDividerNoIcon()
            FontOptionRow(
                title = option.localizedLabel(),
                subtitle = option.description(),
                previewFamily = when (option) {
                    AppFont.GEIST -> GeistFontFamily
                    AppFont.SATOSHI -> SatoshiFontFamily
                    AppFont.DEFAULT -> SFProDisplay
                    AppFont.LEGACY -> SFProDisplayLegacy
                    AppFont.ANEK_LATIN -> AnekLatinFontFamily
                    AppFont.SYSTEM_DEFAULT -> FontFamily.Default
                    AppFont.SYSTEM_SERIF -> FontFamily.Serif
                    AppFont.SYSTEM_MONO -> FontFamily.Monospace
                    AppFont.DEVICE -> FontFamily.Default
                },
                selected = appFont == option,
                badge = if (option == AppFont.GEIST || option == AppFont.SATOSHI) stringResource(R.string.font_badge_new) else null,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    AppSettings.setAppFont(option)
                },
            )
        }
        SettingsDividerNoIcon()
        DeviceFontLauncherRow(
            title = stringResource(R.string.font_device_system_pick),
            subtitle = when {
                appFont == AppFont.DEVICE && !customBodyName.isNullOrBlank() -> customBodyName!!
                scanningDeviceFonts -> stringResource(R.string.font_scanning_device)
                deviceFamilies.isNotEmpty() -> stringResource(R.string.font_device_count, deviceFamilies.size)
                else -> stringResource(R.string.font_device_subtitle)
            },
            selected = appFont == AppFont.DEVICE,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                devicePickerTarget = DeviceFontTarget.BODY
            },
        )
    }

    // 4. Separate Header & Display Font
    SettingsGroup(
        header = stringResource(R.string.font_header_section),
        footer = stringResource(R.string.font_header_footer),
    ) {
        val headerOptions = listOf(
            HeaderFont.MATCH_BODY,
            HeaderFont.ANEK_LATIN,
            HeaderFont.ANEK_LATIN_WIDE,
            HeaderFont.GEIST,
            HeaderFont.SATOSHI,
            HeaderFont.SF_PRO,
            HeaderFont.SYSTEM_DEFAULT,
            HeaderFont.SYSTEM_SERIF,
            HeaderFont.SYSTEM_MONO,
        )
        headerOptions.forEachIndexed { index, option ->
            if (index > 0) SettingsDividerNoIcon()
            FontOptionRow(
                title = option.localizedLabel(customHeaderName),
                subtitle = option.description(),
                previewFamily = when (option) {
                    HeaderFont.MATCH_BODY -> null
                    HeaderFont.ANEK_LATIN -> AnekLatinFontFamily
                    HeaderFont.ANEK_LATIN_WIDE -> AnekLatinWideFontFamily
                    HeaderFont.GEIST -> GeistFontFamily
                    HeaderFont.SATOSHI -> SatoshiFontFamily
                    HeaderFont.SF_PRO -> SFProDisplay
                    HeaderFont.SYSTEM_DEFAULT -> FontFamily.Default
                    HeaderFont.SYSTEM_SERIF -> FontFamily.Serif
                    HeaderFont.SYSTEM_MONO -> FontFamily.Monospace
                    HeaderFont.DEVICE -> null
                },
                previewWeight = FontWeight.W700,
                selected = headerFont == option,
                badge = when (option) {
                    HeaderFont.ANEK_LATIN, HeaderFont.ANEK_LATIN_WIDE -> stringResource(R.string.font_badge_display)
                    else -> null
                },
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    AppSettings.setHeaderFont(option)
                },
            )
        }
        SettingsDividerNoIcon()
        DeviceFontLauncherRow(
            title = stringResource(R.string.font_header_device_pick),
            subtitle = when {
                headerFont == HeaderFont.DEVICE && !customHeaderName.isNullOrBlank() -> customHeaderName!!
                scanningDeviceFonts -> stringResource(R.string.font_scanning_device)
                deviceFamilies.isNotEmpty() -> stringResource(R.string.font_device_count, deviceFamilies.size)
                else -> stringResource(R.string.font_device_subtitle)
            },
            selected = headerFont == HeaderFont.DEVICE,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                devicePickerTarget = DeviceFontTarget.HEADER
            },
        )
    }

    // 5. Fine-Tuning: Size Scale, Letter Spacing & Header Weight
    SettingsGroup(
        header = stringResource(R.string.font_tuning_section),
        footer = stringResource(R.string.font_tuning_footer),
    ) {
        val percent = (fontScale * 100f).roundToInt()
        SliderRow(
            icon = Icons.Rounded.FormatSize,
            title = stringResource(R.string.font_scale_title),
            subtitle = stringResource(R.string.font_scale_subtitle),
            value = "$percent%",
            sliderValue = fontScale,
            onSliderValue = AppSettings::setFontScale,
            valueRange = 0.85f..1.15f,
            steps = 5, // 85, 90, 95, 100, 105, 110, 115
        )
        RowDivider()

        SettingsRow(
            icon = Icons.Rounded.Title,
            title = stringResource(R.string.font_tracking_title),
            subtitle = stringResource(R.string.font_tracking_subtitle),
        )
        SegmentedControl(
            options = FontTrackingMode.entries.map { it.localizedLabel() },
            selectedIndex = FontTrackingMode.entries.indexOf(trackingMode),
            onSelect = { AppSettings.setFontTrackingMode(FontTrackingMode.entries[it]) },
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        )
        RowDivider()

        SettingsRow(
            icon = SfIcons.Font,
            title = stringResource(R.string.font_header_weight_title),
            subtitle = stringResource(R.string.font_header_weight_subtitle),
        )
        SegmentedControl(
            options = HeaderWeightMode.entries.map { it.localizedLabel() },
            selectedIndex = HeaderWeightMode.entries.indexOf(headerWeightMode),
            onSelect = { AppSettings.setHeaderWeightMode(HeaderWeightMode.entries[it]) },
            modifier = Modifier.padding(start = ROW_INSET, end = ROW_INSET, bottom = 14.dp),
        )
    }

    // 6. Reset to Defaults
    SettingsGroup(topSpacing = 20.dp) {
        SettingsRow(
            icon = Icons.Rounded.RestartAlt,
            title = stringResource(R.string.font_reset),
            subtitle = stringResource(R.string.font_reset_subtitle),
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                AppSettings.resetTypographyDefaults()
            },
        )
    }

    // Device System Font Picker Modal Bottom Sheet
    val activeTarget = devicePickerTarget
    if (activeTarget != null) {
        DeviceSystemFontSheet(
            title = stringResource(
                if (activeTarget == DeviceFontTarget.BODY) {
                    R.string.font_device_system_pick
                } else {
                    R.string.font_header_device_pick
                },
            ),
            families = deviceFamilies,
            loading = scanningDeviceFonts,
            selectedPath = if (activeTarget == DeviceFontTarget.BODY) {
                AppSettings.appCustomFontPath.collectAsStateWithLifecycle().value
            } else {
                AppSettings.headerCustomFontPath.collectAsStateWithLifecycle().value
            },
            onSelect = { fam ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (activeTarget == DeviceFontTarget.BODY) {
                    AppSettings.setAppCustomDeviceFont(fam.primaryPath, fam.displayName)
                } else {
                    AppSettings.setHeaderCustomDeviceFont(fam.primaryPath, fam.displayName)
                }
                devicePickerTarget = null
            },
            onDismiss = { devicePickerTarget = null },
        )
    }
}

@Composable
private fun FontPreviewCard(
    bodyLabel: String,
    headerLabel: String,
    fontScale: Float,
) {
    val percent = (fontScale * 100f).roundToInt()
    val cardShape = RoundedCornerShape(16.dp)
    val rimBrush = remember {
        Brush.linearGradient(
            listOf(
                VibeTokens.PlasmaViolet.copy(alpha = 0.36f),
                VibeTokens.PlasmaMagenta.copy(alpha = 0.22f),
                VibeTokens.NeonViolet.copy(alpha = 0.14f),
            ),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GROUP_INSET)
            .clip(cardShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(0.75.dp, rimBrush, cardShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Badge(stringResource(R.string.font_preview_badge))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = stringResource(R.string.font_preview_headline),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(R.string.font_preview_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "$headerLabel · $bodyLabel · 02:48",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class QuickPairing(
    val titleRes: Int,
    val subtitleRes: Int,
    val body: AppFont,
    val header: HeaderFont,
)

@Composable
private fun QuickFontPairingsRow(
    selectedBody: AppFont,
    selectedHeader: HeaderFont,
    onApply: (AppFont, HeaderFont) -> Unit,
) {
    val pairings = remember {
        listOf(
            QuickPairing(R.string.font_pair_studio, R.string.font_pair_studio_sub, AppFont.GEIST, HeaderFont.ANEK_LATIN_WIDE),
            QuickPairing(R.string.font_pair_soft, R.string.font_pair_soft_sub, AppFont.SATOSHI, HeaderFont.MATCH_BODY),
            QuickPairing(R.string.font_pair_editorial, R.string.font_pair_editorial_sub, AppFont.GEIST, HeaderFont.ANEK_LATIN),
            QuickPairing(R.string.font_pair_classic, R.string.font_pair_classic_sub, AppFont.DEFAULT, HeaderFont.MATCH_BODY),
        )
    }
    Column(Modifier.padding(top = 18.dp)) {
        Text(
            text = stringResource(R.string.font_pairings_header).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = GROUP_INSET + 4.dp, end = GROUP_INSET, bottom = 8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = GROUP_INSET),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            pairings.forEach { pairing ->
                val active = selectedBody == pairing.body && selectedHeader == pairing.header
                val shape = RoundedCornerShape(12.dp)
                Surface(
                    shape = shape,
                    color = if (active) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = BorderStroke(
                        width = if (active) 1.dp else 0.5.dp,
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.clickable { onApply(pairing.body, pairing.header) },
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = stringResource(pairing.titleRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(pairing.subtitleRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontOptionRow(
    title: String,
    subtitle: String,
    previewFamily: FontFamily?,
    selected: Boolean,
    onClick: () -> Unit,
    previewWeight: FontWeight? = null,
    badge: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = ROW_INSET, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.let { base ->
                        base.copy(
                            fontFamily = previewFamily ?: base.fontFamily,
                            fontWeight = previewWeight ?: base.fontWeight,
                        )
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (badge != null) {
                    Spacer(Modifier.width(8.dp))
                    Badge(badge)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Spacer(Modifier.width(12.dp))
            Icon(
                SfIcons.Check,
                contentDescription = stringResource(R.string.selected),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DeviceFontLauncherRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    SettingsRow(
        icon = Icons.Rounded.PhoneAndroid,
        title = title,
        subtitle = subtitle,
        badge = if (selected) stringResource(R.string.selected) else null,
        onClick = onClick,
    )
}

@Composable
private fun SettingsDividerNoIcon() {
    HorizontalDivider(
        modifier = Modifier.padding(start = ROW_INSET),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outline,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceSystemFontSheet(
    title: String,
    families: List<DeviceFontFamily>,
    loading: Boolean,
    selectedPath: String?,
    onSelect: (DeviceFontFamily) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(families, query) {
        val needle = query.trim()
        if (needle.isEmpty()) families
        else families.filter { it.displayName.contains(needle, ignoreCase = true) }
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 320.dp, max = 600.dp)
                .padding(horizontal = GROUP_INSET),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            SearchField(
                query = query,
                onQueryChange = { query = it },
                onSubmit = {},
                placeholder = stringResource(R.string.font_search_device_hint),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            when {
                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.font_device_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        itemsIndexed(filtered, key = { _, f -> f.displayName }) { index, fam ->
                            if (index > 0) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                            val previewFamily = remember(fam) {
                                DeviceSystemFonts.loadComposeFontFamily(fam)
                            }
                            val selected = selectedPath != null && fam.weightPaths.values.any { it == selectedPath }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(fam) }
                                    .padding(horizontal = 6.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = fam.displayName,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = previewFamily),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(R.string.font_device_specimen),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = previewFamily,
                                            fontFeatureSettings = "tnum",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (selected) {
                                    Spacer(Modifier.width(12.dp))
                                    Icon(
                                        SfIcons.Check,
                                        contentDescription = stringResource(R.string.selected),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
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

@Composable
internal fun AppFont.localizedLabel(customName: String? = null): String = when (this) {
    AppFont.DEFAULT -> stringResource(R.string.font_default)
    AppFont.LEGACY -> stringResource(R.string.font_legacy)
    AppFont.GEIST -> stringResource(R.string.font_geist)
    AppFont.SATOSHI -> stringResource(R.string.font_satoshi)
    AppFont.ANEK_LATIN -> stringResource(R.string.font_anek_latin)
    AppFont.SYSTEM_DEFAULT -> stringResource(R.string.font_system_default)
    AppFont.SYSTEM_SERIF -> stringResource(R.string.font_system_serif)
    AppFont.SYSTEM_MONO -> stringResource(R.string.font_system_mono)
    AppFont.DEVICE -> customName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.font_device_custom)
}

@Composable
internal fun AppFont.description(): String = stringResource(
    when (this) {
        AppFont.DEFAULT -> R.string.font_default_subtitle
        AppFont.LEGACY -> R.string.font_legacy_subtitle
        AppFont.GEIST -> R.string.font_geist_subtitle
        AppFont.SATOSHI -> R.string.font_satoshi_subtitle
        AppFont.ANEK_LATIN -> R.string.font_anek_latin_subtitle
        AppFont.SYSTEM_DEFAULT -> R.string.font_system_default_subtitle
        AppFont.SYSTEM_SERIF -> R.string.font_system_serif_subtitle
        AppFont.SYSTEM_MONO -> R.string.font_system_mono_subtitle
        AppFont.DEVICE -> R.string.font_device_subtitle
    },
)

@Composable
internal fun HeaderFont.localizedLabel(customName: String? = null, bodyLabel: String = ""): String = when (this) {
    HeaderFont.MATCH_BODY -> if (bodyLabel.isNotBlank()) {
        stringResource(R.string.font_header_match_value, bodyLabel)
    } else {
        stringResource(R.string.font_header_match)
    }
    HeaderFont.ANEK_LATIN -> stringResource(R.string.font_anek_latin)
    HeaderFont.ANEK_LATIN_WIDE -> stringResource(R.string.font_anek_latin_wide)
    HeaderFont.GEIST -> stringResource(R.string.font_geist)
    HeaderFont.SATOSHI -> stringResource(R.string.font_satoshi)
    HeaderFont.SF_PRO -> stringResource(R.string.font_default)
    HeaderFont.SYSTEM_DEFAULT -> stringResource(R.string.font_system_default)
    HeaderFont.SYSTEM_SERIF -> stringResource(R.string.font_system_serif)
    HeaderFont.SYSTEM_MONO -> stringResource(R.string.font_system_mono)
    HeaderFont.DEVICE -> customName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.font_device_custom)
}

@Composable
internal fun HeaderFont.description(): String = stringResource(
    when (this) {
        HeaderFont.MATCH_BODY -> R.string.font_header_match_subtitle
        HeaderFont.ANEK_LATIN -> R.string.font_anek_latin_header_subtitle
        HeaderFont.ANEK_LATIN_WIDE -> R.string.font_anek_latin_wide_subtitle
        HeaderFont.GEIST -> R.string.font_geist_subtitle
        HeaderFont.SATOSHI -> R.string.font_satoshi_subtitle
        HeaderFont.SF_PRO -> R.string.font_default_subtitle
        HeaderFont.SYSTEM_DEFAULT -> R.string.font_system_default_subtitle
        HeaderFont.SYSTEM_SERIF -> R.string.font_system_serif_subtitle
        HeaderFont.SYSTEM_MONO -> R.string.font_system_mono_subtitle
        HeaderFont.DEVICE -> R.string.font_device_subtitle
    },
)

@Composable
private fun FontTrackingMode.localizedLabel(): String = stringResource(
    when (this) {
        FontTrackingMode.TIGHT -> R.string.font_tracking_tight
        FontTrackingMode.BALANCED -> R.string.font_tracking_balanced
        FontTrackingMode.AIRY -> R.string.font_tracking_airy
    },
)

@Composable
private fun HeaderWeightMode.localizedLabel(): String = stringResource(
    when (this) {
        HeaderWeightMode.LIGHT -> R.string.font_weight_light
        HeaderWeightMode.BALANCED -> R.string.font_weight_balanced
        HeaderWeightMode.PUNCHY -> R.string.font_weight_punchy
    },
)
