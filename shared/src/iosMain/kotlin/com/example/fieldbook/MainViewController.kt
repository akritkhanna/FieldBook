package com.example.fieldbook

import androidx.compose.ui.window.ComposeUIViewController
import com.example.fieldbook.core.database.getDatabaseBuilder
import com.example.fieldbook.di.initKoin
import platform.UIKit.UIViewController

private var koinStarted = false

fun MainViewController(): UIViewController {
    if (!koinStarted) {
        initKoin(getDatabaseBuilder())
        koinStarted = true
    }
    return ComposeUIViewController { App() }
}
