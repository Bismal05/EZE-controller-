package com.eze.controller

import java.text.Normalizer
import java.util.Locale

class CommandMatcher {
    private val launchWords = listOf(
        "open", "launch", "start", "please open", "kholo", "khol do", "chalao",
        "chalau", "shuru karo", "ab kholo", "کھولو", "کھول دو", "چلاؤ", "چلاو",
        "اوپن کرو", "شروع کرو", "افتح", "شغل"
    )
    private val aliases = mapOf(
        "whatsapp" to listOf("whatsapp", "watsapp", "whats app", "واٹس ایپ", "واٹسایپ", "واتس اپ"),
        "youtube" to listOf("youtube", "you tube", "یوٹیوب"),
        "facebook" to listOf("facebook", "fb", "فیس بک"),
        "instagram" to listOf("instagram", "insta", "انسٹاگرام"),
        "chrome" to listOf("chrome", "google chrome", "کروم"),
        "settings" to listOf("settings", "سیٹنگز", "ترتیبات"),
        "camera" to listOf("camera", "cam", "کیمرہ"),
        "phone" to listOf("phone", "dialer", "فون"),
        "messages" to listOf("messages", "sms", "میسجز", "پیغامات"),
        "maps" to listOf("maps", "google maps", "گوگل میپس"),
        "gmail" to listOf("gmail", "جی میل")
    )

    fun normalize(input: String): String =
        Normalizer.normalize(input.lowercase(Locale.ROOT), Normalizer.Form.NFKC)
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ").replace(Regex("\\s+"), " ").trim()

    fun match(command: String, apps: List<AppInfo>, custom: Map<String, String> = emptyMap()): MatchResult {
        val input = normalize(command)
        if (input.isBlank()) return MatchResult(null, 0, false, "No command entered.")
        val exactCustom = custom.entries.firstOrNull { normalize(it.key) == input }
        if (exactCustom != null) {
            val app = apps.firstOrNull { it.packageName == exactCustom.value }
            if (app != null) return MatchResult(app, 100, false, "Custom phrase matched.")
        }
        var query = input
        launchWords.sortedByDescending { it.length }.forEach { word ->
            val w = normalize(word)
            query = query.replace(Regex("(^|\\s)${Regex.escape(w)}(?=\\s|$)"), " ").trim()
        }
        query = query.replace(Regex("\\s+"), " ").ifBlank { input }

        val ranked = apps.map { app ->
            val names = mutableSetOf(app.label, app.packageName.substringAfterLast('.'))
            aliases.forEach { (key, values) ->
                if (app.label.contains(key, true) || app.packageName.contains(key, true)) names.addAll(values)
            }
            app to names.maxOf { similarity(query, normalize(it)) }
        }.sortedByDescending { it.second }
        val best = ranked.firstOrNull() ?: return MatchResult(null, 0, false, "No launchable apps discovered.")
        val score = (best.second * 100).toInt()
        val second = ranked.getOrNull(1)?.second ?: 0.0
        if (score < 52) return MatchResult(null, score, false, "No reliable match. Try the full app name.")
        val ambiguous = score < 78 || score - (second * 100).toInt() < 10
        return MatchResult(best.first, score, ambiguous, if (ambiguous) "Confirm the suggested app before opening." else "Matched.")
    }

    private fun similarity(a: String, b: String): Double {
        if (a == b) return 1.0
        if (a.isBlank() || b.isBlank()) return 0.0
        if (a.contains(b) || b.contains(a)) return 0.88
        val aa = a.split(" ").toSet()
        val bb = b.split(" ").toSet()
        val overlap = aa.intersect(bb).size.toDouble() / aa.union(bb).size.coerceAtLeast(1)
        val edit = 1.0 - distance(a, b).toDouble() / maxOf(a.length, b.length)
        return maxOf(overlap, edit)
    }
    private fun distance(a: String, b: String): Int {
        val d = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) d[i][0] = i
        for (j in 0..b.length) d[0][j] = j
        for (i in 1..a.length) for (j in 1..b.length) {
            val c = if (a[i - 1] == b[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + c)
        }
        return d[a.length][b.length]
    }
}
