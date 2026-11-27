package br.com.capinotas

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Purple = Color(0xFF9B5DE5)
private val Bg = Color(0xFF100E14)
private val Surface = Color(0xFF211D29)
private val palettes = listOf(0xFF49305F, 0xFF69452F, 0xFF315342, 0xFF294D68, 0xFF5B354B, 0xFF3B4652)
private val paletteNames = listOf("Roxo", "Marrom", "Verde", "Azul", "Rosa", "Cinza")
private val designs = listOf("Clássico", "Minimalista", "Grade", "Ondas", "Corações")

data class Note(
    val id: Long = System.currentTimeMillis(),
    val title: String = "",
    val body: String = "",
    val color: Long = palettes[0],
    val design: String = designs[0],
    val images: List<String> = emptyList(),
    val favorite: Boolean = false,
    val updated: Long = System.currentTimeMillis()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CapinotasApp() }
    }
}

private fun loadNotes(context: Context): MutableList<Note> {
    val raw = context.getSharedPreferences("capinotas", Context.MODE_PRIVATE).getString("notes", "[]") ?: "[]"
    return try {
        val arr = JSONArray(raw)
        MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val imgs = o.optJSONArray("images") ?: JSONArray()
            Note(o.optLong("id"), o.optString("title"), o.optString("body"),
                o.optLong("color", palettes[0]), o.optString("design", designs[0]),
                MutableList(imgs.length()) { j -> imgs.getString(j) },
                o.optBoolean("favorite"), o.optLong("updated"))
        }
    } catch (_: Exception) { mutableListOf() }
}

private fun saveNotes(context: Context, notes: List<Note>) {
    val arr = JSONArray()
    notes.forEach { n ->
        val imgs = JSONArray()
        n.images.forEach { imgs.put(it) }
        arr.put(JSONObject().put("id", n.id).put("title", n.title).put("body", n.body)
            .put("color", n.color).put("design", n.design).put("images", imgs)
            .put("favorite", n.favorite).put("updated", n.updated))
    }
    context.getSharedPreferences("capinotas", Context.MODE_PRIVATE).edit().putString("notes", arr.toString()).apply()
}

