package com.smartaihub.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HubApi.loadSavedBaseUrl(this)
        setContent { NovaApp() }
    }
}

private data class ChatLine(val text: String, val user: Boolean)
private data class AgentTask(val id: String, val title: String, val completed: Boolean = false)

@Composable
fun NovaApp() {
    val nav = rememberNavController()
    val chatLines = remember {
        mutableStateListOf(
            ChatLine("Assalam-o-alaikum! Main NOVA hoon. Backend connect kar ke chat shuru karein.", false)
        )
    }
    val tasks = remember { mutableStateListOf<AgentTask>() }

    val colors = darkColorScheme(
        primary = Color(0xFF9BAAFF),
        secondary = Color(0xFF70DCC5),
        background = Color(0xFF10131C),
        surface = Color(0xFF1A2030)
    )

    MaterialTheme(colorScheme = colors) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { NovaBottomNavigation(nav) }
        ) { padding ->
            NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                composable("home") { HomeScreen(nav) }
                composable("chat") { ChatScreen(chatLines) }
                composable("tasks") { TasksScreen(tasks) }
                composable("tools") { IntegrationsScreen(nav) }
                composable("permissions") { PermissionsScreen() }
                composable("studio") { StudioScreen() }
                composable("history") { HistoryScreen(chatLines) }
                composable("settings") { SettingsScreen() }
            }
        }
    }
}

@Composable
private fun NovaBottomNavigation(nav: NavHostController) {
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    NavigationBar {
        val destinations = listOf(
            Triple("home", "Home", Icons.Default.Home),
            Triple("chat", "Chat", Icons.Default.Chat),
            Triple("tasks", "Tasks", Icons.Default.CheckCircle),
            Triple("tools", "Tools", Icons.Default.Extension)
        )
        destinations.forEach { (route, label, icon) ->
            NavigationBarItem(
                selected = current == route,
                onClick = { nav.navigate(route) { launchSingleTop = true } },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun Page(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        content()
    }
}

@Composable
private fun HubCard(
    title: String,
    detail: String,
    icon: ImageVector,
    onClick: () -> Unit = {}
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(27.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    Page("NOVA Personal AI", "Aap ka mobile-first AI workspace") {
        Card(shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("NOVA AI Assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("AI chat, specialist agents, speech input, tasks aur app settings aik jagah.")
                Button(onClick = { nav.navigate("chat") }) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("NOVA se baat karein")
                }
            }
        }
        HubCard("Agent Tasks", "Tasks banayein aur track karein", Icons.Default.TaskAlt) { nav.navigate("tasks") }
        HubCard("Integrations & Tools", "Tool catalogue aur connection status", Icons.Default.Extension) { nav.navigate("tools") }
        HubCard("Permission Center", "Mic permission aur sensitive-action policy", Icons.Default.Security) { nav.navigate("permissions") }
        HubCard("AI Studio", "Image, video aur voice provider information", Icons.Default.Palette) { nav.navigate("studio") }
        HubCard("Activity History", "Is session ke chat messages", Icons.Default.History) { nav.navigate("history") }
        HubCard("Settings", "Backend connection aur model status", Icons.Default.Settings) { nav.navigate("settings") }
        Text(
            "No coins, credits, ya in-app token wallet.",
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ChatScreen(lines: MutableList<ChatLine>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var selectedAgent by remember { mutableStateOf("auto") }
    var agentMenuOpen by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("") }
    var ttsReady by remember { mutableStateOf(false) }

    val agents = listOf(
        "auto", "general", "research", "notes", "coding", "website", "planning",
        "android", "screen", "security", "automation"
    )

    val tts = remember(context) {
        TextToSpeech(context) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                message = listOf(message, spoken).filter { it.isNotBlank() }.joinToString(" ")
                voiceStatus = "Voice text message mein add ho gaya. Send karne se pehle text check karein."
            } else {
                voiceStatus = "Voice input mein text nahi mila."
            }
        }
    }

    val launchRecognition: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to NOVA")
        }
        runCatching { speechLauncher.launch(intent) }
            .onFailure { voiceStatus = "Is device par speech recognition service available nahi." }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchRecognition()
        else voiceStatus = "Microphone permission allow nahi hui. Voice input use nahi ho sakta."
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("NOVA Chat", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            "Message aap ke configured backend ko bheja jata hai. API key APK mein store nahi hoti.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Agent: ")
            TextButton(onClick = { agentMenuOpen = true }) { Text(selectedAgent.uppercase() + "  ·  change") }
            DropdownMenu(expanded = agentMenuOpen, onDismissRequest = { agentMenuOpen = false }) {
                agents.forEach { agent ->
                    DropdownMenuItem(
                        text = { Text(agent.uppercase()) },
                        onClick = {
                            selectedAgent = agent
                            agentMenuOpen = false
                        }
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            itemsIndexed(lines) { index, line ->
                Surface(
                    color = if (line.user) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(line.text, Modifier.weight(1f).padding(3.dp))
                        if (!line.user) {
                            IconButton(
                                enabled = ttsReady,
                                onClick = {
                                    val locale = Locale.getDefault()
                                    tts.language = if (tts.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE) locale else Locale.US
                                    tts.speak(line.text, TextToSpeech.QUEUE_FLUSH, null, "nova-reply-$index")
                                }
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "Read answer aloud")
                            }
                        }
                    }
                }
            }
        }

        if (voiceStatus.isNotBlank()) {
            Text(voiceStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Apna message likhein") },
                maxLines = 4
            )
            Spacer(Modifier.width(4.dp))
            IconButton(
                enabled = !busy,
                onClick = {
                    if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        launchRecognition()
                    } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            ) { Icon(Icons.Default.Mic, contentDescription = "Speak message") }
            IconButton(
                enabled = !busy && message.isNotBlank(),
                onClick = {
                    val prompt = message.trim()
                    if (prompt.isNotEmpty()) {
                        val previousHistory = lines.takeLast(19).map {
                            (if (it.user) "user" else "assistant") to it.text
                        }
                        lines.add(ChatLine(prompt, true))
                        message = ""
                        busy = true
                        voiceStatus = ""
                        scope.launch {
                            val reply = runCatching {
                                HubApi.chat(prompt, selectedAgent, previousHistory + ("user" to prompt))
                            }.getOrElse { "Request complete nahi ho saki: ${it.message ?: "unknown error"}" }
                            lines.add(ChatLine(reply, false))
                            busy = false
                        }
                    }
                }
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(22.dp))
                else Icon(Icons.Default.Send, contentDescription = "Send message")
            }
        }
    }
}

