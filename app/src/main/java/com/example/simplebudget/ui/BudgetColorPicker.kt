package com.example.simplebudget.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val sheetPaper = Color(0xFFFFFCF4)
private val sheetInk = Color(0xFF141612)

private fun colorToHsv(color: Color): FloatArray {
    val out = FloatArray(3)
    AndroidColor.colorToHSV(color.toArgb(), out)
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BudgetHsvColorPickerSheet(
    initial: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    val start = remember(initial) { colorToHsv(initial) }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }

    val previewColor = remember(hue, sat, value) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = sheetPaper
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Custom color",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = sheetInk
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, sheetInk, CircleShape)
                        .background(previewColor)
                )
                Text(
                    "Drag in the square for saturation and brightness. Use the slider for hue.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sheetInk.copy(alpha = 0.75f),
                    modifier = Modifier.weight(1f)
                )
            }

            Slider(
                value = hue,
                onValueChange = { hue = it },
                valueRange = 0f..360f,
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = previewColor,
                    activeTrackColor = sheetInk
                )
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .border(2.dp, sheetInk, RoundedCornerShape(12.dp))
                    .pointerInput(hue) {
                        fun applyAt(offset: Offset) {
                            val x = (offset.x / size.width).coerceIn(0f, 1f)
                            val y = (offset.y / size.height).coerceIn(0f, 1f)
                            sat = x
                            value = 1f - y
                        }
                        detectTapGestures(onTap = { applyAt(it) })
                        detectDragGestures { change, _ ->
                            applyAt(change.position)
                        }
                    }
            ) {
                val w = size.width
                val h = size.height
                val stepsX = 28
                val stepsY = 28
                val dx = w / stepsX
                val dy = h / stepsY
                for (ix in 0 until stepsX) {
                    for (iy in 0 until stepsY) {
                        val s = (ix + 0.5f) / stepsX
                        val v = 1f - (iy + 0.5f) / stepsY
                        val c = Color(AndroidColor.HSVToColor(floatArrayOf(hue, s, v)))
                        drawRect(
                            color = c,
                            topLeft = Offset(ix * dx, iy * dy),
                            size = Size(dx + 1f, dy + 1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.border(2.dp, sheetInk, RoundedCornerShape(14.dp))
                ) {
                    Text("Cancel", color = sheetInk)
                }
                Button(
                    onClick = { onConfirm(previewColor) },
                    colors = ButtonDefaults.buttonColors(containerColor = sheetInk)
                ) {
                    Text("Use color", color = sheetPaper)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
