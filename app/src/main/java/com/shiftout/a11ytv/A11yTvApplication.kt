package com.shiftout.a11ytv

import android.app.Application
import com.shiftout.a11ytv.crash.CrashReporter

class A11yTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
