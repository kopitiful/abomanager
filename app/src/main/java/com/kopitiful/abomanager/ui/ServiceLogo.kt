package com.kopitiful.abomanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest

private val SERVICE_DOMAINS = mapOf(
    "netflix"          to "netflix.com",
    "spotify"          to "spotify.com",
    "amazon prime"     to "amazon.de",
    "amazon music"     to "music.amazon.de",
    "prime video"      to "primevideo.com",
    "audible"          to "audible.de",
    "apple music"      to "apple.com",
    "apple tv"         to "apple.com",
    "apple one"        to "apple.com",
    "icloud"           to "icloud.com",
    "disney"           to "disneyplus.com",
    "youtube premium"  to "youtube.com",
    "youtube music"    to "music.youtube.com",
    "youtube"          to "youtube.com",
    "deezer"           to "deezer.com",
    "tidal"            to "tidal.com",
    "soundcloud"       to "soundcloud.com",
    "hbo"              to "hbomax.com",
    "paramount"        to "paramountplus.com",
    "crunchyroll"      to "crunchyroll.com",
    "dazn"             to "dazn.com",
    "sky"              to "sky.de",
    "magentatv"        to "telekom.de",
    "magenta"          to "telekom.de",
    "adobe"            to "adobe.com",
    "microsoft 365"    to "microsoft.com",
    "office 365"       to "microsoft.com",
    "microsoft"        to "microsoft.com",
    "google one"       to "one.google.com",
    "google"           to "google.com",
    "dropbox"          to "dropbox.com",
    "nordvpn"          to "nordvpn.com",
    "expressvpn"       to "expressvpn.com",
    "surfshark"        to "surfshark.com",
    "1password"        to "1password.com",
    "lastpass"         to "lastpass.com",
    "github"           to "github.com",
    "gitlab"           to "gitlab.com",
    "notion"           to "notion.so",
    "slack"            to "slack.com",
    "zoom"             to "zoom.us",
    "chatgpt"          to "openai.com",
    "openai"           to "openai.com",
    "claude"           to "anthropic.com",
    "fitx"             to "fitx.de",
    "mcfit"            to "mcfit.com",
    "holmes place"     to "holmesplace.com",
    "peloton"          to "onepeloton.com",
    "headspace"        to "headspace.com",
    "calm"             to "calm.com",
    "duolingo"         to "duolingo.com",
    "babbel"           to "babbel.com",
    "linkedin"         to "linkedin.com",
    "xing"             to "xing.com",
    "tinder"           to "tinder.com",
    "bumble"           to "bumble.com",
    "strava"           to "strava.com",
    "myfitnesspal"     to "myfitnesspal.com",
    "spiegel"          to "spiegel.de",
    "zeit"             to "zeit.de",
    "faz"              to "faz.net",
    "nzz"              to "nzz.ch",
    "canva"            to "canva.com",
    "figma"            to "figma.com",
    "grammarly"        to "grammarly.com",
    "evernote"         to "evernote.com",
    "todoist"          to "todoist.com",
    "protonmail"       to "proton.me",
    "protonvpn"        to "protonvpn.com",
    "hulu"             to "hulu.com",
    "peacock"          to "peacocktv.com",
)

private val AVATAR_COLORS = listOf(
    Color(0xFFE53935), Color(0xFF8E24AA), Color(0xFF1E88E5),
    Color(0xFF00ACC1), Color(0xFF43A047), Color(0xFFFB8C00),
    Color(0xFF6D4C41), Color(0xFF546E7A), Color(0xFF00897B),
    Color(0xFFD81B60),
)

fun domainFor(name: String): String? {
    val lower = name.lowercase().trim()
    // Längste Übereinstimmung zuerst (z.B. "amazon prime" vor "amazon")
    return SERVICE_DOMAINS.entries
        .filter { lower.contains(it.key) }
        .maxByOrNull { it.key.length }
        ?.value
}

@Composable
fun ServiceLogo(name: String, size: Dp = 44.dp) {
    val domain = domainFor(name)
    val shape = RoundedCornerShape(10.dp)
    var logoFailed by remember(domain) { mutableStateOf(false) }

    Box(modifier = Modifier.size(size).clip(shape)) {
        // Avatar immer als Basis
        InitialAvatar(name = name, size = size, shape = shape)

        // Logo drüberlegen wenn Domain bekannt und noch kein Fehler
        if (domain != null && !logoFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data("https://logo.clearbit.com/$domain")
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                onError = { logoFailed = true }
            )
        }
    }
}

@Composable
fun InitialAvatar(name: String, size: Dp = 44.dp, shape: RoundedCornerShape = RoundedCornerShape(10.dp)) {
    val color = AVATAR_COLORS[name.length % AVATAR_COLORS.size]
    val initial = name.firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier.size(size).clip(shape).background(color),
        contentAlignment = Alignment.Center
    ) {
        Text(initial, color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
    }
}
