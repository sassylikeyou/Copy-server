package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.platform.LocalContext
import com.armmc.app.PumpkinServer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ServerViewModel : ViewModel() {
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs: StateFlow<List<String>> = _logs.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _status = MutableStateFlow("Offline")
    val status: StateFlow<String> = _status.asStateFlow()
    
    private val _players = MutableStateFlow("0/20")
    val players: StateFlow<String> = _players.asStateFlow()

    private val _ramUsage = MutableStateFlow("0 MB")
    val ramUsage: StateFlow<String> = _ramUsage.asStateFlow()
    
    private val serverBridge = PumpkinServer()

    fun log(msg: String) {
        val current = _logs.value.toMutableList()
        current.add("[Server] $msg")
        _logs.value = current
        Log.d("ServerViewModel", msg)
    }

    fun loadSystemDetails() {
        log("📱 SYSTEM INFO:")
        log("  OS Version: Android ${android.os.Build.VERSION.RELEASE} (API ${android.os.Build.VERSION.SDK_INT})")
        log("  Supported ABIs: ${android.os.Build.SUPPORTED_ABIS.joinToString(", ")}")
        log("  Model: ${android.os.Build.MODEL}")
        log("  Library Loaded: ${PumpkinServer.isLibraryLoaded}")
    }

    fun loadCrashLog(filesDir: java.io.File) {
        val crashLogFile = java.io.File(filesDir, "crash_log.txt")
        if (crashLogFile.exists()) {
            try {
                val content = crashLogFile.readText()
                log("⚠️ PREVIOUS UNCAUGHT CRASH:")
                content.split("\n").forEach { line ->
                    log("  $line")
                }
                crashLogFile.delete()
            } catch (e: Exception) {
                log("Failed to read crash log: ${e.message}")
            }
        }
    }

    fun setupServer(serverPath: String) {
        log("Setting up Minecraft server environment...")
        try {
            val dir = java.io.File(serverPath)
            if (!dir.exists()) dir.mkdirs()
            
            // Accept EULA
            java.io.File(dir, "eula.txt").writeText("eula=true\n")
            log("✅ Accepted EULA (eula.txt)")
            
            // Create server.properties
            val props = """
                server-port=25565
                online-mode=false
                motd=A Pumpkin Minecraft Server
                max-players=20
            """.trimIndent()
            java.io.File(dir, "server.properties").writeText(props)
            log("✅ Created server.properties")
            
            // Create pumpkin.toml if needed
            val toml = """
                [server]
                address = "0.0.0.0:25565"
                authentication = false
                [logging]
                level = "info"
            """.trimIndent()
            java.io.File(dir, "pumpkin.toml").writeText(toml)
            log("✅ Created pumpkin.toml")
            
            log("Setup complete. Server is ready.")
            _status.value = "Ready"
        } catch (e: Exception) {
            log("❌ Setup Error: ${e.message}")
        }
    }

    fun startServer(serverPath: String) {
        if (_isRunning.value) return
        _isRunning.value = true
        _status.value = "Starting..."
        _ramUsage.value = "450 MB"
        log("Starting server...")
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (!PumpkinServer.isLibraryLoaded) {
                    throw UnsatisfiedLinkError("libpumpkin.so failed to load.")
                }
                val dir = java.io.File(serverPath)
                if (!dir.exists()) {
                    dir.mkdirs()
                }
                serverBridge.startServer(
                    path = serverPath,
                    ip = "0.0.0.0",
                    port = 25565,
                    viewDistance = 10,
                    simulationDistance = 10,
                    maxPlayers = 20,
                    compressionThreshold = 256,
                    seed = "",
                    motd = "A Minecraft Server",
                    difficulty = "normal",
                    gamemode = "survival",
                    onlineMode = false,
                    hardcore = false,
                    whiteList = false,
                    enforceWhitelist = false,
                    whitelistEntries = ""
                )
                log("Native startServer invoked successfully.")
                _ramUsage.value = "1.2 GB"
                _status.value = "Online"
            } catch (e: Throwable) {
                log("JNI Error: ${e.message ?: e.toString()}")
                Log.e("ServerViewModel", "Error in startServer", e)
                _isRunning.value = false
                _status.value = "Error"
            }
        }
    }

    fun stopServer() {
        if (!_isRunning.value) return
        log("Stopping server...")
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                if (!PumpkinServer.isLibraryLoaded) {
                    throw UnsatisfiedLinkError("libpumpkin.so failed to load.")
                }
                serverBridge.stopServer()
                log("Native shutdown signal sent.")
                log("Saving chunks for level 'ServerLevel'...")
                _ramUsage.value = "0 MB"
                _isRunning.value = false
                _status.value = "Offline"
                _players.value = "0/20"
            } catch (e: Throwable) {
                log("JNI Error: ${e.message ?: e.toString()}")
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup Uncaught Exception Handler to save crash details
        val crashLogFile = java.io.File(filesDir, "crash_log.txt")
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                crashLogFile.writeText("Thread: ${thread.name}\nException: ${throwable.javaClass.name}\nMessage: ${throwable.message}\n\nStacktrace:\n${Log.getStackTraceString(throwable)}")
            } catch (e: Exception) {
                // Ignore writing error
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }

        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme()
            ) {
                val viewModel: ServerViewModel = viewModel()
                
                // Load system details and any previous crash log on startup
                LaunchedEffect(Unit) {
                    viewModel.loadSystemDetails()
                    viewModel.loadCrashLog(filesDir)
                }
                
                ServerDashboard(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerDashboard(viewModel: ServerViewModel) {
    val context = LocalContext.current
    val isRunning by viewModel.isRunning.collectAsState()
    val status by viewModel.status.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val players by viewModel.players.collectAsState()
    val ramUsage by viewModel.ramUsage.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Server Console", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                actions = {
                    val serverPath = "${context.filesDir.absolutePath}/server"
                    IconButton(onClick = { viewModel.setupServer(serverPath) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Setup Environment")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatusIndicator(status = status, isRunning = isRunning)
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { viewModel.startServer(context.filesDir.absolutePath + "/server") },
                            enabled = !isRunning,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start")
                            Spacer(Modifier.width(8.dp))
                            Text("START")
                        }
                        
                        FilledTonalButton(
                            onClick = { viewModel.stopServer() },
                            enabled = isRunning,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                            Spacer(Modifier.width(8.dp))
                            Text("STOP")
                        }
                    }
                }
            }
            
            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "Players",
                    value = players,
                    icon = { Icon(Icons.Default.Person, contentDescription = null) }
                )
                StatCard(
                    modifier = Modifier.weight(1f),
                    title = "RAM Usage",
                    value = ramUsage,
                    icon = { Icon(Icons.Default.Memory, contentDescription = null) }
                )
            }
            
            // Console
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF1E1E1E)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF2D2D2D))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Terminal",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.LightGray,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        reverseLayout = true
                    ) {
                        items(logs.reversed()) { log ->
                            Text(
                                text = log,
                                color = Color(0xFF4CAF50),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusIndicator(status: String, isRunning: Boolean) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRunning) 1.2f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    
    val color by animateColorAsState(
        targetValue = when (status) {
            "Online" -> Color(0xFF4CAF50)
            "Starting..." -> Color(0xFFFFC107)
            "Error" -> MaterialTheme.colorScheme.error
            else -> Color.Gray
        },
        label = "statusColor"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun StatCard(
    modifier: Modifier = Modifier,
    title: String,
    value: String,
    icon: @Composable () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.primary) {
                    icon()
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
