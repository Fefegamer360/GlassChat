package com.fefegamer360.glasschat

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.core.app.ActivityCompat

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF32D583),
                background = Color(0xFF101114),
                surface = Color(0xFF191B20)
            )) {
                SettingsScreen(
                    overlayGranted = { Settings.canDrawOverlays(this) },
                    accessibilityEnabled = { isAccessibilityEnabled() },
                    openOverlay = { startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) },
                    openAccessibility = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                )
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, WhatsAppAccessibilityService::class.java)
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == expected }
    }
}

@Composable
private fun SettingsScreen(
    overlayGranted: () -> Boolean,
    accessibilityEnabled: () -> Boolean,
    openOverlay: () -> Unit,
    openAccessibility: () -> Unit
) {
    var refresh by remember { mutableIntStateOf(0) }
    val overlay = remember(refresh) { overlayGranted() }
    val accessibility = remember(refresh) { accessibilityEnabled() }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF101114)) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Spacer(Modifier.height(18.dp))
            Text("GlassChat", style = MaterialTheme.typography.headlineLarge, color = Color.White)
            Text("Una apariencia Liquid Glass para tu lista de chats de WhatsApp.", color = Color(0xFFB8BBC3))
            PermissionCard("Mostrar sobre otras apps", overlay, "Permite que GlassChat se dibuje encima de WhatsApp.", openOverlay)
            PermissionCard("Servicio de accesibilidad", accessibility, "Lee únicamente los textos visibles para reconstruir la lista y permitir abrir chats.", openAccessibility)
            Button(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) { Text("Actualizar estado") }
            Text("Privacidad: el procesamiento es local. No se envían mensajes ni datos a servidores y no se guarda el contenido.", color = Color(0xFF9297A2), style = MaterialTheme.typography.bodySmall)
            Text("Abrí WhatsApp después de habilitar ambos permisos. Mantené pulsado «Chats» para desactivar la skin durante esa sesión.", color = Color(0xFF9297A2), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PermissionCard(title: String, enabled: Boolean, description: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1E24)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(description, color = Color(0xFFB3B7C0), style = MaterialTheme.typography.bodySmall)
            }
            Text(if (enabled) "ACTIVO" else "PENDIENTE", color = if (enabled) Color(0xFF32D583) else Color(0xFFFFB454), style = MaterialTheme.typography.labelSmall)
        }
    }
}