@Composable
private fun TasksScreen(tasks: MutableList<AgentTask>) {
    var title by remember { mutableStateOf("") }
    Page("Agent Tasks", "Task planning aur tracking") {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Task ka naam") }
        )
        Button(onClick = {
            if (title.isNotBlank()) {
                tasks.add(AgentTask(UUID.randomUUID().toString(), title.trim()))
                title = ""
            }
        }) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Task add karein")
        }
        Text("Tasks filhal app session mein save rehte hain.", style = MaterialTheme.typography.bodySmall)
        tasks.forEachIndexed { index, task ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = task.completed,
                        onCheckedChange = { checked -> tasks[index] = task.copy(completed = checked) }
                    )
                    Column(Modifier.weight(1f)) {
                        Text(task.title)
                        Text(
                            if (task.completed) "Completed" else "Pending",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { tasks.removeAt(index) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task")
                    }
                }
            }
        }
    }
}

private val toolNames = listOf(
    "Web search", "Web page reader", "Research summarizer", "Email draft", "Calendar event draft",
    "Task planner", "Task tracker", "Document summarizer", "PDF question answering", "Text rewriting",
    "Translation", "Code explanation", "Code generation", "Data analysis", "Spreadsheet helper",
    "Image generation provider", "Video generation provider", "Voice generation provider", "Speech transcription",
    "Meeting notes", "Reminder draft", "File organizer", "Cloud storage connector", "Google account connector",
    "Microsoft account connector", "GitHub connector", "Slack connector", "Notion connector", "MCP server connector",
    "Webhook connector", "Website form assistant", "Browser workflow assistant", "Notification sender",
    "Export report", "Activity audit"
)

