package com.aether.launcher.ui.overlay

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import com.aether.launcher.ui.os.osStatusBarPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.launcher.data.ClockFont
import com.aether.launcher.data.Faces
import com.aether.launcher.data.FontCategory
import com.aether.launcher.data.FontTheme
import com.aether.launcher.data.GoogleFonts
import com.aether.launcher.data.LauncherSettings
import com.aether.launcher.data.Season
import com.aether.launcher.data.TextFont
import com.aether.launcher.data.googleName
import com.aether.launcher.data.withClockFace
import com.aether.launcher.data.withTextFace
import com.aether.launcher.system.FontFiles
import com.aether.launcher.ui.components.Glyph
import com.aether.launcher.ui.components.GlyphType
import com.aether.launcher.ui.theme.FontCatalog
import com.aether.launcher.ui.theme.facePreviewFamily
import com.aether.launcher.ui.theme.themed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which font the library is choosing, and the shelf it opens on. */
data class LibraryTarget(val text: Boolean = false, val season: Season? = null)

/** A shelf of fonts in the library. */
sealed class Shelf(val label: String) {
    data object InAether : Shelf("In Aether")
    data object Yours : Shelf("Your fonts")
    data object All : Shelf("All Google Fonts")
    data class OfSeason(val season: Season) : Shelf(season.label)
    data class OfTheme(val theme: FontTheme) : Shelf(theme.label)
    data class OfCategory(val category: FontCategory) : Shelf(category.label)
}

private val Shelves: List<Shelf> = listOf(Shelf.InAether, Shelf.Yours) +
    Season.entries.map { Shelf.OfSeason(it) } + Shelf.All +
    FontTheme.entries.map { Shelf.OfTheme(it) } + FontCategory.entries.map { Shelf.OfCategory(it) }

/** Every font the app ships, built-ins included, by name. */
private fun inAetherNames(): List<String> = (
    FontCatalog.bundled.map { it.name } +
        ClockFont.entries.mapNotNull { it.googleName } + TextFont.entries.mapNotNull { it.googleName }
    ).distinct().sortedBy { it.lowercase() }

private fun isBundled(name: String) = FontCatalog.bundled(name) != null ||
    ClockFont.entries.any { it.googleName.equals(name, true) } || TextFont.entries.any { it.googleName.equals(name, true) }

/** The faces on [shelf] that match [query]; bundled ones first on the big shelves. */
internal fun shelfFaces(shelf: Shelf, query: String, imported: List<String>): List<String> {
    val q = query.trim()
    fun List<String>.matching() = if (q.isEmpty()) this else filter { n -> q.lowercase().split(' ').all { Faces.label(n).lowercase().contains(it) } }
    return when (shelf) {
        Shelf.InAether -> inAetherNames().matching()
        Shelf.Yours -> imported.matching()
        Shelf.All -> GoogleFonts.search(q).map { it.name }
        is Shelf.OfSeason -> GoogleFonts.search(q, season = shelf.season).map { it.name }.sortedBy { if (isBundled(it)) 0 else 1 }
        is Shelf.OfTheme -> GoogleFonts.search(q, theme = shelf.theme).map { it.name }
        is Shelf.OfCategory -> GoogleFonts.search(q, category = shelf.category).map { it.name }
    }
}

private val TitleStyle = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
private val HintStyle = TextStyle(color = Color.White.copy(alpha = 0.62f), fontSize = 12.5.sp)

/**
 * Every font on fonts.google.com, browsable by season, theme and shape, searchable by name.
 * Bundled fonts work offline; the rest download once through Google Play services and are
 * shared with other apps. "Import a font" loads any .ttf or .otf from the phone.
 */
