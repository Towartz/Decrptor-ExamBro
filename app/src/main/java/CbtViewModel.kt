package com.ridev.cbtmanager

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

// ─── State Models ─────────────────────────────────────────────────────────────

sealed class OpResult {
    object Idle : OpResult()
    object Loading : OpResult()
    data class Success(val message: String, val output: String = "") : OpResult()
    data class Error(val message: String) : OpResult()
}

data class CbtUiState(
    val selectedInputUri: Uri? = null,
    val selectedInputName: String = "",
    val selectedOutputUri: Uri? = null,
    val selectedOutputName: String = "",
    val decodedJson: String = "",
    val repJson: String = DEFAULT_REP_JSON,
    val opResult: OpResult = OpResult.Idle,
    val activeTab: Int = 0,
    val batchFiles: List<Pair<Uri, String>> = emptyList(),
    val batchMode: Int = 0,
    val batchResults: List<String> = emptyList(),
    val repJsonSaved: Boolean = false,   // flashes "Saved" indicator briefly
)

const val DEFAULT_REP_JSON = """{
  "__comment__": "Fill values you want to change. Leave \"\" to skip.",
  "nama_ujian": "",
  "nama_sekolah": "",
  "logo": "",
  "url": "",
  "timer_status": "",
  "timer": "",
  "msg_status": "",
  "msg": "",
  "token_masuk_status": "",
  "token_masuk": "",
  "token_keluar_status": "",
  "token_keluar": "",
  "link_keluar_status": "",
  "link_keluar": "",
  "allow_copy_paste": "",
  "allow_screenshoot": "",
  "clear_cache": "",
  "custom_ua_status": "",
  "custom_ua": ""
}"""

private const val PREFS_NAME = "cbt_manager_prefs"
private const val KEY_REP_JSON = "rep_json"

// ─── Factory ──────────────────────────────────────────────────────────────────

class CbtViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return CbtViewModel(context.applicationContext) as T
    }
}

// ─── ViewModel ────────────────────────────────────────────────────────────────

