package de.heldenakte.htbah

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

private val LightColors = lightColorScheme(
    primary = Color(0xFF315B50), onPrimary = Color.White, primaryContainer = Color(0xFFDCEAE0), onPrimaryContainer = Color(0xFF24493C),
    secondary = Color(0xFF526D5D), secondaryContainer = Color(0xFFE7EDE4), onSecondaryContainer = Color(0xFF283D30),
    background = Color(0xFFF5F4ED), onBackground = Color(0xFF292E2A), surface = Color(0xFFFFFEFA), onSurface = Color(0xFF292E2A),
    surfaceVariant = Color(0xFFE9EEE6), onSurfaceVariant = Color(0xFF59665C), outline = Color(0xFFB7C0B5), outlineVariant = Color(0xFFE1E3D9),
    error = Color(0xFFAA463A), errorContainer = Color(0xFFFAECE5), onErrorContainer = Color(0xFF7C2920)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7CBB4), onPrimary = Color(0xFF19392D), primaryContainer = Color(0xFF314A3B), onPrimaryContainer = Color(0xFFD9EFDC),
    secondary = Color(0xFFC0CFC0), secondaryContainer = Color(0xFF303E34), onSecondaryContainer = Color(0xFFE1E9DE),
    background = Color(0xFF181F1C), onBackground = Color(0xFFE8E9DE), surface = Color(0xFF222C26), onSurface = Color(0xFFE8E9DE),
    surfaceVariant = Color(0xFF303E34), onSurfaceVariant = Color(0xFFADB8AC), outline = Color(0xFF68796B), outlineVariant = Color(0xFF37443A),
    error = Color(0xFFEBA296), errorContainer = Color(0xFF422B27), onErrorContainer = Color(0xFFFFDAD3)
)

@Composable
fun HeldenTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, typography = Typography(), content = content)
}

@Composable
fun groupColor(group: Group): Color {
    val dark = MaterialTheme.colorScheme.background.red < .5f
    return when (group) {
        Group.HANDELN -> if (dark) Color(0xFFDFAB79) else Color(0xFF975326)
        Group.WISSEN -> if (dark) Color(0xFF96BAD6) else Color(0xFF386780)
        Group.SOZIALES -> if (dark) Color(0xFFD1A5D1) else Color(0xFF80577F)
    }
}

@Composable
fun Page(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
}

@Composable
fun Title(title: String, subtitle: String = "") {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, fontFamily = FontFamily.Serif, fontSize = 29.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
        if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun Section(title: String, action: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        action?.invoke()
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp), content = content)
    }
}

@Composable
fun Small(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun ExpandableHeader(expanded: Boolean, onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    // A pill clips the start of multiline labels as the button grows taller.
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraSmall,
        contentPadding = PaddingValues(4.dp)
    ) {
        content()
        Spacer(Modifier.width(8.dp))
        Text(if (expanded) "−" else "+", fontSize = 20.sp)
    }
}

@Composable
fun Tip(title: String, text: String, extra: @Composable (() -> Unit)? = null) {
    var open by remember(title) { mutableStateOf(false) }
    Panel {
        ExpandableHeader(open, onClick = { open = !open }) {
            Icon(Icons.Default.Info, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp))
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        }
        if (open) {
            Small(text)
            extra?.invoke()
        }
    }
}

/** Request relocation again as the keyboard changes the available scroll viewport. */
@Composable
private fun Modifier.keepFocusedFieldVisible(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val ime = WindowInsets.ime
    val density = LocalDensity.current

    LaunchedEffect(focused, ime, density) {
        if (focused) {
            snapshotFlow { ime.getBottom(density) }.collectLatest {
                // The inset update precedes layout; wait for the next frame before scrolling.
                withFrameNanos { }
                requester.bringIntoView()
            }
        }
    }
    return bringIntoViewRequester(requester).onFocusChanged { focused = it.isFocused }
}

