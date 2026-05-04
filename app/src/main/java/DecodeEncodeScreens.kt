package com.ridev.cbtmanager.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ridev.cbtmanager.CbtViewModel
import com.ridev.cbtmanager.OpResult
import com.ridev.cbtmanager.ui.theme.*

// ─── Decode Screen ────────────────────────────────────────────────────────────

@Composable
fun DecodeScreen(vm: CbtViewModel) {
    val state   = vm.state.collectAsState().value
    val context = LocalContext.current

    val inputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.setInputFile(it, getFileName(context, it)) }
    }

    val outputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { vm.setOutputFile(it, getFileName(context, it)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ── Input ─────────────────────────────────────────────────────────
        SectionLabel("Input File")
        FilePickerCard(
            label    = "Source .cbt File",
            fileName = state.selectedInputName,
            icon     = Icons.Rounded.LockOpen,
            onClear  = { vm.clearInputFile() },
            onClick  = { inputPicker.launch(arrayOf("*/*")) }
        )

        // ── Output ────────────────────────────────────────────────────────
        SectionLabel("Output File  ·  Optional")
        FilePickerCard(
            label       = "Save Decoded JSON As",
            fileName    = state.selectedOutputName,
            icon        = Icons.Rounded.SaveAlt,
            accentColor = Amber,
            onClear     = { vm.clearOutputFile() },
            onClick     = {
                val baseName = state.selectedInputName.removeSuffix(".cbt").ifEmpty { "decoded" }
                outputPicker.launch("$baseName.json")
            }
        )

        if (state.selectedOutputUri == null) {
            InfoBanner("No output file selected — decoded JSON will be previewed below only.")
        }

        // ── Action ────────────────────────────────────────────────────────
        ActionButton(
            text      = "Decrypt .cbt → JSON",
            icon      = Icons.Rounded.LockOpen,
            enabled   = state.selectedInputUri != null,
            isLoading = state.opResult is OpResult.Loading,
            onClick   = {
                vm.decode(context, state.selectedInputUri!!, state.selectedOutputUri)
            }
        )

        // ── Result ────────────────────────────────────────────────────────
        when (val r = state.opResult) {
            is OpResult.Success -> {
                ResultCard(
                    title     = r.message,
                    body      = "",
                    isError   = false,
                    onDismiss = { vm.clearResult() }
                )
                if (state.decodedJson.isNotEmpty()) {
                    SectionLabel("Decoded JSON")
                    CodePreviewBox(state.decodedJson, maxLines = 22)
                }
            }
            is OpResult.Error -> {
                ResultCard(
                    title     = "Decode Failed",
                    body      = r.message,
                    isError   = true,
                    onDismiss = { vm.clearResult() }
                )
            }
            else -> {}
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ─── Encode Screen ────────────────────────────────────────────────────────────

@Composable
fun EncodeScreen(vm: CbtViewModel) {
    val state   = vm.state.collectAsState().value
    val context = LocalContext.current

    val inputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { vm.setInputFile(it, getFileName(context, it)) }
    }

    val outputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        uri?.let { vm.setOutputFile(it, getFileName(context, it)) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionLabel("Input File")
        FilePickerCard(
            label    = "Source JSON File",
            fileName = state.selectedInputName,
            icon     = Icons.Rounded.DataObject,
            onClear  = { vm.clearInputFile() },
            onClick  = { inputPicker.launch(arrayOf("application/json", "*/*")) }
        )

        SectionLabel("Output File")
        FilePickerCard(
            label       = "Save Encoded .cbt As",
            fileName    = state.selectedOutputName,
            icon        = Icons.Rounded.Lock,
            accentColor = Amber,
            onClear     = { vm.clearOutputFile() },
            onClick     = {
                val baseName = state.selectedInputName.removeSuffix(".json").ifEmpty { "encoded" }
                outputPicker.launch("$baseName.cbt")
            }
        )

        if (state.selectedInputUri != null && state.selectedOutputUri == null) {
            InfoBanner("Select an output .cbt file to enable encryption.")
        }

        ActionButton(
            text      = "Encrypt JSON → .cbt",
            icon      = Icons.Rounded.Lock,
            enabled   = state.selectedInputUri != null && state.selectedOutputUri != null,
            isLoading = state.opResult is OpResult.Loading,
            color     = Amber,
            onClick   = {
                vm.encode(context, state.selectedInputUri!!, state.selectedOutputUri!!)
            }
        )

        when (val r = state.opResult) {
            is OpResult.Success -> ResultCard(r.message, "", false, { vm.clearResult() })
            is OpResult.Error   -> ResultCard("Encode Failed", r.message, true, { vm.clearResult() })
            else -> {}
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ─── Shared helpers ───────────────────────────────────────────────────────────

fun getFileName(context: android.content.Context, uri: Uri): String {
    var name = ""
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) name = cursor.getString(idx)
        }
    }
    return name.ifEmpty { uri.lastPathSegment ?: "unknown" }
}


