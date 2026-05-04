package com.ridev.cbtmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ridev.cbtmanager.ui.CbtManagerApp
import com.ridev.cbtmanager.ui.theme.CbtManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CbtManagerTheme {
                val vm: CbtViewModel = viewModel(
                    factory = CbtViewModelFactory(applicationContext)
                )
                CbtManagerApp(vm)
            }
        }
    }
}
