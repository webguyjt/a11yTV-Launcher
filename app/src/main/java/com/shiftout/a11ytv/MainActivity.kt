package com.shiftout.a11ytv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { A11yTvApp(viewModel) }
    }

    override fun onResume() {
        super.onResume()
        // Picks up apps installed or removed while we were in the background.
        viewModel.refreshApps()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home: leave Settings, put groups back to their defaults, and close the sections under the clock.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.goHome()
            viewModel.resetGroupExpansion()
        }
    }
}
