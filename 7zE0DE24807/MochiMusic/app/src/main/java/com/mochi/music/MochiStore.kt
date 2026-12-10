package com.mochi.music

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

private data class StorePack(
    val id: String, val name: String, val description: String,
    val version: String, val type: String, val downloadUrl: String,
    val sha256: String = ""
)

/** Mochi Store installs signed-by-hash declarative data packs, never executable APK/DEX code. */
@Composable
fun MochiStoreScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mochi_store", Context.MODE_PRIVATE) }
    var repo by remember { mutableStateOf(prefs.getString("repo", "") ?: "") }
    var packs by remember { mutableStateOf<List<StorePack>>(emptyList()) }
    var status by remember { mutableStateOf("Añade la URL HTTPS de un manifiesto Mochi Store de GitHub.") }
    var busy by remember { mutableStateOf(false) }
    var installed by remember { mutableStateOf(prefs.getStringSet("installed", emptySet()) ?: emptySet()) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        if (!repo.startsWith("https://")) { status = "Por seguridad, solo se permiten repositorios HTTPS."; return }
        busy = true
        scope.launch {
            try {
                val found = withContext(Dispatchers.IO) {
                    val conn = (URL(repo).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 12000; readTimeout = 12000; requestMethod = "GET"
                    }
                    try {
                        require(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        require(body.toByteArray().size <= 1_000_000) { "Manifiesto demasiado grande" }
                        val root = JSONObject(body)
                        val arr = root.getJSONArray("packs")
                        (0 until arr.length()).map { i ->
                            val p = arr.getJSONObject(i)
                            StorePack(p.getString("id"), p.getString("name"), p.optString("description"),
                                p.getString("version"), p.optString("type", "data"), p.getString("downloadUrl"), p.optString("sha256"))
                        }
                    } finally { conn.disconnect() }
                }
                packs = found
                prefs.edit().putString("repo", repo).apply()
                status = "${found.size} complementos encontrados."
            } catch (e: Exception) { status = "No se pudo consultar el repositorio: ${e.message}" }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mochi Store", Modifier.weight(1f), fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Cocoa)
            Text("Volver", Modifier.clickable { onBack() }.padding(8.dp), color = PinkDeep)
        }
        Text("Actualizaciones y funciones para MochiMusic", color = CocoaSoft, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(value = repo, onValueChange = { repo = it }, modifier = Modifier.fillMaxWidth(),
            label = { Text("URL del manifiesto GitHub") }, placeholder = { Text("https://raw.githubusercontent.com/...") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { refresh() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Icon(Icons.Rounded.Refresh, null)
            Spacer(Modifier.width(8.dp)); Text("Buscar actualizaciones")
        }
        Text(status, Modifier.padding(vertical = 10.dp), color = CocoaSoft, fontSize = 12.sp)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(packs, key = { it.id }) { pack ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(CardColor).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Extension, null, tint = PinkDeep, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pack.name, color = Cocoa, fontWeight = FontWeight.SemiBold)
                        Text(pack.description, color = CocoaSoft, fontSize = 12.sp)
                        Text("v${pack.version} · ${pack.type}", color = CocoaSoft, fontSize = 11.sp)
                    }
                    Text(if (installed.contains(pack.id)) "Actualizar" else "Instalar",
                        Modifier.clickable(enabled = !busy) {
                            if (pack.type !in listOf("theme", "preset", "metadata", "data")) {
                                status = "Tipo no compatible: ${pack.type}"
                            } else if (!pack.downloadUrl.startsWith("https://")) {
                                status = "La descarga debe usar HTTPS."
                            } else {
                                scope.launch {
                                    busy = true
                                    try {
                                        withContext(Dispatchers.IO) {
                                            val c = URL(pack.downloadUrl).openConnection() as HttpURLConnection
                                            c.connectTimeout = 12000; c.readTimeout = 12000
                                            val bytes = c.inputStream.use { it.readBytes() }; c.disconnect()
                                            require(bytes.size <= 2_000_000) { "El complemento supera 2 MB" }
                                            if (pack.sha256.isNotBlank()) {
                                                val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
                                                require(hash.equals(pack.sha256, true)) { "La verificación SHA-256 falló" }
                                            }
                                            val dir = java.io.File(context.filesDir, "mochi-store").apply { mkdirs() }
                                            require(pack.id.matches(Regex("[a-zA-Z0-9_.-]{1,64}"))) { "ID inválido" }
                                            java.io.File(dir, "${pack.id}.json").writeBytes(bytes)
                                        }
                                        installed = installed + pack.id
                                        prefs.edit().putStringSet("installed", installed).apply()
                                        status = "${pack.name} instalado. Reinicia la pantalla para aplicar cambios."
                                    } catch (e: Exception) { status = "Error al instalar: ${e.message}" }
                                    busy = false
                                }
                            }
                        }.padding(6.dp), color = PinkDeep, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}