@Composable
fun DialogFields(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().heightIn(max = 530.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, multiline: Boolean = false, hint: String = "") {
    OutlinedTextField(value = value, onValueChange = onChange, modifier = modifier.fillMaxWidth().keepFocusedFieldVisible(), label = { Text(label) },
        placeholder = if (hint.isNotEmpty()) ({ Text(hint) }) else null, singleLine = !multiline, minLines = if (multiline) 2 else 1, maxLines = if (multiline) 6 else 1,
        shape = RoundedCornerShape(12.dp))
}

@Composable
fun NumberField(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf(value.toString()) }
    LaunchedEffect(value) { if (text.toIntOrNull() != value) text = value.toString() }
    OutlinedTextField(value = text, onValueChange = { input ->
        if (input.length <= 8 && (input.isEmpty() || input == "-" || input.toIntOrNull() != null)) {
            text = input
            input.toIntOrNull()?.takeIf { it in range }?.let(onChange)
        }
    }, modifier = modifier.fillMaxWidth().keepFocusedFieldVisible(), label = { Text(label) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = if (range.first < 0) KeyboardType.Text else KeyboardType.Number),
        isError = text.toIntOrNull()?.let { it !in range } ?: true, shape = RoundedCornerShape(12.dp))
}

@Composable
fun Choice(label: String, value: String, options: List<String>, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Small(label)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                Text(value, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("⌄")
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEachIndexed { index, text -> DropdownMenuItem(text = { Text(text) }, onClick = { expanded = false; onChange(index) }) }
            }
        }
    }
}

@Composable
fun GroupSelector(selected: Group, onSelect: (Group) -> Unit, hero: Hero? = null, play: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Group.entries.forEach { group ->
            val color = groupColor(group)
            OutlinedCard(onClick = { onSelect(group) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(if (group == selected) 2.dp else 1.dp, if (group == selected) color else MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.outlinedCardColors(containerColor = if (group == selected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 3.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(group.title, color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (hero != null) {
                        Text(Rules.aptitude(hero, group).toString(), color = color, fontSize = 25.sp, fontWeight = FontWeight.SemiBold)
                        Small(if (play) tr("${Rules.remainingFlash(hero, group)}/${Rules.maxFlash(hero, group)} GBP", "${Rules.remainingFlash(hero, group)}/${Rules.maxFlash(hero, group)} IP") else tr("${Rules.groupPoints(hero, group)} Pkt.", "${Rules.groupPoints(hero, group)} pts"))
                    }
                }
            }
        }
    }
}

private val portraitDispatcher = Dispatchers.IO.limitedParallelism(2)

@Composable
fun Portrait(encoded: String?, modifier: Modifier = Modifier, large: Boolean = false) {
    val bitmapState = produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, encoded, large) {
        value = null
        value = withContext(portraitDispatcher) {
            decodePortrait(encoded, if (large) 800 else 256)?.asImageBitmap()
        }
    }
    val bitmap = bitmapState.value
    Box(modifier.clip(RoundedCornerShape(if (large) 18.dp else 12.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap, tr("Charakterporträt", "Character portrait"), Modifier.fillMaxSize(), alignment = if (large) Alignment.TopCenter else Alignment.Center, contentScale = ContentScale.Crop)
        else Icon(Icons.Default.Person, tr("Kein Porträt", "No portrait"), Modifier.size(if (large) 64.dp else 36.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HeroHeader(hero: Hero, edit: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Portrait(hero.profile.portrait, Modifier.size(width = 76.dp, height = 88.dp))
        Column(Modifier.weight(1f)) {
            Text(hero.displayName, fontFamily = FontFamily.Serif, fontSize = 25.sp, fontWeight = FontWeight.Medium, lineHeight = 29.sp)
            Small(listOf(hero.profile.profession, hero.profile.setting).filter { it.isNotBlank() }.joinToString(" · "))
            if (!hero.approved) Small(tr("Entwurf", "Draft"))
        }
        edit?.let { IconButton(onClick = it) { Icon(Icons.Default.Edit, tr("Charakter bearbeiten", "Edit character")) } }
    }
}

@Composable
fun ConfirmDelete(title: String, message: String, dismiss: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = confirm) { Text(tr("Löschen", "Delete"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(tr("Abbrechen", "Cancel")) } })
}

@Composable
fun ErrorText(message: String) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp)) {
        Text(message, Modifier.fillMaxWidth().padding(10.dp), color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun TwoActions(primary: String, onPrimary: () -> Unit, secondary: String, onSecondary: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSecondary, modifier = Modifier.weight(1f)) { Text(secondary) }
        Button(onClick = onPrimary, modifier = Modifier.weight(1f)) { Text(primary) }
    }
}
