package com.example.gestionbudget.ui.auth

import com.example.gestionbudget.ui.components.autoMirror
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.CloudOff
import com.composables.icons.lucide.Droplet
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Gamepad2
import com.composables.icons.lucide.Headphones
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mail
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Shirt
import com.example.gestionbudget.R
import com.example.gestionbudget.data.DemoPersona
import com.example.gestionbudget.BuildConfig
import com.example.gestionbudget.data.accounts.SavedAccount
import com.example.gestionbudget.ui.account.SavedAccountsCard
import com.example.gestionbudget.ui.components.GlassCard
import com.example.gestionbudget.ui.components.GlassIconButton
import com.example.gestionbudget.ui.components.PrimaryButton
import com.example.gestionbudget.ui.components.SectionLabel
import com.example.gestionbudget.ui.components.SegmentedSelector
import com.example.gestionbudget.ui.theme.AppTheme
import com.example.gestionbudget.ui.theme.Blush
import com.example.gestionbudget.ui.theme.Clay
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * The front door: sign in, create an account, or step into a demo person.
 *
 * Shown on first launch (with "Skip for now") and from Settings when signed out (with a back arrow).
 * The screen only REPORTS what the user wants; the ViewModel does the real work and
 * calls onDone(true/false) so we can stop the spinner or shake the form.
 */
@Composable
fun AuthScreen(
    configured: Boolean,
    onAuthenticate: (email: String, password: String, createAccount: Boolean, onDone: (Boolean) -> Unit) -> Unit,
    onDemo: (persona: DemoPersona, onDone: (Boolean) -> Unit) -> Unit,
    onSkip: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    savedAccounts: List<SavedAccount> = emptyList(),
    activeAccountKey: String? = null,
    switchingTo: String? = null,
    onSwitchAccount: (SavedAccount) -> Unit = {},
) {
    // Everything starts hidden, then rises into place one block after another (a "stagger").
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 40.dp),
    ) {
        TopRow(onBack = onBack, onSkip = onSkip, modifier = Modifier.rise(visible, 0))
        Spacer(Modifier.height(8.dp))
        Hero(modifier = Modifier.rise(visible, 1))
        Spacer(Modifier.height(28.dp))
        // Accounts this phone remembers: one tap, no password.
        if (savedAccounts.isNotEmpty()) {
            SavedAccountsCard(
                accounts = savedAccounts,
                activeKey = activeAccountKey,
                switchingTo = switchingTo,
                onSwitch = onSwitchAccount,
                title = stringResource(R.string.continue_as),
                modifier = Modifier.rise(visible, 2)
            )
            Spacer(Modifier.height(20.dp))
        }
        CredentialsPanel(configured, onAuthenticate, modifier = Modifier.rise(visible, 2))
        Spacer(Modifier.height(28.dp))
        // Demo people are for development and showing the app, not for real users:
        // they only appear in debug builds (the ones Android Studio installs), never in a release.
        if (BuildConfig.DEBUG) DemoSection(onDemo, modifier = Modifier.rise(visible, 3))
        Spacer(Modifier.height(24.dp))
        PrivacyNote(modifier = Modifier.rise(visible, 4))
    }
}

/**
 * Fades a block in while it slides up 40dp. Each block waits [index] x 90ms longer than the
 * previous one, which is what makes the screen feel "assembled" instead of just appearing.
 */
@Composable
private fun Modifier.rise(visible: Boolean, index: Int): Modifier {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(700, delayMillis = 90 * index, easing = FastOutSlowInEasing),
        label = "rise$index"
    )
    return graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 40.dp.toPx()
    }
}

// ---------------------------------------------------------------------------------------------
// Top row
// ---------------------------------------------------------------------------------------------

@Composable
private fun TopRow(onBack: (() -> Unit)?, onSkip: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier = modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) GlassIconButton(Lucide.ChevronLeft, stringResource(R.string.back), onBack)
        Spacer(Modifier.weight(1f))
        if (onSkip != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.glassFillTop)
                    .border(1.dp, colors.glassStrokeBottom.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.skip_for_now), style = MaterialTheme.typography.bodySmall, color = colors.text)
                Spacer(Modifier.width(6.dp))
                Icon(Lucide.ArrowRight, contentDescription = null, tint = colors.text, modifier = Modifier.size(14.dp).autoMirror(Lucide.ArrowRight))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hero: the orbit mark, the wordmark and a rotating tagline
