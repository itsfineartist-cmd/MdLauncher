package com.example.ui.home

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalLauncherFontFamily
import com.example.ui.theme.LocalLauncherTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URLEncoder

data class ContactSearchMatch(
    val id: String,
    val name: String,
    val phone: String,
)

private const val CHATGPT_PACKAGE = "com.openai.chatgpt"

@Composable
fun UniversalSearchSheetContent(
    allApps: List<DrawerAppItem>,
    onLaunchApp: (DrawerAppItem) -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalLauncherTheme.current
    val fontFamily = LocalLauncherFontFamily.current
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf("") }
    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var contactResults by remember { mutableStateOf<List<ContactSearchMatch>>(emptyList()) }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasContactsPerm = granted
    }

    val isChatGptInstalled = remember(context) {
        isPackageInstalled(context, CHATGPT_PACKAGE)
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, hasContactsPerm) {
        contactResults = if (hasContactsPerm && query.isNotBlank()) {
            queryDeviceContacts(context, query.trim())
        } else {
            emptyList()
        }
    }

    val matchedApps = remember(allApps, query) {
        if (query.isBlank()) {
            allApps.take(8)
        } else {
            allApps.filter { it.name.contains(query.trim(), ignoreCase = true) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Search Apps, People & Web",
                fontFamily = fontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = theme.textPrimary,
            )
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close search",
                    tint = theme.textSecondary,
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text(
                    text = "Type app name, contact, or search query...",
                    fontFamily = fontFamily,
                    fontSize = 13.5.sp,
                    color = theme.textMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = theme.accent,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = theme.textSecondary,
                        )
                    }
                }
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
                .focusRequester(focusRequester)
                .testTag("universal_search_input"),
        )

        if (!hasContactsPerm) {
            OutlinedButton(
                onClick = { contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = theme.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Allow Contacts access to search People",
                    fontFamily = fontFamily,
                    fontSize = 12.sp,
                    color = theme.accent,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Apps First
            if (matchedApps.isNotEmpty()) {
                item(key = "header_apps") {
                    Text(
                        text = if (query.isBlank()) "Quick Apps" else "Apps (${matchedApps.size})",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
                items(matchedApps, key = { "app_${it.key}" }) { app ->
                    val shape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder.copy(alpha = 0.6f), shape)
                            .clickable {
                                onLaunchApp(app)
                                onClose()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppTileIconView(app = app, iconSizeDp = 24.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = app.name,
                            fontFamily = fontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.textPrimary,
                            modifier = Modifier.weight(1f),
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
                }
            }

            // 2. People / Contacts Second
            if (contactResults.isNotEmpty()) {
                item(key = "header_people") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "People & Contacts (${contactResults.size})",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
                items(contactResults, key = { "contact_${it.id}_${it.phone}" }) { contact ->
                    val shape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(theme.cardFill)
                            .border(1.dp, theme.cardBorder.copy(alpha = 0.6f), shape)
                            .clickable {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(dial) }
                                onClose()
                            }
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(theme.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = theme.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                fontFamily = fontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = contact.phone,
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                color = theme.textSecondary,
                                maxLines = 1,
                            )
                        }
                        IconButton(
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(dial) }
                                onClose()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Call ${contact.name}",
                                tint = theme.accent,
                            )
                        }
                        IconButton(
                            onClick = {
                                val sms = Intent(Intent.ACTION_VIEW, Uri.parse("sms:${contact.phone}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(sms) }
                                onClose()
                            },
                        ) {
                            Icon(
                                imageVector = AppVectors.Message,
                                contentDescription = "Message ${contact.name}",
                                tint = theme.textPrimary,
                            )
                        }
                    }
                }
            }

            // 3. Internet & ChatGPT Options
            if (query.isNotBlank()) {
                item(key = "header_web") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Web & AI",
                        fontFamily = fontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }

                item(key = "search_internet") {
                    val shape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(theme.dockTileBg)
                            .border(1.dp, theme.cardBorder, shape)
                            .clickable {
                                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                                val webIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.google.com/search?q=$encoded"),
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(webIntent) }
                                onClose()
                            }
                            .testTag("search_internet_option")
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppVectors.Language,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Search Internet",
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary,
                            )
                            Text(
                                text = "Open browser for \"${query.trim()}\"",
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                item(key = "search_chatgpt") {
                    val shape = RoundedCornerShape(theme.innerCornerRadius)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(theme.dockTileBg)
                            .border(1.dp, theme.accent.copy(alpha = 0.65f), shape)
                            .clickable {
                                openChatGptOrPlayStore(context, query.trim(), isChatGptInstalled)
                                onClose()
                            }
                            .testTag("search_chatgpt_option")
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = AppVectors.AutoAwesome,
                            contentDescription = null,
                            tint = theme.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isChatGptInstalled) "Ask ChatGPT" else "Install ChatGPT",
                                fontFamily = fontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = theme.textPrimary,
                            )
                            Text(
                                text = if (isChatGptInstalled) {
                                    "Open ChatGPT with \"${query.trim()}\""
                                } else {
                                    "ChatGPT not installed \u2022 Tap to open Play Store"
                                },
                                fontFamily = fontFamily,
                                fontSize = 11.5.sp,
                                color = theme.textSecondary,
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

private suspend fun queryDeviceContacts(
    context: Context,
    query: String,
): List<ContactSearchMatch> = withContext(Dispatchers.IO) {
    runCatching {
        val results = mutableListOf<ContactSearchMatch>()
        val seen = mutableSetOf<String>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val pattern = "%$query%"
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            selection,
            arrayOf(pattern, pattern),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext() && results.size < 15) {
                val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                val phone = if (phoneIdx >= 0) cursor.getString(phoneIdx).orEmpty().trim() else ""
                val key = "$name|$phone"
                if (name.isNotEmpty() && seen.add(key)) {
                    results.add(ContactSearchMatch(id = id, name = name, phone = phone))
                }
            }
        }
        results
    }.getOrDefault(emptyList())
}

private fun isPackageInstalled(context: Context, packageName: String): Boolean {
    return runCatching {
        context.packageManager.getLaunchIntentForPackage(packageName) != null
    }.getOrDefault(false)
}

private fun openChatGptOrPlayStore(
    context: Context,
    query: String,
    isInstalled: Boolean,
) {
    if (!isInstalled) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$CHATGPT_PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val openedMarket = runCatching {
            context.startActivity(marketIntent)
            true
        }.getOrDefault(false)
        if (!openedMarket) {
            val webStore = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$CHATGPT_PACKAGE"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(webStore) }
        }
        return
    }

    // Copy query to clipboard so user can immediately paste/send if the app opens a fresh chat
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("ChatGPT Prompt", query))
    }

    // Try sharing text directly to ChatGPT app or opening deep-link
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage(CHATGPT_PACKAGE)
        putExtra(Intent.EXTRA_TEXT, query)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val sent = runCatching {
        context.startActivity(sendIntent)
        true
    }.getOrDefault(false)

    if (!sent) {
        val launch = context.packageManager.getLaunchIntentForPackage(CHATGPT_PACKAGE)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
            Toast.makeText(context, "Prompt copied for ChatGPT", Toast.LENGTH_SHORT).show()
        }
    }
}
