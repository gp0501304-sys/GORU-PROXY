package com.goru.proxy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF10152B)
private val Panel = Color(0xFF1B2340)
private val Muted = Color(0xFFAAB4D0)
private val Cyan = Color(0xFF36D8D0)
private val Purple = Color(0xFF8B70FF)
private val Orange = Color(0xFFFFA45B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GoruProxyScreen() }
    }
}

@Composable
private fun GoruProxyScreen() {
    var enabled by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val gradient = Brush.linearGradient(listOf(Color(0xFF202B52), Color(0xFF11172D)))
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Cyan, secondary = Purple, background = Ink, surface = Panel
    )) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).background(
                        Brush.linearGradient(listOf(Cyan, Purple)), RoundedCornerShape(14.dp)
                    ), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Bolt, null, tint = Ink, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text("GORU PROXY", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                        Text("LIGHT • PRIVATE • SIMPLE", color = Muted, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                    IconButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Settings, "Settings", tint = Muted)
                    }
                }

                Column(
                    Modifier.fillMaxWidth().background(gradient, RoundedCornerShape(26.dp)).padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("YOUR CONNECTION", color = Muted, fontSize = 11.sp, letterSpacing = 1.7.sp)
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier.size(142.dp).background(
                            Brush.linearGradient(listOf(Cyan.copy(alpha = .18f), Purple.copy(alpha = .22f))),
                            CircleShape
                        ).padding(9.dp).background(
                            Brush.linearGradient(listOf(Color(0xFF263B61), Color(0xFF222044))),
                            CircleShape
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = { enabled = !enabled },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (enabled) Cyan else Purple,
                                contentColor = Ink
                            ),
                            modifier = Modifier.size(104.dp)
                        ) {
                            Text(if (enabled) "ON" else "GO", fontSize = 24.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    Spacer(Modifier.height(17.dp))
                    Text(if (enabled) "Preview switched ON" else "Not connected", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Tap to preview the connection control", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TinyTag("HTTP / HTTPS", Cyan)
                        TinyTag("SOCKS4 / 5", Orange)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("QUICK OVERVIEW", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("LIGHT UI", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoCard("PUBLIC IP", "—", Icons.Default.Public, Cyan, Modifier.weight(1f))
                    InfoCard("LOCATION", "—", Icons.Default.Language, Orange, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoCard("LATENCY", "— ms", Icons.Default.Bolt, Purple, Modifier.weight(1f))
                    InfoCard("PRIVACY", "Ready", Icons.Default.Lock, Cyan, Modifier.weight(1f))
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Proxy profiles", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Text("Your saved server connections", color = Muted, fontSize = 12.sp)
                    }
                    FilledTonalButton(onClick = { showInfo = true }) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Add")
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(40.dp).background(Cyan.copy(alpha = .13f), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Public, null, tint = Cyan)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("No proxy added", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Add a server to configure a profile", color = Muted, fontSize = 11.sp)
                    }
                    Text("—", color = Muted, fontSize = 20.sp)
                }
                Text(
                    "Early preview • Proxy tunnel and browser traffic routing are not active yet.",
                    color = Muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(8.dp))
            }
        }
        if (showInfo) {
            AlertDialog(
                onDismissRequest = { showInfo = false },
                title = { Text("Coming next") },
                text = { Text("Proxy profile setup and real HTTP, HTTPS, SOCKS and VPN connections will be added in the next development stage. This first screen is a lightweight UI preview.") },
                confirmButton = { TextButton(onClick = { showInfo = false }) { Text("OK") } },
                containerColor = Panel,
                titleContentColor = Color.White,
                textContentColor = Muted
            )
        }
    }
}

@Composable
private fun TinyTag(label: String, color: Color) {
    Surface(color = color.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
        Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
    }
}

@Composable
private fun InfoCard(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(17.dp)).padding(14.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(13.dp))
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(title, color = Muted, fontSize = 9.sp, letterSpacing = .8.sp)
    }
}
