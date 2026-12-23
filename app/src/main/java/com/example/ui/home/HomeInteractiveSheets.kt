package com.example.ui.home

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.ArabicFontFamily
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun FavoritesManagerSheetContent(
    favoriteApps: List<DrawerAppItem>,
    allAvailableApps: List<DrawerAppItem>,
    favoriteKeys: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onMoveFavorite: (String, Int) -> Unit,
    onResetDefaults: () -> Unit,
    onClose: () -> Unit,
    titleOverride: String? = null,
    subtitleOverride: String? = null,
    allowEmpty: Boolean = false,
    orderedStripItems: List<QuickStripItem>? = null,
    onAddContacts: ((List<Pair<String, String>>) -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showContactPicker by remember { mutableStateOf(false) }

    val displayStripItems: List<QuickStripItem> = remember(orderedStripItems, favoriteApps) {
        orderedStripItems ?: favoriteApps.map { QuickStripItem.App(it) }
    }
    var selectedReorderKey by remember(displayStripItems) {
        mutableStateOf(displayStripItems.firstOrNull()?.key)
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showContactPicker = true
        }
    }

    val filteredCatalog = remember(allAvailableApps, searchQuery) {
        allAvailableApps.filter {
            searchQuery.isBlank() || it.name.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleOverride ?: stringResource(R.string.favorites_sheet_title),
                    fontFamily = fontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                )
                Text(
                    text = subtitleOverride ?: stringResource(R.string.favorites_sheet_subtitle),
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = theme.textSecondary,
                )
            }
            TextButton(onClick = onResetDefaults) {
                Text(
                    text = stringResource(R.string.favorites_reset_default),
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = theme.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        Text(
            text = stringResource(R.string.favorites_current_label),
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.textSecondary,
        )

        // Single-line horizontal preview & reorder strip
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("favorites_sheet_strip"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) {
            items(displayStripItems, key = { it.key }) { item ->
                val isSelected = selectedReorderKey == item.key
                val tileShape = RoundedCornerShape(theme.tileCornerRadius)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clickable { selectedReorderKey = item.key },
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(tileShape)
                            .background(
                                if (item is QuickStripItem.Contact) {
                                    theme.accent.copy(alpha = 0.16f)
                                } else {
                                    theme.dockTileBg
                                },
                            )
                            .border(
                                width = if (isSelected) 1.6.dp else theme.borderWidth,
                                color = if (isSelected) theme.accent else theme.dockTileBorder,
                                shape = tileShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (item) {
                            is QuickStripItem.App -> AppTileIconView(
                                app = item.app,
                                iconSizeDp = 26.dp,
                                forceWhiteTint = true,
                            )
                            is QuickStripItem.Contact -> QuickContactTileGlyph(
                                name = item.contact.name,
                                badgeSizeDp = 18.dp,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.displayName,
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = if (isSelected) theme.accent else theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Reorder / remove controls for selected shortcut
        val activeSelected = displayStripItems.find { it.key == selectedReorderKey }
        if (activeSelected != null) {
            val rowShape = RoundedCornerShape(theme.innerCornerRadius)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(theme.cardFill)
                    .border(theme.borderWidth, theme.cardBorder, rowShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeSelected.displayName,
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activeSelected is QuickStripItem.Contact) {
                        Text(
                            text = "Direct call \u2022 ${activeSelected.contact.phone}",
                            fontFamily = fontFamily,
                            fontSize = 10.5.sp,
                            color = theme.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = { onMoveFavorite(activeSelected.key, -1) },
                    enabled = displayStripItems.indexOfFirst { it.key == activeSelected.key } > 0,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_move_left),
                        tint = theme.textPrimary,
                    )
                }
                IconButton(
                    onClick = { onMoveFavorite(activeSelected.key, 1) },
                    enabled = displayStripItems.indexOfFirst { it.key == activeSelected.key } < displayStripItems.lastIndex,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_move_right),
                        tint = theme.textPrimary,
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(activeSelected.key) },
                    enabled = allowEmpty || displayStripItems.size > 1,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_remove_favorite),
                        tint = if (allowEmpty || displayStripItems.size > 1) theme.accent else theme.textMuted,
                    )
                }
            }
        }

        if (onAddContacts != null) {
            val contactBtnShape = RoundedCornerShape(theme.innerCornerRadius)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(contactBtnShape)
                    .background(theme.accent.copy(alpha = 0.14f))
                    .border(theme.borderWidth, theme.accent.copy(alpha = 0.65f), contactBtnShape)
                    .clickable {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.READ_CONTACTS,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            showContactPicker = true
                        } else {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("quick_strip_add_contact_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(theme.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = theme.onAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add Contact (Direct Dial)",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                    )
                    Text(
                        text = "Pick one or more contacts for 1-tap direct calling",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_apps_hint),
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    color = theme.textMuted,
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(theme.innerCornerRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = theme.accent,
                unfocusedBorderColor = theme.cardBorder,
                focusedTextColor = theme.textPrimary,
                unfocusedTextColor = theme.textPrimary,
                focusedContainerColor = theme.cardFill,
                unfocusedContainerColor = theme.cardFill,
                cursorColor = theme.accent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("favorites_search_input"),
        )

        Text(
            text = stringResource(R.string.favorites_all_apps_label),
            fontFamily = fontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = theme.textSecondary,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .testTag("favorites_picker_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filteredCatalog, key = { it.key }) { app ->
                val isFav = app.key in favoriteKeys
                val rowShape = RoundedCornerShape(theme.innerCornerRadius)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(if (isFav) theme.accent.copy(alpha = 0.14f) else theme.drawerAppTileBg)
                        .border(
                            width = theme.borderWidth,
                            color = if (isFav) theme.accent else theme.drawerAppTileBorder,
                            shape = rowShape,
                        )
                        .clickable { onToggleFavorite(app.key) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppTileIconView(app = app, iconSizeDp = 24.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.name,
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.category.label,
                            fontFamily = fontFamily,
                            fontSize = 11.sp,
                            color = theme.textSecondary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (isFav) theme.accent else theme.cardFill)
                            .border(1.dp, if (isFav) theme.accent else theme.cardBorder, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = if (isFav) theme.onAccent else theme.textPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.done_label), fontFamily = fontFamily, fontWeight = FontWeight.Bold)
        }
    }

    if (showContactPicker && onAddContacts != null) {
        DeviceContactPickerDialog(
            onDismiss = { showContactPicker = false },
            onSelectMultiple = { picked ->
                onAddContacts(picked.map { it.name to it.phone })
                showContactPicker = false
            },
        )
    }
}

@Composable
internal fun QuickContactTileGlyph(
    name: String,
    badgeSizeDp: androidx.compose.ui.unit.Dp = 17.dp,
    fontSizeSp: Float = 16f,
    paddingDp: androidx.compose.ui.unit.Dp = 5.dp,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingDp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = contactInitials(name),
            fontFamily = fontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.ExtraBold,
            color = theme.accent,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(badgeSizeDp)
                .clip(CircleShape)
                .background(theme.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = null,
                tint = theme.onAccent,
                modifier = Modifier.size(badgeSizeDp * 0.62f),
            )
        }
    }
}

@Composable
fun WeatherDetailSheetContent(
    state: LauncherUiState,
    onRefresh: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSelectCity: (WeatherCityOption) -> Unit,
    onSearchCities: suspend (String) -> Result<List<WeatherCityOption>>,
    onClose: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<WeatherCityOption>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onUseDeviceLocation()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.weatherCity} \u2022 ${state.temperature}",
                    fontFamily = fontFamily,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                )
                val compassSuffix = if (state.hasCompassSensor) {
                    " \u2022 Compass ${state.compassHeadingText}"
                } else {
                    ""
                }
                Text(
                    text = "${state.weatherCondition} \u2022 ${state.highLowText} \u2022 Wind ${state.windText}$compassSuffix",
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    color = theme.textSecondary,
                )
                if (state.weatherLastUpdated.isNotEmpty()) {
                    Text(
                        text = "Updated ${state.weatherLastUpdated}",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.accent,
                    )
                }
            }
            IconButton(onClick = onRefresh) {
                if (state.isWeatherLoading) {
                    CircularProgressIndicator(
                        color = theme.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.weather_refresh),
                        tint = theme.accent,
                    )
                }
            }
        }

        OutlinedButton(
            onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    onUseDeviceLocation()
                } else {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("use_device_location_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.use_device_location),
                fontFamily = fontFamily,
                color = theme.accent,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.weather_search_city_hint),
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        color = theme.textMuted,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(theme.innerCornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    focusedContainerColor = theme.cardFill,
                    unfocusedContainerColor = theme.cardFill,
                ),
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    if (query.trim().length >= 2) {
                        isSearching = true
                        scope.launch {
                            onSearchCities(query).onSuccess { searchResults = it }
                            isSearching = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.height(52.dp),
            ) {
                if (isSearching) {
                    CircularProgressIndicator(color = theme.onAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text("Find", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
                }
            }
        }

        val listToShow = if (searchResults.isNotEmpty()) searchResults else presetWeatherCities()
        listToShow.forEach { city ->
            val selected = city.name.equals(state.weatherCity, ignoreCase = true)
            val rowShape = RoundedCornerShape(theme.innerCornerRadius)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(if (selected) theme.accent.copy(alpha = 0.14f) else theme.cardFill)
                    .border(
                        theme.borderWidth,
                        if (selected) theme.accent else theme.cardBorder,
                        rowShape,
                    )
                    .clickable { onSelectCity(city) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = city.name,
                        fontFamily = fontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textPrimary,
                    )
                    if (city.region.isNotEmpty()) {
                        Text(
                            text = city.region,
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            color = theme.textSecondary,
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = theme.accent,
                    )
                }
            }
        }

        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.done_label), fontFamily = fontFamily, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DayScheduleSheetContent(
    state: LauncherUiState,
    onSaveSchedule: (Int, Int, Int, Boolean) -> Unit,
    onSaveWorkSchedule: (Int, Int) -> Unit = { _, _ -> },
    onOpenSystemAlarms: () -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var startHour by remember(state.dayStartHour) { mutableIntStateOf(state.dayStartHour) }
    var lengthHours by remember(state.dayLengthHours) { mutableIntStateOf(state.dayLengthHours) }
    var workStartHour by remember(state.workStartHour) { mutableIntStateOf(state.workStartHour) }
    var workLengthHours by remember(state.workLengthHours) { mutableIntStateOf(state.workLengthHours) }
    var use24h by remember(state.use24HourClock) { mutableStateOf(state.use24HourClock) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .padding(bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.day_schedule_title),
            fontFamily = fontFamily,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Text(
            text = "Current progress: ${state.dayDurationText} (${state.dayProgressPercent}%) \u2022 ${lengthHours} blocks",
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            color = theme.accent,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Wake Start: ${String.format(Locale.getDefault(), "%02d:00", startHour)}",
                fontFamily = fontFamily,
                fontSize = 14.sp,
                color = theme.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { startHour = (startHour - 1).coerceIn(3, 12) }) {
                    Text("-1h", fontFamily = fontFamily, color = theme.textPrimary)
                }
                OutlinedButton(onClick = { startHour = (startHour + 1).coerceIn(3, 12) }) {
                    Text("+1h", fontFamily = fontFamily, color = theme.textPrimary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Day Window (${lengthHours} blocks)",
                fontFamily = fontFamily,
                fontSize = 14.sp,
                color = theme.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(12, 14, 16, 18).forEach { hrs ->
                    val active = lengthHours == hrs
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (active) theme.accent else theme.cardFill)
                            .border(1.dp, if (active) theme.accent else theme.cardBorder, RoundedCornerShape(50))
                            .clickable { lengthHours = hrs }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = "${hrs}h",
                            fontFamily = fontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) theme.onAccent else theme.textPrimary,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "24-Hour Clock Format",
                fontFamily = fontFamily,
                fontSize = 14.sp,
                color = theme.textPrimary,
            )
            Switch(
                checked = use24h,
                onCheckedChange = { use24h = it },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = theme.onAccent,
                    checkedTrackColor = theme.accent,
                ),
            )
        }

        val workEndHour = (workStartHour + workLengthHours) % 24
        val workStartLabel = formatScheduledTime(formatTimeHHmm(workStartHour, 0), use24h)
        val workEndLabel = formatScheduledTime(formatTimeHHmm(workEndHour, 0), use24h)
        Text(
            text = "Work Progress: $workStartLabel \u2013 $workEndLabel ($workLengthHours blocks)",
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            color = theme.accent,
            fontWeight = FontWeight.SemiBold,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Work Start: $workStartLabel",
                fontFamily = fontFamily,
                fontSize = 14.sp,
                color = theme.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { workStartHour = (workStartHour + 23) % 24 }) {
                    Text("-1h", fontFamily = fontFamily, color = theme.textPrimary)
                }
                OutlinedButton(onClick = { workStartHour = (workStartHour + 1) % 24 }) {
                    Text("+1h", fontFamily = fontFamily, color = theme.textPrimary)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(6, 8, 9, 10, 12).forEach { hrs ->
                val active = workLengthHours == hrs
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) theme.accent else theme.cardFill)
                        .border(1.dp, if (active) theme.accent else theme.cardBorder, RoundedCornerShape(50))
                        .clickable { workLengthHours = hrs }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "${hrs}h",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) theme.onAccent else theme.textPrimary,
                    )
                }
            }
        }

        Text(
            text = "System Alarm: ${state.nextAlarmText}",
            fontFamily = fontFamily,
            fontSize = 13.5.sp,
            color = theme.textSecondary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onOpenSystemAlarms,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.open_system_alarms), fontFamily = fontFamily, color = theme.textPrimary, maxLines = 1)
            }
            Button(
                onClick = {
                    onSaveSchedule(startHour, 0, lengthHours, use24h)
                    onSaveWorkSchedule(workStartHour, workLengthHours)
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.weight(1f),
            ) {
                Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ZikrDetailSheetContent(
    state: LauncherUiState,
    onSelectTasbeeh: (String) -> Unit,
    onIncrementTasbeeh: (String) -> Unit = {},
    onUpdateTarget: (Int) -> Unit,
    onAddCustomTasbeeh: (String, Int) -> Unit,
    onResetCount: () -> Unit,
    onResetAllTime: (String) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TasbeehCategory.ALL) }
    var customPhrase by remember { mutableStateOf("") }
    var customTargetInput by remember(state.zikrTarget) { mutableStateOf(state.zikrTarget.toString()) }
    var confirmResetAllTime by remember(state.zikrId) { mutableStateOf(false) }

    val catalog = remember(state.tasbeehMemories) {
        buildTasbeehCatalog(state.tasbeehMemories)
    }
    val hasCustomEntries = remember(catalog) { catalog.any { it.isCustom } }
    val categories = remember(hasCustomEntries) {
        TasbeehCategory.entries.filter { it != TasbeehCategory.CUSTOM || hasCustomEntries }
    }
    val filteredItems = remember(catalog, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        val qPlain = stripArabicDiacritics(q)
        catalog.filter { item ->
            val catMatch = when (selectedCategory) {
                TasbeehCategory.ALL -> true
                TasbeehCategory.SAVED -> item.allTimeCount > 0 || item.currentCount > 0
                else -> item.category == selectedCategory
            }
            val queryMatch = q.isEmpty() ||
                item.arabic.contains(q, ignoreCase = true) ||
                stripArabicDiacritics(item.arabic).contains(qPlain, ignoreCase = true) ||
                item.transliteration.contains(q, ignoreCase = true) ||
                item.meaning.contains(q, ignoreCase = true)
            catMatch && queryMatch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.zikr_sheet_title),
                    fontFamily = fontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.textPrimary,
                )
                Text(
                    text = "#${state.zikrIndexNumber}/${state.zikrTotalItems} \u2022 ${state.zikrTransliteration.ifBlank { state.zikrArabic }}",
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = theme.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onResetCount) {
                    Text(
                        text = stringResource(R.string.zikr_reset),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        color = theme.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Memory summary tiles for the active Tasbeeh + overall lifetime
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TasbeehStatPill(
                label = "Cycle",
                value = "${state.zikrCount} / ${state.zikrTarget}",
                modifier = Modifier.weight(1f),
            )
            TasbeehStatPill(
                label = "This All-Time",
                value = state.zikrAllTimeCount.toString(),
                modifier = Modifier.weight(1f),
            )
            TasbeehStatPill(
                label = stringResource(R.string.zikr_lifetime_label),
                value = state.zikrLifetimeCount.toString(),
                modifier = Modifier.weight(1f),
            )
        }

        if (state.zikrAllTimeCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!confirmResetAllTime) {
                    Text(
                        text = "Clear this Tasbeeh's all-time memory",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.textMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmResetAllTime = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                } else {
                    Text(
                        text = "Confirm clear all-time?",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.pendingText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        text = "Yes",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.onAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(theme.pendingText)
                            .clickable {
                                confirmResetAllTime = false
                                onResetAllTime(state.zikrId)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "No",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { confirmResetAllTime = false }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Quick target presets (preserves existing count & memory)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(33, 99, 100, 1000).forEach { target ->
                val active = state.zikrTarget == target
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(if (active) theme.accent else theme.cardFill)
                        .border(1.dp, if (active) theme.accent else theme.cardBorder, RoundedCornerShape(50))
                        .clickable {
                            customTargetInput = target.toString()
                            onUpdateTarget(target)
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$target",
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) theme.onAccent else theme.textPrimary,
                    )
                }
            }
        }

        // Search bar across all 99 Tasbeehs
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(
                    text = "Search 99 Tasbeehs (Arabic, English, meaning)...",
                    fontFamily = fontFamily,
                    fontSize = 12.5.sp,
                    color = theme.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = theme.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(theme.innerCornerRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = theme.accent,
                unfocusedBorderColor = theme.cardBorder,
                focusedTextColor = theme.textPrimary,
                unfocusedTextColor = theme.textPrimary,
                focusedContainerColor = theme.cardFill,
                unfocusedContainerColor = theme.cardFill,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tasbeeh_search_input"),
        )

        // Category Filter Pills
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(categories, key = { it.name }) { cat ->
                val active = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) theme.accent else theme.cardFill)
                        .border(1.dp, if (active) theme.accent else theme.cardBorder, RoundedCornerShape(50))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = cat.label,
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) theme.onAccent else theme.textPrimary,
                    )
                }
            }
        }

        // Scrollable 99 Tasbeeh selector list
        val listShape = RoundedCornerShape(theme.innerCornerRadius)
        if (filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(listShape)
                    .background(theme.cardFill)
                    .border(theme.borderWidth, theme.cardBorder, listShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (selectedCategory == TasbeehCategory.SAVED) {
                        "Tap any Tasbeeh on Home to start building your saved counts"
                    } else {
                        "No Tasbeeh matches \"$searchQuery\""
                    },
                    fontFamily = fontFamily,
                    fontSize = 13.sp,
                    color = theme.textMuted,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Text(
                text = "Tap any Tasbeeh to count here \u2022 Tap \u2713 to select for Home",
                fontFamily = fontFamily,
                fontSize = 11.sp,
                color = theme.textMuted,
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
                    .testTag("tasbeeh_99_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val selected = item.id == state.zikrId
                    val rowShape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape)
                            .background(if (selected) theme.accent.copy(alpha = 0.14f) else theme.cardFill)
                            .border(
                                theme.borderWidth,
                                if (selected) theme.accent else theme.cardBorder,
                                rowShape,
                            )
                            .clickable {
                                if (state.hapticFeedbackEnabled) {
                                    val type = if (item.currentCount + 1 >= item.target) {
                                        HapticFeedbackType.LongPress
                                    } else {
                                        HapticFeedbackType.TextHandleMove
                                    }
                                    haptic.performHapticFeedback(type)
                                }
                                onIncrementTasbeeh(item.id)
                            }
                            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                            .testTag("tasbeeh_row_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (selected) theme.accent else theme.datePillFill),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = item.indexNumber.toString(),
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) theme.onAccent else theme.textSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            val plainLen = stripArabicDiacritics(item.arabic).length
                            val listTitleSize = when {
                                plainLen <= 24 -> 18.sp
                                plainLen <= 44 -> 16.sp
                                else -> 14.5.sp
                            }
                            Text(
                                text = item.arabic,
                                fontFamily = ArabicFontFamily,
                                fontSize = listTitleSize,
                                lineHeight = (listTitleSize.value * 1.48f).sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary,
                            )
                            if (item.transliteration.isNotBlank()) {
                                Text(
                                    text = item.transliteration,
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) theme.accent else theme.textSecondary,
                                )
                            }
                            if (item.meaning.isNotBlank()) {
                                Text(
                                    text = item.meaning,
                                    fontFamily = fontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = theme.textMuted,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Text(
                                    text = "${item.currentCount}/${item.target}",
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected || item.currentCount > 0) theme.accent else theme.textPrimary,
                                    modifier = Modifier.testTag("tasbeeh_count_${item.id}"),
                                )
                                if (item.allTimeCount > 0) {
                                    Text(
                                        text = "All ${item.allTimeCount}",
                                        fontFamily = fontFamily,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = theme.textSecondary,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        // Dedicated tick button to select this Tasbeeh for Home
                        IconButton(
                            onClick = {
                                if (state.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectTasbeeh(item.id)
                                onClose()
                            },
                            modifier = Modifier
                                .semantics {
                                    contentDescription = if (selected) {
                                        "Selected Tasbeeh"
                                    } else {
                                        "Select ${item.transliteration.ifBlank { item.arabic }}"
                                    }
                                }
                                .testTag("tasbeeh_select_${item.id}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) theme.accent else theme.datePillFill)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) theme.accent else theme.cardBorder,
                                        shape = CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (selected) theme.onAccent else theme.textSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Tasbeeh & Custom Target Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = customPhrase,
                onValueChange = { customPhrase = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.zikr_custom_hint),
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        color = theme.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(theme.innerCornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    focusedContainerColor = theme.cardFill,
                    unfocusedContainerColor = theme.cardFill,
                ),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = customTargetInput,
                onValueChange = { raw ->
                    customTargetInput = raw.filter { it.isDigit() }.take(4)
                },
                placeholder = {
                    Text("33", fontFamily = fontFamily, fontSize = 12.5.sp, color = theme.textMuted)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(theme.innerCornerRadius),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder,
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    focusedContainerColor = theme.cardFill,
                    unfocusedContainerColor = theme.cardFill,
                ),
                modifier = Modifier.width(72.dp),
            )
            Button(
                onClick = {
                    val parsedTarget = (customTargetInput.toIntOrNull() ?: state.zikrTarget).coerceIn(1, 10000)
                    if (customPhrase.isNotBlank()) {
                        onAddCustomTasbeeh(customPhrase, parsedTarget)
                        customPhrase = ""
                    } else {
                        onUpdateTarget(parsedTarget)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.height(50.dp),
            ) {
                Text("Set", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        }

        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(R.string.done_label), fontFamily = fontFamily, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TasbeehStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(theme.cardFill)
            .border(theme.borderWidth, theme.cardBorder, shape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 10.5.sp,
            color = theme.textSecondary,
            maxLines = 1,
        )
        Text(
            text = value,
            fontFamily = fontFamily,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = theme.accent,
            maxLines = 1,
        )
    }
}
