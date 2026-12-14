package com.shiftout.a11ytv.crash

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.shiftout.a11ytv.MainActivity
import java.io.File

/**
 * Shown after a crash. Deliberately built from plain Android views with no Compose,
 * DataStore or app code, so it still works when the rest of the app doesn't.
 * Runs in its own process (see the manifest).
 *
 * Colours: white and yellow on black, 15:1+ contrast. Focused buttons invert to black on
 * yellow with a white outline, so focus is obvious from across the room.
 */
class CrashActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = CrashReporter.lastReport(this) ?: "No details were saved."

        val pad = dp(48)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(pad, dp(32), pad, dp(32))
        }

        root.addView(text("a11yTV Launcher stopped", 34f, bold = true).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) isAccessibilityHeading = true
        })
        root.addView(text(
            "Something went wrong and a11yTV had to close. Take a photo of the details below " +
                "and send it to the developer. Then try again, or reset a11yTV's settings if it keeps happening.",
            22f,
        ).apply { setPadding(0, dp(12), 0, dp(16)) })

        // Buttons come before the details: on a TV, text after the last focusable can't be scrolled to.
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tryAgain = button("Try again") { restart() }
        buttons.addView(tryAgain)
        buttons.addView(button("Reset settings and try again") { resetAndRestart() }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = dp(24)
        })
        root.addView(buttons)

        // The details scroll with the D-pad: the scroll view itself is focusable.
        val details = text(report, 16f, mono = true).apply { setTextColor(Color.parseColor("#FFD60A")) }
        val scroll = ScrollView(this).apply {
            isFocusable = true
            contentDescription = "Error details"
            background = focusBox(fill = Color.BLACK, focusedFill = Color.BLACK)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            addView(details)
        }
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f,
        ).apply { topMargin = dp(24) })

        setContentView(root)
        tryAgain.requestFocus()
    }

    private fun restart() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }

    /** Deletes a11yTV's saved settings and home layout (not the crash report). */
    private fun resetAndRestart() {
        File(filesDir, "datastore").listFiles()?.forEach { it.delete() }
        restart()
    }

    private fun text(value: String, sp: Float, bold: Boolean = false, mono: Boolean = false) = TextView(this).apply {
        text = value
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        typeface = when {
            mono -> Typeface.MONOSPACE
            bold -> Typeface.DEFAULT_BOLD
            else -> Typeface.DEFAULT
        }
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(28), dp(16), dp(28), dp(16))
        minHeight = dp(64)
        stateListAnimator = null
        background = focusBox(fill = Color.parseColor("#1F1F1F"), focusedFill = Color.parseColor("#FFD60A"))
        setTextColor(android.content.res.ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_focused), intArrayOf()),
            intArrayOf(Color.BLACK, Color.WHITE),
        ))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        gravity = Gravity.CENTER
        setOnClickListener { onClick() }
    }

    private fun focusBox(fill: Int, focusedFill: Int) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), GradientDrawable().apply {
            setColor(focusedFill); cornerRadius = dp(12).toFloat(); setStroke(dp(4), Color.WHITE)
        })
        addState(intArrayOf(), GradientDrawable().apply {
            setColor(fill); cornerRadius = dp(12).toFloat(); setStroke(dp(2), Color.parseColor("#8A8A8A"))
        })
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
