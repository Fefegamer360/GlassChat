package com.fefegamer360.glasschat

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.*
import com.kyant.backdrop.backdrops.*
import com.kyant.backdrop.effects.*
import java.util.Locale

private val Ink = Color(0xFF101216)
private val Muted = Color(0xFF858B96)
private val Green = Color(0xFF28C76F)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassChatScreen(
    chats: List<ChatItem>,
    onOpenChat: (ChatItem) -> Unit,
    onScroll: (Boolean) -> Unit,
    onDisable: () -> Unit
) {
    val backdrop = rememberLayerBackdrop()
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(3) }
    var drag by remember { mutableFloatStateOf(0f) }
    val visible = chats.filter { it.name.contains(query, true) || it.message.contains(query, true) }

    Box(Modifier.fillMaxSize().background(Color(0xFFF6F7F9))) {
        Box(
            Modifier.fillMaxSize().layerBackdrop(backdrop)
                .background(Brush.verticalGradient(listOf(Color(0xFFF9FAFC), Color(0xFFECEFF4))))
        ) {
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(54.dp))
                Text("Chats", Modifier.padding(start = 22.dp, bottom = 14.dp), color = Ink, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(52.dp),
                    placeholder = { Text("Buscar", color = Muted) },
                    singleLine = true, shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFE8EAF0), unfocusedContainerColor = Color(0xFFE8EAF0)
                    )
                )
                Spacer(Modifier.height(12.dp))
                if (visible.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (chats.isEmpty()) "Abrí WhatsApp para cargar tus chats" else "No se encontraron chats", color = Muted)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { _, amount -> drag += amount },
                                onDragEnd = { if (kotlin.math.abs(drag) > 18f) onScroll(drag < 0); drag = 0f }
                            )
                        },
                        contentPadding = PaddingValues(bottom = 112.dp)
                    ) {
                        items(visible, key = { it.name }) { chat ->
                            ChatRow(chat, onClick = { onOpenChat(chat) })
                        }
                    }
                }
            }
        }
        GlassTabBar(
            backdrop = backdrop,
            selected = tab,
            onSelect = { tab = it },
            onLongPressChats = onDisable,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 18.dp)
        )
    }
}

@Composable
private fun ChatRow(chat: ChatItem, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(76.dp).background(Color.Transparent)
            .padding(start = 18.dp, end = 18.dp)
            .then(Modifier),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Color(0xFFDDE6E1)), contentAlignment = Alignment.Center) {
                    Text(chat.name.take(1).uppercase(Locale.getDefault()), color = Color(0xFF2B6C4D), fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(chat.name, color = Ink, fontWeight = if (chat.unread > 0) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(chat.time, color = if (chat.unread > 0) Green else Muted, style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(chat.message, color = Muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        if (chat.unread > 0) {
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.sizeIn(minWidth = 20.dp, minHeight = 20.dp).clip(CircleShape).background(Green).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                                Text(chat.unread.coerceAtMost(99).toString(), color = Color.White, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassTabBar(
    backdrop: LayerBackdrop,
    selected: Int,
    onSelect: (Int) -> Unit,
    onLongPressChats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = listOf("Novedades", "Llamadas", "Comunidades", "Chats", "Ajustes")
    val icons = listOf("◉", "⌕", "◎", "●", "⚙")
    Row(
        modifier = modifier.fillMaxWidth().height(70.dp)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { RoundedCornerShape(28.dp) },
                effects = {
                    vibrancy()
                    blur(22f)
                    lens(12f, 12f)
                }
            )
            .background(Color(0xBFFFFFFF), RoundedCornerShape(28.dp))
            .padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selected == index) Color(0x22FFFFFF) else Color.Transparent)
                    .pointerInput(index) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitPointerEvent()
                                val pressed = down.changes.firstOrNull { it.pressed } ?: continue
                                val start = pressed.uptimeMillis
                                var long = false
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.none { it.pressed }) {
                                        if (index == 3 && long) onLongPressChats() else onSelect(index)
                                        break
                                    }
                                    if (!long && event.changes.any { it.uptimeMillis - start > 650 }) {
                                        long = true
                                    }
                                }
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(icons[index], color = if (selected == index) Green else Color(0xFF626873), style = MaterialTheme.typography.titleMedium)
                Text(label, color = if (selected == index) Green else Color(0xFF626873), style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}
