package com.goru.proxy

import android.os.Bundle\nimport android.os.Handler\nimport android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID
import java.util.concurrent.Executors

private val Ink = Color(0xFF10152B)
private val Panel = Color(0xFF1B2340)
private val Muted = Color(0xFFAAB4D0)
private val Cyan = Color(0xFF36D8D0)
private val Purple = Color(0xFF8B70FF)
private val Orange = Color(0xFFFFA45B)
private val networkExecutor = Executors.newSingleThreadExecutor()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GoruProxyScreen() }
    }
}

@Composable
private fun GoruProxyScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var profiles by remember { mutableStateOf(ProxyProfileStore.load(context)) }
    var showAdd by remember { mutableStateOf(false) }
    var testingId by remember { mutableStateOf<String?>(null) }
    var resultText by remember { mutableStateOf("Add a proxy profile, then test its real connection.") }

    MaterialTheme(colorScheme = darkColorScheme(primary = Cyan, secondary = Purple, background = Ink, surface = Panel)) {
        Column(
            Modifier.fillMaxSize().background(Ink).verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(Brush.linearGradient(listOf(Cyan, Purple)), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Bolt, null, tint = Ink, modifier = Modifier.size(27.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("GORU PROXY", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text("AUTHENTICATED PROXY CONNECTIONS", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
            }

            Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF202B52), Color(0xFF11172D))), RoundedCornerShape(24.dp)).padding(20.dp)) {
                Text("PROXY ENGINE", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(8.dp))
                Text("HTTP • HTTPS • SOCKS4 • SOCKS5", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Username/password authentication supported where the proxy protocol provides it. Credentials are encrypted at rest with Android Keystore.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Proxy profiles", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${profiles.size} saved", color = Muted, fontSize = 11.sp)
                }
                Button(onClick = { showAdd = true }) { Text("＋ Add proxy") }
            }

            if (profiles.isEmpty()) {
                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Public, null, tint = Cyan)
                    Spacer(Modifier.width(12.dp))
                    Text("No proxy profiles yet. Add your server details to begin.", color = Muted, fontSize = 13.sp)
                }
            }

            profiles.forEach { profile ->
                Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("${profile.protocol}  •  ${profile.host}:${profile.port}", color = Muted, fontSize = 11.sp)
                            Text(if (profile.username.isBlank()) "No authentication" else "Username/password configured", color = Cyan, fontSize = 10.sp)
                        }
                        TextButton(onClick = {
                            profiles = profiles.filterNot { it.id == profile.id }
                            ProxyProfileStore.save(context, profiles)
                        }) { Text("Delete", color = Orange) }
                    }
                    Button(
                        onClick = {
                            testingId = profile.id
                            resultText = "Testing ${profile.name}…"
                            networkExecutor.execute {
                                val result = ProxyConnectionTester.test(profile)
                                Handler(Looper.getMainLooper()).post {
                                    testingId = null
                                    resultText = "${profile.name}: ${if (result.success) "CONNECTED" else "FAILED"} • ${result.message} • ${result.elapsedMs} ms"
                                }
                            }
                        },
                        enabled = testingId == null,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (testingId == profile.id) "Testing…" else "Test real connection") }
                }
            }

            Text(resultText, color = if (resultText.contains("CONNECTED")) Cyan else Muted, fontSize = 12.sp, lineHeight = 18.sp)
            Text("Connection test opens a TCP connection and negotiates the selected proxy protocol to example.com:443. This does not yet route browser or whole-phone traffic.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
        }

        if (showAdd) {
            AddProxyDialog(
                onDismiss = { showAdd = false },
                onSave = { profile ->
                    profiles = profiles + profile
                    ProxyProfileStore.save(context, profiles)
                    showAdd = false
                }
            )
        }
    }
}

@Composable
private fun AddProxyDialog(onDismiss: () -> Unit, onSave: (ProxyProfile) -> Unit) {
    var name by remember { mutableStateOf("") }
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("8080") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(ProxyProtocol.HTTP) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add proxy profile") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Profile name") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text("Protocol: $protocol") }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        ProxyProtocol.values().forEach { item ->
                            DropdownMenuItem(text = { Text(item.name) }, onClick = { protocol = item; expanded = false })
                        }
                    }
                }
                OutlinedTextField(host, { host = it }, label = { Text("Server / hostname") }, singleLine = true)
                OutlinedTextField(port, { port = it.filter(Char::isDigit).take(5) }, label = { Text("Port") }, singleLine = true)
                OutlinedTextField(username, { username = it }, label = { Text("Username (optional)") }, singleLine = true)
                OutlinedTextField(password, { password = it }, label = { Text("Password (optional)") }, singleLine = true)
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val p = port.toIntOrNull()
                if (name.isBlank() || host.isBlank() || p == null || p !in 1..65535) {
                    error = "Enter a profile name, server and valid port (1–65535)."
                } else {
                    onSave(ProxyProfile(UUID.randomUUID().toString(), name.trim(), protocol, host.trim(), p, username, password))
                }
            }) { Text("Save profile") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
