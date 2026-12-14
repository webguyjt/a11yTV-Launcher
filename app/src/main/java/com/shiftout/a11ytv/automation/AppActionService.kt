package com.shiftout.a11ytv.automation

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast

/**
 * "a11yTV app actions". Two jobs:
 *  - Home button: when Google TV's own home screen appears, opens a11yTV instead ([HomeButton]).
 *  - App actions: finishes a pending [AppActionAutomation.Job] on the App info screen:
 *  1. press the action (Force stop / Clear cache / Clear data), scrolling down if needed
 *  2. press OK on the confirmation
 *  3. go Home (back to a11yTV, when it's the Home app)
 *
 * The outcome is shown as a toast, which TalkBack reads out. With no job pending, this
 * service does nothing at all.
 */
class AppActionService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            HomeButton.onWindowShown(this, event.packageName?.toString())
        }
        val job = AppActionAutomation.current ?: return
        if (event?.packageName?.toString() != job.settingsPackage) return
        step(job)
    }

    override fun onInterrupt() = Unit

    private fun step(job: AppActionAutomation.Job) {
        if (AppActionAutomation.current !== job) return
        if (job.expired()) {
            // Leave the person on App info so they can finish by hand.
            finish(job, job.failedMessage, goHome = false)
            return
        }
        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != job.settingsPackage) return

        when (job.step) {
            AppActionAutomation.Step.PRESS_ACTION -> {
                val target = findClickable(root, job.actionLabels)
                when {
                    target == null -> {
                        // Not on screen yet: scroll the App info list and look again on the next event.
                        if (job.canScrollMore()) {
                            findScrollable(root)?.let {
                                job.scrolls++
                                it.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
                            }
                        }
                    }
                    !target.isEnabled -> finish(job, job.unavailableMessage, goHome = true)
                    target.performAction(AccessibilityNodeInfo.ACTION_CLICK) -> {
                        job.step = AppActionAutomation.Step.PRESS_CONFIRM
                        job.stepStartedAt = SystemClock.uptimeMillis()
                        // Some builds act straight away with no confirmation. If no OK turns up,
                        // treat it as done.
                        handler.postDelayed({
                            if (AppActionAutomation.current === job && job.step == AppActionAutomation.Step.PRESS_CONFIRM) {
                                finish(job, job.doneMessage, goHome = true)
                            }
                        }, NO_CONFIRM_DELAY_MS)
                    }
                }
            }
            AppActionAutomation.Step.PRESS_CONFIRM -> {
                // Give the confirmation a moment to appear, so we never press an OK left over on screen.
                if (SystemClock.uptimeMillis() - job.stepStartedAt < SETTLE_MS) {
                    handler.postDelayed({ step(job) }, SETTLE_MS)
                    return
                }
                val ok = findClickable(root, job.confirmLabels) ?: return
                if (ok.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    finish(job, job.doneMessage, goHome = true)
                }
            }
        }
    }

    private fun finish(job: AppActionAutomation.Job, message: String, goHome: Boolean) {
        if (AppActionAutomation.current !== job) return
        AppActionAutomation.clear()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        // Short pause so Settings finishes the action before we leave.
        if (goHome) handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_HOME) }, 400)
    }

    /** First node whose text matches one of [labels] exactly (any case), or its nearest clickable parent. */
    private fun findClickable(root: AccessibilityNodeInfo, labels: List<String>): AccessibilityNodeInfo? {
        for (label in labels) {
            val match = root.findAccessibilityNodeInfosByText(label).firstOrNull { node ->
                node.text?.toString()?.trim().equals(label, ignoreCase = true) ||
                    node.contentDescription?.toString()?.trim().equals(label, ignoreCase = true)
            } ?: continue
            var node: AccessibilityNodeInfo? = match
            while (node != null && !node.isClickable) node = node.parent
            if (node != null) return node
        }
        return null
    }

    private fun findScrollable(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>().apply { add(root) }
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isScrollable) return node
            for (i in 0 until node.childCount) node.getChild(i)?.let(queue::add)
        }
        return null
    }

    private companion object {
        const val SETTLE_MS = 350L
        const val NO_CONFIRM_DELAY_MS = 2_500L
    }
}