// ---------------------------------------------------------------------------------------------

@Composable
private fun Hero(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Just the logo: the flapping money, nothing drawn around it.
        FlyingMoney(modifier = Modifier.size(170.dp))
        Spacer(Modifier.height(6.dp))
        // The Wingit wordmark: a lilac "i" whose dot is a pixel coin. It's an image (not text) so the
        // coin keeps its exact pixels; one version per theme so it always has enough contrast.
        Image(
            bitmap = ImageBitmap.imageResource(if (colors.isDark) R.drawable.wordmark_on_dark else R.drawable.wordmark_on_light),
            contentDescription = "Wingit",
            filterQuality = FilterQuality.High, // smooth letters when the image is scaled down
            modifier = Modifier.height(64.dp)
        )
        Spacer(Modifier.height(8.dp))
        RotatingTagline()
    }
}

/** The GIF's frames, in order. Each one is a normal PNG in res/drawable-nodpi. */
private val moneyFrames = listOf(
    R.drawable.logo_money_0, R.drawable.logo_money_1, R.drawable.logo_money_2, R.drawable.logo_money_3,
    R.drawable.logo_money_4, R.drawable.logo_money_5, R.drawable.logo_money_6,
)

/**
 * Frame-by-frame animation, the oldest trick in animation (it's how GIFs and cartoons work).
 *  - All frames are loaded once (remember), so switching frames costs nothing.
 *  - A coroutine bumps the frame number every 60 ms, forever; Compose redraws the new frame.
 *  - FilterQuality.None keeps pixel art SHARP when scaled up (the default would blur it).
 */
@Composable
private fun FlyingMoney(modifier: Modifier = Modifier) {
    val frames = moneyFrames.map { ImageBitmap.imageResource(it) }
    var frame by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60)
            frame = (frame + 1) % frames.size
        }
    }
    Image(
        bitmap = frames[frame],
        contentDescription = stringResource(R.string.logo_description),
        filterQuality = FilterQuality.None,
        modifier = modifier
    )
}

@Composable
private fun RotatingTagline() {
    val colors = AppTheme.colors
    val lines = listOf(
        stringResource(R.string.tagline_1), stringResource(R.string.tagline_2), stringResource(R.string.tagline_3)
    )
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2800)
            index = (index + 1) % lines.size
        }
    }
    // The old line slides up and out while the new one slides up from below.
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            (slideInVertically(tween(450)) { it } + fadeIn(tween(450))) togetherWith
                (slideOutVertically(tween(350)) { -it } + fadeOut(tween(250)))
        },
        label = "tagline"
    ) { i ->
        Text(lines[i], style = MaterialTheme.typography.bodyLarge, color = colors.textMuted, textAlign = TextAlign.Center)
    }
}

// ---------------------------------------------------------------------------------------------
// Email + password
// ---------------------------------------------------------------------------------------------

