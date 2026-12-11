package com.sakib.floatingtranslator

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ScreenReaderService : AccessibilityService() {

    companion object {
        var latestScreenText: String = ""
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val rootNode = rootInActiveWindow ?: return
        val builder = StringBuilder()
        extractText(rootNode, builder)
        val extracted = builder.toString().trim()
        if (extracted.isNotEmpty()) {
            latestScreenText = extracted
        }
    }

    private fun extractText(node: AccessibilityNodeInfo?, builder: StringBuilder) {
        if (node == null) return
        val text = node.text?.toString()
        if (!text.isNullOrBlank()) {
            builder.append(text).append("\n")
        }
        for (i in 0 until node.childCount) {
            extractText(node.getChild(i), builder)
        }
    }

    override fun onInterrupt() {
        // Service interrupted
    }
}

