package com.prismkey.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.prismkey.app.data.QuickNote
import com.prismkey.app.data.SnippetItem
import com.prismkey.app.engine.AppContextMode

enum class KeyboardLang { EN, MM }
enum class KeyboardPage { LETTERS, SYMBOLS }
enum class OverlayPanel { NONE, CLIPBOARD, NOTES, SNIPPETS, AI_REWRITE, EMOJI }

@Composable
fun PrismKeyUI(
    previewText: String,
    translatedPreview: String?,
    isAiLoading: Boolean,
    enToMm: Boolean,
    appContext: AppContextMode,
    suggestions: List<String>,
    clipboardHistory: List<String>,
    quickNotes: List<QuickNote>,
    snippets: List<SnippetItem>,
    floatingMode: Boolean,
    onKeyPress: (String) -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onEnter: () -> Unit,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onToggleTranslateDir: () -> Unit,
    onTranslateTrigger: () -> Unit,
    onApplyTranslated: (String) -> Unit,
    onAiRewrite: (String) -> Unit,
    onPasteText: (String) -> Unit,
    onClearClipboard: () -> Unit,
    onAddQuickNote: (String) -> Unit,
    onDeleteQuickNote: (Long) -> Unit,
    onFixZawgyi: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var lang by remember { mutableStateOf(KeyboardLang.EN) }
    var page by remember { mutableStateOf(KeyboardPage.LETTERS) }
    var isShifted by remember { mutableStateOf(false) }
    var activePanel by remember { mutableStateOf(OverlayPanel.NONE) }

    val glassBg = Brush.verticalGradient(
        colors = listOf(
            Color(0xD8242228),
            Color(0xE817161B)
        )
    )
    val glassBorder = Color(0x45FFFFFF)

    val outerPadding = if (floatingMode) 10.dp else 0.dp
    val cornerRadius = if (floatingMode) 28.dp else 0.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = outerPadding, vertical = if (floatingMode) 6.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(cornerRadius))
                .background(glassBg)
                .border(1.dp, glassBorder, RoundedCornerShape(cornerRadius))
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            // 1. TOP BAR: AI Button | Text Preview + EN <-> MM | Translate | Settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Glowing AI Pill
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(8.dp, CircleShape, ambientColor = Color(0xFF8E54E9), spotColor = Color(0xFF4776E6))
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF7F5AF0), Color(0xFF2CB67D), Color(0xFF38BDF8))
                            )
                        )
                        .clickable {
                            activePanel = togglePanel(activePanel, OverlayPanel.AI_REWRITE)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                // Inline Live Translator & Preview Pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x33FFFFFF))
                        .border(0.7.dp, Color(0x30FFFFFF), RoundedCornerShape(18.dp))
                        .clickable {
                            if (!translatedPreview.isNullOrBlank()) {
                                onApplyTranslated(translatedPreview)
                            } else {
                                onTranslateTrigger()
                            }
                        }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val displayTxt = when {
                        isAiLoading -> "AI Processing..."
                        !translatedPreview.isNullOrBlank() -> "↳ $translatedPreview"
                        previewText.isNotBlank() -> previewText.takeLast(28)
                        else -> "Live Translator / Preview"
                    }
                    Text(
                        text = displayTxt,
                        color = if (!translatedPreview.isNullOrBlank()) Color(0xFFA7F3D0) else Color(0xDDFFFFFF),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x45000000))
                            .clickable { onToggleTranslateDir() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (enToMm) "EN⇄MM" else "MM⇄EN",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onTranslateTrigger,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = "Translate",
                        tint = Color(0xFFE0E7FF),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = Color(0xCCFFFFFF),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. SMART REPLY + INSTANT EMOJI ROW
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val chips = if (suggestions.isNotEmpty()) suggestions.take(3)
                else if (lang == KeyboardLang.MM) listOf("မင်္ဂလာပါ", "ဟုတ်ကဲ့", "ကျေးဇူးပါ")
                else listOf("Hello!", "How are you?", "Perfect")

                chips.forEach { chip ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(Color(0x28FFFFFF))
                            .border(0.6.dp, Color(0x28FFFFFF), RoundedCornerShape(15.dp))
                            .clickable { onPasteText("$chip ") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chip,
                            color = Color.White,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                listOf("👍", "🥰", "😍").forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF))
                            .border(0.6.dp, Color(0x28FFFFFF), CircleShape)
                            .clickable { onKeyPress(emoji) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 14.sp)
                    }
                }
            }

            // 3. APP-AWARE QUICK ACTION STRIP
            val actionItems = remember(appContext) {
                when (appContext) {
                    AppContextMode.CHAT -> listOf("Emoji", "Clipboard", "Notes", "Snippets", "AI Rewrite", "ZG→Uni")
                    AppContextMode.PRODUCTIVITY -> listOf("AI Rewrite", "Snippets", "Clipboard", "Notes", "ZG→Uni", "Emoji")
                    AppContextMode.GENERAL -> listOf("Clipboard", "Notes", "AI Rewrite", "Snippets", "ZG→Uni", "Emoji")
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(actionItems) { item ->
                    val isSelected = (item == "Clipboard" && activePanel == OverlayPanel.CLIPBOARD) ||
                        (item == "Notes" && activePanel == OverlayPanel.NOTES) ||
                        (item == "Snippets" && activePanel == OverlayPanel.SNIPPETS) ||
                        (item == "AI Rewrite" && activePanel == OverlayPanel.AI_REWRITE) ||
                        (item == "Emoji" && activePanel == OverlayPanel.EMOJI)

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color(0x667F5AF0) else Color(0x18FFFFFF))
                            .clickable {
                                when (item) {
                                    "Clipboard" -> activePanel = togglePanel(activePanel, OverlayPanel.CLIPBOARD)
                                    "Notes" -> activePanel = togglePanel(activePanel, OverlayPanel.NOTES)
                                    "Snippets" -> activePanel = togglePanel(activePanel, OverlayPanel.SNIPPETS)
                                    "AI Rewrite" -> activePanel = togglePanel(activePanel, OverlayPanel.AI_REWRITE)
                                    "Emoji" -> activePanel = togglePanel(activePanel, OverlayPanel.EMOJI)
                                    "ZG→Uni" -> onFixZawgyi()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = item,
                            color = if (isSelected) Color.White else Color(0xCCFFFFFF),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // 4. OVERLAY PANEL OR MAIN KEYBOARD GRID
            if (activePanel != OverlayPanel.NONE) {
                OverlayDrawer(
                    panel = activePanel,
                    clipboardHistory = clipboardHistory,
                    quickNotes = quickNotes,
                    snippets = snippets,
                    previewText = previewText,
                    onClose = { activePanel = OverlayPanel.NONE },
                    onPaste = {
                        onPasteText(it)
                        activePanel = OverlayPanel.NONE
                    },
                    onClearClipboard = onClearClipboard,
                    onAddNote = onAddQuickNote,
                    onDeleteNote = onDeleteQuickNote,
                    onAiRewrite = { style ->
                        onAiRewrite(style)
                        activePanel = OverlayPanel.NONE
                    }
                )
            } else {
                MainKeyboardKeys(
                    lang = lang,
                    page = page,
                    isShifted = isShifted,
                    onKeyPress = { key ->
                        onKeyPress(key)
                        if (isShifted && lang == KeyboardLang.EN) isShifted = false
                    },
                    onToggleShift = { isShifted = !isShifted },
                    onBackspace = onBackspace,
                    onDeleteWord = onDeleteWord,
                    onTogglePage = {
                        page = if (page == KeyboardPage.LETTERS) KeyboardPage.SYMBOLS else KeyboardPage.LETTERS
                    },
                    onToggleEmoji = { activePanel = OverlayPanel.EMOJI },
                    onSpace = onSpace,
                    onMoveCursor = onMoveCursor,
                    onEnter = onEnter,
                    onToggleLang = {
                        lang = if (lang == KeyboardLang.EN) KeyboardLang.MM else KeyboardLang.EN
                        page = KeyboardPage.LETTERS
                        isShifted = false
                    }
                )
            }
        }

        // 5. FLOATING DRAG HANDLE INDICATOR
        if (floatingMode) {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0x99FFFFFF))
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0x99FFFFFF))
                )
            }
        }
    }
}

