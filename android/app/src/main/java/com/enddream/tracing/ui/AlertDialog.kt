package com.enddream.tracing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AlertMinutesDialog(
    station: String,
    defaultMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Boolean) -> Unit,
    onCancelAlert: (() -> Unit)? = null
) {
    var value by remember(station, defaultMinutes) {
        val text = if (defaultMinutes > 0) defaultMinutes.toString() else ""
        mutableStateOf(TextFieldValue(text, selection = TextRange(text.length)))
    }
    var noAsk by remember(station) { mutableStateOf(false) }
    val minutes = value.text.toIntOrNull()?.coerceIn(1, 60) ?: 0
    GlassDialog(
        onDismissRequest = onDismiss,
        title = "到站提醒",
        subtitle = station,
        buttons = {
            if (onCancelAlert != null) {
                GlassDialogButton("关闭提醒") {
                    onCancelAlert()
                    onDismiss()
                }
                Spacer(Modifier.width(8.dp))
            }
            GlassDialogButton("取消") { onDismiss() }
            Spacer(Modifier.width(8.dp))
            GlassDialogButton(if (minutes > 0) "提前 $minutes 分钟" else "设置") {
                if (minutes > 0) onConfirm(minutes, noAsk)
            }
        }
    ) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                "车辆进入提醒范围时通知你",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "提前",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .width(46.dp)
                        .background(glassTint(), RoundedCornerShape(9.dp))
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                ) {
                    if (value.text.isEmpty()) {
                        Text(
                            "3",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted.copy(alpha = 0.6f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { raw ->
                            val digits = raw.text.filter { it.isDigit() }.take(2)
                            value = TextFieldValue(digits, selection = TextRange(digits.length))
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = TextPrimary,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "分钟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 3, 5).forEach { m ->
                    GlassChip(
                        corner = 9.dp,
                        selected = minutes == m,
                        onClick = {
                            value = TextFieldValue("$m", selection = TextRange(("$m").length))
                        }
                    ) {
                        Text(
                            "$m 分",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = if (minutes == m) MaterialTheme.colorScheme.primary else TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { noAsk = !noAsk }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = noAsk, onCheckedChange = { noAsk = it })
                Spacer(Modifier.width(2.dp))
                Text(
                    "不再提示",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Text(
                "默认值可在 设置 → 提醒 里调整",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = TextMuted
            )
        }
    }
}
