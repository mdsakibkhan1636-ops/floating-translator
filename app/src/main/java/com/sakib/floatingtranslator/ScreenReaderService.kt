package com.sakib.floatingtranslator

import android.accessibilityservice.AccessibilityService
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class ScreenReaderService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: ScreenReaderService? = null
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // On-demand extraction at drop coordinates only
    }

    fun extractTextAtPoint(x: Int, y: Int): String {
        val rootNode = rootInActiveWindow ?: return ""
        return try {
            var bestMatch: String? = null
            var smallestArea = Int.MAX_VALUE

            fun searchNode(node: AccessibilityNodeInfo?) {
                if (node == null) return

                val bounds = Rect()
                node.getBoundsInScreen(bounds)

                val rawText = node.text?.toString()?.trim()
                    ?: node.contentDescription?.toString()?.trim()

                if (!rawText.isNullOrEmpty() && !bounds.isEmpty() && bounds.contains(x, y)) {
                    // Ignore pure status-bar / clock / battery area at very top
                    if (bounds.top >= 64) {
                        val area = bounds.width() * bounds.height()
                        if (area in 1 until smallestArea) {
                            smallestArea = area
                            bestMatch = rawText
                        }
                    }
                }

                for (i in 0 until node.childCount) {
                    val child = node.getChild(i)
                    searchNode(child)
                    child?.recycle()
                }
            }

            searchNode(rootNode)
            bestMatch ?: ""
        } finally {
            rootNode.recycle()
        }
    }

    override fun onInterrupt() {
        // Service interrupted
    }

    override fun onDestroy() {
        if (instance == this) {
            instance = null
        }
        super.onDestroy()
    }
}
