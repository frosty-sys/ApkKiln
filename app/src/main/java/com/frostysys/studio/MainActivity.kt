package com.frostysys.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.frostysys.studio.ui.StudioApp
import com.frostysys.studio.ui.StudioViewModel
import com.frostysys.studio.ui.theme.StudioExpressiveTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudioExpressiveTheme {
                val vm: StudioViewModel = viewModel()
                StudioApp(viewModel = vm)
            }
        }
    }
}