class CbtViewModel(private val appContext: Context) : ViewModel() {

    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        CbtUiState(
            repJson = prefs.getString(KEY_REP_JSON, DEFAULT_REP_JSON) ?: DEFAULT_REP_JSON
        )
    )
    val state: StateFlow<CbtUiState> = _state.asStateFlow()

    // ── File / Tab setters ─────────────────────────────────────────────────────

    fun setInputFile(uri: Uri, name: String) {
        _state.value = _state.value.copy(
            selectedInputUri  = uri,
            selectedInputName = name,
            opResult          = OpResult.Idle,
            decodedJson       = ""
        )
    }

    fun clearInputFile() {
        _state.value = _state.value.copy(
            selectedInputUri  = null,
            selectedInputName = "",
            opResult          = OpResult.Idle,
            decodedJson       = ""
        )
    }

    fun clearOutputFile() {
        _state.value = _state.value.copy(
            selectedOutputUri  = null,
            selectedOutputName = ""
        )
    }

    fun setOutputFile(uri: Uri, name: String) {
        _state.value = _state.value.copy(
            selectedOutputUri  = uri,
            selectedOutputName = name
        )
    }

    fun setActiveTab(tab: Int) {
        _state.value = _state.value.copy(
            activeTab   = tab,
            opResult    = OpResult.Idle,
            // Reset per-screen file selections on tab switch
            selectedInputUri   = null,
            selectedInputName  = "",
            selectedOutputUri  = null,
            selectedOutputName = "",
            decodedJson        = ""
        )
    }

    /** Persists repJson to SharedPreferences immediately on every edit. */
    fun setRepJson(json: String) {
        prefs.edit().putString(KEY_REP_JSON, json).apply()
        _state.value = _state.value.copy(repJson = json, repJsonSaved = true)
        // Clear "Saved" badge after 2 s
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            _state.value = _state.value.copy(repJsonSaved = false)
        }
    }

    /** Resets rep.json to factory default and persists that. */
    fun resetRepJson() {
        prefs.edit().remove(KEY_REP_JSON).apply()
        _state.value = _state.value.copy(repJson = DEFAULT_REP_JSON, repJsonSaved = false)
    }

    fun setDecodedJson(json: String) {
        _state.value = _state.value.copy(decodedJson = json)
    }

    fun setBatchMode(mode: Int) {
        _state.value = _state.value.copy(batchMode = mode)
    }

    fun addBatchFile(uri: Uri, name: String) {
        val current = _state.value.batchFiles.toMutableList()
        if (current.none { it.first == uri }) {
            current.add(Pair(uri, name))
            _state.value = _state.value.copy(batchFiles = current)
        }
    }

    fun removeBatchFile(uri: Uri) {
        _state.value = _state.value.copy(
            batchFiles = _state.value.batchFiles.filter { it.first != uri }
        )
    }

    fun clearBatch() {
        _state.value = _state.value.copy(batchFiles = emptyList(), batchResults = emptyList())
    }

    fun clearResult() {
        _state.value = _state.value.copy(opResult = OpResult.Idle)
    }

    // ── Operations ─────────────────────────────────────────────────────────────

    fun decode(context: Context, inputUri: Uri, outputUri: Uri?) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(opResult = OpResult.Loading)
            try {
                val cbtJson = context.contentResolver.openInputStream(inputUri)
                    ?.bufferedReader()?.readText()
                    ?: throw Exception("Cannot read input file")

                val decoded = CbtCrypto.decode(cbtJson)
                val pretty  = decoded.toString(2)

                if (outputUri != null) {
                    context.contentResolver.openOutputStream(outputUri)
                        ?.bufferedWriter()?.use { it.write(pretty) }
                        ?: throw Exception("Cannot write output file")
                    _state.value = _state.value.copy(
                        decodedJson = pretty,
                        opResult = OpResult.Success("Decoded & saved successfully", pretty)
                    )
                } else {
                    _state.value = _state.value.copy(
                        decodedJson = pretty,
                        opResult = OpResult.Success("Decoded successfully (preview only)", pretty)
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    opResult = OpResult.Error("Decode failed: ${e.message}")
                )
            }
        }
    }

    fun encode(context: Context, inputUri: Uri, outputUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(opResult = OpResult.Loading)
            try {
                val jsonStr = context.contentResolver.openInputStream(inputUri)
                    ?.bufferedReader()?.readText()
                    ?: throw Exception("Cannot read input file")

                val payload = JSONObject(jsonStr)
                val cbtStr  = CbtCrypto.encode(payload)

                context.contentResolver.openOutputStream(outputUri)
                    ?.bufferedWriter()?.use { it.write(cbtStr) }
                    ?: throw Exception("Cannot write output file")

                _state.value = _state.value.copy(
                    opResult = OpResult.Success("Encoded successfully", cbtStr)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    opResult = OpResult.Error("Encode failed: ${e.message}")
                )
            }
        }
    }

    fun autoModify(context: Context, inputUri: Uri, outputUri: Uri, repJsonStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(opResult = OpResult.Loading)
            try {
                val cbtJson = context.contentResolver.openInputStream(inputUri)
                    ?.bufferedReader()?.readText()
                    ?: throw Exception("Cannot read input file")

                val decoded = CbtCrypto.decode(cbtJson)
                val rep     = JSONObject(repJsonStr)
                val (modified, changes) = CbtCrypto.applyReplacements(decoded, rep)
                val cbtStr  = CbtCrypto.encode(modified)

                context.contentResolver.openOutputStream(outputUri)
                    ?.bufferedWriter()?.use { it.write(cbtStr) }
                    ?: throw Exception("Cannot write output file")

                val summary = if (changes.isEmpty()) {
                    "No changes — rep.json had no applicable replacements."
                } else {
                    "${changes.size} change(s) applied:\n" + changes.joinToString("\n") {
                        "  [${it.key}]  ${it.oldVal} → ${it.newVal}"
                    }
                }

                _state.value = _state.value.copy(
                    opResult = OpResult.Success("Auto-modified & re-encoded", summary)
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    opResult = OpResult.Error("Auto-modify failed: ${e.message}")
                )
            }
        }
    }

    fun runBatch(context: Context, outputDirUri: Uri, repJsonStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = _state.value.copy(opResult = OpResult.Loading, batchResults = emptyList())
            val results = mutableListOf<String>()
            val mode = _state.value.batchMode

            _state.value.batchFiles.forEach { (uri, name) ->
                try {
                    val inputText = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.readText()
                        ?: throw Exception("Cannot read")

                    when (mode) {
                        0 -> {
                            val decoded = CbtCrypto.decode(inputText)
                            val outName = name.removeSuffix(".cbt") + ".json"
                            val outUri  = createOutputFile(context, outputDirUri, outName, "application/json")
                            context.contentResolver.openOutputStream(outUri)
                                ?.bufferedWriter()?.use { it.write(decoded.toString(2)) }
                            results.add("✓ $name → $outName")
                        }
                        1 -> {
                            val payload = JSONObject(inputText)
                            val encoded = CbtCrypto.encode(payload)
                            val outName = name.removeSuffix(".json") + ".cbt"
                            val outUri  = createOutputFile(context, outputDirUri, outName, "application/octet-stream")
                            context.contentResolver.openOutputStream(outUri)
                                ?.bufferedWriter()?.use { it.write(encoded) }
                            results.add("✓ $name → $outName")
                        }
                        2 -> {
                            val decoded   = CbtCrypto.decode(inputText)
                            val rep       = JSONObject(repJsonStr)
                            val (modified, changes) = CbtCrypto.applyReplacements(decoded, rep)
                            val encoded   = CbtCrypto.encode(modified)
                            val outName   = name.removeSuffix(".cbt") + "_modified.cbt"
                            val outUri    = createOutputFile(context, outputDirUri, outName, "application/octet-stream")
                            context.contentResolver.openOutputStream(outUri)
                                ?.bufferedWriter()?.use { it.write(encoded) }
                            results.add("✓ $name → $outName (${changes.size} changes)")
                        }
                    }
                } catch (e: Exception) {
                    results.add("✗ $name: ${e.message}")
                }
            }

            val ok  = results.count { it.startsWith("✓") }
            val err = results.count { it.startsWith("✗") }
            _state.value = _state.value.copy(
                batchResults = results,
                opResult = OpResult.Success("Batch complete — $ok OK, $err error${if (err != 1) "s" else ""}", results.joinToString("\n"))
            )
        }
    }

    private fun createOutputFile(
        context: Context,
        dirUri: Uri,
        name: String,
        mimeType: String
    ): Uri {
        val docUri = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, dirUri)
            ?: throw Exception("Invalid output directory")
        val existing = docUri.findFile(name)
        existing?.delete()
        return docUri.createFile(mimeType, name)?.uri
            ?: throw Exception("Cannot create output file: $name")
    }
}
