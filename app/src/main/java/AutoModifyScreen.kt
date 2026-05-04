package com.ridev.cbtmanager.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Rule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ridev.cbtmanager.CbtViewModel
import com.ridev.cbtmanager.DEFAULT_REP_JSON
import com.ridev.cbtmanager.OpResult
import com.ridev.cbtmanager.ui.theme.*

@Composable
fun AutoModifyScreen(vm: CbtViewModel) {
    val state   = vm.state.collectAsState().value
    val context = LocalContext.current
    var showRepEditor by remember { mutableStateOf(false) }

    val inputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { vm.setInputFile(it, getFileName(context, it)) } }

    val outputPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> uri?.let { vm.setOutputFile(it, getFileName(context, it)) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // ── Pipeline indicator ───────────────────────────────────────────
        PipelineIndicator()

        // ── Files ────────────────────────────────────────────────────────
        SectionLabel("Files")
        FilePickerCard(
            label    = "Input .cbt File",
            fileName = state.selectedInputName,
            icon     = Icons.Rounded.LockOpen,
            onClear  = { vm.clearInputFile() },
            onClick  = { inputPicker.launch(arrayOf("*/*")) }
        )
        FilePickerCard(
            label       = "Output .cbt File",
            fileName    = state.selectedOutputName,
            icon        = Icons.Rounded.Lock,
            accentColor = Amber,
            onClear     = { vm.clearOutputFile() },
            onClick     = {
                val baseName = state.selectedInputName.removeSuffix(".cbt").ifEmpty { "modified" }
                outputPicker.launch("${baseName}_modified.cbt")
            }
        )

        // ── rep.json Editor ──────────────────────────────────────────────
        RepJsonSection(
            repJson       = state.repJson,
            isSaved       = state.repJsonSaved,
            showEditor    = showRepEditor,
            onToggle      = { showRepEditor = !showRepEditor },
            onChange      = { vm.setRepJson(it) },
            onReset       = { vm.resetRepJson() }
        )

        // ── Run button ───────────────────────────────────────────────────
        val canRun = state.selectedInputUri != null && state.selectedOutputUri != null
        ActionButton(
            text      = "Auto-Modify & Re-Encode",
            icon      = Icons.Rounded.AutoFixHigh,
            enabled   = canRun,
            isLoading = state.opResult is OpResult.Loading,
            color     = Emerald,
            onClick   = {
                vm.autoModify(
                    context,
                    state.selectedInputUri!!,
                    state.selectedOutputUri!!,
                    state.repJson
                )
            }
        )

        if (state.selectedInputUri != null && state.selectedOutputUri == null) {
            InfoBanner("Select an output file to enable processing.")
        }

        // ── Result ───────────────────────────────────────────────────────
        when (val r = state.opResult) {
            is OpResult.Success -> ResultCard(r.message, r.output, false, { vm.clearResult() })
            is OpResult.Error   -> ResultCard("Failed", r.message, true, { vm.clearResult() })
            else -> {}
        }

        Spacer(Modifier.height(80.dp))
    }
}

// ─── Pipeline Visual ──────────────────────────────────────────────────────────

@Composable
private fun PipelineIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Surface2, RoundedCornerShape(12.dp))
            .border(1.dp, Surface3, RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PipelineStep("Decrypt", Icons.Rounded.LockOpen, Emerald)
        PipelineArrow()
        PipelineStep("Patch", Icons.Rounded.Edit, Amber)
        PipelineArrow()
        PipelineStep("Encrypt", Icons.Rounded.Lock, Emerald)
    }
}

@Composable
private fun PipelineStep(label: String, icon: ImageVector, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(color.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
    }
}

@Composable
private fun PipelineArrow() {
    Row(
        modifier = Modifier.padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(20.dp).height(1.dp).background(Surface4))
        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, null, tint = OnSurfaceDim, modifier = Modifier.size(10.dp))
    }
}

// ─── Rep JSON Section (persistent + saved indicator) ─────────────────────────

