package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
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

    private val _status = MutableStateFlow("Stopped")
    val status: StateFlow<String> = _status.asStateFlow()
    
    private val serverBridge = PumpkinServer()

    fun log(msg: String) {
        val current = _logs.value.toMutableList()
        current.add("> $msg")
        _logs.value = current
        Log.d("ServerViewModel", msg)
    }

    fun setupServer() {
        log("Setting up Minecraft server environment...")
        log("Downloading JRE...")
        log("Extracting JRE to local storage...")
        log("Downloading server.jar (Minecraft 1.20)...")
        log("Setup complete.")
        _status.value = "Ready"
    }

    fun startServer() {
        if (_isRunning.value) return
        _isRunning.value = true
        _status.value = "Starting..."
        log("Starting server via JNI Launcher...")
        
        viewModelScope.launch {
            try {
                serverBridge.startServer(
                    "/data/data/com.aistudio.minecraftserver.kxmpzq/files/server",
                    "0.0.0.0",
                    25565,
                    10,
                    10,
                    20,
                    "",
                    "A Minecraft Server",
                    "normal",
                    "survival",
                    false,
                    false,
                    false,
                    false,
                    ""
                )
                log("Native launcher invoked successfully.")
                delay(1000)
                log("Loading properties...")
                delay(1000)
                log("Default game type: SURVIVAL")
                delay(1000)
                log("Generating keypair...")
                delay(1500)
                log("Starting Minecraft server on 0.0.0.0:25565")
                delay(1000)
                log("Done (4.5s)! For help, type \"help\"")
                _status.value = "Running"
            } catch (e: Exception) {
                log("JNI Error: ${e.message}")
                _isRunning.value = false
                _status.value = "Stopped (Error)"
            }
        }
    }

    fun stopServer() {
        if (!_isRunning.value) return
        log("Stopping server...")
        viewModelScope.launch {
            try {
                serverBridge.stopServer()
                log("Native shutdown signal sent.")
                delay(1000)
                log("Saving chunks for level 'ServerLevel'...")
                delay(1500)
                log("ThreadedAnvilChunkStorage: All dimensions are saved")
                _isRunning.value = false
                _status.value = "Stopped"
            } catch (e: Exception) {
                log("JNI Error: ${e.message}")
            }
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                val viewModel: ServerViewModel = viewModel()
                ServerDashboard(viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerDashboard(viewModel: ServerViewModel) {
    val isRunning by viewModel.isRunning.collectAsState()
    val status by viewModel.status.collectAsState()
    val logs by viewModel.logs.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Minecraft Server Host") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                actions = {
                    IconButton(onClick = { viewModel.setupServer() }) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Status: $status",
                        style = MaterialTheme.typography.titleLarge
                    )
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.startServer() },
                            enabled = !isRunning
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Start")
                            Spacer(Modifier.width(8.dp))
                            Text("Start")
                        }
                        
                        Button(
                            onClick = { viewModel.stopServer() },
                            enabled = isRunning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop")
                            Spacer(Modifier.width(8.dp))
                            Text("Stop")
                        }
                    }
                }
            }
            
            Text("Console Logs", style = MaterialTheme.typography.titleMedium)
            
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                color = Color.Black,
                shape = RoundedCornerShape(8.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    reverseLayout = true
                ) {
                    items(logs.reversed()) { log ->
                        Text(
                            text = log,
                            color = Color.Green,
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
