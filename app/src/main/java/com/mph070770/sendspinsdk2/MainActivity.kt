package com.mph070770.sendspinsdk2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mph070770.sendspinsdk2.ui.SendspinViewModel

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<SendspinViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                SendspinScreen(
                    state = state,
                    onConnect = viewModel::connect,
                    onDisconnect = viewModel::disconnect,
                    onSetVolume = viewModel::setVolume,
                    onSetMuted = viewModel::setMuted,
                )
            }
        }
    }
}

@Composable
private fun SendspinScreen(
    state: com.mph070770.sendspinsdk2.ui.SendspinUiState,
    onConnect: (String) -> Unit,
    onDisconnect: () -> Unit,
    onSetVolume: (Int) -> Unit,
    onSetMuted: (Boolean) -> Unit,
) {
    var manualUrl by remember(state.settings.lastServerUrl) { mutableStateOf(state.settings.lastServerUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Sendspin Android", style = MaterialTheme.typography.headlineSmall)
        Text("Connection: ${state.connectionState}")
        state.statusMessage?.let { Text("Status: $it") }

        OutlinedTextField(
            value = manualUrl,
            onValueChange = { manualUrl = it },
            label = { Text("Server URL") },
            placeholder = { Text("192.168.1.100:8928/sendspin") },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onConnect(manualUrl) }) { Text("Connect") }
            Button(onClick = onDisconnect) { Text("Disconnect") }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Player controls")
                Text("Volume: ${state.settings.playerVolume}%")
                Slider(
                    value = state.settings.playerVolume.toFloat(),
                    onValueChange = { onSetVolume(it.toInt()) },
                    valueRange = 0f..100f,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Muted")
                    Switch(
                        checked = state.settings.playerMuted,
                        onCheckedChange = onSetMuted,
                    )
                }
            }
        }

        Text("Discovered servers")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.discoveredServers) { server ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(server.name)
                        Text(server.websocketUrl)
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(onClick = { onConnect(server.websocketUrl) }) {
                            Text("Connect")
                        }
                    }
                }
            }
        }
    }
}