@Composable
private fun RepJsonSection(
    repJson: String,
    isSaved: Boolean,
    showEditor: Boolean,
    onToggle: () -> Unit,
    onChange: (String) -> Unit,
    onReset: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {

        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionLabel("Replacement Rules (rep.json)")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Auto-save indicator
                AnimatedContent(
                    targetState = isSaved,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "save_badge"
                ) { saved ->
                    if (saved) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .background(EmeraldBg, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.CloudDone, null,
                                tint = Emerald, modifier = Modifier.size(12.dp)
                            )
                            Text(
                                "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = Emerald
                            )
                        }
                    } else {
                        // Persistent hint
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Storage, null,
                                tint = OnSurfaceDim, modifier = Modifier.size(11.dp)
                            )
                            Text(
                                "Auto-saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceDim
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onToggle,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Icon(
                        if (showEditor) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        null, Modifier.size(16.dp), tint = Emerald
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (showEditor) "Collapse" else "Edit",
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald
                    )
                }
            }
        }

        // Editor or rules preview
        AnimatedVisibility(showEditor) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Hint chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0D1A16), RoundedCornerShape(8.dp))
                        .border(1.dp, Emerald.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = Emerald.copy(0.6f), modifier = Modifier.size(13.dp))
                    Text(
                        "Changes are saved automatically. Tap Reset to restore defaults.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceDim
                    )
                }

                RepJsonEditor(value = repJson, onChange = onChange)

                // Reset button
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RedErr.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = RedErr
                    )
                ) {
                    Icon(Icons.Rounded.RestartAlt, null, Modifier.size(14.dp), tint = RedErr)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Reset to Default",
                        style = MaterialTheme.typography.labelLarge,
                        color = RedErr
                    )
                }
            }
        }

        if (!showEditor) {
            val activeRules = getActiveRules(repJson)
            if (activeRules.isEmpty()) {
                InfoBanner("No active replacements. Tap Edit to configure rep.json rules.")
            } else {
                ActiveRulesPreview(activeRules)
            }
        }
    }
}

// ─── Rep JSON Editor ──────────────────────────────────────────────────────────

@Composable
private fun RepJsonEditor(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value         = value,
        onValueChange = onChange,
        modifier      = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 380.dp),
        textStyle     = MaterialTheme.typography.bodySmall.copy(
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF7EC8A0)
        ),
        shape         = RoundedCornerShape(12.dp),
        colors        = OutlinedTextFieldDefaults.colors(
            focusedBorderColor      = Emerald.copy(alpha = 0.6f),
            unfocusedBorderColor    = Surface3,
            focusedContainerColor   = Color(0xFF080F0D),
            unfocusedContainerColor = Color(0xFF080F0D),
            cursorColor             = Emerald
        ),
        placeholder = {
            Text(
                "{\n  \"key\": \"value\"\n}",
                style      = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color      = OnSurfaceDim
            )
        }
    )
}

// ─── Active Rules Preview ─────────────────────────────────────────────────────

private fun getActiveRules(repJson: String): List<Pair<String, String>> {
    return try {
        val obj = org.json.JSONObject(repJson)
        val result = mutableListOf<Pair<String, String>>()
        obj.keys().forEach { k ->
            if (k == "__comment__") return@forEach
            val v = obj.opt(k)
            if (v != null && v.toString().isNotEmpty()) {
                result.add(k to v.toString())
            }
        }
        result
    } catch (e: Exception) { emptyList() }
}

@Composable
private fun ActiveRulesPreview(rules: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(12.dp),
        colors   = CardDefaults.cardColors(containerColor = Surface2),
        border   = BorderStroke(1.dp, Emerald.copy(alpha = 0.2f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Rule, null, tint = Emerald, modifier = Modifier.size(14.dp))
                    Text(
                        "${rules.size} active rule${if (rules.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald
                    )
                }
                // Persisted badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Storage, null, tint = OnSurfaceDim, modifier = Modifier.size(10.dp))
                    Text("Persisted", style = MaterialTheme.typography.labelSmall, color = OnSurfaceDim)
                }
            }
            HorizontalDivider(color = Surface3)
            rules.forEach { (k, v) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        k,
                        style      = MaterialTheme.typography.bodySmall,
                        color      = OnSurfaceMid,
                        fontFamily = FontFamily.Monospace,
                        modifier   = Modifier.weight(1f)
                    )
                    Text(
                        "→ $v",
                        style      = MaterialTheme.typography.bodySmall,
                        color      = Emerald,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}