@Composable
fun CapinotasApp() {
    val context = LocalContext.current
    val notes = remember { mutableStateListOf<Note>().apply { addAll(loadNotes(context)) } }
    var editing by remember { mutableStateOf<Note?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var accent by remember { mutableLongStateOf(0xFF9B5DE5) }
    var lightTheme by remember { mutableStateOf(false) }

    fun persist() = saveNotes(context, notes.toList())
    MaterialTheme(colorScheme = if (lightTheme) lightColorScheme(primary = Color(accent), background = Color(0xFFF5F1F8))
        else darkColorScheme(primary = Color(accent), background = Bg, surface = Surface)) {
        Surface(Modifier.fillMaxSize(), color = if (lightTheme) Color(0xFFF5F1F8) else Bg) {
            when {
                editing != null -> NoteEditor(editing!!, onBack = { editing = null }, onSave = { updated ->
                    val idx = notes.indexOfFirst { it.id == updated.id }
                    if (idx >= 0) notes[idx] = updated else notes.add(0, updated)
                    persist(); editing = null
                }, onDelete = { id -> notes.removeAll { it.id == id }; persist(); editing = null })
                showSettings -> SettingsScreen(accent, { accent = it }, lightTheme, { lightTheme = it }, { showSettings = false })
                else -> HomeScreen(notes, query, { query = it }, favoritesOnly, { favoritesOnly = it },
                    onSettings = { showSettings = true }, onNew = { editing = Note() }, onOpen = { editing = it },
                    onFavorite = { n -> val i = notes.indexOfFirst { it.id == n.id }; if (i >= 0) notes[i] = n.copy(favorite = !n.favorite); persist() })
            }
        }
    }
}

@Composable
fun HomeScreen(notes: List<Note>, query: String, onQuery: (String) -> Unit, favoritesOnly: Boolean,
               onFavorites: (Boolean) -> Unit, onSettings: () -> Unit, onNew: () -> Unit,
               onOpen: (Note) -> Unit, onFavorite: (Note) -> Unit) {
    val filtered = notes.filter { (!favoritesOnly || it.favorite) &&
        (it.title.contains(query, true) || it.body.contains(query, true)) }
        .sortedByDescending { it.updated }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF17111F), Bg))).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Image(painterResource(R.drawable.ic_capybara), "Mascote Capinotas", Modifier.size(48.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Capi", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("notas", color = Color(0xFFC49AFF), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("suas ideias florescem aqui", color = Color(0xFFB7A9C7), fontSize = 11.sp)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Configurações", tint = Color.White) }
        }
        Row(Modifier.fillMaxWidth().background(Surface, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Search, null, tint = Color.LightGray)
            Spacer(Modifier.width(8.dp))
            BasicTextField(query, onQuery, Modifier.weight(1f), singleLine = true,
                decorationBox = { inner -> if (query.isEmpty()) Text("Pesquisar notas...", color = Color.Gray); inner() })
        }
        Row(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            FilterChip(selected = !favoritesOnly, onClick = { onFavorites(false) }, label = { Text("Todas") })
            FilterChip(selected = favoritesOnly, onClick = { onFavorites(true) }, label = { Text("★ Favoritas") })
            Text("${notes.size} notas", color = Color.Gray, modifier = Modifier.align(Alignment.CenterVertically))
        }
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(if (notes.isEmpty()) "Suas ideias começam aqui.\nToque em + para criar uma nota!" else "Nenhuma nota encontrada.",
                    color = Color.LightGray)
            }
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 90.dp)) {
            items(filtered, key = { it.id }) { note ->
                NoteCard(note, { onOpen(note) }, { onFavorite(note) })
            }
        }
    }
    FloatingActionButton(onClick = onNew, modifier = Modifier.padding(20.dp), containerColor = Purple, contentColor = Color.White) {
        Icon(Icons.Default.Add, "Nova nota")
    }
}

@Composable
fun NoteCard(note: Note, onOpen: () -> Unit, onFavorite: () -> Unit) {
    val date = remember(note.updated) { SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(note.updated)) }
    Row(Modifier.fillMaxWidth().background(Color(note.color), RoundedCornerShape(18.dp)).clickable { onOpen() }.padding(15.dp),
        verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text(note.title.ifBlank { "Sem título" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            if (note.body.isNotBlank()) Text(note.body, color = Color.White.copy(alpha = .78f), maxLines = 3, modifier = Modifier.padding(top = 6.dp))
            Text(date, color = Color.White.copy(alpha = .65f), fontSize = 11.sp, modifier = Modifier.padding(top = 10.dp))
            if (note.images.isNotEmpty()) Text("▧ ${note.images.size} imagem(ns)", color = Color.White, fontSize = 12.sp)
            if (note.body.contains("~capivara~", true) || note.body.contains("~minecraft~", true)) {
                Text("✦ Easter egg desbloqueado", color = Color(0xFFFFE39A), fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
            }
        }
        IconButton(onClick = onFavorite) { Icon(if (note.favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            "Favoritar", tint = Color.White) }
    }
}

@Composable
fun NoteEditor(note: Note, onBack: () -> Unit, onSave: (Note) -> Unit, onDelete: (Long) -> Unit) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var body by remember(note.id) { mutableStateOf(note.body) }
    var color by remember(note.id) { mutableLongStateOf(note.color) }
    var design by remember(note.id) { mutableStateOf(note.design) }
    val images = remember(note.id) { mutableStateListOf<String>().apply { addAll(note.images) } }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            if (images.size < 8) images.add(uri.toString())
        }
    }
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Voltar", tint = Color.White) }
            Text("Editar nota", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { onSave(note.copy(title = title, body = body, color = color, design = design, images = images.toList(), updated = System.currentTimeMillis())) }) {
                Text("Salvar", color = Purple, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título da nota") }, singleLine = true)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(body, { body = it }, Modifier.fillMaxWidth().heightIn(min = 170.dp, max = 280.dp), label = { Text("Digite sua nota aqui...") },
            supportingText = { Text("Dica: experimente ~capivara~ ou ~minecraft~") })
        EasterEggPreview(body)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { picker.launch(arrayOf("image/*")) }, colors = ButtonDefaults.buttonColors(containerColor = Purple)) {
                Icon(Icons.Default.Image, null); Spacer(Modifier.width(6.dp)); Text("Adicionar imagens")
            }
            Spacer(Modifier.width(8.dp)); Text("${images.size}/8", color = Color.Gray)
        }
        if (images.isNotEmpty()) {
            Text(images.joinToString("  ") { "📷" }, color = Color.White, modifier = Modifier.padding(vertical = 8.dp))
            images.forEachIndexed { i, uri -> TextButton(onClick = { images.removeAt(i) }) { Text("Remover imagem ${i+1}", color = Color(0xFFFF9A9A)) } }
        }
        Text("Cor da nota", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            palettes.forEachIndexed { i, c -> Box(Modifier.size(34.dp).background(Color(c), RoundedCornerShape(50)).clickable { color = c }) {
                if (color == c) Text("✓", color = Color.White, modifier = Modifier.align(Alignment.Center))
            } }
        }
        Text("Design da nota", color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            designs.forEach { d -> FilterChip(selected = design == d, onClick = { design = d }, label = { Text(d) }) }
        }
        if (note.title.isNotBlank() || note.body.isNotBlank() || note.images.isNotEmpty()) {
            TextButton(onClick = { onDelete(note.id) }) { Icon(Icons.Default.Delete, null, tint = Color(0xFFFF8A8A)); Text("Excluir nota", color = Color(0xFFFF8A8A)) }
        }
    }
}

