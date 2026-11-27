package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralErrorDark
import com.example.ui.theme.CoralSurfaceDark
import com.example.ui.theme.CoralSurfaceLight
import com.example.ui.theme.EmeraldCorrect
import com.example.ui.theme.EmeraldCorrectDark
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun TypingPromptDisplay(
    targetText: String,
    typedText: String,
    modifier: Modifier = Modifier,
    minHeightDp: Int = 120,
    maxHeightDp: Int = 210
) {
    val isDark = isSystemInDarkTheme()
    val correctColor = if (isDark) EmeraldCorrectDark else EmeraldCorrect
    val errorColor = if (isDark) CoralErrorDark else CoralError
    val errorBg = if (isDark) CoralSurfaceDark.copy(alpha = 0.65f) else CoralSurfaceLight
    val cursorBg = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
    val cursorTextColor = MaterialTheme.colorScheme.primary
    val upcomingColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)

    val scrollState = rememberScrollState()
    LaunchedEffect(typedText.length) {
        if (targetText.isNotEmpty() && scrollState.maxValue > 0) {
            val ratio = (typedText.length.toFloat() / targetText.length.toFloat()).coerceIn(0f, 1f)
            val targetScroll = (scrollState.maxValue * ratio).toInt()
            scrollState.animateScrollTo(targetScroll)
        }
    }

    val annotated = remember(targetText, typedText, isDark, cursorTextColor) {
        buildAnnotatedString {
            for (i in targetText.indices) {
                val expectedChar = targetText[i]
                when {
                    i < typedText.length -> {
                        val actualChar = typedText[i]
                        if (actualChar == expectedChar) {
                            withStyle(SpanStyle(color = correctColor, fontWeight = FontWeight.Medium)) {
                                append(expectedChar)
                            }
                        } else {
                            val shown = if (expectedChar == ' ') '␣' else expectedChar
                            withStyle(
                                SpanStyle(
                                    color = errorColor,
                                    background = errorBg,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = TextDecoration.Underline
                                )
                            ) {
                                append(shown)
                            }
                        }
                    }
                    i == typedText.length -> {
                        val shown = if (expectedChar == ' ') '␣' else expectedChar
                        withStyle(
                            SpanStyle(
                                color = cursorTextColor,
                                background = cursorBg,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(shown)
                        }
                    }
                    else -> {
                        withStyle(SpanStyle(color = upcomingColor)) {
                            append(expectedChar)
                        }
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("typing_prompt_display"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeightDp.dp, max = maxHeightDp.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = annotated,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 20.sp,
                    lineHeight = 31.sp,
                    letterSpacing = 0.4.sp
                )
            }
        }
    }
}
