package com.neurallite.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.neurallite.app.ui.theme.NeuralliteColors
import com.neurallite.app.ui.theme.NeuralliteMono
import com.neurallite.app.ui.theme.NeuralliteSpace
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single request-log entry rendered in monospace Obsidian terminal style.
 */
@Composable
fun RequestLogRow(
    method: String,
    path: String,
    statusCode: Int,
    durationMs: Long,
    timestamp: Long,
) {
    val timeString = remember(timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
    }

    val statusColor = when {
        statusCode in 200..299 -> NeuralliteColors.emerald
        statusCode in 400..499 -> NeuralliteColors.amber
        statusCode in 500..599 -> NeuralliteColors.rose
        else -> NeuralliteColors.textSecondary
    }

    val mutedColor = NeuralliteColors.textMuted
    val primaryColor = NeuralliteColors.textPrimary
    val separator = " · "

    val annotated = remember(method, path, statusCode, durationMs, timeString) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = mutedColor)) {
                append(timeString)
                append(separator)
            }
            withStyle(SpanStyle(color = primaryColor)) {
                append(method.uppercase())
                append(" ")
                append(path)
            }
            withStyle(SpanStyle(color = mutedColor)) {
                append(separator)
            }
            withStyle(SpanStyle(color = statusColor, fontWeight = FontWeight.SemiBold)) {
                append(statusCode.toString())
            }
            withStyle(SpanStyle(color = mutedColor)) {
                append(separator)
                append("${durationMs}ms")
            }
        }
    }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NeuralliteSpace.md, vertical = 6.dp),
        ) {
            Text(
                text = annotated,
                style = NeuralliteMono.monoSmall,
            )
        }
        HorizontalDivider(
            color = NeuralliteColors.borderHairline,
            thickness = 1.dp,
        )
    }
}
