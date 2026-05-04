package com.ridev.cbtmanager.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ridev.cbtmanager.CbtViewModel
import com.ridev.cbtmanager.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CbtManagerApp(vm: CbtViewModel = viewModel()) {
    val state   = vm.state.collectAsState().value

    val tabs = listOf(
        NavTab("Decode",  Icons.Rounded.LockOpen),
        NavTab("Encode",  Icons.Rounded.Lock),
        NavTab("Auto",    Icons.Rounded.AutoFixHigh),
        NavTab("Batch",   Icons.AutoMirrored.Rounded.LibraryBooks),
    )

    Scaffold(
        containerColor = SurfaceDark,
        topBar = { AppHeader() },
        bottomBar = {
            CbtBottomBar(
                tabs     = tabs,
                selected = state.activeTab,
                onSelect = {
                    // Reset per-tab transient state when switching
                    vm.setActiveTab(it)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SurfaceDark)
        ) {
            AnimatedContent(
                targetState = state.activeTab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(260)) { dir * it / 3 } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { -dir * it / 3 } + fadeOut(tween(160)))
                },
                label = "screen"
            ) { tab ->
                when (tab) {
                    0 -> DecodeScreen(vm)
                    1 -> EncodeScreen(vm)
                    2 -> AutoModifyScreen(vm)
                    3 -> BatchScreen(vm)
                }
            }
        }
    }
}
