package com.material.pomodorotimer.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.material.pomodorotimer.R
import com.material.pomodorotimer.theme.M3Color
import com.material.pomodorotimer.util.hexColor
import kotlin.math.roundToInt

@Composable
fun ColorPickerDialog(
    initialSeedArgb: Int,
    darkTheme: Boolean,
    onDismiss: () -> Unit,
    onApply: (Int) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val initialHsv = remember(initialSeedArgb) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialSeedArgb, it) }
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0].coerceIn(0f, 360f)) }
    var sat by remember { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceIn(0f, 1f)) }
    var hexText by remember { mutableStateOf(hexColor(initialSeedArgb)) }
    var hexError by remember { mutableStateOf(false) }

    fun currentArgb(): Int = AndroidColor.HSVToColor(floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f)))
    fun syncHexFromPicker() {
        hexText = hexColor(currentArgb())
        hexError = false
    }

    val argb = currentArgb()
    val previewScheme = remember(argb, darkTheme) {
        M3Color.buildColorScheme(argb.toLong() and 0xFFFFFFFFL, darkTheme)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
        ) {
            val maxH = maxHeight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .heightIn(max = maxH - 32.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceContainerHigh,
                    tonalElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 16.dp)
                    ) {
                        Text("自定义主题色", fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "拖动选色或直接输入色值；应用后自动生成浅色与深色的完整 M3 色板。",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("所选种子色", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                Text(
                                    hexColor(argb),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.onSurface
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SchemePreviewChip("主色", previewScheme.primary, Modifier.weight(1f))
                            SchemePreviewChip("容器", previewScheme.primaryContainer, Modifier.weight(1f))
                            SchemePreviewChip("次色", previewScheme.secondaryContainer, Modifier.weight(1f))
                            SchemePreviewChip("表面", previewScheme.surface, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(16.dp))

                        // Saturation / value panel
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.White,
                                            Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                                        )
                                    )
                                )
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        fun update(pos: Offset) {
                                            sat = (pos.x / size.width).coerceIn(0f, 1f)
                                            value = (1f - pos.y / size.height).coerceIn(0f, 1f)
                                            syncHexFromPicker()
                                        }
                                        update(down.position)
                                        drag(down.id) { change ->
                                            update(change.position)
                                            change.consume()
                                        }
                                    }
                                }
                                .semantics {
                                    contentDescription = "饱和度与明度选择区"
                                    stateDescription = "饱和度 ${(sat * 100).roundToInt()}%，明度 ${(value * 100).roundToInt()}%"
                                }
                        ) {
                            Canvas(Modifier.fillMaxSize()) {
                                val center = Offset(sat * size.width, (1f - value) * size.height)
                                drawCircle(Color.Black.copy(alpha = 0.35f), radius = 10.dp.toPx(), center = center)
                                drawCircle(Color.White, radius = 10.dp.toPx(), center = center, style = Stroke(width = 3.dp.toPx()))
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        // Hue slider
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        fun update(x: Float) {
                                            hue = (x / size.width * 360f).coerceIn(0f, 360f)
                                            syncHexFromPicker()
                                        }
                                        update(down.position.x)
                                        drag(down.id) { change ->
                                            update(change.position.x)
                                            change.consume()
                                        }
                                    }
                                }
                                .semantics {
                                    contentDescription = "色相选择条"
                                    stateDescription = "色相 ${hue.roundToInt()} 度"
                                }
                        ) {
                            val barHeight = 16.dp.toPx()
                            val top = (size.height - barHeight) / 2f
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Red, Color.Yellow, Color.Green, Color.Cyan,
                                        Color.Blue, Color.Magenta, Color.Red
                                    ),
                                    startX = 0f,
                                    endX = size.width
                                ),
                                topLeft = Offset(0f, top),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(barHeight / 2f)
                            )
                            val thumb = Offset((hue / 360f).coerceIn(0f, 1f) * size.width, size.height / 2f)
                            drawCircle(Color.Black.copy(alpha = 0.25f), radius = 11.5.dp.toPx(), center = thumb, style = Stroke(width = 1.dp.toPx()))
                            drawCircle(Color.White, radius = 10.dp.toPx(), center = thumb, style = Stroke(width = 3.dp.toPx()))
                        }
                        Spacer(Modifier.height(10.dp))

                        OutlinedTextField(
                            value = hexText,
                            onValueChange = { input ->
                                val digits = input.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
                                hexText = "#$digits"
                                if (digits.length == 6) {
                                    val parsed = (0xFF000000L or digits.toLong(16)).toInt()
                                    val hsv = FloatArray(3)
                                    AndroidColor.colorToHSV(parsed, hsv)
                                    hue = hsv[0].coerceIn(0f, 360f)
                                    sat = hsv[1].coerceIn(0f, 1f)
                                    value = hsv[2].coerceIn(0f, 1f)
                                    hexError = false
                                }
                            },
                            label = { Text("十六进制色值") },
                            placeholder = { Text("#B5472E") },
                            singleLine = true,
                            isError = hexError,
                            supportingText = {
                                if (hexError) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_alert),
                                            contentDescription = null,
                                            tint = colors.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text("请输入 6 位十六进制色值，例如 #B5472E")
                                    }
                                } else {
                                    Text("输入 6 位 RGB 色值，例如 #2F6F65")
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Ascii,
                                capitalization = KeyboardCapitalization.Characters
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                                Text("取消", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val digits = hexText.removePrefix("#")
                                    if (digits.length != 6) {
                                        hexError = true
                                    } else {
                                        val finalArgb = (0xFF000000L or digits.toLong(16)).toInt()
                                        onApply(finalArgb)
                                    }
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("应用", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchemePreviewChip(label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(color)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
