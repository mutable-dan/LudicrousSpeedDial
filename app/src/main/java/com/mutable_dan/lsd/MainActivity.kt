package com.mutable_dan.lsd

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Colors: dark blue-gray background, teal "pill" top bar, light-blue accent.
private val BackgroundColor = Color(0xFF1B2228)
private val PillColor = Color(0xFF173B47)
private val DialogColor = Color(0xFF26313A)
private val AccentColor = Color(0xFF29B6F6)
private val DragRingColor = Color(0xFFFFC107)
private val EditRingColor = Color(0xFF90A4AE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Keep the screen on while the app is open (useful in a dash mount).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentColor,
                    onPrimary = Color.Black,
                    background = BackgroundColor,
                    surface = BackgroundColor,
                    surfaceContainerHigh = DialogColor,
                    secondaryContainer = PillColor,
                    onSecondaryContainer = Color.White,
                ),
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LsdApp()
                }
            }
        }
    }
}

private fun Context.hasPermission(permission: String) =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private val NEEDED_PERMISSIONS = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE)

// ---------------------------------------------------------------------------------------------
// App root: permissions
// ---------------------------------------------------------------------------------------------

@Composable
fun LsdApp() {
    val context = LocalContext.current
    var canReadContacts by remember { mutableStateOf(context.hasPermission(Manifest.permission.READ_CONTACTS)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        canReadContacts = context.hasPermission(Manifest.permission.READ_CONTACTS)
    }

    LaunchedEffect(Unit) {
        val missing = NEEDED_PERMISSIONS.filterNot { context.hasPermission(it) }
        if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
    }

    // Re-check when coming back from the system Settings screen.
    LifecycleResumeEffect(Unit) {
        canReadContacts = context.hasPermission(Manifest.permission.READ_CONTACTS)
        onPauseOrDispose { }
    }

    if (canReadContacts) {
        FavoritesScreen()
    } else {
        PermissionScreen(onAsk = { permissionLauncher.launch(NEEDED_PERMISSIONS) })
    }
}

@Composable
fun PermissionScreen(onAsk: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Ludicrous Speed Dial needs access to your contacts to show your favorites.",
            fontSize = 26.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAsk, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Text("Allow access", fontSize = 24.sp)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = {
                context.startActivity(
                    Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            Text("Open app settings", fontSize = 20.sp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Main screen
// ---------------------------------------------------------------------------------------------

@Composable
fun FavoritesScreen() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }

    var contacts by remember { mutableStateOf<List<FavoriteContact>?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var pendingCall by remember { mutableStateOf<FavoriteContact?>(null) }
    var askBeforeCall by remember { mutableStateOf(prefs.askBeforeCall) }
    var columns by remember { mutableIntStateOf(prefs.columns) }
    var textSize by remember { mutableIntStateOf(prefs.textSize) }

    // Reload every time the app comes to the foreground, so newly starred contacts show up.
    LifecycleResumeEffect(Unit) {
        reloadTick++
        onPauseOrDispose { }
    }
    LaunchedEffect(reloadTick) {
        if (reloadTick == 0) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) { ContactsRepository.loadFavorites(context) }
        contacts = applySavedOrder(loaded, prefs.order)
    }

    fun onTileTap(contact: FavoriteContact) {
        val number = contact.number
        if (number == null) {
            Toast.makeText(context, "${contact.name} has no phone number", Toast.LENGTH_SHORT).show()
        } else if (askBeforeCall) {
            pendingCall = contact
        } else {
            placeCall(context, number)
        }
    }

    Scaffold(
        containerColor = BackgroundColor,
        topBar = {
            TopPill(
                editMode = editMode,
                onEdit = { editMode = true },
                onDone = { editMode = false },
                onSettings = { showSettings = true },
                onOpenDialer = { openDialer(context) },
            )
        },
    ) { inner ->
        Box(Modifier.padding(inner).fillMaxSize()) {
            val list = contacts
            when {
                list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                list.isEmpty() -> EmptyState(onOpenContacts = { openContactsApp(context) })
                else -> FavoritesGrid(
                    contacts = list,
                    columns = columns,
                    textSize = textSize,
                    editMode = editMode,
                    onMove = { from, to ->
                        contacts = contacts?.toMutableList()?.apply { add(to, removeAt(from)) }
                    },
                    onDragEnd = { contacts?.let { current -> prefs.order = current.map { it.key } } },
                    onTap = { onTileTap(it) },
                )
            }
        }
    }

    pendingCall?.let { contact ->
        ConfirmCallDialog(
            contact = contact,
            onYes = {
                pendingCall = null
                contact.number?.let { placeCall(context, it) }
            },
            onNo = { pendingCall = null },
        )
    }

    if (showSettings) {
        SettingsDialog(
            askBeforeCall = askBeforeCall,
            columns = columns,
            onAskBeforeCallChange = {
                askBeforeCall = it
                prefs.askBeforeCall = it
            },
            onColumnsChange = {
                columns = it
                prefs.columns = it
            },
            textSize = textSize,
            onTextSizeChange = {
                textSize = it
                prefs.textSize = it
            },
            onOpenContacts = { openContactsApp(context) },
            onDismiss = { showSettings = false },
        )
    }
}

/** Rounded "pill" top bar: Open dialer button (or edit-mode hint) on the left, actions on the right. */
@Composable
fun TopPill(
    editMode: Boolean,
    onEdit: () -> Unit,
    onDone: () -> Unit,
    onSettings: () -> Unit,
    onOpenDialer: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(56.dp),
        shape = RoundedCornerShape(28.dp),
        color = PillColor,
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = if (editMode) 20.dp else 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (editMode) {
                Text(
                    "Hold & drag to move",
                    modifier = Modifier.weight(1f),
                    fontSize = 20.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Button(onClick = onDone) { Text("DONE", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            } else {
                Button(onClick = onOpenDialer) {
                    Text("Open dialer", fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Change order", tint = Color.White)
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun EmptyState(onOpenContacts: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("No favorites yet", fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(
            "Open your Contacts app and tap the star on the people you call most. They will show up here.",
            fontSize = 22.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onOpenContacts, modifier = Modifier.fillMaxWidth().height(72.dp)) {
            Text("Open Contacts", fontSize = 24.sp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Grid with drag-to-reorder
// ---------------------------------------------------------------------------------------------

/** Text sizes and spacing for a given number of tiles per row. */
data class TileStyle(val nameSize: TextUnit, val initialSize: TextUnit, val nameLines: Int, val gap: Dp)

/** [textSize] is the user's contact-name size in percent; it scales only the names, not the initials. */
fun tileStyle(columns: Int, textSize: Int): TileStyle {
    val base = baseTileStyle(columns)
    return base.copy(nameSize = base.nameSize * (textSize / 100f))
}

private fun baseTileStyle(columns: Int): TileStyle = when (columns) {
    2 -> TileStyle(24.sp, 72.sp, 2, 16.dp)
    3 -> TileStyle(20.sp, 52.sp, 2, 12.dp)
    4 -> TileStyle(17.sp, 40.sp, 2, 10.dp)
    5 -> TileStyle(15.sp, 32.sp, 2, 8.dp)
    6 -> TileStyle(13.sp, 26.sp, 1, 6.dp)
    7 -> TileStyle(12.sp, 22.sp, 1, 6.dp)
    else -> TileStyle(11.sp, 20.sp, 1, 4.dp)
}

private fun LazyGridState.itemAt(point: Offset): LazyGridItemInfo? =
    layoutInfo.visibleItemsInfo.firstOrNull {
        point.x >= it.offset.x &&
            point.x <= it.offset.x + it.size.width &&
            point.y >= it.offset.y &&
            point.y <= it.offset.y + it.size.height
    }

@Composable
fun FavoritesGrid(
    contacts: List<FavoriteContact>,
    columns: Int,
    textSize: Int,
    editMode: Boolean,
    onMove: (from: Int, to: Int) -> Unit,
    onDragEnd: () -> Unit,
    onTap: (FavoriteContact) -> Unit,
) {
    val gridState = rememberLazyGridState()
    var draggedKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val style = tileStyle(columns, textSize)

    val dragModifier = if (!editMode) {
        Modifier
    } else {
        Modifier.pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = { start ->
                    draggedKey = gridState.itemAt(start)?.key as? String
                    dragOffset = Offset.Zero
                },
                onDrag = { change, amount ->
                    val key = draggedKey
                    val dragged = gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
                    if (key != null && dragged != null) {
                        change.consume()
                        dragOffset += amount
                        val center = Offset(
                            dragged.offset.x + dragOffset.x + dragged.size.width / 2f,
                            dragged.offset.y + dragOffset.y + dragged.size.height / 2f,
                        )
                        val target = gridState.itemAt(center)
                        if (target != null && target.key != key) {
                            // Stop the grid from jumping when the first visible item moves.
                            if (dragged.index == gridState.firstVisibleItemIndex ||
                                target.index == gridState.firstVisibleItemIndex
                            ) {
                                gridState.requestScrollToItem(
                                    gridState.firstVisibleItemIndex,
                                    gridState.firstVisibleItemScrollOffset,
                                )
                            }
                            // Keep the tile under the finger after it jumps to its new slot.
                            dragOffset += Offset(
                                (dragged.offset.x - target.offset.x).toFloat(),
                                (dragged.offset.y - target.offset.y).toFloat(),
                            )
                            currentOnMove(dragged.index, target.index)
                        }
                    }
                },
                onDragEnd = {
                    draggedKey = null
                    dragOffset = Offset.Zero
                    currentOnDragEnd()
                },
                onDragCancel = {
                    draggedKey = null
                    dragOffset = Offset.Zero
                    currentOnDragEnd()
                },
            )
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        // Padding goes on the modifier (not contentPadding) so touch and item coordinates line up.
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp).then(dragModifier),
        horizontalArrangement = Arrangement.spacedBy(style.gap),
        verticalArrangement = Arrangement.spacedBy(style.gap),
    ) {
        items(contacts, key = { it.key }) { contact ->
            val isDragged = contact.key == draggedKey
            val itemModifier = if (isDragged) {
                Modifier
                    .zIndex(1f)
                    .graphicsLayer {
                        translationX = dragOffset.x
                        translationY = dragOffset.y
                        scaleX = 1.08f
                        scaleY = 1.08f
                    }
            } else {
                Modifier.animateItem()
            }
            ContactTile(
                contact = contact,
                style = style,
                editMode = editMode,
                isDragged = isDragged,
                modifier = itemModifier,
                onClick = { onTap(contact) },
            )
        }
    }
}

/** A round photo (or colored initial) with the name underneath. */
@Composable
fun ContactTile(
    contact: FavoriteContact,
    style: TileStyle,
    editMode: Boolean,
    isDragged: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val ring = when {
        isDragged -> Modifier.border(4.dp, DragRingColor, CircleShape)
        editMode -> Modifier.border(2.dp, EditRingColor, CircleShape)
        else -> Modifier
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (editMode) Modifier else Modifier.clickable(onClick = onClick))
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Avatar(
            contact,
            Modifier.fillMaxWidth(0.9f).aspectRatio(1f).clip(CircleShape).then(ring),
            initialsSize = style.initialSize,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            contact.name,
            modifier = Modifier.fillMaxWidth(),
            fontSize = style.nameSize,
            lineHeight = style.nameSize * 1.15f,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = style.nameLines,
            overflow = TextOverflow.Ellipsis,
            color = if (contact.number == null) Color.Gray else Color.White,
        )
    }
}

// Muted teals, greens and rust, like the stock Contacts look.
private val AVATAR_COLORS = listOf(
    Color(0xFF0F7C86),
    Color(0xFF00695C),
    Color(0xFF2E7D32),
    Color(0xFF558B2F),
    Color(0xFFC1502E),
    Color(0xFF37709B),
    Color(0xFF7B5EA7),
    Color(0xFF8D6E63),
)

private fun initial(name: String): String =
    name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"

@Composable
fun Avatar(contact: FavoriteContact, modifier: Modifier, initialsSize: TextUnit) {
    val photo = contact.photo
    if (photo != null) {
        Image(photo, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        val color = AVATAR_COLORS[Math.floorMod(contact.key.hashCode(), AVATAR_COLORS.size)]
        Box(modifier.background(color), contentAlignment = Alignment.Center) {
            Text(initial(contact.name), fontSize = initialsSize, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// "Call?" confirmation with big YES / NO buttons
// ---------------------------------------------------------------------------------------------

@Composable
fun ConfirmCallDialog(contact: FavoriteContact, onYes: () -> Unit, onNo: () -> Unit) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    Dialog(onDismissRequest = onNo, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = BackgroundColor) {
            Column(
                Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Call?", fontSize = 30.sp, color = Color.LightGray)
                if (!landscape) {
                    Spacer(Modifier.height(12.dp))
                    Avatar(contact, Modifier.size(130.dp).clip(CircleShape), initialsSize = 56.sp)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    contact.name,
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(contact.number ?: "", fontSize = 24.sp, color = Color.LightGray)
                Spacer(Modifier.height(20.dp))
                // The buttons fill all remaining space; a wide gap between them avoids hitting the wrong one.
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                ) {
                    BigButton("NO", Color(0xFFC62828), Modifier.weight(1f).fillMaxHeight(), onNo)
                    BigButton("YES", Color(0xFF2E7D32), Modifier.weight(1f).fillMaxHeight(), onYes)
                }
            }
        }
    }
}

@Composable
fun BigButton(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Color.White),
    ) {
        Text(label, fontSize = 52.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------------------------

@Composable
fun SettingsDialog(
    askBeforeCall: Boolean,
    columns: Int,
    onAskBeforeCallChange: (Boolean) -> Unit,
    onColumnsChange: (Int) -> Unit,
    textSize: Int,
    onTextSizeChange: (Int) -> Unit,
    onOpenContacts: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", fontSize = 20.sp) } },
        title = { Text("Settings") },
        text = {
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable { onAskBeforeCallChange(!askBeforeCall) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Ask before calling", fontSize = 20.sp)
                        Text("Shows big YES / NO buttons", fontSize = 14.sp, color = Color.Gray)
                    }
                    Switch(checked = askBeforeCall, onCheckedChange = onAskBeforeCallChange)
                }
                Spacer(Modifier.height(20.dp))
                StepperRow(
                    label = "Tiles per row",
                    value = "$columns",
                    canDecrease = columns > MIN_COLUMNS,
                    canIncrease = columns < MAX_COLUMNS,
                    onDecrease = { onColumnsChange(columns - 1) },
                    onIncrease = { onColumnsChange(columns + 1) },
                )
                Spacer(Modifier.height(12.dp))
                StepperRow(
                    label = "Name text size",
                    value = "$textSize%",
                    canDecrease = textSize > MIN_TEXT_SIZE,
                    canIncrease = textSize < MAX_TEXT_SIZE,
                    onDecrease = { onTextSizeChange(textSize - TEXT_SIZE_STEP) },
                    onIncrease = { onTextSizeChange(textSize + TEXT_SIZE_STEP) },
                )
                Spacer(Modifier.height(20.dp))
                OutlinedButton(onClick = onOpenContacts, modifier = Modifier.fillMaxWidth()) {
                    Text("Choose favorites in Contacts")
                }
            }
        },
    )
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
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 20.sp, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = onDecrease, enabled = canDecrease) { Text("−", fontSize = 26.sp) }
        Text(
            value,
            modifier = Modifier.width(64.dp),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = onIncrease, enabled = canIncrease) { Text("+", fontSize = 26.sp) }
    }
}

// ---------------------------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------------------------

/**
 * Places the call through Android's telecom service, which always uses the current default phone app.
 * Starting an ACTION_CALL/ACTION_DIAL intent instead lets the system pick a handler, which can land on
 * the wrong app (or an app info page) when several dialer apps are installed.
 * Without the CALL_PHONE permission, opens the default phone app's dialer with the number filled in.
 */
@SuppressLint("MissingPermission") // CALL_PHONE is checked with hasPermission() right before placeCall().
fun placeCall(context: Context, number: String) {
    val uri = Uri.fromParts("tel", number, null)
    val telecom = context.getSystemService(TelecomManager::class.java)

    if (telecom != null && context.hasPermission(Manifest.permission.CALL_PHONE)) {
        try {
            telecom.placeCall(uri, Bundle())
            return
        } catch (e: Exception) {
            // Fall through to the dialer.
        }
    }

    if (!startDialIntent(context, Intent(Intent.ACTION_DIAL, uri))) {
        Toast.makeText(context, "Couldn't start the call", Toast.LENGTH_LONG).show()
    }
}

/** Opens the default phone app's dialer with an empty number pad. Needs no permission. */
fun openDialer(context: Context) {
    if (!startDialIntent(context, Intent(Intent.ACTION_DIAL))) {
        Toast.makeText(context, "Couldn't open the dialer", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Sends an ACTION_DIAL intent to the default phone app first, so it doesn't land on the wrong app when
 * several dialers are installed; falls back to letting the system choose. Returns false if nothing started.
 */
private fun startDialIntent(context: Context, dial: Intent): Boolean {
    dial.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val defaultDialer = context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage
    if (defaultDialer != null) {
        try {
            context.startActivity(Intent(dial).setPackage(defaultDialer))
            return true
        } catch (e: ActivityNotFoundException) {
            // Fall through to letting the system choose.
        }
    }
    return try {
        context.startActivity(dial)
        true
    } catch (e: Exception) {
        false
    }
}

fun openContactsApp(context: Context) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
    } catch (e: Exception) {
        Toast.makeText(context, "Couldn't open Contacts", Toast.LENGTH_SHORT).show()
    }
}
