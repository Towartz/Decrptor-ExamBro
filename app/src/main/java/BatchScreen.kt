package com.ridev.cbtmanager.ui

import androidx.compose.material3.ButtonDefaults
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ridev.cbtmanager.CbtViewModel
import com.ridev.cbtmanager.OpResult
import com.ridev.cbtmanager.ui.theme.*

@Composable
fun BatchScreen(vm: CbtViewModel) {
    val state   = vm.state.collectAsState().value
    val context = LocalContext.current

    val filesPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            vm.addBatchFile(uri, getFileName(context, uri))
        }
    }

    val dirPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        uri?.let { vm.setOutputFile(it, "Output Directory") }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ── Mode Selector ────────────────────────────────────────────────
        SectionLabel("Batch Mode")
        BatchModeSelector(
            selected = state.batchMode,
            onSelect = { vm.setBatchMode(it) }
        )

        // ── File List ────────────────────────────────────────────────────
        BatchFileSection(
            files    = state.batchFiles,
            onAdd    = { filesPicker.launch(arrayOf("*/*")) },
            onRemove = { uri -> vm.removeBatchFile(uri) },
            onClear  = { vm.clearBatch() }
        )

        // ── Output dir ───────────────────────────────────────────────────
        SectionLabel("Output Directory")
        FilePickerCard(
            label       = "Select Output Folder",
            fileName    = state.selectedOutputName,
            icon        = Icons.Rounded.Folder,
            accentColor = Amber,
            onClear     = { vm.clearOutputFile() },
            onClick     = { dirPicker.launch(null) }
        )

        // ── Run ──────────────────────────────────────────────────────────
        val canRun = state.batchFiles.isNotEmpty() && state.selectedOutputUri != null
        ActionButton(
            text      = "Run Batch (${state.batchFiles.size} file${if (state.batchFiles.size != 1) "s" else ""})",
            icon      = Icons.Rounded.PlayArrow,
            enabled   = canRun,
            isLoading = state.opResult is OpResult.Loading,
            color     = if (canRun) Emerald else Surface3,
            onClick   = {
                vm.runBatch(context, state.selectedOutputUri!!, state.repJson)
            }
        )

        if (state.batchFiles.isNotEmpty() && state.selectedOutputUri == null) {
            InfoBanner("Select an output directory to enable batch processing.")
        }

        // ── Results ──────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = state.batchResults.isNotEmpty(),
            enter = slideInVertically(tween(300)) { it / 2 } + fadeIn(tween(300))
        ) {
            BatchResultsPanel(results = state.batchResults)
        }

        when (val r = state.opResult) {
            is OpResult.Success -> ResultCard(r.message, "", false, { vm.clearResult() })
            is OpResult.Error   -> ResultCard("Batch Failed", r.message, true, { vm.clearResult() })
            else -> {}
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ─── Mode selector ────────────────────────────────────────────────────────────

@Composable
private fun BatchModeSelector(selected: Int, onSelect: (Int) -> Unit) {
    val modes = listOf(
        Triple("Decode", Icons.Rounded.LockOpen, ".cbt → JSON"),
        Triple("Encode", Icons.Rounded.Lock, "JSON → .cbt"),
        Triple("Auto-Mod", Icons.Rounded.AutoFixHigh, "Patch & re-encode"),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface2, RoundedCornerShape(12.dp))
            .border(1.dp, Surface3, RoundedCornerShape(12.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        modes.forEachIndexed { i, (label, icon, sub) ->
            val isSelected = selected == i
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) EmeraldBg else Color.Transparent
                    )
                    .border(
                        width = if (isSelected) 1.dp else 0.dp,
                        color = if (isSelected) Emerald.copy(alpha = 0.5f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        icon, null,
                        tint     = if (isSelected) Emerald else OnSurfaceDim,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        label,
                        style      = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color      = if (isSelected) Emerald else OnSurfaceMid
                    )
                    Text(
                        sub,
                        style  = MaterialTheme.typography.labelSmall,
                        color  = if (isSelected) OnSurfaceMid else OnSurfaceDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ─── File Section ─────────────────────────────────────────────────────────────

@Composable
private fun BatchFileSection(
    files: List<Pair<android.net.Uri, String>>,
    onAdd: () -> Unit,
    onRemove: (android.net.Uri) -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("Input Files (${files.size})")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (files.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClear,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RedErr.copy(alpha = 0.4f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.ClearAll, null, Modifier.size(13.dp), tint = RedErr)
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelLarge, color = RedErr)
                    }
                }
                FilledTonalButton(
                    onClick = onAdd,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Surface3),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(14.dp), tint = OnSurface)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Files", style = MaterialTheme.typography.labelLarge, color = OnSurface)
                }
            }
        }

        AnimatedContent(
            targetState = files.isEmpty(),
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(200)) },
            label = "file_list"
        ) { empty ->
            if (empty) {
                EmptyBatchPlaceholder(onAdd)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .background(Surface2, RoundedCornerShape(12.dp))
                        .border(1.dp, Surface3, RoundedCornerShape(12.dp)),
                    contentPadding = PaddingValues(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(files, key = { it.first.toString() }) { (uri, name) ->
                        BatchFileItem(name = name, onRemove = { onRemove(uri) })
                    }
                }
            }
        }
    }
}

