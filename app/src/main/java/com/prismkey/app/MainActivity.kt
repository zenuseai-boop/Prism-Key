package com.prismkey.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prismkey.app.data.PrefsManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = PrefsManager(this)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF7F5AF0),
                    background = Color(0xFF0F0F13),
                    surface = Color(0xFF1A1922)
                )
            ) {
                SettingsScreen(
                    prefs = prefs,
                    onEnableKeyboard = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onSelectKeyboard = {
                        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.showInputMethodPicker()
                    }
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    prefs: PrefsManager,
    onEnableKeyboard: () -> Unit,
    onSelectKeyboard: () -> Unit
) {
    var apiKey by remember { mutableStateOf(prefs.geminiApiKey) }
    var haptic by remember { mutableStateOf(prefs.hapticEnabled) }
    var autoZawgyi by remember { mutableStateOf(prefs.autoZawgyiFix) }
    var floating by remember { mutableStateOf(prefs.floatingMode) }
    var snippets by remember { mutableStateOf(prefs.getSnippets()) }
    var newTrigger by remember { mutableStateOf("") }
    var newContent by remember { mutableStateOf("") }
    var testText by remember { mutableStateOf("") }
    var savedBanner by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F13))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "PrismKey",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Floating Glassmorphism • AI • EN/မြန်မာ",
                color = Color(0xFFA1A1AA),
                fontSize = 13.sp
            )
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onEnableKeyboard,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("1. Enable Keyboard", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onSelectKeyboard,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("2. Select Keyboard", fontSize = 13.sp, color = Color.White)
                }
            }
        }

        item {
            OutlinedTextField(
                value = testText,
                onValueChange = { testText = it },
                label = { Text("ဒီမှာ စမ်းရိုက်ကြည့်ပါ (ဥပမာ: 15000*3= သို့မဟုတ် /kpay )") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1922))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToggleRow("Floating Glass Style", floating) {
                    floating = it
                    prefs.floatingMode = it
                }
                ToggleRow("Haptic Key Vibration", haptic) {
                    haptic = it
                    prefs.hapticEnabled = it
                }
                ToggleRow("Auto Zawgyi → Unicode", autoZawgyi) {
                    autoZawgyi = it
                    prefs.autoZawgyiFix = it
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1922))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AI Features (Gemini API Key)", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                    "Inline Live Translator နဲ့ AI Rewrite သုံးဖို့ Gemini API Key ထည့်ပါ။",
                    color = Color(0xFFA1A1AA),
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it; savedBanner = false },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Button(
                    onClick = {
                        prefs.geminiApiKey = apiKey
                        savedBanner = true
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (savedBanner) "Saved ✓" else "Save API Key")
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1A1922))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Smart Snippets (Shortcuts)", color = Color.White, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newTrigger,
                        onValueChange = { newTrigger = it },
                        placeholder = { Text("/kpay") },
                        singleLine = true,
                        modifier = Modifier.weight(0.38f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = newContent,
                        onValueChange = { newContent = it },
                        placeholder = { Text("အစားထိုးမည့်စာ...") },
                        singleLine = true,
                        modifier = Modifier.weight(0.62f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Button(
                    onClick = {
                        prefs.addSnippet(newTrigger, newContent)
                        snippets = prefs.getSnippets()
                        newTrigger = ""
                        newContent = ""
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+ Add Snippet")
                }
            }
        }

        items(snippets) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1A1922))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(item.trigger, color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                Text(item.content, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(
                    "Delete",
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        prefs.deleteSnippet(item.trigger)
                        snippets = prefs.getSnippets()
                    }
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontSize = 14.sp)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
