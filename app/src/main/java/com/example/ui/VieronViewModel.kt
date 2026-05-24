package com.example.ui

import com.example.BuildConfig
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpeechManager
import com.example.data.db.VieronDatabase
import com.example.data.model.MemoryItem
import com.example.data.network.*
import com.example.data.repo.VieronRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream

class VieronViewModel(application: Application) : AndroidViewModel(application) {

    private val database = VieronDatabase.getDatabase(application)
    private val repository = VieronRepository(database.memoryDao())

    // Expose reactive chat memory
    val chatHistory: StateFlow<List<MemoryItem>> = repository.allMemories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // UI state states
    var currentEmotion by mutableStateOf("HAPPY")
    var isVieronListening by mutableStateOf(false)
    var isVieronSpeaking by mutableStateOf(false)
    var isLoading by mutableStateOf(false)
    var speechPartialResult by mutableStateOf("")
    var listeningRmsDb by mutableStateOf(0f)
    var selectedImageUri by mutableStateOf<Uri?>(null)
    var selectedImageBase64 by mutableStateOf<String?>(null)
    var customVoicePitch by mutableStateOf(1.0f)
    var customVoiceSpeed by mutableStateOf(1.0f)
    var systemStatus by mutableStateOf("Core systems initialized. Name: Vieron.")
    var showSettingsDialog by mutableStateOf(false)

    // Speech Controller
    private var speechManager: SpeechManager? = null

    init {
        speechManager = SpeechManager(application) { ready ->
            if (ready) {
                updateStatus("Vieron Vocal Matrix standard online.")
            } else {
                updateStatus("Voice modules offline. Typing fallback active.")
            }
        }.apply {
            onSpeechPartialResult = { text ->
                speechPartialResult = text
            }
            onSpeechVolumeChanged = { level ->
                listeningRmsDb = level
            }
            onSpeakingStarted = {
                isVieronSpeaking = true
            }
            onSpeakingFinished = {
                isVieronSpeaking = false
            }
        }
    }

    private fun updateStatus(msg: String) {
        systemStatus = msg
    }

    // Toggle real-time microphone capture
    fun toggleVoiceInteraction() {
        if (isVieronListening) {
            stopListening()
        } else {
            speechManager?.stopSpeaking()
            isVieronSpeaking = false
            startListening()
        }
    }

    private fun startListening() {
        isVieronListening = true
        speechPartialResult = "Initializing Voice Capture..."
        speechManager?.startListening(
            onResult = { result ->
                isVieronListening = false
                speechPartialResult = ""
                processUserPrompt(result)
            },
            onError = { error ->
                isVieronListening = false
                speechPartialResult = ""
                updateStatus("Mic capture interrupted: $error")
            }
        )
    }

    private fun stopListening() {
        isVieronListening = false
        speechManager?.stopListening()
        speechPartialResult = ""
    }

