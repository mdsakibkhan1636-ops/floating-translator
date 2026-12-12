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

        var latestScreenText: String = ""
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val rootNode = rootInActiveWindow ?: return
        try {
            val builder = StringBuilder()
            collectAllText(rootNode, builder)
            val extracted = builder.toString().trim()
            if (extracted.isNotEmpty()) {
                latestScreenText = extracted
            }
        } finally {
            rootNode.recycle()
        }
    }

    fun extractTextAtPoint(x: Int, y: Int): String {
        val rootNode = rootInActiveWindow ?: return latestScreenText
        return try {
            var bestMatch: String? = null
            var smallestArea = Int.MAX_VALUE

            fun searchNode(node: AccessibilityNodeInfo?) {
                if (node == null) return

                val bounds = Rect()
                node.getBoundsInScreen(bounds)

                val nodeText = node.text?.toString()?.trim()
                    ?: node.contentDescription?.toString()?.trim()

                if (!nodeText.isNullOrEmpty() && !bounds.isEmpty && bounds.contains(x, y)) {
                    val area = bounds.width() * bounds.height()
                    if (area in 1 until smallestArea) {
                        smallestArea = area
                        bestMatch = nodeText
                    }
                }

                for (i in 0 until node.childCount) {
                    val child = node.getChild(i)
                    searchNode(child)
                    child?.recycle()
                }
            }

            searchNode(rootNode)

            bestMatch ?: findNearestText(rootNode, x, y) ?: latestScreenText
        } finally {
            rootNode.recycle()
        }
    }

    private fun findNearestText(rootNode: AccessibilityNodeInfo, x: Int, y: Int): String? {
        var nearestText: String? = null
        var minDistanceSq = Long.MAX_VALUE

        fun scan(node: AccessibilityNodeInfo?) {
            if (node == null) return

            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val nodeText = node.text?.toString()?.trim()
                ?: node.contentDescription?.toString()?.trim()

            if (!nodeText.isNullOrEmpty() && !bounds.isEmpty) {
                val centerX = bounds.centerX()
                val centerY = bounds.centerY()
                val dx = (centerX - x).toLong()
                val dy = (centerY - y).toLong()
                val distSq = dx * dx + dy * dy

                if (distSq < minDistanceSq) {
                    minDistanceSq = distSq
                    nearestText = nodeText
                }
            }

            for (i in 0 until node.childCount) {
                val child = node.getChild(i)
                scan(child)
                child?.recycle()
            }
        }

        scan(rootNode)
        return nearestText
    }

    private fun collectAllText(node: AccessibilityNodeInfo?, builder: StringBuilder) {
        if (node == null) return
        val text = node.text?.toString()?.trim()
        if (!text.isNullOrEmpty()) {
            builder.append(text).append("\n")
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i)
            collectAllText(child, builder)
            child?.recycle()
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
