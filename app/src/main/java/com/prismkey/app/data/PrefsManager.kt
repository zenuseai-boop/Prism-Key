package com.prismkey.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class QuickNote(val id: Long, val text: String)
data class SnippetItem(val trigger: String, val content: String)

class PrefsManager(context: Context) {
    private val prefs = context.getSharedPreferences("prismkey_prefs", Context.MODE_PRIVATE)

    var geminiApiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value.trim()).apply()

    var hapticEnabled: Boolean
        get() = prefs.getBoolean("haptic_enabled", true)
        set(value) = prefs.edit().putBoolean("haptic_enabled", value).apply()

    var autoZawgyiFix: Boolean
        get() = prefs.getBoolean("auto_zawgyi_fix", true)
        set(value) = prefs.edit().putBoolean("auto_zawgyi_fix", value).apply()

    var floatingMode: Boolean
        get() = prefs.getBoolean("floating_mode", true)
        set(value) = prefs.edit().putBoolean("floating_mode", value).apply()

    fun getClipboardHistory(): List<String> {
        val raw = prefs.getString("clipboard_history", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { arr.getString(it) }
    }

    fun addClipboardItem(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val current = getClipboardHistory().toMutableList()
        current.remove(clean)
        current.add(0, clean)
        val trimmed = current.take(20)
        val arr = JSONArray()
        trimmed.forEach { arr.put(it) }
        prefs.edit().putString("clipboard_history", arr.toString()).apply()
    }

    fun clearClipboardHistory() {
        prefs.edit().putString("clipboard_history", "[]").apply()
    }

    fun getQuickNotes(): List<QuickNote> {
        val raw = prefs.getString("quick_notes", "[]") ?: "[]"
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            QuickNote(obj.getLong("id"), obj.getString("text"))
        }
    }

    fun addQuickNote(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val current = getQuickNotes().toMutableList()
        current.add(0, QuickNote(System.currentTimeMillis(), clean))
        saveQuickNotes(current.take(30))
    }

    fun deleteQuickNote(id: Long) {
        saveQuickNotes(getQuickNotes().filterNot { it.id == id })
    }

    private fun saveQuickNotes(notes: List<QuickNote>) {
        val arr = JSONArray()
        notes.forEach {
            val obj = JSONObject()
            obj.put("id", it.id)
            obj.put("text", it.text)
            arr.put(obj)
        }
        prefs.edit().putString("quick_notes", arr.toString()).apply()
    }

    fun getSnippets(): List<SnippetItem> {
        val raw = prefs.getString("snippets", null)
        if (raw == null) {
            val defaults = listOf(
                SnippetItem("/kpay", "KBZPay: 09-XXXXXXXXX (Name)"),
                SnippetItem("/addr", "Yangon, Myanmar"),
                SnippetItem("/thanks", "ကျေးဇူးအများကြီးတင်ပါတယ်ခင်ဗျာ။")
            )
            saveSnippets(defaults)
            return defaults
        }
        val arr = JSONArray(raw)
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            SnippetItem(obj.getString("trigger"), obj.getString("content"))
        }
    }

    fun saveSnippets(list: List<SnippetItem>) {
        val arr = JSONArray()
        list.forEach {
            val obj = JSONObject()
            obj.put("trigger", it.trigger)
            obj.put("content", it.content)
            arr.put(obj)
        }
        prefs.edit().putString("snippets", arr.toString()).apply()
    }

    fun addSnippet(trigger: String, content: String) {
        val cleanTrigger = if (trigger.startsWith("/")) trigger.trim() else "/${trigger.trim()}"
        if (cleanTrigger.length < 2 || content.isBlank()) return
        val current = getSnippets().filterNot { it.trigger.equals(cleanTrigger, ignoreCase = true) }.toMutableList()
        current.add(0, SnippetItem(cleanTrigger, content.trim()))
        saveSnippets(current)
    }

    fun deleteSnippet(trigger: String) {
        saveSnippets(getSnippets().filterNot { it.trigger == trigger })
    }
}
