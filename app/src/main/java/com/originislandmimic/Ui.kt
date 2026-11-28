package com.originislandmimic

import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

val Accents = listOf(
    Color(0xFF5EE7FF), Color(0xFFB388FF), Color(0xFFFF7AC8), Color(0xFF7CFFB2), Color(0xFFFFB066)
)

val LocalPl = compositionLocalOf { true }

@Composable
fun tr(pl: String, en: String): String = if (LocalPl.current) pl else en

// ---------------------------------------------------------------- helpers

@Composable
fun GText(
    text: String,
    size: Int = 14,
    weight: FontWeight = FontWeight.Normal,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        color = Color.White.copy(alpha = alpha),
        fontSize = size.sp,
        fontWeight = weight,
        modifier = modifier,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun Modifier.popIn(delayMs: Int, on: Boolean): Modifier {
    var go by remember { mutableStateOf(!on) }
    LaunchedEffect(Unit) {
        if (on) {
            delay(delayMs.toLong())
            go = true
        }
    }
    val a by animateFloatAsState(
        if (go) 1f else 0f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "pop"
    )
    return this.graphicsLayer {
        alpha = a.coerceIn(0f, 1f)
        translationY = (1f - a) * 90f
        val sc = 0.94f + 0.06f * a
        scaleX = sc
        scaleY = sc
    }
}

fun Modifier.bouncy(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (pressed) 0.90f else 1f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounce"
    )
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = src, indication = null, onClick = onClick)
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(0.17f), Color.White.copy(0.05f))))
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(0.6f), Color.White.copy(0.05f), Color.White.copy(0.28f))
                ),
                shape
            )
            .padding(18.dp),
        content = content
    )
}

@Composable
fun GlassButton(text: String, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .bouncy(onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(accent.copy(0.55f), accent.copy(0.22f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(0.7f), Color.White.copy(0.1f))),
                shape
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        GText(text, 14, FontWeight.SemiBold)
    }
}

@Composable
fun GlassSwitch(checked: Boolean, accent: Color, onChange: (Boolean) -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val thumbW by animateDpAsState(
        if (pressed) 36.dp else 26.dp,
        spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "thumbW"
    )
    val trackW: Dp = 58.dp
    val x by animateDpAsState(
        if (checked) trackW - thumbW - 4.dp else 4.dp,
        spring(0.5f, Spring.StiffnessMedium),
        label = "thumbX"
    )
    val track by animateColorAsState(
        if (checked) accent.copy(0.75f) else Color.White.copy(0.18f), label = "track"
    )
    Box(
        Modifier
            .size(trackW, 32.dp)
            .clip(CircleShape)
            .background(track)
            .border(1.dp, Color.White.copy(0.35f), CircleShape)
            .clickable(interactionSource = src, indication = null) { onChange(!checked) }
    ) {
        Box(
            Modifier
                .offset(x, 3.dp)
                .size(thumbW, 26.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFDDE6FF))))
        )
    }
}

@Composable
fun SettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            GText(title, 16, FontWeight.SemiBold)
            GText(subtitle, 12, alpha = 0.65f)
        }
        GlassSwitch(checked, accent, onChange)
    }
}

