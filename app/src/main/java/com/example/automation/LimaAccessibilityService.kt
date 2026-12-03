package com.example.automation

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Context
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AutomationResult(
    val success: Boolean,
    val message: String
)

class LimaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event?.packageName?.toString()?.let { pkg ->
            _activePackage.value = pkg
        }
    }

    override fun onInterrupt() {
        // Respect system interruption
    }

    override fun onDestroy() {
        super.onDestroy()
        if (instance === this) {
            instance = null
        }
        _isConnected.value = false
    }

    private fun isDeviceSecurityRestricted(): String? {
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguard?.isKeyguardLocked == true) {
            return "Lock screen is active. LIMA cannot automate actions while the device is locked."
        }
        val pkg = rootInActiveWindow?.packageName?.toString()?.lowercase().orEmpty()
        val sensitiveKeywords = listOf("bank", "wallet", "upi", "pay", "keyguard", "packageinstaller", "permissioncontroller")
        if (sensitiveKeywords.any { it in pkg }) {
            return "Blocked for your security: LIMA never automates banking, payment, permission dialogs, or system security screens."
        }
        return null
    }

    fun performHome(): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val ok = performGlobalAction(GLOBAL_ACTION_HOME)
        return AutomationResult(ok, if (ok) "Returned to Home screen." else "Could not navigate Home.")
    }

    fun performBack(): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val ok = performGlobalAction(GLOBAL_ACTION_BACK)
        return AutomationResult(ok, if (ok) "Navigated Back." else "Could not navigate Back.")
    }

    fun performRecents(): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val ok = performGlobalAction(GLOBAL_ACTION_RECENTS)
        return AutomationResult(ok, if (ok) "Opened Recent apps." else "Could not open Recents.")
    }

    fun scrollScreen(forward: Boolean): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val root = rootInActiveWindow ?: return AutomationResult(false, "No active window available to scroll.")
        val scrollable = findFirstScrollable(root)
            ?: return AutomationResult(false, "No scrollable view found on the current screen.")
        val action = if (forward) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        val ok = scrollable.performAction(action)
        return AutomationResult(
            ok,
            if (ok) "Scrolled ${if (forward) "down" else "up"}." else "Reached scroll boundary or scroll blocked."
        )
    }

    fun tapElementByLabel(query: String): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        if (query.isBlank()) return AutomationResult(false, "Please specify which visible element to tap.")
        val root = rootInActiveWindow ?: return AutomationResult(false, "No active screen window detected.")
        val target = findNodeByTextOrDescription(root, query.trim())
            ?: return AutomationResult(false, "Could not find a visible element matching \"$query\".")

        if (target.isPassword) {
            return AutomationResult(false, "Password fields are protected and cannot be automated.")
        }

        var clickableNode: AccessibilityNodeInfo? = target
        while (clickableNode != null && !clickableNode.isClickable) {
            clickableNode = clickableNode.parent
        }
        val ok = clickableNode?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
        return AutomationResult(
            ok,
            if (ok) "Tapped \"$query\"." else "Found \"$query\" but it does not accept click actions."
        )
    }

    fun enterTextIntoField(text: String, hintQuery: String = ""): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val root = rootInActiveWindow ?: return AutomationResult(false, "No active window to enter text into.")

        val targetNode = findEditableNode(root, hintQuery.trim())
            ?: return AutomationResult(false, "No editable text field found on screen.")

        if (targetNode.isPassword) {
            return AutomationResult(false, "LIMA never injects text into password fields for security.")
        }

        targetNode.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val ok = targetNode.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return AutomationResult(
            ok,
            if (ok) "Entered text into field." else "Field rejected programmatic text input."
        )
    }

    fun readVisibleScreenText(): AutomationResult {
        isDeviceSecurityRestricted()?.let { return AutomationResult(false, it) }
        val root = rootInActiveWindow ?: return AutomationResult(false, "No active window to read.")
        val collected = mutableListOf<String>()
        collectReadableText(root, collected, limit = 25)
        return if (collected.isEmpty()) {
            AutomationResult(false, "No readable non-sensitive text found on the current screen.")
        } else {
            AutomationResult(true, collected.joinToString(" • "))
        }
    }

    private fun findFirstScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findFirstScrollable(child)
            if (match != null) return match
        }
        return null
    }

    private fun findNodeByTextOrDescription(node: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val q = query.lowercase()
        val txt = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        if (node.isVisibleToUser && (txt.contains(q) || desc.contains(q))) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findNodeByTextOrDescription(child, query)
            if (match != null) return match
        }
        return null
    }

    private fun findEditableNode(node: AccessibilityNodeInfo, hintQuery: String): AccessibilityNodeInfo? {
        if (node.isEditable && node.isVisibleToUser && !node.isPassword) {
            if (hintQuery.isBlank() || node.isFocused) return node
            val hint = node.hintText?.toString()?.lowercase().orEmpty()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            if (hint.contains(hintQuery.lowercase()) || desc.contains(hintQuery.lowercase())) {
                return node
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findEditableNode(child, hintQuery)
            if (match != null) return match
        }
        return null
    }

    private fun collectReadableText(
        node: AccessibilityNodeInfo,
        out: MutableList<String>,
        limit: Int
    ) {
        if (out.size >= limit) return
        if (node.isPassword) return
        if (node.isVisibleToUser) {
            val t = node.text?.toString()?.trim()
            if (!t.isNullOrEmpty() && t !in out) {
                out += t
            }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            collectReadableText(child, out, limit)
        }
    }

    companion object {
        @Volatile
        var instance: LimaAccessibilityService? = null
            private set

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _activePackage = MutableStateFlow("")
        val activePackage: StateFlow<String> = _activePackage.asStateFlow()
    }
}
