package com.example.logic

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizer
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class DigitalInkManager {
    private var recognizer: DigitalInkRecognizer? = null
    private var model: DigitalInkRecognitionModel? = null
    
    private val _isModelDownloaded = MutableStateFlow(false)
    val isModelDownloaded: StateFlow<Boolean> = _isModelDownloaded

    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading

    init {
        VortexLogManager.log("DigitalInkManager: Initializing with en-US for base recognition...", LogType.INFO)
        try {
            val modelIdentifier = DigitalInkRecognitionModelIdentifier.fromLanguageTag("en-US")
            if (modelIdentifier == null) {
                VortexLogManager.log("CRITICAL: en-US model tag NOT supported.", LogType.ERROR)
            } else {
                model = DigitalInkRecognitionModel.builder(modelIdentifier).build()
                VortexLogManager.log("Model object created: ${model?.modelIdentifier}. Checking local availability...", LogType.INFO)
                model?.let { checkModel(it) }
            }
        } catch (e: Exception) {
            VortexLogManager.log("Init Exception: ${e.message}", LogType.ERROR)
            Log.e("DigitalInkManager", "Exception in init", e)
        }
    }

    private fun checkModel(inkModel: DigitalInkRecognitionModel) {
        val remoteModelManager = RemoteModelManager.getInstance()
        VortexLogManager.log("Checking model status: ${inkModel.modelIdentifier}", LogType.INFO)
        remoteModelManager.isModelDownloaded(inkModel)
            .addOnSuccessListener { downloaded ->
                _isModelDownloaded.value = downloaded
                if (downloaded) {
                    VortexLogManager.log("Model is already available offline.", LogType.INFO)
                    initializeRecognizer(inkModel)
                }
            }
    }

    fun downloadModel() {
        val inkModel = model
        if (inkModel == null) {
            VortexLogManager.log("Download failed: Model object is null.", LogType.ERROR)
            return
        }
        
        VortexLogManager.log("DOWNLOAD START: ${inkModel.modelIdentifier}", LogType.INFO)
        _isDownloading.value = true
        
        val remoteModelManager = RemoteModelManager.getInstance()
        val conditions = DownloadConditions.Builder()
            .build() 
        
        VortexLogManager.log("Sending download request to ML Kit...", LogType.INFO)
        remoteModelManager.download(inkModel, conditions)
            .addOnSuccessListener {
                VortexLogManager.log("SUCCESS: Model is now on device.", LogType.SUCCESS)
                _isModelDownloaded.value = true
                _isDownloading.value = false
                initializeRecognizer(inkModel)
            }
            .addOnFailureListener { e ->
                VortexLogManager.log("FAILURE: ${e.message}", LogType.ERROR)
                _isDownloading.value = false
                Log.e("DigitalInkManager", "Download error", e)
            }
            .addOnCanceledListener {
                VortexLogManager.log("CANCELED by system.", LogType.INFO)
                _isDownloading.value = false
            }
    }

    private fun initializeRecognizer(inkModel: DigitalInkRecognitionModel) {
        VortexLogManager.log("Initializing recognition engine...", LogType.INFO)
        recognizer = DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(inkModel).build()
        )
    }

    fun recognize(ink: Ink, onResult: (String) -> Unit) {
        val currentRecognizer = recognizer ?: return
        VortexLogManager.log("Processing handwriting strokes...", LogType.RECOGNITION)
        currentRecognizer.recognize(ink)
            .addOnSuccessListener { result ->
                if (result.candidates.isNotEmpty()) {
                    val text = result.candidates[0].text
                    VortexLogManager.log("Recognized text: '$text'", LogType.RECOGNITION)
                    onResult(text)
                }
            }
            .addOnFailureListener {
                VortexLogManager.log("Recognition error.", LogType.ERROR)
                Log.e("DigitalInkManager", "Recognition failed", it)
            }
    }
}