// ─── Results Panel ────────────────────────────────────────────────────────────

@Composable
private fun BatchResultsPanel(results: List<String>) {
    val ok  = results.count { it.startsWith("✓") }
    val err = results.count { it.startsWith("✗") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Stats row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatChip(
                modifier = Modifier.weight(1f),
                icon  = Icons.Rounded.CheckCircle,
                value = "$ok",
                label = "Success",
                color = Emerald
            )
            StatChip(
                modifier = Modifier.weight(1f),
                icon  = Icons.Rounded.Cancel,
                value = "$err",
                label = "Failed",
                color = if (err > 0) RedErr else OnSurfaceDim
            )
            StatChip(
                modifier = Modifier.weight(1f),
                icon  = Icons.AutoMirrored.Rounded.LibraryBooks,
                value = "${results.size}",
                label = "Total",
                color = OnSurfaceMid
            )
        }

        SectionLabel("Results Log")
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 210.dp)
                .background(Color(0xFF070707), RoundedCornerShape(12.dp))
                .border(1.dp, Surface3, RoundedCornerShape(12.dp)),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            items(results) { line ->
                val isOk = line.startsWith("✓")
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        null,
                        tint = if (isOk) Emerald else RedErr,
                        modifier = Modifier.size(12.dp).padding(top = 1.dp)
                    )
                    Text(
                        line.removePrefix("✓ ").removePrefix("✗ "),
                        style      = MaterialTheme.typography.bodySmall,
                        color      = if (isOk) OnSurface else RedErr,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Row(
        modifier = modifier
            .background(Surface2, RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Column {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
        }
    }
}

// ─── File Item ────────────────────────────────────────────────────────────────

@Composable
private fun BatchFileItem(name: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface3, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.AutoMirrored.Rounded.InsertDriveFile, null, tint = OnSurfaceDim, modifier = Modifier.size(13.dp))
            Text(
                name,
                style    = MaterialTheme.typography.bodySmall,
                color    = OnSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        IconButton(onClick = onRemove, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Rounded.Close, null, tint = OnSurfaceDim, modifier = Modifier.size(14.dp))
        }
    }
}

// ─── Empty Placeholder ────────────────────────────────────────────────────────

@Composable
private fun EmptyBatchPlaceholder(onAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .background(Surface2, RoundedCornerShape(12.dp))
            .border(BorderStroke(1.dp, Surface3), RoundedCornerShape(12.dp))
            .clickable { onAdd() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Surface3, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.AddCircleOutline, null,
                    tint = OnSurfaceDim, modifier = Modifier.size(24.dp)
                )
            }
            Text(
                "Tap to add files",
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceDim
            )
            Text(
                "Supports .cbt and .json",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceDim.copy(alpha = 0.6f)
            )
        }
    }
}
