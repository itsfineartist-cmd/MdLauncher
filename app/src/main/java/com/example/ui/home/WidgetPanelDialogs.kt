package com.example.ui.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class PickableContact(
    val id: String,
    val name: String,
    val phone: String,
)

@Composable
internal fun QuickDialEditorDialog(
    initialContact: QuickDialContact?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, label: String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current

    var name by remember(initialContact) { mutableStateOf(initialContact?.name ?: "") }
    var phone by remember(initialContact) { mutableStateOf(initialContact?.phone ?: "") }
    var label by remember(initialContact) { mutableStateOf(initialContact?.label ?: "") }
    var showContactPicker by remember { mutableStateOf(false) }

    val contactsPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) showContactPicker = true
    }

    val tagPresets = listOf("Family", "Home", "Work", "Emergency")
    val isValid = name.isNotBlank() && phone.any { it.isDigit() }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = theme.accent,
        unfocusedBorderColor = theme.cardBorder.copy(alpha = 0.6f),
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        cursorColor = theme.accent,
        focusedLabelColor = theme.accent,
        unfocusedLabelColor = theme.textSecondary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.drawerSheetTop,
        titleContentColor = theme.textPrimary,
        title = {
            Text(
                text = if (initialContact == null) "Add Quick Dial" else "Edit Quick Dial",
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(theme.innerCornerRadius))
                        .background(theme.dockTileBg)
                        .border(0.9.dp, theme.accent.copy(alpha = 0.45f), RoundedCornerShape(theme.innerCornerRadius))
                        .clickable {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.READ_CONTACTS,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                showContactPicker = true
                            } else {
                                contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("quick_dial_pick_contact_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.widget_pick_contact),
                            fontFamily = fontFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accent,
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", fontFamily = fontFamily) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_dial_name_input"),
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number", fontFamily = fontFamily) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_dial_phone_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tagPresets.forEach { preset ->
                        val active = label.equals(preset, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(theme.innerCornerRadius))
                                .background(if (active) theme.accent else theme.dockTileBg)
                                .border(
                                    0.8.dp,
                                    if (active) theme.accent else theme.cardBorder.copy(alpha = 0.45f),
                                    RoundedCornerShape(theme.innerCornerRadius),
                                )
                                .clickable { label = if (active) "" else preset },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset,
                                fontFamily = fontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) theme.onAccent else theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Tag (optional)", fontFamily = fontFamily) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_dial_label_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (isValid) onSave(name.trim(), phone.trim(), label.trim()) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.accent,
                    contentColor = theme.onAccent,
                ),
                modifier = Modifier.testTag("quick_dial_save_button"),
            ) {
                Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )

    if (showContactPicker) {
        DeviceContactPickerDialog(
            onDismiss = { showContactPicker = false },
            onSelect = { picked ->
                name = picked.name
                phone = picked.phone
                showContactPicker = false
            },
        )
    }
}

