package com.mutable_dan.lsd

import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri

const val GITHUB_URL = "https://github.com/mutable-dan/LudicrousSpeedDial"

private val SubtleTextColor = Color(0xFF9EA7AE)
private val DividerColor = Color(0xFF33404A)
private val DisplayIconColor = Color(0xFF1E88E5)
private val PrivacyIconColor = Color(0xFF2E9D4F)
private val AboutIconColor = Color(0xFFF08C1A)

/** The settings pages. List is the top page; the others open from it. */
enum class SettingsPage(val title: String) {
    List("Settings"),
    Display("Display"),
    Privacy("Privacy and security"),
    About("About"),
}

/**
 * Full-screen settings, shown in place of the favorites grid. The back arrow and the system Back gesture
 * go from a page to the list, and from the list back to the favorites ([onPageChange] with null).
 */
@Composable
fun SettingsScreen(
    page: SettingsPage,
    onPageChange: (SettingsPage?) -> Unit,
    askBeforeCall: Boolean,
    onAskBeforeCallChange: (Boolean) -> Unit,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    textSize: Int,
    onTextSizeChange: (Int) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
) {
    val goBack = { onPageChange(if (page == SettingsPage.List) null else SettingsPage.List) }
    // Without this, the system Back gesture would close the app instead of going back a page.
    BackHandler(onBack = goBack)

    Column(Modifier.fillMaxSize().background(BackgroundColor)) {
        SettingsTopBar(page.title, onBack = goBack)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp),
        ) {
            when (page) {
                SettingsPage.List -> SettingsListPage(onOpen = onPageChange)
                SettingsPage.Display -> DisplayPage(
                    askBeforeCall = askBeforeCall,
                    onAskBeforeCallChange = onAskBeforeCallChange,
                    columns = columns,
                    onColumnsChange = onColumnsChange,
                    textSize = textSize,
                    onTextSizeChange = onTextSizeChange,
                    keepScreenOn = keepScreenOn,
                    onKeepScreenOnChange = onKeepScreenOnChange,
                )
                SettingsPage.Privacy -> PrivacyPage()
                SettingsPage.About -> AboutPage()
            }
        }
    }
}

/** Same rounded pill as the main screen's top bar, with a back arrow and the page title. */
@Composable
private fun SettingsTopBar(title: String, onBack: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        color = PillColor,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = DialogColor) {
        Column(content = content)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
        color = AccentColor,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun CardDivider(start: Int = 20) {
    HorizontalDivider(Modifier.padding(start = start.dp, end = 20.dp), color = DividerColor)
}

/** A label with − value + buttons, used for the numeric settings. */
@Composable
fun StepperRow(
    label: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 20.sp, color = Color.White, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = onDecrease, enabled = canDecrease) { Text("−", fontSize = 26.sp) }
        Text(
            value,
            modifier = Modifier.width(72.dp),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = onIncrease, enabled = canIncrease) { Text("+", fontSize = 26.sp) }
    }
}

/** A title and subtitle with an on/off switch; tapping anywhere on the row flips it. */
@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, color = Color.White)
            Text(subtitle, fontSize = 14.sp, color = SubtleTextColor)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

// ---------------------------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsListPage(onOpen: (SettingsPage) -> Unit) {
    SettingsCard {
        SettingsListItem(Icons.Filled.Star, DisplayIconColor, "Display", "Tiles per row, name size, calling, screen") {
            onOpen(SettingsPage.Display)
        }
        CardDivider(start = 80)
        SettingsListItem(
            Icons.Filled.Lock,
            PrivacyIconColor,
            "Privacy and security",
            "No data collected, permissions",
        ) { onOpen(SettingsPage.Privacy) }
        CardDivider(start = 80)
        SettingsListItem(Icons.Filled.Info, AboutIconColor, "About", "Version, build, license") {
            onOpen(SettingsPage.About)
        }
    }
}

/** A row in the settings list: colored icon, title and subtitle, and a ">" at the end. */
@Composable
private fun SettingsListItem(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(iconColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 21.sp, color = Color.White)
            Text(subtitle, fontSize = 15.sp, color = SubtleTextColor)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SubtleTextColor)
    }
}