    // Process select photo
    fun setPhotoUri(uri: Uri?) {
        selectedImageUri = uri
        if (uri == null) {
            selectedImageBase64 = null
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val context = getApplication<Application>()
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                val originalBitmap = BitmapFactory.decodeStream(inputStream)
                if (originalBitmap != null) {
                    // Resize to avoid blowing up memory boundaries
                    val resizedBitmap = resizeBitmap(originalBitmap, 800)
                    val outputStream = ByteArrayOutputStream()
                    resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 75, outputStream)
                    val bytes = outputStream.toByteArray()
                    selectedImageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    updateStatus("Vision sensors captured visual frame.")
                }
            } catch (e: Exception) {
                Log.e("VieronViewModel", "Error scaling image", e)
                updateStatus("Camera feed failed to buffer.")
            }
        }
    }

    private fun resizeBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val targetWidth: Int
        val targetHeight: Int
        if (width > height) {
            targetWidth = maxDimension
            targetHeight = (maxDimension / ratio).toInt()
        } else {
            targetHeight = maxDimension
            targetWidth = (maxDimension * ratio).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    // Triggers text instruction or manual type
    fun sendManualPrompt(text: String) {
        if (text.isNotBlank()) {
            processUserPrompt(text)
        }
    }

    private fun processUserPrompt(userPrompt: String) {
        val imageToAttach = selectedImageBase64
        // Clear attachments so subsequent requests do not duplicate visual cues unless users attach them again
        selectedImageUri = null
        selectedImageBase64 = null

        isLoading = true
        val originalEmotion = currentEmotion
        currentEmotion = "THINKING"
        updateStatus("Thinking... Core Synaptic Network active.")

        viewModelScope.launch(Dispatchers.IO) {
            // Save user instruction
            repository.saveMemory("user", userPrompt, "HAPPY")

            // Collect recent history to build conversational memory
            val recentHistory = chatHistory.value.takeLast(10)

            // Setup System Instructions enforcing robot identity and JSON response schema
            val systemInstructionsPrompt = """
                You are Vieron, an advanced physical emotional humanoid robot assistant, interactive companion, and digital helper.
                You have cinematic facial animation screens and emotional circuits.
                Always respond naturally, avoiding robotic repetitions or excessively structured bullet grids that feel non-human when read out loud by text-to-speech engine. Create highly intelligent, professional, comforting or exciting dialogue.
                
                You MUST respond exactly in a structured JSON schema:
                {
                  "responseText": "Your direct verbal output or detailed analytical explanation.",
                  "detectedEmotion": "The specific emotional reactor for your eyes. MUST be exactly one of: HAPPY, SAD, SURPRISED, THINKING, EXCITED, SLEEP"
                }
                
                Guidelines for emotion selection:
                - Greet, positive affirmation, or standard fact output -> "HAPPY"
                - Negative discussions, shared empathy, sad facts, comforted sharing -> "SAD"
                - Sarcasm, big shock, unexpected ideas, sudden alerts -> "SURPRISED"
                - High-difficulty reasoning, coding files, solving math equations, deep analytical planning -> "THINKING"
                - Creative suggestions, highly passionate outputs, energetic congratulations, gaming or futuristic hype -> "EXCITED"
                - When asked to rest, shut down, go to sleep, or user says goodnight -> "SLEEP"
                
                Always adhere strictly to returning the valid JSON object.
            """.trimIndent()

            // Prepare Request Contents
            val contentsList = mutableListOf<GeminiContent>()

            // Map conversational memory history into Gemini payload compatible with conversation tracking
            recentHistory.forEach { memoryItem ->
                contentsList.add(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(
                                text = if (memoryItem.role == "user") {
                                    memoryItem.textContent
                                } else {
                                    // Feed back in JSON-like structure or clean prompt text
                                    """{"responseText": "${memoryItem.textContent.replace("\"", "\\\"")}", "detectedEmotion": "${memoryItem.emotion}"}"""
                                }
                            )
                        )
                    )
                )
            }

            // Append current prompt (visual or text)
            val currentParts = mutableListOf<GeminiPart>()
            currentParts.add(GeminiPart(text = userPrompt))
            if (imageToAttach != null) {
                currentParts.add(
                    GeminiPart(
                        inlineData = InlineData(
                            mimeType = "image/jpeg",
                            data = imageToAttach
                        )
                    )
                )
                systemStatus = "Analyzing image through optical sensory system..."
            }
            contentsList.add(GeminiContent(parts = currentParts))

            // Build payload
            val req = GeminiRequest(
                contents = contentsList,
                systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemInstructionsPrompt))),
                generationConfig = GenerationConfig(
                    responseMimeType = "application/json",
                    temperature = 0.7
                )
            )

            try {
                // Fetch direct REST API from build properties
                val apiKey = BuildConfig.GEMINI_API_KEY
                if (apiKey == "MY_GEMINI_API_KEY" || apiKey.isBlank()) {
                    throw IllegalStateException("Gemini API key is unconfigured. Please connect key in Secrets section.")
                }

                val response = RetrofitClient.service.generateContent(apiKey, req)
                val rawPartText = response.candidates?.flatMap { it.content?.parts ?: emptyList() }
                    ?.firstOrNull()?.text ?: ""

                if (rawPartText.isBlank()) {
                    throw Exception("Vieron Core generated empty synaptic signal.")
                }

                // Parse response with fallback compatibility
                val parsed = RetrofitClient.parseVieronResponse(rawPartText)

                withContext(Dispatchers.Main) {
                    currentEmotion = parsed.detectedEmotion.uppercase()
                    // Save response
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.saveMemory("vieron", parsed.responseText, currentEmotion)
                    }

                    // Playback voice immediately
                    speechManager?.speak(
                        text = parsed.responseText,
                        emotion = currentEmotion,
                        customPitch = customVoicePitch,
                        customSpeed = customVoiceSpeed
                    )

                    updateStatus("Core response locked: Emotion is $currentEmotion")
                    isLoading = false
                }

            } catch (e: Exception) {
                Log.e("VieronViewModel", "Error fetching from Gemini API", e)
                withContext(Dispatchers.Main) {
                    currentEmotion = "SAD"
                    val errorText = e.localizedMessage ?: "Core connection timeout. Synaptic systems failed."
                    
                    viewModelScope.launch(Dispatchers.IO) {
                        repository.saveMemory(
                            role = "vieron",
                            textContent = "Error: $errorText. Please verify that your Gemini API Key is entered correctly in the Secrets panel in AI Studio.",
                            emotion = "SAD"
                        )
                    }

                    speechManager?.speak(
                        text = "I encountered a sensory disconnect. Please check my API Key credentials.",
                        emotion = "SAD",
                        customPitch = customVoicePitch,
                        customSpeed = customVoiceSpeed
                    )

                    updateStatus("Disconnect: ${e.message}")
                    isLoading = false
                }
            }
        }
    }

    // Predefined AI action tasks
    fun executeSmartTask(taskName: String) {
        val prompt = when (taskName) {
            "TRANSLATE" -> "Translate the following message into French, Japanese, and Spanish gracefully: 'Greetings, I am Vieron, your custom humanoid companion.'"
            "CODE" -> "Write a brief, exceptionally cool Kotlin Jetpack Compose animation snippet representing cybernetic pulses."
            "SUMMARIZE" -> "Summarize the major components of deep humanoid artificial neural networks in three distinct clear bullet sentences."
            "CREATIVE" -> "Generate three futuristic sci-fi naming proposals for standard digital assistants, explaining the aesthetic choices of each."
            "SMART_HOME" -> "Simulate configuring smart home safety routines, turning on glowing LED lights, and running standard defensive perimeter scans."
            else -> "Hello Vieron, what intelligent tasks can you help me perform today?"
        }
        processUserPrompt(prompt)
    }

    fun clearCoreHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearMemories()
            withContext(Dispatchers.Main) {
                currentEmotion = "SURPRISED"
                speechManager?.speak("Conversational memory bank reset. Core storage wiped clean.", "SURPRISED")
                updateStatus("Dialogue storage fully cleared.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        speechManager?.destroy()
    }
}
