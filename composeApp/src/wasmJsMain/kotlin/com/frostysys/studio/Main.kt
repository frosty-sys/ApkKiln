package com.frostysys.studio

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.frostysys.studio.kmp.KmpStudioApp
import com.frostysys.studio.kmp.hideWasmSplashOverlay
import kotlinx.browser.document

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val root = document.getElementById("composeTarget") ?: document.body!!
    ComposeViewport(root) {
        LaunchedEffect(Unit) {
            hideWasmSplashOverlay()
        }
        KmpStudioApp()
    }
}