@Composable
private fun CredentialsPanel(
    configured: Boolean,
    onAuthenticate: (String, String, Boolean, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    var createAccount by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") } // never saved, on purpose
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    val emailOk = email.trim().let { it.contains('@') && it.substringAfter('@').contains('.') }
    val passwordOk = password.length >= 6
    val canSubmit = configured && emailOk && passwordOk && !loading

    // Animatable = a value we drive by hand from a coroutine. Used for the "wrong password" shake.
    val shake = remember { Animatable(0f) }

    fun submit() {
        if (!canSubmit) return
        loading = true
        focusManager.clearFocus()
        onAuthenticate(email, password, createAccount) { ok ->
            loading = false
            if (!ok) scope.launch {
                for (x in listOf(16f, -14f, 10f, -6f, 3f, 0f)) shake.animateTo(x, tween(45))
            }
        }
    }

    Column(modifier = modifier.graphicsLayer { translationX = shake.value * density }) {
        SegmentedSelector(
            options = listOf(false, true),
            selected = createAccount,
            label = { stringResource(if (it) R.string.create_account else R.string.sign_in) },
            onSelect = { createAccount = it },
        )
        Spacer(Modifier.height(14.dp))
        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
            AnimatedContent(
                targetState = createAccount,
                transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(150)) },
                label = "title"
            ) { creating ->
                Column {
                    Text(
                        stringResource(if (creating) R.string.start_fresh else R.string.welcome_back),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.text
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(if (creating) R.string.create_sub else R.string.welcome_back_sub),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
            }

            if (!configured) {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.rose.copy(alpha = 0.12f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Lucide.CloudOff, contentDescription = null, tint = colors.rose, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.auth_cloud_off),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.text
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            AuthField(
                label = "Email",
                value = email,
                onValueChange = { email = it },
                icon = Lucide.Mail,
                placeholder = "you@example.com",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
            )
            Spacer(Modifier.height(14.dp))
            AuthField(
                label = "Password",
                value = password,
                onValueChange = { password = it },
                icon = Lucide.Lock,
                placeholder = stringResource(if (createAccount) R.string.password_hint_new else R.string.password_hint),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailing = {
                    Icon(
                        if (showPassword) Lucide.EyeOff else Lucide.Eye,
                        contentDescription = stringResource(if (showPassword) R.string.hide_password else R.string.show_password),
                        tint = colors.textMuted,
                        modifier = Modifier.size(20.dp).clickable { showPassword = !showPassword }
                    )
                }
            )

            // Strength meter only matters when choosing a NEW password.
            AnimatedVisibility(
                visible = createAccount && password.isNotEmpty(),
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                StrengthMeter(password, modifier = Modifier.padding(top = 12.dp))
            }

            Spacer(Modifier.height(22.dp))
            PrimaryButton(
                text = when {
                    !configured -> stringResource(R.string.cloud_off_short)
                    loading -> stringResource(R.string.one_sec)
                    createAccount -> stringResource(R.string.create_account)
                    else -> stringResource(R.string.sign_in)
                },
                enabled = canSubmit,
                trailingIcon = if (configured && !loading) Lucide.ArrowRight else null,
                modifier = Modifier.fillMaxWidth(),
                onClick = { submit() }
            )
        }
    }
}

/**
 * Our own text field. The border and icon turn lilac when focused, and a soft glow appears
 * around the field (drawn with drawBehind, slightly bigger than the field itself).
 */
@Composable
private fun AuthField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    icon: ImageVector,
    placeholder: String,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = AppTheme.colors
    var focused by remember { mutableStateOf(false) }
    val border by animateColorAsState(
        if (focused) colors.lavender else colors.glassStrokeBottom.copy(alpha = 0.45f), tween(250), label = "fieldBorder"
    )
    val accent by animateColorAsState(if (focused) colors.lavender else colors.textMuted, tween(250), label = "fieldAccent")
    val glow by animateFloatAsState(if (focused) 1f else 0f, tween(300), label = "fieldGlow")
    val shape = RoundedCornerShape(16.dp)

    Column {
        SectionLabel(label, color = accent)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (glow > 0f) {
                        val spread = 4.dp.toPx()
                        drawRoundRect(
                            color = colors.lavender.copy(alpha = 0.22f * glow),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2, size.height + spread * 2),
                            cornerRadius = CornerRadius(20.dp.toPx())
                        )
                    }
                }
                .clip(shape)
                .background(colors.glassFillTop)
                .border(1.dp, border, shape)
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = colors.textMuted.copy(alpha = 0.6f))
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    visualTransformation = visualTransformation,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text),
                    cursorBrush = SolidColor(colors.lavender),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
    }
}

/** 0 to 4 points: long enough, has a digit, mixes upper/lower case, has a symbol. */
private fun passwordScore(password: String): Int {
    if (password.length < 6) return 0
    var score = 1
    if (password.length >= 10) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return score.coerceAtMost(4)
}

