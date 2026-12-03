package com.prismkey.app.engine

import java.text.DecimalFormat
import kotlin.math.abs

enum class AppContextMode {
    CHAT,
    PRODUCTIVITY,
    GENERAL
}

object KeyboardFeatures {

    private val mathRegex = Regex("""([0-9]+(?:\.[0-9]+)?(?:\s*[+\-*/×÷]\s*[0-9]+(?:\.[0-9]+)?)+)=$""")
    private val spaceRegex = Regex("""\s+""")

    // 1. App-Aware Context Detection
    fun detectAppContext(packageName: String?): AppContextMode {
        if (packageName.isNullOrBlank()) return AppContextMode.GENERAL
        val lower = packageName.lowercase()
        return when {
            listOf("messenger", "telegram", "viber", "whatsapp", "instagram", "facebook", "line", "discord")
                .any { lower.contains(it) } -> AppContextMode.CHAT
            listOf("gmail", "mail", "docs", "notes", "keep", "notion", "slack", "office", "word")
                .any { lower.contains(it) } -> AppContextMode.PRODUCTIVITY
            else -> AppContextMode.GENERAL
        }
    }

    // 2. Inline Math Calculator (e.g. "15000*3=" -> "45,000")
    fun evaluateInlineMath(textBeforeCursor: String): Pair<Int, String>? {
        if (!textBeforeCursor.endsWith("=")) return null
        val exprMatch = mathRegex.find(textBeforeCursor) ?: return null

        val fullMatch = exprMatch.value
        val rawExpr = exprMatch.groupValues[1]
            .replace("×", "*")
            .replace("÷", "/")
            .replace(spaceRegex, "")

        return try {
            val result = evalSimpleExpression(rawExpr)
            val formatted = if (abs(result - result.toLong()) < 1e-9) {
                DecimalFormat("#,###").format(result.toLong())
            } else {
                DecimalFormat("#,###.##").format(result)
            }
            Pair(fullMatch.length, formatted)
        } catch (_: Exception) {
            null
        }
    }

    private fun evalSimpleExpression(expr: String): Double {
        var pos = 0
        fun parseFactor(): Double {
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
            return expr.substring(start, pos).toDouble()
        }
        fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '*' -> { pos++; x *= parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Div0")
                        x /= d
                    }
                    else -> return x
                }
            }
            return x
        }
        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < expr.length) {
                when (expr[pos]) {
                    '+' -> { pos++; x += parseTerm() }
                    '-' -> { pos++; x -= parseTerm() }
                    else -> return x
                }
            }
            return x
        }
        return parseExpression()
    }

    // 3. Burglish -> Burmese Smart Transliteration Dictionary
    private val burglishMap = mapOf(
        "mingalaba" to "မင်္ဂလာပါ",
        "mingalarpar" to "မင်္ဂလာပါ",
        "naykaunglar" to "နေကောင်းလား",
        "naykaung" to "နေကောင်း",
        "kyaezu" to "ကျေးဇူး",
        "kyayzu" to "ကျေးဇူး",
        "kyaezubar" to "ကျေးဇူးပါ",
        "hote" to "ဟုတ်",
        "hotekae" to "ဟုတ်ကဲ့",
        "ok" to "အိုကေ",
        "bylolal" to "ဘယ်လိုလဲ",
        "bylol" to "ဘယ်လိုလဲ",
        "baloknelal" to "ဘာလုပ်နေလဲ",
        "sarpyibylar" to "စားပြီးပြီလား",
        "sarpyibi" to "စားပြီးပြီ",
        "ya" to "ရတယ်",
        "yatal" to "ရတယ်",
        "mayabu" to "မရဘူး",
        "thi" to "သိတယ်",
        "mathibu" to "မသိဘူး",
        "chit" to "ချစ်တယ်",
        "kaung" to "ကောင်းတယ်",
        "kaungtal" to "ကောင်းတယ်",
        "khana" to "ခဏ",
        "khanasount" to "ခဏစောင့်",
        "lanel" to "လာနေပြီ",
        "pyan" to "ပြန်",
        "thwar" to "သွား",
        "myanmar" to "မြန်မာ",
        "yangon" to "ရန်ကုန်"
    )

    fun getBurglishSuggestions(currentWord: String): List<String> {
        val lower = currentWord.lowercase().trim()
        if (lower.length < 2) return emptyList()
        val exact = burglishMap[lower]
        val prefixMatches = burglishMap.entries
            .filter { it.key.startsWith(lower) && it.value != exact }
            .map { it.value }
            .distinct()
            .take(2)
        return listOfNotNull(exact) + prefixMatches
    }

    // 4. Lightweight Zawgyi Detection & Normalization to Unicode
    private val zgPatterns = listOf(
        Regex("\u1031[\u1000-\u1021]"),
        Regex("[\u1060-\u1097]"),
        Regex("\u103A\u1037"),
        Regex("\u103B[\u1000-\u1021]")
    )

    private val zgEVowel = Regex("(\u1031)([\u1000-\u1021])")
    private val zgMedialRa = Regex("([\u103B\u107E-\u1084])([\u1000-\u1021])")

    fun isLikelyZawgyi(text: String): Boolean {
        return zgPatterns.any { it.containsMatchIn(text) }
    }

    fun convertZawgyiToUnicode(input: String): String {
        if (!isLikelyZawgyi(input)) return input
        var out = input
        out = zgEVowel.replace(out, "$2$1")
        out = zgMedialRa.replace(out, "$2\u103C")
        val sb = StringBuilder(out.length)
        for (ch in out) {
            when (ch) {
                '\u1033' -> sb.append('\u102F')
                '\u1034' -> sb.append('\u1030')
                '\u1039' -> sb.append('\u103A')
                '\u103A' -> sb.append('\u103B')
                '\u103B' -> sb.append('\u103C')
                '\u103C' -> sb.append('\u103D')
                '\u103D' -> sb.append('\u103E')
                '\u105A' -> sb.append("\u102B\u103A")
                '\u1064' -> sb.append("\u1004\u103A\u1039")
                '\u107D' -> sb.append('\u103B')
                '\u108A' -> sb.append("\u103D\u103E")
                '\u108F' -> sb.append('\u1014')
                '\u1090' -> sb.append('\u101B')
                '\u1094', '\u1095' -> sb.append('\u1037')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }
}