@Composable
internal fun DeviceContactPickerDialog(
    onDismiss: () -> Unit,
    onSelect: (PickableContact) -> Unit = {},
    onSelectMultiple: ((List<PickableContact>) -> Unit)? = null,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf<List<PickableContact>>(emptyList()) }
    var selectedMap by remember { mutableStateOf<Map<String, PickableContact>>(emptyMap()) }
    val isMultiMode = onSelectMultiple != null

    LaunchedEffect(query) {
        contacts = loadDeviceContactsForPicker(context, query.trim())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.drawerSheetTop,
        titleContentColor = theme.textPrimary,
        title = {
            Text(
                text = if (isMultiMode) "Select Contacts" else "Pick Contact",
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search name or number...", fontFamily = fontFamily, color = theme.textMuted) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = theme.textSecondary)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = theme.accent,
                        unfocusedBorderColor = theme.cardBorder.copy(alpha = 0.6f),
                        focusedTextColor = theme.textPrimary,
                        unfocusedTextColor = theme.textPrimary,
                        cursorColor = theme.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (contacts.isEmpty()) {
                    Text(
                        text = if (query.isBlank()) "No contacts found" else "No matching contacts",
                        fontFamily = fontFamily,
                        fontSize = 12.5.sp,
                        color = theme.textSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(contacts, key = { "${it.id}_${it.phone}" }) { item ->
                            val itemKey = "${item.id}_${item.phone}"
                            val isChecked = itemKey in selectedMap
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(theme.innerCornerRadius))
                                    .background(if (isChecked) theme.accent.copy(alpha = 0.16f) else theme.dockTileBg)
                                    .border(
                                        width = if (isChecked) 1.2.dp else 0.dp,
                                        color = if (isChecked) theme.accent else theme.dockTileBg,
                                        shape = RoundedCornerShape(theme.innerCornerRadius),
                                    )
                                    .clickable {
                                        if (isMultiMode) {
                                            selectedMap = if (isChecked) {
                                                selectedMap - itemKey
                                            } else {
                                                selectedMap + (itemKey to item)
                                            }
                                        } else {
                                            onSelect(item)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontFamily = fontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.phone,
                                        fontFamily = fontFamily,
                                        fontSize = 11.5.sp,
                                        color = theme.textSecondary,
                                        maxLines = 1,
                                    )
                                }
                                if (isMultiMode) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isChecked) theme.accent else theme.cardFill)
                                            .border(
                                                width = 1.dp,
                                                color = if (isChecked) theme.accent else theme.cardBorder,
                                                shape = RoundedCornerShape(50),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isChecked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = theme.onAccent,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (isMultiMode) {
                Button(
                    onClick = { onSelectMultiple?.invoke(selectedMap.values.toList()) },
                    enabled = selectedMap.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accent,
                        contentColor = theme.onAccent,
                    ),
                ) {
                    Text(
                        text = if (selectedMap.isEmpty()) "Add" else "Add (${selectedMap.size})",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text("Close", fontFamily = fontFamily, color = theme.textSecondary)
                }
            }
        },
        dismissButton = if (isMultiMode) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
                }
            }
        } else {
            null
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickDialActionSheet(
    contact: QuickDialContact,
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
    showWhatsApp: Boolean,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = theme.drawerSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = contact.name,
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = theme.textPrimary,
            )
            Text(
                text = listOfNotNull(contact.label.takeIf { it.isNotBlank() }, contact.phone).joinToString(" • "),
                fontFamily = fontFamily,
                fontSize = 12.5.sp,
                color = theme.textSecondary,
            )
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionTileButton(
                    label = "Call",
                    icon = Icons.Rounded.Call,
                    isAccent = true,
                    modifier = Modifier.weight(1f),
                    onClick = onCall,
                )
                ActionTileButton(
                    label = "SMS",
                    icon = Icons.Rounded.Send,
                    isAccent = false,
                    modifier = Modifier.weight(1f),
                    onClick = onMessage,
                )
                if (showWhatsApp) {
                    ActionTileButton(
                        label = "WhatsApp",
                        icon = Icons.Rounded.Share,
                        isAccent = false,
                        modifier = Modifier.weight(1f),
                        onClick = onWhatsApp,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (canMoveLeft) {
                    ActionTileButton(
                        label = "Move Left",
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        isAccent = false,
                        modifier = Modifier.weight(1f),
                        onClick = onMoveLeft,
                    )
                }
                if (canMoveRight) {
                    ActionTileButton(
                        label = "Move Right",
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        isAccent = false,
                        modifier = Modifier.weight(1f),
                        onClick = onMoveRight,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionTileButton(
                    label = "Edit",
                    icon = Icons.Rounded.Edit,
                    isAccent = false,
                    modifier = Modifier.weight(1f),
                    onClick = onEdit,
                )
                ActionTileButton(
                    label = "Remove",
                    icon = Icons.Rounded.Delete,
                    isAccent = false,
                    modifier = Modifier.weight(1f),
                    onClick = onDelete,
                )
            }
        }
    }
}

@Composable
private fun ActionTileButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isAccent: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val shape = RoundedCornerShape(theme.innerCornerRadius)
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(if (isAccent) theme.accent else theme.dockTileBg)
            .border(
                0.8.dp,
                if (isAccent) theme.accent else theme.cardBorder.copy(alpha = 0.5f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isAccent) theme.onAccent else theme.textPrimary,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAccent) theme.onAccent else theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun QuickLinkEditorDialog(
    initialLink: QuickLinkItem?,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var title by remember(initialLink) { mutableStateOf(initialLink?.title ?: "") }
    var url by remember(initialLink) { mutableStateOf(initialLink?.url ?: "") }
    val valid = title.isNotBlank() && url.isNotBlank()

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = theme.accent,
        unfocusedBorderColor = theme.cardBorder.copy(alpha = 0.6f),
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        cursorColor = theme.accent,
        focusedLabelColor = theme.accent,
        unfocusedLabelColor = theme.textSecondary,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.drawerSheetTop,
        titleContentColor = theme.textPrimary,
        title = {
            Text(
                text = if (initialLink == null) "Add Quick Link" else "Edit Quick Link",
                fontFamily = fontFamily,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title", fontFamily = fontFamily) },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (e.g. google.com)", fontFamily = fontFamily) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (valid) onSave(title.trim(), url.trim()) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
            ) {
                Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickLinkActionSheet(
    link: QuickLinkItem,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = theme.drawerSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(link.title, fontFamily = fontFamily, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = theme.textPrimary)
            Text(link.url, fontFamily = fontFamily, fontSize = 11.5.sp, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionTileButton("Open", Icons.Rounded.Share, true, Modifier.weight(1f), onOpen)
                ActionTileButton("Edit", Icons.Rounded.Edit, false, Modifier.weight(1f), onEdit)
                ActionTileButton("Remove", Icons.Rounded.Delete, false, Modifier.weight(1f), onDelete)
            }
        }
    }
}

@Composable
internal fun QuickNoteEditorDialog(
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    var text by remember(initialNote) { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.drawerSheetTop,
        titleContentColor = theme.textPrimary,
        title = {
            Text("Quick Note", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.widget_note_placeholder), fontFamily = fontFamily, color = theme.textMuted) },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = theme.accent,
                    unfocusedBorderColor = theme.cardBorder.copy(alpha = 0.6f),
                    focusedTextColor = theme.textPrimary,
                    unfocusedTextColor = theme.textPrimary,
                    cursorColor = theme.accent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("widget_note_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = theme.accent, contentColor = theme.onAccent),
                modifier = Modifier.testTag("widget_note_save_button"),
            ) {
                Text("Save", fontFamily = fontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row {
                if (text.isNotEmpty()) {
                    TextButton(onClick = { text = "" }) {
                        Text("Clear", fontFamily = fontFamily, color = theme.textSecondary)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", fontFamily = fontFamily, color = theme.textSecondary)
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WidgetPanelCustomizeSheet(
    enabledSections: List<WidgetPanelSection>,
    onToggleSection: (WidgetPanelSection) -> Unit,
    onMoveSection: (WidgetPanelSection, Int) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = theme.drawerSheetTop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Customize Widget Panel",
                    fontFamily = fontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.textPrimary,
                )
                TextButton(onClick = onReset) {
                    Text("Reset", fontFamily = fontFamily, color = theme.accent, fontWeight = FontWeight.Bold)
                }
            }

            if (enabledSections.isNotEmpty()) {
                Text(
                    text = "Shown (reorder or tap to hide)",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.textSecondary,
                )
                enabledSections.forEachIndexed { index, section ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(theme.innerCornerRadius))
                            .background(theme.dockTileBg)
                            .border(0.8.dp, theme.cardBorder.copy(alpha = 0.5f), RoundedCornerShape(theme.innerCornerRadius))
                            .clickable { onToggleSection(section) }
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Enabled",
                            tint = theme.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = section.label,
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onMoveSection(section, -1) },
                            enabled = index > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowUp,
                                contentDescription = "Move up",
                                tint = if (index > 0) theme.textPrimary else theme.textMuted.copy(alpha = 0.35f),
                            )
                        }
                        IconButton(
                            onClick = { onMoveSection(section, 1) },
                            enabled = index < enabledSections.lastIndex,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Move down",
                                tint = if (index < enabledSections.lastIndex) theme.textPrimary else theme.textMuted.copy(alpha = 0.35f),
                            )
                        }
                    }
                }
            }

            val hidden = WidgetPanelSection.entries.filterNot { it in enabledSections }
            if (hidden.isNotEmpty()) {
                Text(
                    text = "Hidden (tap to show)",
                    fontFamily = fontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.textSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                hidden.forEach { section ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(theme.innerCornerRadius))
                            .background(theme.dockTileBg.copy(alpha = 0.55f))
                            .border(0.8.dp, theme.cardBorder.copy(alpha = 0.35f), RoundedCornerShape(theme.innerCornerRadius))
                            .clickable { onToggleSection(section) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = section.label,
                            fontFamily = fontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = theme.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Add",
                            fontFamily = fontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = theme.accent,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun loadDeviceContactsForPicker(
    context: Context,
    query: String,
): List<PickableContact> = withContext(Dispatchers.IO) {
    runCatching {
        val results = mutableListOf<PickableContact>()
        val seen = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        val selection = if (query.isBlank()) {
            null
        } else {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        }
        val selectionArgs = if (query.isBlank()) {
            null
        } else {
            val pattern = "%$query%"
            arrayOf(pattern, pattern)
        }
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            selectionArgs,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && results.size < 40) {
                val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
                val key = "$name|$phone"
                if (name.isNotEmpty() && phone.isNotEmpty() && seen.add(key)) {
                    results.add(PickableContact(id = id, name = name, phone = phone))
                }
            }
        }
        results
    }.getOrDefault(emptyList())
}
