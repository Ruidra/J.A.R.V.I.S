package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.domain.FocusGuardManager
import com.example.domain.HumanDeviceController
import com.example.domain.JarvisAutomationBridge
import com.example.domain.JarvisRuntimeCore
import java.util.Locale

class JarvisAccessibilityService : AccessibilityService(), HumanDeviceController {

    private var lastBlockHandledPackage: String? = null
    private var lastBlockHandledTime: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        JarvisAutomationBridge.attachAccessibilityController(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            if (pkg == packageName || pkg == "com.android.systemui") return

            val focusGuard = FocusGuardManager.getInstance(applicationContext)
            if (focusGuard.isPackageBlockedNow(pkg)) {
                val now = System.currentTimeMillis()
                if (pkg == lastBlockHandledPackage && (now - lastBlockHandledTime) < 1800L) {
                    return
                }
                lastBlockHandledPackage = pkg
                lastBlockHandledTime = now

                val blockedLabel = focusGuard.recordBlockedAttempt(pkg)
                performGlobalAction(GLOBAL_ACTION_HOME)

                val core = JarvisRuntimeCore.getInstance(applicationContext)
                val isBn = core.voiceEngine.isBanglaPreferred()
                val msg = if (isBn) {
                    "ফোকাস গার্ড চালু আছে, বস! এখন $blockedLabel ব্যবহার করা যাবে না। মনোযোগ ধরে রাখো! 🛡️✨"
                } else {
                    "Focus Guard blocked $blockedLabel! Stay locked in on your goal, Boss! 🛡️✨"
                }
                core.setLatestResponse(msg)
                core.voiceEngine.speak(msg)
            }
        }
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        JarvisAutomationBridge.attachAccessibilityController(null)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        JarvisAutomationBridge.attachAccessibilityController(null)
        super.onDestroy()
    }

    // =====================================================
    // HUMAN-LIKE DEVICE AUTOMATION IMPLEMENTATION
    // =====================================================

    override fun performGlobalHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    override fun performGlobalBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    override fun performGlobalRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    override fun performGlobalNotifications(): Boolean = performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)

    override fun performGlobalQuickSettings(): Boolean = performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)

    override fun performGlobalScreenshot(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
        } else {
            false
        }
    }

    override fun performGlobalLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    override fun tapByText(targetText: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val query = targetText.trim().lowercase(Locale.getDefault())
        if (query.isBlank()) return false

        val matchedNode = findBestMatchingNode(root, query) ?: return false

        // Walk up to find a clickable parent if the node itself isn't clickable
        var clickableNode: AccessibilityNodeInfo? = matchedNode
        while (clickableNode != null && !clickableNode.isClickable) {
            clickableNode = clickableNode.parent
        }

        if (clickableNode != null && clickableNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }

        // Fallback: dispatch an actual human-like finger tap gesture at node bounds center
        val rect = Rect()
        matchedNode.getBoundsInScreen(rect)
        if (!rect.isEmpty && rect.width() > 0 && rect.height() > 0) {
            return dispatchTapGesture(rect.exactCenterX(), rect.exactCenterY())
        }
        return false
    }

    private fun findBestMatchingNode(node: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val text = node.text?.toString()?.lowercase(Locale.getDefault()) ?: ""
        val desc = node.contentDescription?.toString()?.lowercase(Locale.getDefault()) ?: ""
        val hint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            node.hintText?.toString()?.lowercase(Locale.getDefault()) ?: ""
        } else ""

        if (text == query || desc == query) return node
        if (text.contains(query) || desc.contains(query) || hint.contains(query)) return node

        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findBestMatchingNode(child, query)
            if (found != null) return found
        }
        return null
    }

    private fun dispatchTapGesture(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    override fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        val target = if (focused != null && focused.isEditable) {
            focused
        } else {
            findFirstEditableNode(root)
        } ?: return false

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun findFirstEditableNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isEditable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findFirstEditableNode(child)
            if (found != null) return found
        }
        return null
    }

    override fun scroll(direction: String): Boolean {
        val metrics = resources.displayMetrics
        val w = metrics.widthPixels.toFloat()
        val h = metrics.heightPixels.toFloat()

        val (startX, startY, endX, endY) = when (direction.lowercase(Locale.US)) {
            "up" -> listOf(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.78f)
            "left" -> listOf(w * 0.82f, h * 0.5f, w * 0.18f, h * 0.5f)
            "right" -> listOf(w * 0.18f, h * 0.5f, w * 0.82f, h * 0.5f)
            else -> listOf(w * 0.5f, h * 0.78f, w * 0.5f, h * 0.25f) // "down" -> finger swipes up
        }

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 320L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    override fun readScreenSummary(): String {
        val root = rootInActiveWindow ?: return ""
        val snippets = LinkedHashSet<String>()
        collectReadableText(root, snippets)
        return snippets.take(12).joinToString(". ")
    }

    private fun collectReadableText(node: AccessibilityNodeInfo, out: MutableSet<String>) {
        if (out.size >= 15) return
        val txt = node.text?.toString()?.trim()
        if (!txt.isNullOrBlank() && txt.length >= 2) {
            out.add(txt)
        } else {
            val desc = node.contentDescription?.toString()?.trim()
            if (!desc.isNullOrBlank() && desc.length >= 2) {
                out.add(desc)
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectReadableText(child, out)
        }
    }
}
