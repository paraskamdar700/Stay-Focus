package com.regainfree.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.regainfree.app.data.FocusRepository
import com.regainfree.app.ui.BlockOverlayActivity
import com.regainfree.app.util.UsageStatsHelper

class FocusAccessibilityService : AccessibilityService() {

    private lateinit var repo: FocusRepository
    private var lastBlockLaunchMs = 0L
    private var lastBackActionMs = 0L
    private var cachedUsageMap: Map<String, Int> = emptyMap()
    private var lastUsageRefreshMs = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = FocusRepository.get(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val state = repo.currentState()

        // 1. Strict Mode & Schedule Anti-Tamper Protection
        if (repo.isStrictProtectionActive() && pkg in SETTINGS_PACKAGES) {
            val root = rootInActiveWindow
            if (root != null && containsSensitiveSettingsText(root, 0)) {
                triggerBlock(
                    title = "Ultra Focus Locked",
                    message = "Settings, Force Stop, and Uninstall are locked until your strict session or schedule finishes."
                )
                return
            }
        }

        // 2. Active Focus / Schedule App Blocker
        if (repo.isAppBlockingActive() && pkg in state.blockedPackages) {
            triggerBlock(
                title = "App Blocked",
                message = "Stay focused! This app is blocked during your active focus session or schedule."
            )
            return
        }

        // 3. Split Screen / Floating Window Protection for blocked apps
        if ((state.blockSplitScreen || state.blockFloatingWindow) && pkg in state.blockedPackages) {
            val winCount = windows?.count { !it.isAccessibilityFocused && it.type == 1 } ?: 0
            if (winCount > 1) {
                triggerBlock(
                    title = "Multi-Window Blocked",
                    message = "Split screen and floating windows are blocked for restricted apps."
                )
                return
            }
        }

        // 4. Daily App Time Limit
        val limitMinutes = state.dailyLimitsMinutes[pkg] ?: 0
        if (limitMinutes > 0) {
            val now = System.currentTimeMillis()
            if (now - lastUsageRefreshMs > 60_000L) {
                cachedUsageMap = UsageStatsHelper.getTodayUsageMinutesMap(this)
                lastUsageRefreshMs = now
            }
            val used = cachedUsageMap[pkg] ?: 0
            if (used >= limitMinutes) {
                triggerBlock(
                    title = "Daily Limit Reached",
                    message = "You've reached your ${limitMinutes}m daily limit for this app today."
                )
                return
            }
        }

        // 5. Blocked Websites in common browsers
        if (state.blockedWebsites.isNotEmpty() && pkg in BROWSER_PACKAGES) {
            val root = rootInActiveWindow
            if (root != null && containsBlockedDomain(root, state.blockedWebsites, 0)) {
                triggerBlock(
                    title = "Website Blocked",
                    message = "This website is on your Regain Free block list."
                )
                return
            }
        }

        // 6. YouTube Shorts Blocker
        if (state.blockYouTubeShorts && pkg == YOUTUBE_PACKAGE) {
            val root = rootInActiveWindow
            if (root != null && hasAnyViewId(root, YOUTUBE_SHORTS_IDS, 0)) {
                exitShortFormFeed()
                return
            }
        }

        // 7. Instagram Reels Blocker
        if (state.blockInstagramReels && pkg == INSTAGRAM_PACKAGE) {
            val root = rootInActiveWindow
            if (root != null && hasAnyViewId(root, INSTAGRAM_REELS_IDS, 0)) {
                exitShortFormFeed()
                return
            }
        }

        // 8. Facebook Reels Blocker
        if (state.blockFacebookReels && pkg == FACEBOOK_PACKAGE) {
            val root = rootInActiveWindow
            if (root != null && hasAnyViewId(root, FACEBOOK_REELS_IDS, 0)) {
                exitShortFormFeed()
                return
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun triggerBlock(title: String, message: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockLaunchMs < 1200L) return
        lastBlockLaunchMs = now

        performGlobalAction(GLOBAL_ACTION_HOME)
        val intent = Intent(this, BlockOverlayActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(BlockOverlayActivity.EXTRA_TITLE, title)
            putExtra(BlockOverlayActivity.EXTRA_MESSAGE, message)
        }
        startActivity(intent)
    }

    private fun exitShortFormFeed() {
        val now = System.currentTimeMillis()
        if (now - lastBackActionMs < 800L) return
        lastBackActionMs = now
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    private fun containsSensitiveSettingsText(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 8) return false
        val text = node.text?.toString()?.lowercase().orEmpty()
        val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
        val combined = "$text $desc"
        // Match StayFocused-specific pages (App Info, Uninstall, Accessibility detail, Device Admin)
        // without blocking the main Settings screen that lists "Accessibility".
        if (combined.contains("stayfocused") ||
            combined.contains("deactivate this device admin") ||
            combined.contains("device admin app")
        ) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsSensitiveSettingsText(child, depth + 1)) return true
        }
        return false
    }

    private fun containsBlockedDomain(node: AccessibilityNodeInfo, domains: Set<String>, depth: Int): Boolean {
        if (depth > 8) return false
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        if (viewId.contains("url") || viewId.contains("omnibox") || viewId.contains("address")) {
            val text = node.text?.toString()?.lowercase().orEmpty()
            if (domains.any { text.contains(it) }) return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (containsBlockedDomain(child, domains, depth + 1)) return true
        }
        return false
    }

    private fun hasAnyViewId(node: AccessibilityNodeInfo, needles: Set<String>, depth: Int): Boolean {
        if (depth > 10) return false
        val viewId = node.viewIdResourceName?.lowercase().orEmpty()
        if (viewId.isNotEmpty() && needles.any { viewId.contains(it) }) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (hasAnyViewId(child, needles, depth + 1)) return true
        }
        return false
    }

    companion object {
        private val SETTINGS_PACKAGES = setOf(
            "com.android.settings",
            "com.google.android.packageinstaller",
            "com.android.packageinstaller"
        )
        private val BROWSER_PACKAGES = setOf(
            "com.android.chrome",
            "com.opera.browser",
            "com.brave.browser",
            "org.mozilla.firefox",
            "com.sec.android.app.sbrowser"
        )
        private const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        private const val INSTAGRAM_PACKAGE = "com.instagram.android"
        private const val FACEBOOK_PACKAGE = "com.facebook.katana"

        private val YOUTUBE_SHORTS_IDS = setOf(
            "reel_watch_player",
            "shorts_player",
            "reel_recycler",
            "reel_player_page"
        )

        private val INSTAGRAM_REELS_IDS = setOf(
            "clips_viewer",
            "reels_viewer",
            "clips_video_container"
        )

        private val FACEBOOK_REELS_IDS = setOf(
            "reels_viewer",
            "fb_reels",
            "reels_player"
        )
    }
}
