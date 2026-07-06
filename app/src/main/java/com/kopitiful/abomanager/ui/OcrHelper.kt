package com.kopitiful.abomanager.ui

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class OcrResult(val price: Double?, val date: String?, val name: String?)

// Bekannte Abo-Dienste — Treffer werden bevorzugt
private val KNOWN_SERVICES = listOf(
    "Netflix", "Spotify", "Amazon Prime", "Amazon Music", "Apple Music", "Apple TV",
    "Apple One", "Disney+", "Disney Plus", "YouTube Premium", "YouTube Music",
    "Deezer", "Tidal", "SoundCloud", "Audible", "Kindle Unlimited",
    "HBO", "Paramount+", "Peacock", "Hulu", "Crunchyroll", "DAZN",
    "Sky", "MagentaTV", "Joyn", "ARD Mediathek", "ZDF",
    "Adobe", "Microsoft 365", "Office 365", "Google One", "Dropbox", "iCloud",
    "NordVPN", "ExpressVPN", "Surfshark", "1Password", "LastPass", "Bitwarden",
    "GitHub", "GitLab", "Notion", "Slack", "Zoom", "ChatGPT", "Claude",
    "Gym", "FitX", "McFit", "Holmes Place", "Peloton", "Headspace", "Calm",
    "Duolingo", "Babbel", "LinkedIn", "Xing", "Tinder", "Bumble",
    "Spiegel", "Zeit", "FAZ", "Süddeutsche", "Der Standard", "NZZ",
    "Runtastic", "Strava", "MyFitnessPal", "Nike Training"
)

suspend fun extractFromBitmap(bitmap: Bitmap): OcrResult {
    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    val image = InputImage.fromBitmap(bitmap, 0)

    val text = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { cont.resume(it.text) }
            .addOnFailureListener { cont.resume("") }
    }

    return OcrResult(
        price = parsePrice(text),
        date = parseDate(text),
        name = parseName(text)
    )
}

private fun parseName(text: String): String? {
    val upper = text.uppercase()

    // Stufe 1: bekannten Dienst im Text finden
    KNOWN_SERVICES.firstOrNull { upper.contains(it.uppercase()) }?.let { return it }

    // Stufe 2: erste Zeile die wie ein Name aussieht (keine Zahl, 3–40 Zeichen, nicht rein aus Sonderzeichen)
    return text.lines()
        .map { it.trim() }
        .firstOrNull { line ->
            line.length in 3..40
                && !line.any { it.isDigit() }
                && line.any { it.isLetter() }
                && !line.matches(Regex("""[^a-zA-ZäöüÄÖÜß\s]+"""))
        }
}

private fun parsePrice(text: String): Double? {
    // Matches: 9,99 € | €9.99 | EUR 12,50 | 12.99EUR | 9,99€/Monat
    val patterns = listOf(
        Regex("""(\d{1,4})[.,](\d{2})\s*€"""),
        Regex("""€\s*(\d{1,4})[.,](\d{2})"""),
        Regex("""EUR\s*(\d{1,4})[.,](\d{2})"""),
        Regex("""(\d{1,4})[.,](\d{2})\s*EUR"""),
    )
    for (p in patterns) {
        val m = p.find(text) ?: continue
        val euros = m.groupValues[1].replace(".", "").toLongOrNull() ?: continue
        val cents = m.groupValues[2].toLongOrNull() ?: continue
        val value = euros + cents / 100.0
        if (value in 0.5..999.0) return value
    }
    return null
}

private fun parseDate(text: String): String? {
    // dd.MM.yyyy or dd/MM/yyyy or yyyy-MM-dd
    val patterns = listOf(
        Regex("""(\d{2})[./](\d{2})[./](20\d{2})"""),
        Regex("""(20\d{2})-(\d{2})-(\d{2})"""),
    )
    val m1 = patterns[0].find(text)
    if (m1 != null) return "${m1.groupValues[1]}.${m1.groupValues[2]}.${m1.groupValues[3]}"
    val m2 = patterns[1].find(text)
    if (m2 != null) return "${m2.groupValues[3]}.${m2.groupValues[2]}.${m2.groupValues[1]}"
    return null
}