@Composable
private fun StrengthMeter(password: String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val score = passwordScore(password)
    val (label, tint) = when (score) {
        0 -> stringResource(R.string.pw_too_short) to colors.rose
        1 -> stringResource(R.string.pw_weak) to colors.rose
        2 -> stringResource(R.string.pw_okay) to Clay
        3 -> stringResource(R.string.pw_good) to colors.lavender
        else -> stringResource(R.string.pw_strong) to colors.sage
    }
    val animatedTint by animateColorAsState(tint, tween(300), label = "strengthTint")

    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until 4) {
                // Each segment fills with its own little delay, so the bar "charges" left to right.
                val fill by animateFloatAsState(
                    if (i < score) 1f else 0f, tween(300, delayMillis = 60 * i), label = "segment$i"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.track)
                        .drawBehind { drawRect(animatedTint, size = Size(size.width * fill, size.height)) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = animatedTint)
    }
}

// ---------------------------------------------------------------------------------------------
// Demo people
// ---------------------------------------------------------------------------------------------

/** How each demo person looks on their card. Kept in the UI, the data class stays pure. */
private data class PersonaLook(val gradient: List<Color>, val icons: List<ImageVector>, val traits: String)

@Composable
private fun DemoPersona.look(): PersonaLook {
    val colors = AppTheme.colors
    return when (this) {
        DemoPersona.AMAL -> PersonaLook(listOf(colors.lavender, Blush), listOf(Lucide.Headphones, Lucide.Gamepad2), stringResource(R.string.amal_traits))
        DemoPersona.WIEM -> PersonaLook(listOf(Clay, colors.rose), listOf(Lucide.Droplet, Lucide.Shirt), stringResource(R.string.wiem_traits))
    }
}

@Composable
private fun DemoSection(onDemo: (DemoPersona, (Boolean) -> Unit) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    var loading by remember { mutableStateOf<DemoPersona?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        // A label between two hairlines.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(1.dp).background(colors.glassStrokeBottom.copy(alpha = 0.6f)))
            SectionLabel(stringResource(R.string.or_demo), modifier = Modifier.padding(horizontal = 12.dp))
            Box(Modifier.weight(1f).height(1.dp).background(colors.glassStrokeBottom.copy(alpha = 0.6f)))
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DemoPersona.entries.forEach { persona ->
                PersonaCard(
                    persona = persona,
                    loading = loading == persona,
                    enabled = loading == null,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        loading = persona
                        onDemo(persona) { loading = null }
                    }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.demo_replaces),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PersonaCard(
    persona: DemoPersona,
    loading: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    val look = persona.look()
    val dim by animateFloatAsState(if (enabled || loading) 1f else 0.45f, tween(250), label = "dim")

    GlassCard(
        modifier = modifier.graphicsLayer { alpha = dim },
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
        onClick = if (enabled) onClick else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Monogram(persona.displayName.first().toString(), look.gradient, loading)
            Spacer(Modifier.weight(1f))
            look.icons.forEach {
                Icon(it, contentDescription = null, tint = look.gradient.first(), modifier = Modifier.padding(start = 6.dp).size(16.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(persona.displayName, style = MaterialTheme.typography.titleMedium, color = colors.text)
        Spacer(Modifier.height(2.dp))
        Text(
            stringResource(persona.role),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
        Spacer(Modifier.height(10.dp))
        Text(look.traits, style = MaterialTheme.typography.labelSmall.copy(letterSpacing = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 0.sp else 0.5.sp), color = look.gradient.first())
    }
}

/** A gradient circle with the initial. While loading, a bright arc chases around it. */
@Composable
private fun Monogram(initial: String, gradient: List<Color>, loading: Boolean) {
    val colors = AppTheme.colors
    val sweep by rememberInfiniteTransition(label = "monogram").animateFloat(
        0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "sweep"
    )
    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(gradient)),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black), color = colors.onAccent)
        }
        if (loading) {
            Canvas(Modifier.size(48.dp)) {
                drawArc(
                    color = gradient.first(),
                    startAngle = sweep,
                    sweepAngle = 100f,
                    useCenter = false,
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Footer
// ---------------------------------------------------------------------------------------------

@Composable
private fun PrivacyNote(modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Lucide.ShieldCheck, contentDescription = null, tint = colors.sage, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted
        )
    }
}