@Composable
fun Equalizer(playing: Boolean, color: Color) {
    val t = rememberInfiniteTransition(label = "eq")
    Row(
        Modifier.height(26.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(500, 680, 430, 600).forEach { d ->
            val h by t.animateFloat(
                0.2f, 1f,
                infiniteRepeatable(tween(d, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "bar"
            )
            Box(
                Modifier
                    .width(5.dp)
                    .fillMaxHeight(if (playing) h else 0.18f)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun Blobs(accent: Color, animate: Boolean, blurDp: Float) {
    val t = rememberInfiniteTransition(label = "blobs")
    val p = t.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Reverse),
        label = "p"
    )
    Canvas(Modifier.fillMaxSize().blur(blurDp.dp)) {
        val ph = if (animate) p.value else 0.3f
        val w = size.width
        val h = size.height
        drawCircle(accent.copy(alpha = 0.55f), w * 0.5f, Offset(w * (0.2f + 0.5f * ph), h * (0.18f + 0.1f * ph)))
        drawCircle(Color(0xFF7A5CFF).copy(alpha = 0.45f), w * 0.55f, Offset(w * (0.9f - 0.5f * ph), h * (0.5f + 0.1f * ph)))
        drawCircle(Color(0xFFFF5CA8).copy(alpha = 0.35f), w * 0.45f, Offset(w * (0.3f + 0.3f * ph), h * (0.9f - 0.2f * ph)))
    }
}

@Composable
fun StepRow(done: Boolean, title: String, hint: String, btn: String, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (done) accent.copy(0.85f) else Color.White.copy(0.12f))
                .border(1.dp, Color.White.copy(0.4f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (done) GText("✓", 14, FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            GText(title, 15, FontWeight.SemiBold)
            GText(hint, 12, alpha = 0.62f)
        }
        if (!done) GlassButton(btn, accent, onClick = onClick)
    }
}

fun openIntent(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

// ---------------------------------------------------------------- main screen

@Composable
fun MimicApp(hasAccess: Boolean, hasNotif: Boolean, onRequestNotif: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    var enabled by remember { mutableStateOf(prefs.enabled) }
    var mirrorPos by remember { mutableStateOf(prefs.mirrorPosition) }
    var mirrorArt by remember { mutableStateOf(prefs.mirrorArtwork) }
    var keepPause by remember { mutableStateOf(prefs.keepAfterPause) }
    var keepalive by remember { mutableStateOf(prefs.keepalive) }
    var anim by remember { mutableStateOf(prefs.animations) }
    var accentIdx by remember { mutableIntStateOf(prefs.accent.coerceIn(0, Accents.size - 1)) }
    var blur by remember { mutableFloatStateOf(prefs.blur) }
    var lang by remember { mutableIntStateOf(prefs.lang) }

    val accent = Accents[accentIdx]
    val now by MimicState.now.collectAsState()
    val connected by MimicState.connected.collectAsState()
    val touch: () -> Unit = { MimicListenerService.instance?.onSettingsChanged() }

    CompositionLocalProvider(LocalPl provides (lang == 0)) {
        MaterialTheme(colorScheme = darkColorScheme(primary = accent)) {
            Box(Modifier.fillMaxSize().background(Color(0xFF070A14))) {
                Blobs(accent, anim, blur)

                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ---- header
                    Column(Modifier.popIn(0, anim).padding(top = 8.dp, start = 4.dp)) {
                        Text(
                            "Origin Island",
                            style = TextStyle(
                                brush = Brush.linearGradient(listOf(Color.White, accent)),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        GText("M I M I C", 13, FontWeight.SemiBold, 0.6f)
                    }

                    // ---- status
                    GlassCard(Modifier.popIn(80, anim)) {
                        val pulse = rememberInfiniteTransition(label = "pulse")
                        val ps by pulse.animateFloat(
                            0.7f, 1.3f,
                            infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                            label = "ps"
                        )
                        val ok = hasAccess && connected
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .graphicsLayer { scaleX = if (anim) ps else 1f; scaleY = if (anim) ps else 1f }
                                    .clip(CircleShape)
                                    .background(if (ok) Color(0xFF7CFFB2) else Color(0xFFFFB066))
                            )
                            Spacer(Modifier.width(12.dp))
                            val status = when {
                                !hasAccess -> tr("Brak dostępu do powiadomień", "Notification access missing")
                                !connected -> tr("Czekam na usługę…", "Waiting for service…")
                                now != null -> tr("Wyspa aktywna", "Island active") + " • " + (now?.sourceLabel ?: "")
                                else -> tr("Gotowe – włącz muzykę", "Ready – play some music")
                            }
                            GText(status, 16, FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(6.dp))
                        GText(
                            tr("Podszywam się pod: ", "Posing as: ") + ctx.packageName,
                            12, alpha = 0.6f
                        )
                    }

                    // ---- now playing
                    GlassCard(Modifier.popIn(160, anim)) {
                        GText(tr("Teraz odtwarzane", "Now playing"), 12, FontWeight.SemiBold, 0.6f)
                        Spacer(Modifier.height(10.dp))
                        Crossfade(
                            targetState = now?.let { it.title + "|" + it.artist },
                            animationSpec = tween(450),
                            label = "np"
                        ) { key ->
                            val n = now
                            if (key == null || n == null) {
                                GText(
                                    tr("Nic nie gra. Włącz piosenkę w Spotify, YouTube Music itd.",
                                        "Nothing playing. Start a song in Spotify, YouTube Music, etc."),
                                    14, alpha = 0.75f
                                )
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val art = n.art
                                    if (art != null) {
                                        Image(
                                            bitmap = art.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(22.dp))
                                        )
                                    } else {
                                        Box(
                                            Modifier
                                                .size(84.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .background(Brush.linearGradient(listOf(accent.copy(0.7f), Color(0xFF7A5CFF)))),
                                            contentAlignment = Alignment.Center
                                        ) { GText("♪", 34, FontWeight.Bold) }
                                    }
                                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                                        GText(n.title, 18, FontWeight.Bold)
                                        GText(n.artist, 14, alpha = 0.75f)
                                        GText(n.sourceLabel, 12, alpha = 0.5f)
                                    }
                                    Equalizer(n.playing, accent)
                                }
                            }
                        }
                    }

                    // ---- setup
                    GlassCard(Modifier.popIn(240, anim)) {
                        GText(tr("Konfiguracja", "Setup"), 20, FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        StepRow(
                            hasAccess,
                            tr("Dostęp do powiadomień", "Notification access"),
                            tr("Wymagany do podsłuchu odtwarzaczy. Jeśli przełącznik jest szary: Informacje o aplikacji → ⋮ → Zezwól na ustawienia z ograniczeniami.",
                                "Needed to see other players. If the switch is greyed out: App info → ⋮ → Allow restricted settings."),
                            tr("Otwórz", "Open"), accent
                        ) {
                            openIntent(ctx, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                        StepRow(
                            hasNotif,
                            tr("Pokazywanie powiadomień", "Post notifications"),
                            tr("Wyspa korzysta z powiadomienia multimedialnego.", "The island uses a media notification."),
                            tr("Zezwól", "Allow"), accent, onRequestNotif
                        )
                        StepRow(
                            false,
                            tr("Bateria bez ograniczeń", "Unrestricted battery"),
                            tr("Ustaw „Bez ograniczeń” i zezwól na autostart, żeby system nie zabijał usługi.",
                                "Set to “Unrestricted” and allow autostart so the service isn't killed."),
                            tr("Otwórz", "Open"), accent
                        ) {
                            openIntent(ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                        Spacer(Modifier.height(6.dp))
                        GText(
                            tr("Origin Island musi mieć włączoną obsługę dla aplikacji z nazwą pakietu powyżej (Ustawienia → Wyspa / Origin Island).",
                                "Origin Island must have support enabled for the package above (Settings → Island / Origin Island)."),
                            12, alpha = 0.6f
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton(tr("Wyślij test wyspy", "Send island test"), accent) {
                                IslandPublisher.publish(
                                    ctx,
                                    Track(
                                        "Origin Island Mimic", "Test", "", null,
                                        180_000L, PlaybackState.STATE_PLAYING, 30_000L, 1f,
                                        SystemClock.elapsedRealtime()
                                    )
                                )
                                Handler(Looper.getMainLooper()).postDelayed({
                                    if (MimicState.now.value == null) IslandPublisher.clear(ctx)
                                }, 20_000)
                            }
                            GlassButton(tr("Wyczyść", "Clear"), Color(0xFF8899AA)) {
                                if (MimicState.now.value == null) IslandPublisher.clear(ctx)
                            }
                        }
                    }

                    // ---- settings
                    GlassCard(Modifier.popIn(320, anim)) {
                        GText(tr("Ustawienia", "Settings"), 20, FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        SettingRow(
                            tr("Mimic włączony", "Mimic enabled"),
                            tr("Odbijaj odtwarzanie do wyspy", "Mirror playback to the island"),
                            enabled, accent
                        ) { enabled = it; prefs.enabled = it; touch() }
                        SettingRow(
                            tr("Pasek postępu", "Progress bar"),
                            tr("Przekazuj pozycję w utworze", "Pass the track position"),
                            mirrorPos, accent
                        ) { mirrorPos = it; prefs.mirrorPosition = it; touch() }
                        SettingRow(
                            tr("Okładka", "Artwork"),
                            tr("Przekazuj okładkę albumu", "Pass the album art"),
                            mirrorArt, accent
                        ) { mirrorArt = it; prefs.mirrorArtwork = it; touch() }
                        SettingRow(
                            tr("Pokaż po pauzie", "Keep after pause"),
                            tr("Wyspa zostaje, gdy muzyka jest wstrzymana", "Island stays while music is paused"),
                            keepPause, accent
                        ) { keepPause = it; prefs.keepAfterPause = it; touch() }
                        SettingRow(
                            tr("Cicha ścieżka audio", "Silent audio track"),
                            tr("Jeśli wyspa się nie pokazuje: system uzna, że „Apple Music” faktycznie gra. Zużywa trochę baterii.",
                                "If the island doesn't show: makes the system think the app is really playing. Uses some battery."),
                            keepalive, accent
                        ) { keepalive = it; prefs.keepalive = it; touch() }
                        SettingRow(
                            tr("Animacje", "Animations"),
                            tr("Ruchome tło i sprężyste efekty", "Moving background and bouncy effects"),
                            anim, accent
                        ) { anim = it; prefs.animations = it }

                        Spacer(Modifier.height(8.dp))
                        GText(tr("Rozmycie tła", "Background blur"), 14, FontWeight.SemiBold)
                        Slider(
                            value = blur,
                            onValueChange = { blur = it },
                            onValueChangeFinished = { prefs.blur = blur },
                            valueRange = 0f..80f,
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(0.2f)
                            )
                        )

                        Spacer(Modifier.height(4.dp))
                        GText(tr("Kolor akcentu", "Accent colour"), 14, FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Accents.forEachIndexed { i, c ->
                                val sel = i == accentIdx
                                val sc by animateFloatAsState(
                                    if (sel) 1.2f else 1f,
                                    spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium),
                                    label = "chip"
                                )
                                Box(
                                    Modifier
                                        .graphicsLayer { scaleX = sc; scaleY = sc }
                                        .size(36.dp)
                                        .bouncy { accentIdx = i; prefs.accent = i }
                                        .clip(CircleShape)
                                        .background(Brush.verticalGradient(listOf(c, c.copy(0.5f))))
                                        .border(
                                            if (sel) 2.dp else 1.dp,
                                            Color.White.copy(if (sel) 0.95f else 0.35f),
                                            CircleShape
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        GText(tr("Język", "Language"), 14, FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlassButton("Polski", if (lang == 0) accent else Color(0xFF8899AA)) {
                                lang = 0; prefs.lang = 0; touch()
                            }
                            GlassButton("English", if (lang == 1) accent else Color(0xFF8899AA)) {
                                lang = 1; prefs.lang = 1; touch()
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
