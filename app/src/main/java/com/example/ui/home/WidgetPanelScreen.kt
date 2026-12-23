package com.example.ui.home

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.apps.InstalledAppsLoader
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.launch

@Composable
fun WidgetPanelScreen(
    state: LauncherUiState,
    onBackToHome: () -> Unit,
    onAddQuickDialContact: (name: String, phone: String, label: String) -> Unit,
    onUpdateQuickDialContact: (id: Int, name: String, phone: String, label: String) -> Unit,
    onDeleteQuickDialContact: (id: Int) -> Unit,
    onMoveQuickDialContact: (id: Int, direction: Int) -> Unit,
    onAddQuickLink: (title: String, url: String) -> Unit,
    onUpdateQuickLink: (id: Int, title: String, url: String) -> Unit,
    onDeleteQuickLink: (id: Int) -> Unit,
    onSaveNote: (String) -> Unit,
    onToggleSection: (WidgetPanelSection) -> Unit,
    onMoveSection: (WidgetPanelSection, Int) -> Unit,
    onResetSections: () -> Unit,
    onManagePinnedApps: () -> Unit,
    onAppLaunch: (String) -> Unit,
    onOpenLauncherSettings: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddDialDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<QuickDialContact?>(null) }
    var actionSheetContact by remember { mutableStateOf<QuickDialContact?>(null) }

    var showAddLinkDialog by remember { mutableStateOf(false) }
    var editingLink by remember { mutableStateOf<QuickLinkItem?>(null) }
    var actionSheetLink by remember { mutableStateOf<QuickLinkItem?>(null) }

    var showNoteEditor by remember { mutableStateOf(false) }
    var showCustomizeSheet by remember { mutableStateOf(false) }

    val quickStripItems = remember(state.quickAppKeys, state.dockCatalogApps, state.drawerApps, state.quickDialContacts) {
        resolveQuickStripItems(
            keys = state.quickAppKeys,
            allApps = state.dockCatalogApps + state.drawerApps,
            contacts = state.quickDialContacts,
        )
    }

    var pendingDirectCallPhone by remember { mutableStateOf<String?>(null) }
    val callPhonePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val num = pendingDirectCallPhone
        pendingDirectCallPhone = null
        if (!num.isNullOrBlank()) {
            val ok = placeDirectCall(context, num, forceDialerFallback = !granted)
            if (!ok) {
                scope.launch { snackbarHostState.showSnackbar("No phone app found") }
            }
        }
    }

    val directCallNumber: (String) -> Unit = { rawPhone ->
        val clean = sanitizePhoneNumber(rawPhone)
        if (clean.isNotEmpty()) {
            if (state.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                val ok = placeDirectCall(context, clean, forceDialerFallback = false)
                if (!ok) {
                    scope.launch { snackbarHostState.showSnackbar("No phone app found") }
                }
            } else {
                pendingDirectCallPhone = clean
                callPhonePermissionLauncher.launch(Manifest.permission.CALL_PHONE)
            }
        }
    }

    val dialNumber: (String) -> Unit = { rawPhone ->
        val clean = rawPhone.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (clean.isNotEmpty()) {
            if (state.hapticFeedbackEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            val opened = startWidgetIntentSafe(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
            if (!opened) {
                scope.launch { snackbarHostState.showSnackbar("No phone app found") }
            }
        }
    }

    val smsNumber: (String) -> Unit = { rawPhone ->
        val clean = rawPhone.filter { it.isDigit() || it == '+' }
        if (clean.isNotEmpty()) {
            val opened = startWidgetIntentSafe(context, Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")))
            if (!opened) {
                scope.launch { snackbarHostState.showSnackbar("No messaging app found") }
            }
        }
    }

    val whatsAppNumber: (String) -> Unit = { rawPhone ->
        val digitsOnly = rawPhone.filter { it.isDigit() }
        if (digitsOnly.isNotEmpty()) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digitsOnly"))
            val opened = startWidgetIntentSafe(context, intent)
            if (!opened) {
                scope.launch { snackbarHostState.showSnackbar("Could not open WhatsApp link") }
            }
        }
    }

    val openLink: (QuickLinkItem) -> Unit = { link ->
        if (state.hapticFeedbackEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        val opened = startWidgetIntentSafe(context, Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
        if (!opened) {
            scope.launch { snackbarHostState.showSnackbar("Could not open link") }
        }
    }

    val bgBrush = remember(theme.screenBgTop, theme.screenBgMid, theme.screenBgBottom) {
        Brush.verticalGradient(listOf(theme.screenBgTop, theme.screenBgMid, theme.screenBgBottom))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBackToHome,
                    modifier = Modifier.testTag("widget_panel_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_widget_panel_back),
                        tint = theme.textPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.widget_panel_title),
                        fontFamily = fontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = theme.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.widget_panel_subtitle),
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(
                    onClick = { showAddDialDialog = true },
                    modifier = Modifier.testTag("widget_panel_header_add_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_widget_panel_add),
                        tint = theme.accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(
                    onClick = { showCustomizeSheet = true },
                    modifier = Modifier.testTag("widget_panel_customize_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_widget_panel_customize),
                        tint = theme.textSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Scrollable modular widgets
            val sections = state.enabledWidgetPanelSections
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sections.isEmpty()) {
                    WidgetPanelCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "No widgets enabled",
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary,
                            )
                            Text(
                                text = "Tap the gear icon above to enable Quick Dialer, Notes, Links, and Shortcuts.",
                                fontFamily = fontFamily,
                                fontSize = 12.sp,
                                color = theme.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                                    .background(theme.accent)
                                    .clickable { showCustomizeSheet = true }
                                    .padding(horizontal = 18.dp, vertical = 12.dp)
                                    .testTag("widget_panel_empty_customize"),
                            ) {
                                Text(
                                    text = "Customize Panel",
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.onAccent,
                                )
                            }
                        }
                    }
                } else {
                    sections.forEach { section ->
                        when (section) {
                            WidgetPanelSection.QUICK_DIALER -> QuickDialerSectionCard(
                                contacts = state.quickDialContacts,
                                onCallContact = { dialNumber(it.phone) },
                                onLongClickContact = { contact ->
                                    if (state.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    actionSheetContact = contact
                                },
                                onAddClick = { showAddDialDialog = true },
                            )

                            WidgetPanelSection.QUICK_LINKS -> QuickLinksSectionCard(
                                links = state.quickLinks,
                                onOpenLink = openLink,
                                onLongClickLink = { link ->
                                    if (state.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    actionSheetLink = link
                                },
                                onAddClick = { showAddLinkDialog = true },
                            )

                            WidgetPanelSection.QUICK_NOTE -> QuickNoteSectionCard(
                                noteText = state.widgetPanelNote,
                                onEditClick = { showNoteEditor = true },
                                onCopyClick = {
                                    if (state.widgetPanelNote.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Quick Note", state.widgetPanelNote))
                                        scope.launch { snackbarHostState.showSnackbar("Note copied") }
                                    }
                                },
                            )

                            WidgetPanelSection.QUICK_APPS -> PinnedAppsSectionCard(
                                stripItems = quickStripItems,
                                onContactClick = { contact -> directCallNumber(contact.phone) },
                                onAppClick = { app ->
                                    if (state.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    val launched = InstalledAppsLoader.launchApp(context, app)
                                    if (launched) {
                                        onAppLaunch(app.key)
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.app_not_installed_msg, app.name),
                                            )
                                        }
                                    }
                                },
                                onManageClick = onManagePinnedApps,
                            )

                            WidgetPanelSection.SYSTEM_ACTIONS -> SystemShortcutsSectionCard(
                                onOpenDialer = {
                                    startWidgetIntentSafe(context, Intent(Intent.ACTION_DIAL))
                                },
                                onOpenMessages = {
                                    startWidgetIntentSafe(
                                        context,
                                        Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
                                    )
                                },
                                onOpenCamera = {
                                    startWidgetIntentSafe(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
                                },
                                onOpenAlarms = {
                                    startWidgetIntentSafe(context, Intent(AlarmClock.ACTION_SHOW_ALARMS))
                                },
                                onOpenDeviceSettings = {
                                    startWidgetIntentSafe(context, Intent(Settings.ACTION_SETTINGS))
                                },
                                onOpenMdSettings = onOpenLauncherSettings,
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (showAddDialDialog || editingContact != null) {
        QuickDialEditorDialog(
            initialContact = editingContact,
            onDismiss = {
                showAddDialDialog = false
                editingContact = null
            },
            onSave = { name, phone, label ->
                val target = editingContact
                if (target == null) {
                    onAddQuickDialContact(name, phone, label)
                } else {
                    onUpdateQuickDialContact(target.id, name, phone, label)
                }
                showAddDialDialog = false
                editingContact = null
            },
        )
    }

    actionSheetContact?.let { contact ->
        val index = state.quickDialContacts.indexOfFirst { it.id == contact.id }
        val isWhatsAppInstalled = remember(context) {
            runCatching { context.packageManager.getLaunchIntentForPackage("com.whatsapp") != null }.getOrDefault(false)
        }
        QuickDialActionSheet(
            contact = contact,
            canMoveLeft = index > 0,
            canMoveRight = index in 0 until state.quickDialContacts.lastIndex,
            showWhatsApp = isWhatsAppInstalled,
            onDismiss = { actionSheetContact = null },
            onCall = {
                actionSheetContact = null
                dialNumber(contact.phone)
            },
            onMessage = {
                actionSheetContact = null
                smsNumber(contact.phone)
            },
            onWhatsApp = {
                actionSheetContact = null
                whatsAppNumber(contact.phone)
            },
            onEdit = {
                actionSheetContact = null
                editingContact = contact
            },
            onMoveLeft = {
                onMoveQuickDialContact(contact.id, -1)
                actionSheetContact = null
            },
            onMoveRight = {
                onMoveQuickDialContact(contact.id, 1)
                actionSheetContact = null
            },
            onDelete = {
                onDeleteQuickDialContact(contact.id)
                actionSheetContact = null
            },
        )
    }

    if (showAddLinkDialog || editingLink != null) {
        QuickLinkEditorDialog(
            initialLink = editingLink,
            onDismiss = {
                showAddLinkDialog = false
                editingLink = null
            },
            onSave = { title, url ->
                val target = editingLink
                if (target == null) {
                    onAddQuickLink(title, url)
                } else {
                    onUpdateQuickLink(target.id, title, url)
                }
                showAddLinkDialog = false
                editingLink = null
            },
        )
    }

    actionSheetLink?.let { link ->
        QuickLinkActionSheet(
            link = link,
            onDismiss = { actionSheetLink = null },
            onOpen = {
                actionSheetLink = null
                openLink(link)
            },
            onEdit = {
                actionSheetLink = null
                editingLink = link
            },
            onDelete = {
                onDeleteQuickLink(link.id)
                actionSheetLink = null
            },
        )
    }

    if (showNoteEditor) {
        QuickNoteEditorDialog(
            initialNote = state.widgetPanelNote,
            onDismiss = { showNoteEditor = false },
            onSave = { updated ->
                onSaveNote(updated)
                showNoteEditor = false
            },
        )
    }

    if (showCustomizeSheet) {
        WidgetPanelCustomizeSheet(
            enabledSections = state.enabledWidgetPanelSections,
            onToggleSection = onToggleSection,
            onMoveSection = onMoveSection,
            onReset = onResetSections,
            onDismiss = { showCustomizeSheet = false },
        )
    }
}

@Composable
private fun WidgetPanelCard(
    content: @Composable () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val shape = RoundedCornerShape(theme.cardCornerRadius)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.cardFill)
            .border(theme.borderWidth, theme.cardBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickDialerSectionCard(
    contacts: List<QuickDialContact>,
    onCallContact: (QuickDialContact) -> Unit,
    onLongClickContact: (QuickDialContact) -> Unit,
    onAddClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    WidgetPanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Phone,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.widget_quick_dialer),
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (contacts.isNotEmpty()) {
                Text(
                    text = "${contacts.size}",
                    fontFamily = fontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(theme.accent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("quick_dial_add_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.widget_add_contact),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
            }
        }

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .background(theme.dockTileBg)
                    .border(1.dp, theme.cardBorder.copy(alpha = 0.45f), RoundedCornerShape(theme.innerCornerRadius))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 14.dp, vertical = 18.dp)
                    .testTag("quick_dial_empty_cta"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Add quick dial numbers",
                        fontFamily = fontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textPrimary,
                    )
                    Text(
                        text = "Tap to type a number or pick from contacts",
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 460.dp -> 4
                    else -> 3
                }
                val totalSlots = contacts.size + 1 // +1 for Add tile
                val rows = (totalSlots + columns - 1) / columns

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (c in 0 until columns) {
                                val slot = r * columns + c
                                when {
                                    slot < contacts.size -> {
                                        val contact = contacts[slot]
                                        val tileShape = RoundedCornerShape(theme.tileCornerRadius)
                                        val initials = remember(contact.name) { buildInitials(contact.name) }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(tileShape)
                                                .background(theme.dockTileBg)
                                                .border(0.8.dp, theme.cardBorder.copy(alpha = 0.5f), tileShape)
                                                .combinedClickable(
                                                    onClick = { onCallContact(contact) },
                                                    onLongClick = { onLongClickContact(contact) },
                                                )
                                                .semantics {
                                                    contentDescription = "Call ${contact.name}"
                                                }
                                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                                .testTag("quick_dial_tile_${contact.id}"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.accent.copy(alpha = 0.16f))
                                                    .border(1.dp, theme.accent.copy(alpha = 0.45f), CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = initials,
                                                    fontFamily = fontFamily,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = theme.accent,
                                                )
                                            }
                                            Text(
                                                text = contact.name,
                                                fontFamily = fontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = theme.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                            Text(
                                                text = contact.label.ifBlank { contact.phone },
                                                fontFamily = fontFamily,
                                                fontSize = 9.5.sp,
                                                color = theme.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }

                                    slot == contacts.size -> {
                                        val tileShape = RoundedCornerShape(theme.tileCornerRadius)
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(tileShape)
                                                .background(theme.dockTileBg.copy(alpha = 0.5f))
                                                .border(0.9.dp, theme.accent.copy(alpha = 0.4f), tileShape)
                                                .clickable(onClick = onAddClick)
                                                .padding(horizontal = 6.dp, vertical = 10.dp)
                                                .testTag("quick_dial_grid_add_tile"),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(theme.accent.copy(alpha = 0.1f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Add quick dial number",
                                                    tint = theme.accent,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Text(
                                                text = "Add",
                                                fontFamily = fontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = theme.accent,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = "Number",
                                                fontFamily = fontFamily,
                                                fontSize = 9.5.sp,
                                                color = theme.textMuted,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    else -> Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = "Tap to dial • Long-press to message, edit, or reorder",
                fontFamily = fontFamily,
                fontSize = 10.sp,
                color = theme.textMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickLinksSectionCard(
    links: List<QuickLinkItem>,
    onOpenLink: (QuickLinkItem) -> Unit,
    onLongClickLink: (QuickLinkItem) -> Unit,
    onAddClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    WidgetPanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.widget_quick_links),
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .clickable(onClick = onAddClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("quick_link_add_button"),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = theme.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.widget_add_contact),
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
            }
        }

        if (links.isEmpty()) {
            Text(
                text = "Save favorite websites, portals, or tracking links for one-tap access.",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                color = theme.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .background(theme.dockTileBg)
                    .clickable(onClick = onAddClick)
                    .padding(12.dp),
            )
        } else {
            val rows = links.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { link ->
                            val chipShape = RoundedCornerShape(theme.innerCornerRadius)
                            val host = remember(link.url) {
                                runCatching { Uri.parse(link.url).host?.removePrefix("www.") ?: link.url }
                                    .getOrDefault(link.url)
                            }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(chipShape)
                                    .background(theme.dockTileBg)
                                    .border(0.8.dp, theme.cardBorder.copy(alpha = 0.45f), chipShape)
                                    .combinedClickable(
                                        onClick = { onOpenLink(link) },
                                        onLongClick = { onLongClickLink(link) },
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("quick_link_tile_${link.id}"),
                            ) {
                                Text(
                                    text = link.title,
                                    fontFamily = fontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = theme.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = host,
                                    fontFamily = fontFamily,
                                    fontSize = 10.sp,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickNoteSectionCard(
    noteText: String,
    onEditClick: () -> Unit,
    onCopyClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    WidgetPanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.widget_quick_note),
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            if (noteText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(theme.innerCornerRadius))
                        .clickable(onClick = onCopyClick)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("widget_note_copy_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Copy",
                        fontFamily = fontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.textSecondary,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .clickable(onClick = onEditClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("widget_note_edit_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (noteText.isBlank()) "Write" else "Edit",
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(theme.innerCornerRadius))
                .background(theme.dockTileBg)
                .border(0.8.dp, theme.cardBorder.copy(alpha = 0.45f), RoundedCornerShape(theme.innerCornerRadius))
                .clickable(onClick = onEditClick)
                .padding(12.dp)
                .testTag("widget_note_card"),
        ) {
            Text(
                text = noteText.ifBlank { stringResource(R.string.widget_note_placeholder) },
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = if (noteText.isBlank()) theme.textMuted else theme.textPrimary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PinnedAppsSectionCard(
    stripItems: List<QuickStripItem>,
    onAppClick: (DrawerAppItem) -> Unit,
    onContactClick: (QuickDialContact) -> Unit,
    onManageClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    WidgetPanelCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.widget_pinned_apps),
                fontFamily = fontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .clickable(onClick = onManageClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("widget_apps_manage_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Manage",
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                )
            }
        }

        if (stripItems.isEmpty()) {
            Text(
                text = "Tap Manage to pin apps or direct-dial contacts here.",
                fontFamily = fontFamily,
                fontSize = 11.5.sp,
                color = theme.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                    .background(theme.dockTileBg)
                    .clickable(onClick = onManageClick)
                    .padding(12.dp),
            )
        } else {
            val rows = stripItems.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            val tileShape = RoundedCornerShape(theme.tileCornerRadius)
                            when (item) {
                                is QuickStripItem.App -> {
                                    val app = item.app
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(tileShape)
                                            .background(theme.dockTileBg)
                                            .border(0.8.dp, theme.cardBorder.copy(alpha = 0.45f), tileShape)
                                            .clickable { onAppClick(app) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("widget_app_${app.key}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        AppTileIconView(
                                            app = app,
                                            iconSizeDp = 28.dp,
                                            preferRealIcon = true,
                                        )
                                        Text(
                                            text = app.name,
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = theme.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                is QuickStripItem.Contact -> {
                                    val contact = item.contact
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(tileShape)
                                            .background(theme.accent.copy(alpha = 0.14f))
                                            .border(0.9.dp, theme.accent.copy(alpha = 0.50f), tileShape)
                                            .clickable { onContactClick(contact) }
                                            .padding(vertical = 8.dp, horizontal = 4.dp)
                                            .testTag("widget_contact_${contact.id}"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.size(32.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            QuickContactTileGlyph(
                                                name = contact.name,
                                                badgeSizeDp = 13.dp,
                                                fontSizeSp = 12f,
                                                paddingDp = 0.dp,
                                            )
                                        }
                                        Text(
                                            text = contact.name,
                                            fontFamily = fontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = theme.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        repeat(4 - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemShortcutsSectionCard(
    onOpenDialer: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenAlarms: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onOpenMdSettings: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    val items = listOf(
        Triple("Dialer", "widget_shortcut_dialer", onOpenDialer) to Icons.Rounded.Phone,
        Triple("Messages", "widget_shortcut_messages", onOpenMessages) to Icons.Rounded.Send,
        Triple("Camera", "widget_shortcut_camera", onOpenCamera) to null,
        Triple("Alarms", "widget_shortcut_alarms", onOpenAlarms) to null,
        Triple("Settings", "widget_shortcut_settings", onOpenDeviceSettings) to Icons.Rounded.Settings,
        Triple("MD Home", "widget_shortcut_md_settings", onOpenMdSettings) to Icons.Rounded.Settings,
    )

    WidgetPanelCard {
        Text(
            text = stringResource(R.string.widget_system_actions),
            fontFamily = fontFamily,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = theme.textPrimary,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(3).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (meta, icon) ->
                        val (label, tag, action) = meta
                        val chipShape = RoundedCornerShape(theme.innerCornerRadius)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(chipShape)
                                .background(theme.dockTileBg)
                                .border(0.8.dp, theme.cardBorder.copy(alpha = 0.45f), chipShape)
                                .clickable(onClick = action)
                                .padding(horizontal = 8.dp)
                                .testTag(tag),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            when {
                                icon != null -> Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (tag == "widget_shortcut_md_settings") theme.accent else theme.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                label == "Alarms" -> AlarmClockOutlineIcon(
                                    tint = theme.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                else -> DrawerAppIcon(
                                    iconId = AppIconId.CAMERA,
                                    isLime = false,
                                    sizeDp = 16.dp,
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                fontFamily = fontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

private fun startWidgetIntentSafe(context: Context, intent: Intent): Boolean {
    return runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}
