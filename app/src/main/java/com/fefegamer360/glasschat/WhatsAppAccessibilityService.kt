package com.fefegamer360.glasschat

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

data class ChatItem(val name: String, val message: String, val time: String, val unread: Int = 0)

class WhatsAppAccessibilityService : AccessibilityService(), LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    private val handler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var overlay: ComposeView? = null
    private var active = false
    private var suppressedForSession = false
    private var lastScroll = 0L
    private var chats: List<ChatItem> = emptyList()
    private val whatsapp = "com.whatsapp"

    override fun onServiceConnected() {
        super.onServiceConnected()
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString()
        if (packageName != whatsapp) {
            if (active) hideOverlay()
            suppressedForSession = false
            return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && !active) {
            suppressedForSession = false
        }
        if (suppressedForSession) return
        if (!active) showOverlay()
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED) {
            handler.removeCallbacks(refreshRunnable)
            handler.postDelayed(refreshRunnable, 120)
        }
    }

    private val refreshRunnable = Runnable {
        chats = readVisibleChats()
        overlay?.setContent { GlassChatScreen(
            chats = chats,
            onOpenChat = { openChat(it) },
            onScroll = { forward -> scrollWhatsApp(forward) },
            onDisable = { suppressedForSession = true; hideOverlay() }
        ) }
    }

    private fun showOverlay() {
        if (active || suppressedForSession) return
        val view = ComposeView(this).apply {
            // AccessibilityService is not a LifecycleOwner by default. ComposeView needs
            // an explicit owner when attached directly to a WindowManager overlay.
            Class.forName("androidx.savedstate.ViewTreeSavedStateRegistryOwner")
                .getMethod("set", android.view.View::class.java, SavedStateRegistryOwner::class.java)
                .invoke(null, this, this@WhatsAppAccessibilityService)
            Class.forName("androidx.lifecycle.ViewTreeLifecycleOwner")
                .getMethod("set", android.view.View::class.java, LifecycleOwner::class.java)
                .invoke(null, this, this@WhatsAppAccessibilityService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent { GlassChatScreen(chats, ::openChat, ::scrollWhatsApp) { suppressedForSession = true; hideOverlay() } }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        try {
            windowManager?.addView(view, params)
            overlay = view
            active = true
            handler.postDelayed(refreshRunnable, 250)
        } catch (_: Exception) { active = false }
    }

    private fun hideOverlay() {
        handler.removeCallbacks(refreshRunnable)
        overlay?.let { try { windowManager?.removeView(it) } catch (_: Exception) { } }
        overlay = null
        active = false
    }

    private fun readVisibleChats(): List<ChatItem> {
        val root = rootInActiveWindow ?: return emptyList()
        val result = mutableListOf<ChatItem>()
        fun visit(node: AccessibilityNodeInfo?) {
            if (node == null || result.size >= 35) return
            val texts = mutableListOf<String>()
            fun collect(n: AccessibilityNodeInfo, depth: Int) {
                if (depth > 5) return
                val value = (n.text ?: n.contentDescription)?.toString()?.trim()
                if (!value.isNullOrBlank() && value.length < 180 && value !in texts) texts += value
                for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, depth + 1) }
            }
            if (node.childCount > 0) {
                collect(node, 0)
                val candidate = texts.firstOrNull { it.length in 2..45 && !it.contains("WhatsApp") && !it.matches(Regex("\\d{1,2}:\\d{2}")) }
                if (candidate != null && texts.size >= 2 && result.none { it.name.equals(candidate, true) }) {
                    val rest = texts.filterNot { it == candidate }
                    val time = rest.firstOrNull { it.matches(Regex("\\d{1,2}:\\d{2}|Ayer|Ayer|lun|mar|mié|jue|vie|sáb|dom", RegexOption.IGNORE_CASE)) } ?: ""
                    val message = rest.firstOrNull { it != time && it.length > 2 } ?: ""
                    val unread = rest.firstOrNull { it.matches(Regex("\\d{1,3}")) }?.toIntOrNull() ?: 0
                    result += ChatItem(candidate, message, time, unread)
                }
            }
            for (i in 0 until node.childCount) visit(node.getChild(i))
        }
        try { visit(root) } catch (_: Exception) { }
        return result.distinctBy { it.name }.take(25)
    }

    private fun openChat(chat: ChatItem) {
        val root = rootInActiveWindow ?: return
        val target = findNode(root, chat.name) ?: return
        val clicked = target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        if (!clicked) {
            val bounds = Rect()
            target.getBoundsInScreen(bounds)
            if (!bounds.isEmpty) {
                val path = Path().apply { moveTo(bounds.exactCenterX(), bounds.exactCenterY()) }
                val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, 60)).build()
                dispatchGesture(gesture, null, null)
            }
        }
        handler.postDelayed({ hideOverlay() }, 80)
    }

    private fun findNode(node: AccessibilityNodeInfo?, text: String): AccessibilityNodeInfo? {
        if (node == null) return null
        val own = (node.text ?: node.contentDescription)?.toString()
        if (own.equals(text, true) && node.isClickable) return node
        for (i in 0 until node.childCount) findNode(node.getChild(i), text)?.let { return it }
        return null
    }

    private fun scrollWhatsApp(forward: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastScroll < 150) return
        lastScroll = now
        val root = rootInActiveWindow ?: return
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        if (!root.performAction(action)) {
            fun scroll(node: AccessibilityNodeInfo?): Boolean {
                if (node == null) return false
                if (node.isScrollable && node.performAction(action)) return true
                for (i in 0 until node.childCount) if (scroll(node.getChild(i))) return true
                return false
            }
            scroll(root)
        }
        handler.postDelayed(refreshRunnable, 220)
    }

    override fun onInterrupt() = hideOverlay()
    override fun onDestroy() {
        hideOverlay()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }
}
