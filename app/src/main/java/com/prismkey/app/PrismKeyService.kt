package com.prismkey.app

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.prismkey.app.data.PrefsManager
import com.prismkey.app.data.QuickNote
import com.prismkey.app.data.SnippetItem
import com.prismkey.app.engine.AppContextMode
import com.prismkey.app.engine.GeminiAiClient
import com.prismkey.app.engine.KeyboardFeatures
import com.prismkey.app.ui.PrismKeyUI
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class PrismKeyService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private lateinit var prefs: PrefsManager
    private lateinit var clipboardManager: ClipboardManager

    private val previewTextState = mutableStateOf("")
    private val translatedPreviewState = mutableStateOf<String?>(null)
    private val isAiLoadingState = mutableStateOf(false)
    private val enToMmState = mutableStateOf(true)
    private val appContextState = mutableStateOf(AppContextMode.GENERAL)
    private val suggestionsState = mutableStateOf<List<String>>(emptyList())
    private val clipboardState = mutableStateOf<List<String>>(emptyList())
    private val notesState = mutableStateOf<List<QuickNote>>(emptyList())
    private val snippetsState = mutableStateOf<List<SnippetItem>>(emptyList())
    private val floatingModeState = mutableStateOf(true)

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val clip = clipboardManager.primaryClip
        val text = clip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!text.isNullOrBlank()) {
            val finalClip = if (prefs.autoZawgyiFix) KeyboardFeatures.convertZawgyiToUnicode(text) else text
            prefs.addClipboardItem(finalClip)
            clipboardState.value = prefs.getClipboardHistory()
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        prefs = PrefsManager(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboardManager.addPrimaryClipChangedListener(clipListener)
        refreshLocalData()
    }

    private fun refreshLocalData() {
        clipboardState.value = prefs.getClipboardHistory()
        notesState.value = prefs.getQuickNotes()
        snippetsState.value = prefs.getSnippets()
        floatingModeState.value = prefs.floatingMode
    }

    override fun onCreateInputView(): View {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        window?.window?.let { win ->
            win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                win.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                win.setBackgroundBlurRadius(50)
            }
            win.decorView.setViewTreeLifecycleOwner(this)
            win.decorView.setViewTreeViewModelStoreOwner(this)
            win.decorView.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(this@PrismKeyService)
            setViewTreeViewModelStoreOwner(this@PrismKeyService)
            setViewTreeSavedStateRegistryOwner(this@PrismKeyService)

            setContent {
                PrismKeyUI(
                    previewText = previewTextState.value,
                    translatedPreview = translatedPreviewState.value,
                    isAiLoading = isAiLoadingState.value,
                    enToMm = enToMmState.value,
                    appContext = appContextState.value,
                    suggestions = suggestionsState.value,
                    clipboardHistory = clipboardState.value,
                    quickNotes = notesState.value,
                    snippets = snippetsState.value,
                    floatingMode = floatingModeState.value,
                    onKeyPress = { handleKeyInput(it) },
                    onBackspace = { handleBackspace() },
                    onDeleteWord = { handleDeleteWord() },
                    onEnter = { handleEnter() },
                    onSpace = { handleSpace() },
                    onMoveCursor = { delta -> handleMoveCursor(delta) },
                    onToggleTranslateDir = { enToMmState.value = !enToMmState.value },
                    onTranslateTrigger = { triggerInlineTranslate() },
                    onApplyTranslated = { applyReplacementText(it) },
                    onAiRewrite = { style -> triggerAiRewrite(style) },
                    onPasteText = { text ->
                        vibrateLight()
                        val finalTxt = if (prefs.autoZawgyiFix) KeyboardFeatures.convertZawgyiToUnicode(text) else text
                        currentInputConnection?.commitText(finalTxt, 1)
                        updatePreviewAndSuggestions()
                    },
                    onClearClipboard = {
                        prefs.clearClipboardHistory()
                        clipboardState.value = emptyList()
                    },
                    onAddQuickNote = { text ->
                        prefs.addQuickNote(text)
                        notesState.value = prefs.getQuickNotes()
                    },
                    onDeleteQuickNote = { id ->
                        prefs.deleteQuickNote(id)
                        notesState.value = prefs.getQuickNotes()
                    },
                    onFixZawgyi = { fixZawgyiInInput() },
                    onOpenSettings = {
                        val intent = Intent(this@PrismKeyService, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (lifecycleRegistry.currentState == Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        refreshLocalData()
        appContextState.value = KeyboardFeatures.detectAppContext(info?.packageName)
        translatedPreviewState.value = null
        updatePreviewAndSuggestions()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
    }

    override fun onDestroy() {
        clipboardManager.removePrimaryClipChangedListener(clipListener)
        serviceScope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        super.onDestroy()
    }

    private fun handleKeyInput(key: String) {
        vibrateLight()
        val ic = currentInputConnection ?: return
        ic.commitText(key, 1)
        translatedPreviewState.value = null

        val before = ic.getTextBeforeCursor(80, 0)?.toString() ?: ""

        if (key == "=") {
            val mathResult = KeyboardFeatures.evaluateInlineMath(before)
            if (mathResult != null) {
                ic.deleteSurroundingText(mathResult.first, 0)
                ic.commitText(mathResult.second, 1)
            }
        }

        updatePreviewAndSuggestions()
    }

    private fun handleSpace() {
        vibrateLight()
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""

        val lastToken = before.substringAfterLast(" ").substringAfterLast("\n")
        val matchedSnippet = snippetsState.value.firstOrNull {
            it.trigger.equals(lastToken, ignoreCase = true)
        }
        if (matchedSnippet != null) {
            ic.deleteSurroundingText(lastToken.length, 0)
            ic.commitText(matchedSnippet.content + " ", 1)
        } else {
            ic.commitText(" ", 1)
        }
        updatePreviewAndSuggestions()
    }

    private fun handleBackspace() {
        vibrateLight()
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
        updatePreviewAndSuggestions()
    }

    private fun handleDeleteWord() {
        vibrateLight()
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(60, 0)?.toString() ?: return
        if (before.isEmpty()) return
        val trimmed = before.trimEnd()
        val lastSpace = trimmed.lastIndexOf(' ')
        val deleteCount = if (lastSpace == -1) before.length else before.length - lastSpace - 1
        ic.deleteSurroundingText(deleteCount.coerceAtLeast(1), 0)
        updatePreviewAndSuggestions()
    }

    private fun handleEnter() {
        vibrateLight()
        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        updatePreviewAndSuggestions()
    }

    private fun handleMoveCursor(direction: Int) {
        val keyCode = if (direction > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        sendDownUpKeyEvents(keyCode)
    }

    private fun updatePreviewAndSuggestions() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(120, 0)?.toString() ?: ""
        previewTextState.value = before.substringAfterLast("\n")

        val currentWord = before.substringAfterLast(" ").substringAfterLast("\n")
        suggestionsState.value = KeyboardFeatures.getBurglishSuggestions(currentWord)
    }

    private fun triggerInlineTranslate() {
        val text = previewTextState.value.trim()
        if (text.isEmpty() || isAiLoadingState.value) return
        isAiLoadingState.value = true
        serviceScope.launch {
            val res = GeminiAiClient.translate(text, enToMmState.value, prefs.geminiApiKey)
            isAiLoadingState.value = false
            translatedPreviewState.value = res.getOrElse { it.message ?: "Error" }
        }
    }

    private fun triggerAiRewrite(style: String) {
        val text = previewTextState.value.trim()
        if (text.isEmpty() || isAiLoadingState.value) return
        isAiLoadingState.value = true
        serviceScope.launch {
            val res = GeminiAiClient.rewrite(text, style, prefs.geminiApiKey)
            isAiLoadingState.value = false
            res.onSuccess { rewritten ->
                applyReplacementText(rewritten)
            }.onFailure { err ->
                translatedPreviewState.value = err.message ?: "Error"
            }
        }
    }

    private fun applyReplacementText(newText: String) {
        val ic = currentInputConnection ?: return
        val currentLine = previewTextState.value
        if (currentLine.isNotEmpty()) {
            ic.deleteSurroundingText(currentLine.length, 0)
        }
        ic.commitText(newText, 1)
        translatedPreviewState.value = null
        updatePreviewAndSuggestions()
    }

    private fun fixZawgyiInInput() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(200, 0)?.toString() ?: return
        val converted = KeyboardFeatures.convertZawgyiToUnicode(before)
        if (converted != before) {
            ic.deleteSurroundingText(before.length, 0)
            ic.commitText(converted, 1)
            updatePreviewAndSuggestions()
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrateLight() {
        if (!prefs.hapticEnabled) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(12)
        }
    }
}