@Composable
private fun IntegrationsScreen(nav: NavHostController) {
    Page("Integrations & Tools", "Tool catalogue. External services ko chalane ke liye real provider/account connection abhi configure karna hoga.") {
        toolNames.forEachIndexed { index, name ->
            HubCard("${index + 1}. $name", "Catalogue item · abhi connected nahi", Icons.Default.Extension)
        }
        Button(onClick = { nav.navigate("settings") }) { Text("Backend settings") }
    }
}

@Composable
private fun PermissionsScreen() {
    Page("Permission Center", "Sensitive actions user ki clear approval ke baghair execute nahi honge.") {
        HubCard("Microphone", "Voice input mic button dabane par aur Android permission ke baad shuru hota hai.", Icons.Default.Mic)
        HubCard("Screen sharing", "Android MediaProjection screen capture is starter build mein abhi implemented nahi.", Icons.Default.Security)
        HubCard("Account data read", "Real account access ke liye authorized OAuth connection aur scopes required hain.", Icons.Default.VerifiedUser)
        HubCard("Email ya message send", "Har send se pehle user confirmation required hogi.", Icons.Default.Security)
        HubCard("Content publish", "Publish se pehle user confirmation required hogi.", Icons.Default.Security)
        HubCard("Purchase ya payment", "Is starter app mein purchase ya payment execution implemented nahi.", Icons.Default.Security)
        HubCard("Files delete ya account change", "Sensitive changes ke liye explicit confirmation required hogi.", Icons.Default.Security)
    }
}

@Composable
private fun StudioScreen() {
    Page("AI Studio", "Creative provider integrations ko secure backend par configure karein.") {
        HubCard("Image generation", "Image provider API aur backend implementation required", Icons.Default.Image)
        HubCard("Video generation", "Video provider API aur backend implementation required", Icons.Default.Movie)
        HubCard("Voice generation", "Android device Text-to-Speech available", Icons.Default.VolumeUp)
        HubCard("Speech to text", "Android speech recognition activity available", Icons.Default.GraphicEq)
        HubCard("Writing studio", "Configured chat backend ke zariye available", Icons.Default.AutoAwesome)
    }
}

@Composable
private fun HistoryScreen(lines: List<ChatLine>) {
    Page("Activity History", "Current app session ke chat messages. Permanent database abhi configured nahi.") {
        if (lines.isEmpty()) {
            Text("Abhi koi chat activity nahi.")
        } else {
            lines.forEachIndexed { index, line ->
                HubCard(
                    title = if (line.user) "You · Message ${index + 1}" else "NOVA · Reply ${index + 1}",
                    detail = line.text,
                    icon = if (line.user) Icons.Default.Chat else Icons.Default.History
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    val context = LocalContext.current
    var url by remember { mutableStateOf(HubApi.baseUrl) }
    var status by remember { mutableStateOf("Backend status abhi check nahi hua.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Page("Settings", "Backend connection configuration") {
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Backend base URL") },
            placeholder = { Text("http://10.0.2.2:3000/") },
            singleLine = true
        )
        Button(
            enabled = !busy,
            onClick = {
                val validationError = HubApi.saveBaseUrl(context, url)
                if (validationError != null) {
                    status = validationError
                } else {
                    busy = true
                    scope.launch {
                        status = HubApi.health()
                        busy = false
                    }
                }
            }
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Save & test connection")
        }
        Text(status)
        Text(
            "Android Emulator par host computer ke liye 10.0.2.2 use hota hai. Physical phone par backend computer ka LAN IP aur same Wi-Fi use karein.",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "AI_BASE_URL, AI_MODEL aur optional AI_API_KEY backend ki .env file mein rakhein. API key kabhi APK ya GitHub source mein commit na karein.",
            color = MaterialTheme.colorScheme.secondary,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
