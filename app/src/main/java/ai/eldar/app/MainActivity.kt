package ai.eldar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.platform.LocalContext
import ai.eldar.app.data.GeminiClient
import ai.eldar.app.data.GeminiTurn
import ai.eldar.app.data.SecureKeyStore
import kotlinx.coroutines.launch

private val Ink = Color(0xFF090D16)
private val Panel = Color(0xFF151C2B)
private val PanelSoft = Color(0xFF1B2638)
private val Accent = Color(0xFF9CCBFF)
private val Muted = Color(0xFF9BAAC0)
private val AssistantBubble = Color(0xFF172235)
private val UserBubble = Color(0xFF25466C)

data class ChatLine(val role: String, val text: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Accent,
                onPrimary = Ink,
                background = Ink,
                onBackground = Color.White,
                surface = Panel,
                onSurface = Color.White,
                secondary = Muted
            )) {
                EldarApp()
            }
        }
    }
}

@Composable
private fun EldarApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember {
        mutableStateListOf(
            ChatLine("assistant", "Halo, aku ELDAR. Aku siap membantu. Tambahkan Gemini API key melalui pengaturan untuk mengaktifkan chat AI.")
        )
    }
    var draft by rememberSaveable { mutableStateOf("") }
    var apiKey by remember { mutableStateOf(SecureKeyStore.loadApiKey(context).orEmpty()) }
    var modelId by rememberSaveable { mutableStateOf(SecureKeyStore.loadModelId(context)) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var loading by rememberSaveable { mutableStateOf(false) }
    var modelChoices by remember { mutableStateOf<List<String>>(emptyList()) }
    var modelStatus by remember { mutableStateOf("") }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    fun sendMessage() {
        val question = draft.trim()
        if (question.isEmpty() || loading) return
        draft = ""
        messages.add(ChatLine("user", question))

        if (apiKey.isBlank()) {
            messages.add(ChatLine("assistant", "Untuk menggunakan Gemini, buka pengaturan dan masukkan API key milikmu. Key disimpan terenkripsi di perangkat."))
            return
        }

        loading = true
        scope.launch {
            try {
                val history = messages.drop(1).map {
                    GeminiTurn(if (it.role == "assistant") "model" else "user", it.text)
                }
                val answer = GeminiClient.generateText(apiKey, modelId, history)
                messages.add(ChatLine("assistant", answer))
            } catch (error: Exception) {
                messages.add(ChatLine("assistant", "Permintaan belum berhasil: " + (error.message ?: "Kesalahan tidak diketahui") + "\nPeriksa koneksi, API key, model ID, dan kuota Google AI Studio."))
            } finally {
                loading = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        Column(
            modifier = Modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(17.dp), color = PanelSoft, modifier = Modifier.size(44.dp)) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Text("✦", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("ELDAR AI", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Personal intelligence workspace", color = Muted, fontSize = 11.sp)
                }
                Surface(shape = CircleShape, color = Color(0xFF183A30)) {
                    Text(" GUEST ", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color(0xFF8DE2BB), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = { showSettings = true }) {
                    Text("SETTINGS", color = Accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Workspace", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Guest session · local preferences", color = Muted, fontSize = 11.sp)
                    }
                    Text(if (apiKey.isNotBlank()) "GEMINI READY" else "SETUP NEEDED", color = if (apiKey.isNotBlank()) Color(0xFF8DE2BB) else Color(0xFFFFD08A), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { message ->
                    MessageBubble(message)
                }
                if (loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Accent)
                            Spacer(Modifier.width(9.dp))
                            Text("ELDAR sedang berpikir…", color = Muted, fontSize = 12.sp)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Tulis pesan untuk ELDAR…", color = Muted) },
                    shape = RoundedCornerShape(25.dp),
                    maxLines = 4
                )
                Button(
                    onClick = { sendMessage() },
                    enabled = draft.isNotBlank() && !loading,
                    modifier = Modifier.padding(bottom = 4.dp).size(54.dp),
                    shape = CircleShape,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
                ) {
                    Text("➤", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            initialKey = apiKey,
            initialModel = modelId,
            models = modelChoices,
            modelStatus = modelStatus,
            onLoadModels = {
                if (apiKey.isBlank()) {
                    modelStatus = "Masukkan API key dan simpan terlebih dahulu."
                } else {
                    scope.launch {
                        modelStatus = "Memuat model dari Google AI Studio…"
                        try {
                            modelChoices = GeminiClient.listTextModels(apiKey)
                            modelStatus = "Ditemukan " + modelChoices.size + " model yang mendukung generateContent."
                        } catch (error: Exception) {
                            modelStatus = error.message ?: "Gagal memuat model."
                        }
                    }
                }
            },
            onSave = { newKey, newModel ->
                SecureKeyStore.saveApiKey(context, newKey)
                SecureKeyStore.saveModelId(context, newModel)
                apiKey = newKey.trim()
                modelId = newModel.trim().ifEmpty { SecureKeyStore.DEFAULT_MODEL }
                showSettings = false
            },
            onClose = { showSettings = false }
        )
    }
}

@Composable
private fun MessageBubble(message: ChatLine) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.88f else 0.96f),
            shape = RoundedCornerShape(
                topStart = 19.dp,
                topEnd = 19.dp,
                bottomStart = if (isUser) 19.dp else 6.dp,
                bottomEnd = if (isUser) 6.dp else 19.dp
            ),
            colors = CardDefaults.cardColors(containerColor = if (isUser) UserBubble else AssistantBubble)
        ) {
            Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                Text(
                    if (isUser) "YOU" else "ELDAR",
                    color = if (isUser) Color(0xFFB7D8FF) else Accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(message.text, color = Color(0xFFF0F4FA), fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    initialKey: String,
    initialModel: String,
    models: List<String>,
    modelStatus: String,
    onLoadModels: () -> Unit,
    onSave: (String, String) -> Unit,
    onClose: () -> Unit
) {
    var key by remember(initialKey) { mutableStateOf(initialKey) }
    var model by remember(initialModel) { mutableStateOf(initialModel) }

    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Panel,
        title = { Text("ELDAR Settings", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Gemini API", color = Accent, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("API key") },
                    placeholder = { Text("Tempel API key milikmu") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Text("Model ID", color = Accent, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Contoh: gemini-3.5-flash-lite") },
                    singleLine = true
                )
                TextButton(onClick = onLoadModels, enabled = key.isNotBlank()) {
                    Text("Muat daftar model dari API", color = Accent)
                }
                if (models.isNotEmpty()) {
                    Text("Model tersedia (pilih dengan mengetuk):", color = Muted, fontSize = 11.sp)
                    models.take(8).forEach { choice ->
                        TextButton(onClick = { model = choice }) {
                            Text(choice, color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
                if (modelStatus.isNotBlank()) Text(modelStatus, color = Muted, fontSize = 11.sp)
                Text("API key dienkripsi di perangkat menggunakan Android Keystore. Jangan membagikan key atau memasukkannya ke repository.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(key, model) },
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Ink)
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onClose) { Text("Batal", color = Muted) }
        }
    )
}