private fun togglePanel(current: OverlayPanel, target: OverlayPanel): OverlayPanel =
    if (current == target) OverlayPanel.NONE else target

@Composable
private fun MainKeyboardKeys(
    lang: KeyboardLang,
    page: KeyboardPage,
    isShifted: Boolean,
    onKeyPress: (String) -> Unit,
    onToggleShift: () -> Unit,
    onBackspace: () -> Unit,
    onDeleteWord: () -> Unit,
    onTogglePage: () -> Unit,
    onToggleEmoji: () -> Unit,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onEnter: () -> Unit,
    onToggleLang: () -> Unit
) {
    val rows: List<List<String>> = when {
        page == KeyboardPage.SYMBOLS -> listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
            listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"),
            listOf("*", "\"", "'", ":", ";", "!", "?", "=", ".")
        )
        lang == KeyboardLang.EN -> {
            val r1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
            val r2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
            val r3 = listOf("z", "x", "c", "v", "b", "n", "m")
            if (isShifted) listOf(r1.map { it.uppercase() }, r2.map { it.uppercase() }, r3.map { it.uppercase() })
            else listOf(r1, r2, r3)
        }
        else -> {
            if (!isShifted) {
                listOf(
                    listOf("ဆ", "တ", "န", "မ", "အ", "ပ", "က", "င", "သ", "စ"),
                    listOf("ေ", "ျ", "ိ", "်", "ါ", "့", "ြ", "ု", "ူ", "း"),
                    listOf("ဖ", "ထ", "ခ", "လ", "ဘ", "ည", "ာ")
                )
            } else {
                listOf(
                    listOf("ဈ", "ဝ", "ဣ", "၎", "ဤ", "၌", "ဥ", "၍", "ဿ", "ဏ"),
                    listOf("ဗ", "ှ", "ီ", "္", "ွ", "ံ", "ဲ", "ဒ", "ဓ", "ဂ"),
                    listOf("ဇ", "ဌ", "ဃ", "ဠ", "ယ", "ဉ", "ဦ")
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows[0].forEach { key ->
                GlassCircleKey(
                    label = key,
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(key) }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (rows[1].size == 9) 12.dp else 0.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows[1].forEach { key ->
                GlassCircleKey(
                    label = key,
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(key) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .then(
                        if (isShifted) Modifier.shadow(10.dp, CircleShape, ambientColor = Color(0xFF93C5FD), spotColor = Color(0xFFC4B5FD))
                        else Modifier
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (isShifted) Brush.linearGradient(listOf(Color(0xFFC4B5FD), Color(0xFF99F6E4)))
                        else Brush.linearGradient(listOf(Color(0x36FFFFFF), Color(0x26FFFFFF)))
                    )
                    .border(0.8.dp, Color(0x50FFFFFF), RoundedCornerShape(22.dp))
                    .clickable { onToggleShift() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⇧",
                    color = if (isShifted) Color(0xFF111827) else Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            rows[2].forEach { key ->
                GlassCircleKey(
                    label = key,
                    modifier = Modifier.weight(1f),
                    onClick = { onKeyPress(key) }
                )
            }

            var dragAccum by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x30FFFFFF))
                    .border(0.8.dp, Color(0x45FFFFFF), RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { dragAccum = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragAccum += dragAmount
                                if (dragAccum < -45f) {
                                    onDeleteWord()
                                    dragAccum = 0f
                                }
                            }
                        )
                    }
                    .clickable { onBackspace() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Backspace,
                    contentDescription = "Backspace",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassPillKey(
                label = if (page == KeyboardPage.LETTERS) "123" else "ABC",
                modifier = Modifier.weight(1.2f),
                onClick = onTogglePage
            )
            GlassPillKey(
                label = "☺",
                modifier = Modifier.weight(0.95f),
                onClick = onToggleEmoji
            )

            var spaceDrag by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .weight(3.5f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0x30FFFFFF))
                    .border(0.8.dp, Color(0x45FFFFFF), RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = { spaceDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                spaceDrag += dragAmount
                                if (spaceDrag > 22f) {
                                    onMoveCursor(1)
                                    spaceDrag = 0f
                                } else if (spaceDrag < -22f) {
                                    onMoveCursor(-1)
                                    spaceDrag = 0f
                                }
                            }
                        )
                    }
                    .clickable { onSpace() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (lang == KeyboardLang.EN) "space" else "မြန်မာ",
                        color = Color(0xEEFFFFFF),
                        fontSize = 13.sp
                    )
                    Text("• • •", color = Color(0x88FFFFFF), fontSize = 8.sp, lineHeight = 8.sp)
                }
            }

            GlassPillKey(
                label = "return",
                modifier = Modifier.weight(1.5f),
                onClick = onEnter
            )
            GlassPillKey(
                label = if (lang == KeyboardLang.EN) "EN/မြန်မာ" else "မြန်မာ/EN",
                modifier = Modifier.weight(1.45f),
                fontSize = 10.sp,
                onClick = onToggleLang
            )
        }
    }
}

