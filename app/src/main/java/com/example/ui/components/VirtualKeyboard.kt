package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.prefs.KeyboardInputMode
import com.example.data.local.prefs.LanguageLayout
import com.example.domain.curriculum.CurriculumValidator
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CoralError
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KeyboardThemeStyle
import com.example.ui.theme.resolveKeyboardPalette

private enum class KeyboardLayer {
    LETTERS,
    SYMBOLS_PRIMARY,
    SYMBOLS_EXTENDED
}

private enum class ShiftState {
    OFF,
    ONE_SHOT,
    CAPS_LOCK
}

fun nextKeyboardInputMode(current: KeyboardInputMode): KeyboardInputMode = when (current) {
    KeyboardInputMode.VIRTUAL -> KeyboardInputMode.NATIVE
    KeyboardInputMode.NATIVE -> KeyboardInputMode.EXTERNAL
    KeyboardInputMode.EXTERNAL -> KeyboardInputMode.VIRTUAL
}

@Composable
fun rememberIsHardwareKeyboardConnected(): Boolean {
    val config = LocalConfiguration.current
    return config.keyboard != Configuration.KEYBOARD_NOKEYS &&
        config.hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO
}

@Composable
fun VirtualKeyboard(
    nextExpectedChar: Char?,
    keyboardTheme: KeyboardThemeStyle,
    appThemeMode: AppThemeMode,
    hintsEnabled: Boolean,
    languageLayout: LanguageLayout,
    onCharTyped: (Char) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
    isCompactHeight: Boolean = false,
    lastPressedChar: Char? = null,
    lastPressedCorrect: Boolean? = null
) {
    val isDark = when (appThemeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = resolveKeyboardPalette(keyboardTheme, isDark)
    val keyHeight = if (isCompactHeight) 35.dp else 46.dp
    val rowSpacing = if (isCompactHeight) 4.dp else 6.dp

    var layer by remember { mutableStateOf(KeyboardLayer.LETTERS) }
    var shiftState by remember { mutableStateOf(ShiftState.OFF) }

    val letterRow1 = remember { listOf('q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p') }
    val letterRow2 = remember { listOf('a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l', ';') }
    val letterRow3 = remember { listOf('z', 'x', 'c', 'v', 'b', 'n', 'm') }

    val symRow1 = remember { listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0') }
    val symRow2Primary = remember(languageLayout) {
        if (languageLayout == LanguageLayout.UK_QWERTY) {
            listOf('-', '/', ':', ';', '(', ')', '£', '&', '"', '@')
        } else {
            listOf('-', '/', ':', ';', '(', ')', '$', '&', '@', '"')
        }
    }
    val symRow3Primary = remember { listOf('_', '?', '!', '\'', '#', '%', '*') }
    val symRow2Extended = remember { listOf('[', ']', '{', '}', '<', '>', '+', '=', '\\', '|') }
    val symRow3Extended = remember { listOf('~', '^', '`', '?', '!', '\'', '$') }

    val allLetterLayerChars = remember {
        (letterRow1 + letterRow2 + letterRow3 + listOf(',', '.', ' ', '\n')).toSet()
    }
    val allPrimarySymChars = remember(languageLayout) {
        (symRow1 + symRow2Primary + symRow3Primary + listOf(',', '.', ' ', '\n')).toSet()
    }

    val isShifted = shiftState != ShiftState.OFF
    val targetLower = nextExpectedChar?.lowercaseChar()
    val targetNeedsShift = nextExpectedChar != null &&
        nextExpectedChar.isLetter() &&
        nextExpectedChar.isUpperCase()

    val targetNeedsSymbolLayer = nextExpectedChar != null &&
        nextExpectedChar != ' ' &&
        nextExpectedChar != '\n' &&
        targetLower !in allLetterLayerChars

    val targetNeedsExtendedSym = nextExpectedChar != null &&
        targetNeedsSymbolLayer &&
        nextExpectedChar !in allPrimarySymChars

    fun feedbackColorFor(ch: Char): Color? {
        if (lastPressedChar == null || lastPressedCorrect == null) return null
        return if (lastPressedChar.lowercaseChar() == ch.lowercaseChar()) {
            if (lastPressedCorrect) EmeraldCorrect else CoralError
        } else null
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("virtual_keyboard"),
        color = palette.boardBackground,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = if (isCompactHeight) 5.dp else 8.dp),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            when (layer) {
                KeyboardLayer.LETTERS -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        letterRow1.forEach { baseChar ->
                            val displayChar = if (isShifted) baseChar.uppercaseChar() else baseChar
                            val highlighted = nextExpectedChar != null &&
                                nextExpectedChar.lowercaseChar() == baseChar
                            CharKeyButton(
                                label = displayChar.toString(),
                                isHighlighted = highlighted,
                                flashColor = feedbackColorFor(baseChar),
                                fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar(baseChar).color else null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$baseChar"),
                                onClick = {
                                    onCharTyped(displayChar)
                                    if (shiftState == ShiftState.ONE_SHOT) {
                                        shiftState = ShiftState.OFF
                                    }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        letterRow2.forEach { baseChar ->
                            val displayChar = if (isShifted && baseChar.isLetter()) baseChar.uppercaseChar() else baseChar
                            val highlighted = nextExpectedChar != null &&
                                nextExpectedChar.lowercaseChar() == baseChar
                            CharKeyButton(
                                label = displayChar.toString(),
                                isHighlighted = highlighted,
                                flashColor = feedbackColorFor(baseChar),
                                fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar(baseChar).color else null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$baseChar"),
                                onClick = {
                                    onCharTyped(displayChar)
                                    if (shiftState == ShiftState.ONE_SHOT && baseChar.isLetter()) {
                                        shiftState = ShiftState.OFF
                                    }
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SpecialKeyButton(
                            isHighlighted = targetNeedsShift && !isShifted,
                            isActive = isShifted,
                            palette = palette,
                            keyHeight = keyHeight,
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("key_shift"),
                            onClick = {
                                shiftState = when (shiftState) {
                                    ShiftState.OFF -> ShiftState.ONE_SHOT
                                    ShiftState.ONE_SHOT -> ShiftState.CAPS_LOCK
                                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardCapslock,
                                contentDescription = "Shift",
                                tint = if (isShifted || (targetNeedsShift && !isShifted)) palette.highlightText else palette.keyText,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        letterRow3.forEach { baseChar ->
                            val displayChar = if (isShifted) baseChar.uppercaseChar() else baseChar
                            val highlighted = nextExpectedChar != null &&
                                nextExpectedChar.lowercaseChar() == baseChar
                            CharKeyButton(
                                label = displayChar.toString(),
                                isHighlighted = highlighted,
                                flashColor = feedbackColorFor(baseChar),
                                fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar(baseChar).color else null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$baseChar"),
                                onClick = {
                                    onCharTyped(displayChar)
                                    if (shiftState == ShiftState.ONE_SHOT) {
                                        shiftState = ShiftState.OFF
                                    }
                                }
                            )
                        }

                        SpecialKeyButton(
                            isHighlighted = false,
                            isActive = false,
                            palette = palette,
                            keyHeight = keyHeight,
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("key_backspace"),
                            onClick = onBackspace
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = palette.keyText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                KeyboardLayer.SYMBOLS_PRIMARY, KeyboardLayer.SYMBOLS_EXTENDED -> {
                    val row2 = if (layer == KeyboardLayer.SYMBOLS_PRIMARY) symRow2Primary else symRow2Extended
                    val row3 = if (layer == KeyboardLayer.SYMBOLS_PRIMARY) symRow3Primary else symRow3Extended

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        symRow1.forEach { ch ->
                            CharKeyButton(
                                label = ch.toString(),
                                isHighlighted = nextExpectedChar == ch,
                                flashColor = feedbackColorFor(ch),
                                fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar(ch).color else null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$ch"),
                                onClick = { onCharTyped(ch) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row2.forEach { ch ->
                            CharKeyButton(
                                label = ch.toString(),
                                isHighlighted = nextExpectedChar == ch,
                                flashColor = feedbackColorFor(ch),
                                fingerColor = null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$ch"),
                                onClick = { onCharTyped(ch) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val altHighlighted = (layer == KeyboardLayer.SYMBOLS_PRIMARY && targetNeedsExtendedSym) ||
                            (layer == KeyboardLayer.SYMBOLS_EXTENDED && !targetNeedsExtendedSym && targetNeedsSymbolLayer)
                        SpecialKeyButton(
                            isHighlighted = altHighlighted,
                            isActive = layer == KeyboardLayer.SYMBOLS_EXTENDED,
                            palette = palette,
                            keyHeight = keyHeight,
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("key_sym_more"),
                            onClick = {
                                layer = if (layer == KeyboardLayer.SYMBOLS_PRIMARY) {
                                    KeyboardLayer.SYMBOLS_EXTENDED
                                } else {
                                    KeyboardLayer.SYMBOLS_PRIMARY
                                }
                            }
                        ) {
                            Text(
                                text = if (layer == KeyboardLayer.SYMBOLS_PRIMARY) "{#=" else "123",
                                color = if (altHighlighted) palette.highlightText else palette.keyText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }

                        row3.forEach { ch ->
                            CharKeyButton(
                                label = ch.toString(),
                                isHighlighted = nextExpectedChar == ch,
                                flashColor = feedbackColorFor(ch),
                                fingerColor = null,
                                palette = palette,
                                keyHeight = keyHeight,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("key_$ch"),
                                onClick = { onCharTyped(ch) }
                            )
                        }

                        SpecialKeyButton(
                            isHighlighted = false,
                            isActive = false,
                            palette = palette,
                            keyHeight = keyHeight,
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("key_backspace_sym"),
                            onClick = onBackspace
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Backspace",
                                tint = palette.keyText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val switchLabel = if (layer == KeyboardLayer.LETTERS) "123" else "ABC"
                val highlightSwitch = (layer == KeyboardLayer.LETTERS && targetNeedsSymbolLayer) ||
                    (layer != KeyboardLayer.LETTERS && nextExpectedChar != null && nextExpectedChar.lowercaseChar() in allLetterLayerChars && nextExpectedChar != ' ' && nextExpectedChar != '\n')
                SpecialKeyButton(
                    isHighlighted = highlightSwitch,
                    isActive = layer != KeyboardLayer.LETTERS,
                    palette = palette,
                    keyHeight = keyHeight,
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("key_layer_switch"),
                    onClick = {
                        layer = if (layer == KeyboardLayer.LETTERS) {
                            KeyboardLayer.SYMBOLS_PRIMARY
                        } else {
                            KeyboardLayer.LETTERS
                        }
                    }
                ) {
                    Text(
                        text = switchLabel,
                        color = if (highlightSwitch || layer != KeyboardLayer.LETTERS) palette.highlightText else palette.keyText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }

                CharKeyButton(
                    label = ",",
                    isHighlighted = nextExpectedChar == ',',
                    flashColor = feedbackColorFor(','),
                    fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar(',').color else null,
                    palette = palette,
                    keyHeight = keyHeight,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("key_comma"),
                    onClick = { onCharTyped(',') }
                )

                val spaceHighlighted = nextExpectedChar == ' '
                val spaceFlash = feedbackColorFor(' ')
                Surface(
                    onClick = { onCharTyped(' ') },
                    modifier = Modifier
                        .weight(4.2f)
                        .height(keyHeight)
                        .testTag("key_space"),
                    shape = RoundedCornerShape(10.dp),
                    color = spaceFlash ?: if (spaceHighlighted) palette.highlightBackground else palette.keyBackground,
                    border = if (spaceHighlighted) BorderStroke(1.5.dp, palette.highlightBorder) else null,
                    shadowElevation = 1.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SpaceBar,
                                contentDescription = "Space",
                                tint = if (spaceHighlighted || spaceFlash != null) palette.highlightText else palette.keyText.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "space",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (spaceHighlighted || spaceFlash != null) palette.highlightText else palette.keyText.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                CharKeyButton(
                    label = ".",
                    isHighlighted = nextExpectedChar == '.',
                    flashColor = feedbackColorFor('.'),
                    fingerColor = if (hintsEnabled) CurriculumValidator.fingerForChar('.').color else null,
                    palette = palette,
                    keyHeight = keyHeight,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("key_period"),
                    onClick = { onCharTyped('.') }
                )

                val enterHighlighted = nextExpectedChar == '\n'
                SpecialKeyButton(
                    isHighlighted = enterHighlighted,
                    isActive = false,
                    palette = palette,
                    keyHeight = keyHeight,
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("key_enter"),
                    onClick = onEnter
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = if (enterHighlighted) palette.highlightText else palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CharKeyButton(
    label: String,
    isHighlighted: Boolean,
    flashColor: Color?,
    fingerColor: Color?,
    palette: com.example.ui.theme.KeyboardPalette,
    keyHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = flashColor ?: if (isHighlighted) palette.highlightBackground else palette.keyBackground
    val textColor = if (isHighlighted || flashColor != null) palette.highlightText else palette.keyText
    Surface(
        onClick = onClick,
        modifier = modifier.height(keyHeight),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = if (isHighlighted) BorderStroke(1.5.dp, palette.highlightBorder) else null,
        shadowElevation = if (isHighlighted) 3.dp else 1.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = if (keyHeight < 40.dp) 15.sp else 17.sp,
                color = textColor
            )
            if (fingerColor != null && !isHighlighted && flashColor == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(fingerColor.copy(alpha = 0.78f), RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun SpecialKeyButton(
    isHighlighted: Boolean,
    isActive: Boolean,
    palette: com.example.ui.theme.KeyboardPalette,
    keyHeight: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val bgColor = when {
        isHighlighted -> palette.highlightBackground
        isActive -> palette.highlightBackground.copy(alpha = 0.85f)
        else -> palette.specialKeyBackground
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(keyHeight),
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = if (isHighlighted) BorderStroke(1.5.dp, palette.highlightBorder) else null,
        shadowElevation = 1.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExternalKeyboardStatusBanner(
    nextExpectedChar: Char?,
    lastPressedChar: Char?,
    lastPressedCorrect: Boolean?,
    isHardwareConnected: Boolean,
    showVisualGuide: Boolean,
    onToggleVisualGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nextLabel = when (nextExpectedChar) {
        null -> "Done"
        ' ' -> "Space"
        '\n' -> "Enter"
        else -> nextExpectedChar.toString()
    }
    val fingerZone = nextExpectedChar?.let { CurriculumValidator.fingerForChar(it) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("external_keyboard_banner"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Usb,
                        contentDescription = "External keyboard active",
                        tint = EmeraldCorrect,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = if (isHardwareConnected) "External Keyboard Connected" else "External Keyboard Mode",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Esc: Pause · Ctrl+R / F5: Restart",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onToggleVisualGuide,
                    modifier = Modifier.testTag("toggle_external_guide_button")
                ) {
                    Icon(
                        imageVector = if (showVisualGuide) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        contentDescription = if (showVisualGuide) "Hide keyboard guide" else "Show keyboard guide"
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = buildString {
                            append("Next: [$nextLabel]")
                            if (nextExpectedChar != null && nextExpectedChar.isLetter() && nextExpectedChar.isUpperCase()) {
                                append(" (Shift)")
                            }
                            if (fingerZone != null) {
                                append(" · ${fingerZone.displayName}")
                            }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }

                if (lastPressedChar != null && lastPressedCorrect != null) {
                    val badgeColor = if (lastPressedCorrect) EmeraldCorrect else CoralError
                    val pressedLabel = if (lastPressedChar == ' ') "Space" else lastPressedChar.toString()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Typed: [$pressedLabel]",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Native IME keyboard input bridge so mobile users can also type with Android's system keyboard.
 */
@Composable
fun NativeKeyboardInputBar(
    onCharTyped: (Char) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val sentinel = "\u200B"
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(sentinel, TextRange(sentinel.length)))
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboardController?.show()
    }

    Surface(
        onClick = {
            focusRequester.requestFocus()
            keyboardController?.show()
        },
        modifier = modifier
            .fillMaxWidth()
            .testTag("native_keyboard_bar"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Keyboard,
                contentDescription = "System keyboard active",
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Native Mobile Keyboard Active",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Tap here anytime to focus & open your system keyboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            BasicTextField(
                value = fieldValue,
                onValueChange = { incoming ->
                    val text = incoming.text
                    when {
                        text.isEmpty() -> {
                            onBackspace()
                        }
                        text.length > sentinel.length -> {
                            val added = text.removePrefix(sentinel)
                            added.forEach { ch ->
                                if (ch == '\n') onEnter() else onCharTyped(ch)
                            }
                        }
                        text != sentinel -> {
                            text.filter { it != '\u200B' }.forEach { ch ->
                                if (ch == '\n') onEnter() else onCharTyped(ch)
                            }
                        }
                    }
                    fieldValue = TextFieldValue(sentinel, TextRange(sentinel.length))
                },
                modifier = Modifier
                    .size(1.dp)
                    .focusRequester(focusRequester),
                singleLine = false,
                cursorBrush = SolidColor(Color.Transparent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.None,
                    autoCorrectEnabled = false
                )
            )
        }
    }
}

/**
 * Handles physical/external keyboard events including typing, Backspace, Enter, Esc (Pause), and F5/Ctrl+R (Restart).
 */
fun handleHardwareKeyEvent(
    event: KeyEvent,
    onCharTyped: (Char) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onEscape: (() -> Unit)? = null,
    onQuickRestart: (() -> Unit)? = null,
    onHardwareKeyDetected: (() -> Unit)? = null
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.Escape && onEscape != null) {
        onHardwareKeyDetected?.invoke()
        onEscape()
        return true
    }
    if ((event.key == Key.F5 || (event.key == Key.R && event.isCtrlPressed)) && onQuickRestart != null) {
        onHardwareKeyDetected?.invoke()
        onQuickRestart()
        return true
    }
    return when (event.key) {
        Key.Backspace -> {
            onHardwareKeyDetected?.invoke()
            onBackspace()
            true
        }
        Key.Enter, Key.NumPadEnter -> {
            onHardwareKeyDetected?.invoke()
            onEnter()
            true
        }
        else -> {
            val unicode = event.nativeKeyEvent.unicodeChar
            if (unicode > 0 && !event.isCtrlPressed) {
                val ch = unicode.toChar()
                if (!ch.isISOControl()) {
                    onHardwareKeyDetected?.invoke()
                    onCharTyped(ch)
                    return true
                }
            }
            false
        }
    }
}