@Composable
private fun EasterEggPreview(text: String) {
    val capy = text.contains("~capivara~", ignoreCase = true)
    val minecraft = text.contains("~minecraft~", ignoreCase = true)
    if (!capy && !minecraft) return
    Column(Modifier.fillMaxWidth().padding(top = 10.dp).background(Color(0xFF292033), RoundedCornerShape(16.dp)).border(1.dp, Color(0xFF604477), RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text("Easter eggs encontrados!", color = Color(0xFFE2C9FF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (capy) EasterEggSticker(R.drawable.ic_capybara, "Capivara")
            if (minecraft) EasterEggSticker(R.drawable.ic_minecraft_grass, "Minecraft")
        }
    }
}

@Composable
private fun EasterEggSticker(resource: Int, label: String) {
    Row(Modifier.background(Color(0xFF3A2C48), RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.Image(painterResource(resource), label, Modifier.size(42.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
fun SettingsScreen(accent: Long, onAccent: (Long) -> Unit, light: Boolean, onLight: (Boolean) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Voltar", tint = Color.White) }
            Text("Configurações", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(20.dp))
        Text("Personalização", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text("Deixe o Capinotas com a sua cara!", color = Color.Gray)
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Tema claro", color = Color.White, modifier = Modifier.weight(1f))
            Switch(checked = light, onCheckedChange = onLight)
        }
        Text("Cor principal", color = Color.White, modifier = Modifier.padding(top = 18.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(0xFF9B5DE5, 0xFFEF6F91, 0xFFE76F51, 0xFFF4A261, 0xFF74B96B, 0xFF4E9BB5).forEach { c ->
                Box(Modifier.size(34.dp).background(Color(c), RoundedCornerShape(50)).clickable { onAccent(c) })
            }
        }
        Spacer(Modifier.height(24.dp))
        Text("Sobre", color = Color.White, fontWeight = FontWeight.Bold)
        Text("Capinotas 1.0 • Suas ideias, do seu jeito.", color = Color.Gray, modifier = Modifier.padding(top = 8.dp))
    }
}