@Composable
private fun GlassCircleKey(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .background(Color(0x2DFFFFFF))
            .border(0.8.dp, Color(0x45FFFFFF), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun GlassPillKey(
    label: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0x2BFFFFFF))
            .border(0.8.dp, Color(0x45FFFFFF), RoundedCornerShape(22.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = fontSize,
            maxLines = 1,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun OverlayDrawer(
    panel: OverlayPanel,
    clipboardHistory: List<String>,
    quickNotes: List<QuickNote>,
    snippets: List<SnippetItem>,
    previewText: String,
    onClose: () -> Unit,
    onPaste: (String) -> Unit,
    onClearClipboard: () -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onAiRewrite: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(194.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x33000000))
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (panel) {
                    OverlayPanel.CLIPBOARD -> "Clipboard History"
                    OverlayPanel.NOTES -> "Quick Notes"
                    OverlayPanel.SNIPPETS -> "Smart Snippets"
                    OverlayPanel.AI_REWRITE -> "AI Rewrite Tone"
                    OverlayPanel.EMOJI -> "Emojis"
                    OverlayPanel.NONE -> ""
                },
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (panel == OverlayPanel.CLIPBOARD && clipboardHistory.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onClearClipboard() }
                    )
                }
                if (panel == OverlayPanel.NOTES && previewText.isNotBlank()) {
                    Text(
                        text = "+ Save Current",
                        color = Color(0xFF93C5FD),
                        fontSize = 12.sp,
                        modifier = Modifier.clickable { onAddNote(previewText) }
                    )
                }
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 14.sp,
                    modifier = Modifier.clickable { onClose() }
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        when (panel) {
            OverlayPanel.CLIPBOARD -> {
                if (clipboardHistory.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Copy ကူးထားသောစာများ ဤနေရာတွင် ပေါ်ပါမည်", color = Color(0x99FFFFFF), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(clipboardHistory) { clip ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x26FFFFFF))
                                    .clickable { onPaste(clip) }
                                    .padding(8.dp)
                            ) {
                                Text(clip, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            OverlayPanel.NOTES -> {
                if (quickNotes.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("စာရိုက်ပြီး '+ Save Current' နှိပ်၍ မှတ်ထားနိုင်သည်", color = Color(0x99FFFFFF), fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickNotes) { note ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x26FFFFFF))
                                    .clickable { onPaste(note.text) }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    note.text,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "🗑",
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .clickable { onDeleteNote(note.id) }
                                )
                            }
                        }
                    }
                }
            }

            OverlayPanel.SNIPPETS -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(snippets) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x26FFFFFF))
                                .clickable { onPaste(s.content) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.trigger, color = Color(0xFFA78BFA), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(s.content, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            OverlayPanel.AI_REWRITE -> {
                val tones = listOf(
                    "Professional & Polite" to "Formal (ယဉ်ကျေး/ရုံးသုံး)",
                    "Friendly & Casual" to "Casual (ပေါ့ပေါ့ပါးပါး)",
                    "Grammatically Correct & Clear" to "Fix Grammar (သဒ္ဒါပြင်)",
                    "Short & Concise" to "Shorter (အတိုချုံး)"
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(tones) { (style, label) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x337F5AF0))
                                .border(0.7.dp, Color(0x66A78BFA), RoundedCornerShape(12.dp))
                                .clickable { onAiRewrite(style) }
                                .padding(10.dp)
                        ) {
                            Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            OverlayPanel.EMOJI -> {
                val emojis = listOf(
                    "😀","😂","🥰","😍","😎","😭","🙏","🔥","✨","👍",
                    "❤️","🎉","🤔","😅","😴","💯","🤝","🫶","⚡","🎵",
                    "🚀","☕","🐱","🌙"
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(emojis.chunked(8)) { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { e ->
                                Text(e, fontSize = 22.sp, modifier = Modifier.clickable { onPaste(e) })
                            }
                        }
                    }
                }
            }

            OverlayPanel.NONE -> {}
        }
    }
}
