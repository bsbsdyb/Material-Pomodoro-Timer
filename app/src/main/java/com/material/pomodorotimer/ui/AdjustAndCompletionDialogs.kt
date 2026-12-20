package com.material.pomodorotimer.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.material.pomodorotimer.R
import com.material.pomodorotimer.timer.CompletionEvent

@Composable
fun AdjustTotalDialog(
    currentTotalMinutes: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var hoursText by remember { mutableStateOf((currentTotalMinutes / 60).toString()) }
    var minutesText by remember { mutableStateOf((currentTotalMinutes % 60).toString().padStart(2, '0')) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val hoursInvalid = hoursText.toLongOrNull()?.let { it > 99_999L } ?: true
    val minutesInvalid = minutesText.toLongOrNull()?.let { it > 59L } ?: true

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        title = { Text("调整总专注时长", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "直接设定历史累计总时长。它不会改动最近 30 天的每日记录，之后的新专注会继续叠加。",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(5)
                            hoursText = digits
                            if (errorText != null) errorText = null
                        },
                        label = { Text("小时") },
                        singleLine = true,
                        isError = errorText != null && hoursInvalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(2)
                            minutesText = digits
                            if (errorText != null) errorText = null
                        },
                        label = { Text("分钟") },
                        singleLine = true,
                        isError = errorText != null && minutesInvalid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorText != null) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_alert),
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(errorText ?: "", style = MaterialTheme.typography.labelSmall, color = colors.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = hoursText.toLongOrNull()
                    val m = minutesText.toLongOrNull()
                    when {
                        h == null || m == null -> errorText = "请输入非负整数小时与分钟"
                        h > 99_999L -> errorText = "小时不能超过 99999"
                        m > 59L -> errorText = "分钟需在 0–59 之间"
                        else -> onSave(h * 60L + m)
                    }
                },
                shape = CircleShape
            ) {
                Text("保存", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消", fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
fun CompletionDialog(
    event: CompletionEvent,
    onDismiss: () -> Unit,
    onPrimary: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        title = { Text(event.title, fontWeight = FontWeight.Bold) },
        text = { Text(event.message, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant) },
        confirmButton = {
            Button(onClick = onPrimary, shape = CircleShape) {
                Text(event.primaryLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(event.dismissLabel, fontWeight = FontWeight.Bold)
            }
        }
    )
}