@Composable
fun FontLibrary(
    target: LibraryTarget,
    settings: LauncherSettings,
    accent: Color,
    onChange: (LauncherSettings) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler { onClose() }
    var forText by remember { mutableStateOf(target.text) }
    var shelf by remember { mutableStateOf<Shelf>(target.season?.let { Shelf.OfSeason(it) } ?: Shelf.InAether) }
    var query by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(GoogleFonts.loaded) }
    var google by remember { mutableStateOf<Boolean?>(null) }
    var imported by remember { mutableStateOf(emptyList<String>()) }
    var importsChanged by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { FontFiles.loadIndex(context) } }
        loaded = GoogleFonts.loaded
        google = FontFiles.googleAvailable(context)
    }
    LaunchedEffect(importsChanged) { imported = withContext(Dispatchers.IO) { FontFiles.imported(context) } }

    fun apply(face: String) {
        onChange(
            when {
                Faces.isFile(face) -> if (forText) settings.copy(textFace = face) else settings.copy(clockFace = face)
                forText -> settings.withTextFace(face)
                else -> settings.withClockFace(face)
            },
        )
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val face = FontFiles.import(context, uri)
                if (face == null) {
                    Toast.makeText(context, "That file isn't a font Android can read", Toast.LENGTH_SHORT).show()
                } else {
                    importsChanged++
                    shelf = Shelf.Yours
                    apply(face)
                }
            }
        }
    }

    val faces = remember(shelf, query, loaded, imported) { shelfFaces(shelf, query, imported) }
    val current = if (forText) {
        settings.textFace.ifEmpty { settings.textFont.googleName.orEmpty() }
    } else {
        settings.clockFace.ifEmpty { settings.clockFont.googleName.orEmpty() }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(shelf, query) { listState.scrollToItem(0) }

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF14162A), Color(0xFF07080F))))
            .clickable(enabled = true, onClick = {}, indication = null, interactionSource = null)
            .osStatusBarPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClose).semantics { contentDescription = "Close font library" },
                contentAlignment = Alignment.Center,
            ) { Glyph(GlyphType.BACK, Color.White, Modifier.size(20.dp)) }
            Spacer(Modifier.width(4.dp))
            BasicText("Font library", style = TitleStyle.themed, modifier = Modifier.weight(1f))
            Segmented(listOf("Clock", "Text"), if (forText) 1 else 0, accent) { forText = it == 1 }
        }
        Column(Modifier.padding(horizontal = 18.dp)) {
            Spacer(Modifier.height(10.dp))
            SearchField(query, accent) { query = it; if (it.isNotBlank() && shelf == Shelf.InAether) shelf = Shelf.All }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Shelves.forEach { s ->
                val on = s == shelf
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (on) accent.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.07f))
                        .border(1.dp, if (on) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(50))
                        .clickable { shelf = s }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) { BasicText(s.label, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium).themed) }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                when {
                    shelf == Shelf.Yours && imported.isEmpty() -> "Import a .ttf or .otf from your phone, like a font you bought or downloaded. It stays on this phone."
                    !loaded && shelf != Shelf.InAether && shelf != Shelf.Yours -> "Loading the Google Fonts list…"
                    google == false -> "${faces.size} fonts. Google Play services isn't on this phone, so only fonts in Aether and your own files load."
                    else -> "${faces.size} fonts. Fonts in Aether work offline; the rest download once from Google Fonts."
                },
                style = HintStyle.themed,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.22f))
                    .clickable { picker.launch(arrayOf("font/ttf", "font/otf", "font/sfnt", "application/x-font-ttf", "application/x-font-otf", "application/vnd.ms-opentype", "application/octet-stream")) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) { BasicText("Import a font", style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold).themed) }
        }
        if ((forText && settings.textFace.isNotEmpty()) || (!forText && settings.clockFace.isNotEmpty())) {
            BasicText(
                "Back to the built-in ${if (forText) settings.textFont.label else settings.clockFont.label}",
                style = HintStyle.copy(color = accent).themed,
                modifier = Modifier
                    .padding(horizontal = 18.dp, vertical = 6.dp)
                    .clickable { onChange(if (forText) settings.copy(textFace = "") else settings.copy(clockFace = "")) },
            )
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            state = listState,
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(faces, key = { it }) { face ->
                FaceRow(face, face.equals(current, true), forText, accent, onDelete = if (Faces.isFile(face)) {
                    {
                        FontFiles.delete(context, face)
                        if (settings.clockFace == face || settings.textFace == face) {
                            onChange(settings.copy(clockFace = if (settings.clockFace == face) "" else settings.clockFace, textFace = if (settings.textFace == face) "" else settings.textFace))
                        }
                        importsChanged++
                    }
                } else null) { apply(face) }
            }
        }
    }
}

@Composable
private fun FaceRow(face: String, selected: Boolean, forText: Boolean, accent: Color, onDelete: (() -> Unit)?, onClick: () -> Unit) {
    val context = LocalContext.current
    val family = remember(face) { facePreviewFamily(face, context.filesDir) ?: com.aether.launcher.ui.theme.faceFamily(face, context.filesDir) }
    val info = remember(face) { if (Faces.isFile(face)) null else GoogleFonts[face] }
    val bundled = isBundled(face)
    val sub = buildString {
        append(
            when {
                Faces.isFile(face) -> "Your font"
                bundled -> "In Aether"
                else -> "Downloads on first use"
            },
        )
        info?.seasonList?.takeIf { it.isNotEmpty() }?.let { append(" · " + it.joinToString { s -> s.label }) }
        info?.let { append(" · " + it.category.label) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .semantics { contentDescription = Faces.label(face) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(
                Faces.label(face),
                style = TextStyle(color = Color.White, fontSize = 24.sp, fontFamily = family),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            BasicText(sub, style = HintStyle.copy(fontSize = 11.5.sp).themed, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(10.dp))
        BasicText(
            if (forText) "Aa" else "12:45",
            style = TextStyle(color = if (selected) accent else Color.White.copy(alpha = 0.85f), fontSize = 26.sp, fontFamily = family),
            maxLines = 1,
        )
        if (onDelete != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onDelete).semantics { contentDescription = "Delete ${Faces.label(face)}" },
                contentAlignment = Alignment.Center,
            ) { Glyph(GlyphType.TRASH, Color.White.copy(alpha = 0.7f), Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun SearchField(query: String, accent: Color, onChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(GlyphType.SEARCH, Color.White.copy(alpha = 0.6f), Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) BasicText("Search every Google font", style = HintStyle.copy(fontSize = 15.sp).themed)
            BasicTextField(
                query,
                onChange,
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 15.sp).themed,
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Search fonts" },
            )
        }
    }
}

@Composable
internal fun Segmented(options: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (on) accent.copy(alpha = 0.4f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) { BasicText(label, style = TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium).themed) }
        }
    }
}