@Composable
private fun DisplayPage(
    askBeforeCall: Boolean,
    onAskBeforeCallChange: (Boolean) -> Unit,
    columns: Int,
    onColumnsChange: (Int) -> Unit,
    textSize: Int,
    onTextSizeChange: (Int) -> Unit,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current

    SectionLabel("Tiles")
    SettingsCard {
        Spacer(Modifier.height(4.dp))
        StepperRow(
            label = "Tiles per row",
            value = "$columns",
            canDecrease = columns > MIN_COLUMNS,
            canIncrease = columns < MAX_COLUMNS,
            onDecrease = { onColumnsChange(columns - 1) },
            onIncrease = { onColumnsChange(columns + 1) },
        )
        CardDivider()
        StepperRow(
            label = "Name text size",
            value = "$textSize%",
            canDecrease = textSize > MIN_TEXT_SIZE,
            canIncrease = textSize < MAX_TEXT_SIZE,
            onDecrease = { onTextSizeChange(textSize - TEXT_SIZE_STEP) },
            onIncrease = { onTextSizeChange(textSize + TEXT_SIZE_STEP) },
        )
        Spacer(Modifier.height(4.dp))
    }
    Text(
        "$MIN_TEXT_SIZE% to $MAX_TEXT_SIZE%. Only the names under the tiles change.",
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
        fontSize = 14.sp,
        color = SubtleTextColor,
    )

    SectionLabel("Calling")
    SettingsCard {
        SwitchRow("Ask before calling", "Shows big YES / NO buttons", askBeforeCall, onAskBeforeCallChange)
    }

    SectionLabel("Screen")
    SettingsCard {
        SwitchRow(
            "Keep screen on",
            "While the app is open. Turn off to let the phone sleep as usual.",
            keepScreenOn,
            onKeepScreenOnChange,
        )
    }

    SectionLabel("Favorites")
    SettingsCard {
        OutlinedButton(
            onClick = { openContactsApp(context) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Text("Choose favorites in Contacts", fontSize = 18.sp)
        }
    }
}

@Composable
private fun PrivacyPage() {
    val context = LocalContext.current

    // Keep in step with the README's Privacy section and the manifest's permissions.
    SettingsCard {
        Spacer(Modifier.height(8.dp))
        PrivacyPoint("Collects no data", "Nothing you do in the app is recorded or sent anywhere.")
        PrivacyPoint(
            "No internet access",
            "The app doesn't have the internet permission, so it can't send anything off the phone.",
        )
        PrivacyPoint("No ads, analytics or tracking", "There are no ad, analytics or tracking libraries in the app.")
        PrivacyPoint(
            "Contacts stay on your phone",
            "Your starred contacts are read only to show the tiles. A copy of them (names, numbers, small " +
                "photos) is kept in the app's private cache so the grid opens instantly. It never leaves the " +
                "phone, isn't included in backups, and is deleted with the app's data.",
        )
        Spacer(Modifier.height(8.dp))
    }

    SectionLabel("Permissions")
    SettingsCard {
        Spacer(Modifier.height(8.dp))
        PermissionInfo("Contacts", "Required. Reads your starred contacts to show the tiles.")
        PermissionInfo(
            "Phone",
            "Optional. Places calls directly. Without it, the dialer opens with the number filled in.",
        )
        Spacer(Modifier.height(8.dp))
    }

    Spacer(Modifier.height(16.dp))
    OutlinedButton(
        onClick = { openAppSettings(context) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    ) {
        Text("Open app permissions", fontSize = 18.sp)
    }
}

@Composable
private fun PrivacyPoint(title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = PrivacyIconColor,
            modifier = Modifier.padding(top = 2.dp).size(22.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Text(text, fontSize = 16.sp, color = SubtleTextColor)
        }
    }
}

@Composable
private fun PermissionInfo(title: String, text: String) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text, fontSize = 16.sp, color = SubtleTextColor)
    }
}

@Composable
private fun AboutPage() {
    val context = LocalContext.current

    Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon()
        Spacer(Modifier.height(16.dp))
        Text("Ludicrous Speed Dial", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Version ${BuildConfig.VERSION_NAME}", fontSize = 18.sp, color = SubtleTextColor)
    }

    SectionLabel("Build")
    val rows = listOf(
        "Version" to BuildConfig.VERSION_NAME,
        "Version code" to "${BuildConfig.VERSION_CODE}",
        "Build type" to BuildConfig.BUILD_TYPE,
        "Commit" to BuildConfig.GIT_COMMIT,
        "Build date" to BuildConfig.BUILD_DATE,
        "Package" to BuildConfig.APPLICATION_ID,
        "Minimum Android" to "API ${context.applicationInfo.minSdkVersion}",
        "This phone" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    )
    SettingsCard {
        rows.forEachIndexed { i, (label, value) ->
            if (i > 0) CardDivider()
            InfoRow(label, value)
        }
    }

    SectionLabel("Source code")
    SettingsCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { openUrl(context, GITHUB_URL) }
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("GitHub", fontSize = 20.sp, color = Color.White)
                Text(GITHUB_URL.removePrefix("https://"), fontSize = 15.sp, color = AccentColor)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = SubtleTextColor)
        }
    }

    SectionLabel("License")
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Text("GPL-3.0-or-later", fontSize = 20.sp, color = Color.White)
            Text("Copyright (C) 2026 mutable-dan", fontSize = 15.sp, color = SubtleTextColor)
            Text(
                "Free software, with no warranty. You can share and change it under the GPL; " +
                    "see LICENSE on GitHub.",
                fontSize = 15.sp,
                color = SubtleTextColor,
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 18.sp, color = SubtleTextColor)
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            modifier = Modifier.weight(1f),
            fontSize = 18.sp,
            color = Color.White,
            textAlign = TextAlign.End,
        )
    }
}

/**
 * The launcher icon, drawn from its two layers: painterResource can't load the adaptive-icon mipmap itself.
 * The layers are 108dp with the visible part in the middle 72dp, so they're drawn 1.5x the circle's size
 * and the circle clips the edges, like a launcher does.
 */
@Composable
private fun AppIcon() {
    Box(Modifier.size(96.dp).clip(CircleShape), contentAlignment = Alignment.Center) {
        Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.requiredSize(144.dp))
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(144.dp))
    }
}

private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (e: Exception) {
        Toast.makeText(context, "Couldn't open the browser", Toast.LENGTH_SHORT).show()
    }
}
