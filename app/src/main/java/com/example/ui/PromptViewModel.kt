package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.PromptEntity
import com.example.data.PromptRepository
import com.example.network.ImageDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PromptViewModel(private val repository: PromptRepository) : ViewModel() {

    // Main lists of items from database
    val allPrompts: StateFlow<List<PromptEntity>> = repository.allPrompts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI Configuration States
    private val _isQueueRunning = MutableStateFlow(false)
    val isQueueRunning = _isQueueRunning.asStateFlow()

    private val _width = MutableStateFlow(1024)
    val width = _width.asStateFlow()

    private val _height = MutableStateFlow(1024)
    val height = _height.asStateFlow()

    private val _stylePreset = MutableStateFlow("None")
    val stylePreset = _stylePreset.asStateFlow()

    private val _useRandomSeed = MutableStateFlow(true)
    val useRandomSeed = _useRandomSeed.asStateFlow()

    private val _customSeed = MutableStateFlow(0L)
    val customSeed = _customSeed.asStateFlow()

    private val _customPrefix = MutableStateFlow("")
    val customPrefix = _customPrefix.asStateFlow()

    private val _customSuffix = MutableStateFlow("")
    val customSuffix = _customSuffix.asStateFlow()

    // Real-time operation logs
    private val _logs = MutableStateFlow<List<String>>(emptyList())
    val logs = _logs.asStateFlow()

    private var queueJob: Job? = null
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    init {
        addLog("Application initialisée. Prêt à importer des prompts.")
    }

    fun setWidth(w: Int) { _width.value = w }
    fun setHeight(h: Int) { _height.value = h }
    fun setStylePreset(style: String) { _stylePreset.value = style }
    fun setUseRandomSeed(useRandom: Boolean) { _useRandomSeed.value = useRandom }
    fun setCustomSeed(seed: Long) { _customSeed.value = seed }
    fun setCustomPrefix(prefix: String) { _customPrefix.value = prefix }
    fun setCustomSuffix(suffix: String) { _customSuffix.value = suffix }

    fun addLog(message: String) {
        val timestamp = timeFormatter.format(Date())
        val formattedLog = "[$timestamp] $message"
        val currentLogs = _logs.value.toMutableList()
        currentLogs.add(0, formattedLog) // Insert at top for reverse chronological log console
        if (currentLogs.size > 200) {
            currentLogs.removeAt(currentLogs.size - 1)
        }
        _logs.value = currentLogs
    }

    fun clearLogs() {
        _logs.value = emptyList()
        addLog("Logs nettoyés.")
    }

    // Add a single prompt manually
    fun addSinglePrompt(promptText: String) {
        if (promptText.trim().isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val entity = PromptEntity(
                prompt = promptText.trim(),
                originalPrompt = promptText.trim(),
                status = "PENDING",
                width = _width.value,
                height = _height.value,
                stylePreset = _stylePreset.value
            )
            repository.insert(entity)
            addLog("Prompt ajouté manuellement : \"${promptText.take(25)}...\"")
        }
    }

    // Import from Uri (.txt file from picker)
    fun importPromptsFromTxtUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                addLog("Début de l'importation du fichier TXT...")
                val contentResolver = context.contentResolver
                contentResolver.openInputStream(uri)?.use { inputStream ->
                    BufferedReader(InputStreamReader(inputStream)).use { reader ->
                        var line: String?
                        var count = 0
                        while (reader.readLine().also { line = it } != null) {
                            val trimmedLine = line?.trim() ?: ""
                            if (trimmedLine.isNotEmpty()) {
                                val entity = PromptEntity(
                                    prompt = trimmedLine,
                                    originalPrompt = trimmedLine,
                                    status = "PENDING",
                                    width = _width.value,
                                    height = _height.value,
                                    stylePreset = _stylePreset.value
                                )
                                repository.insert(entity)
                                count++
                            }
                        }
                        addLog("Succès : $count prompts importés avec succès !")
                    }
                }
            } catch (e: Exception) {
                Log.e("PromptViewModel", "Error importing TXT file", e)
                addLog("Erreur lors de l'importation : ${e.localizedMessage}")
            }
        }
    }

    // Process the generation queue
    fun startQueue(context: Context) {
        if (_isQueueRunning.value) return
        _isQueueRunning.value = true
        addLog("▶️ File de traitement démarrée.")

        queueJob = viewModelScope.launch(Dispatchers.IO) {
            val downloader = ImageDownloader(context)
            while (_isQueueRunning.value) {
                val pendingItems = repository.getPromptsByStatus("PENDING")
                if (pendingItems.isEmpty()) {
                    _isQueueRunning.value = false
                    addLog("✅ File vide. Tous les prompts ont été traités.")
                    break
                }

                val currentItem = pendingItems.first()
                
                // Mark as Generating in DB
                val generatingItem = currentItem.copy(status = "GENERATING")
                repository.update(generatingItem)
                addLog("🔄 Génération de l'image #${currentItem.id}...")

                // Determine seed
                val seedToUse = if (_useRandomSeed.value) {
                    (1000000L..9999999L).random()
                } else {
                    _customSeed.value
                }

                // Construct prompt with suffix/prefix
                val embellishedPrompt = buildString {
                    if (_customPrefix.value.isNotBlank()) {
                        append(_customPrefix.value.trim())
                        append(", ")
                    }
                    append(currentItem.originalPrompt)
                    if (_customSuffix.value.isNotBlank()) {
                        append(", ")
                        append(_customSuffix.value.trim())
                    }
                }

                // Run download
                val result = downloader.generateAndDownload(
                    prompt = embellishedPrompt,
                    width = currentItem.width,
                    height = currentItem.height,
                    seed = seedToUse,
                    stylePreset = currentItem.stylePreset
                )

                result.fold(
                    onSuccess = { (savedUri, fileName) ->
                        val updatedItem = generatingItem.copy(
                            status = "SUCCESS",
                            completedAt = System.currentTimeMillis(),
                            localUri = savedUri,
                            fileName = fileName,
                            seed = seedToUse,
                            prompt = embellishedPrompt
                        )
                        repository.update(updatedItem)
                        addLog("💾 Image #${currentItem.id} enregistrée sous: $fileName")
                    },
                    onFailure = { exception ->
                        val failedItem = generatingItem.copy(
                            status = "FAILED",
                            completedAt = System.currentTimeMillis(),
                            errorMessage = exception.localizedMessage ?: "Erreur de téléchargement"
                        )
                        repository.update(failedItem)
                        addLog("❌ Image #${currentItem.id} échouée: ${exception.localizedMessage}")
                    }
                )

                // Cooldown between image requests to avoid overwhelming the api
                delay(1200)
            }
        }
    }

    fun stopQueue() {
        if (!_isQueueRunning.value) return
        _isQueueRunning.value = false
        queueJob?.cancel()
        addLog("⏸️ File de traitement mise en pause.")
        
        // Reset any item currently marked as generating back to pending so it can resume clean
        viewModelScope.launch(Dispatchers.IO) {
            val generatingItems = repository.getPromptsByStatus("GENERATING")
            generatingItems.forEach { item ->
                repository.update(item.copy(status = "PENDING"))
            }
        }
    }

    fun deletePrompt(id: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteById(id)
            addLog("Prompt #$id supprimé.")
        }
    }

    fun clearAllPrompts() {
        viewModelScope.launch(Dispatchers.IO) {
            stopQueue()
            repository.clearAll()
            addLog("🧹 Liste des prompts entièrement nettoyée.")
        }
    }

    fun resetFailedAndPending() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetPendingAndFailed()
            addLog("🔄 Échecs réinitialisés en statut 'En Attente'.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        queueJob?.cancel()
    }
}

class PromptViewModelFactory(private val repository: PromptRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PromptViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PromptViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
