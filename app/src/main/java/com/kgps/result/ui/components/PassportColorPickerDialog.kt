package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kgps.result.photo.PassportCustomBgStore
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary

@Composable
fun PassportColorPickerDialog(
    initialColorInt: Int,
    savedColors: List<Int>,
    onApplyColor: (Int) -> Unit,
    onSaveAndApplyColor: (Int) -> Unit,
    onDeleteSavedColor: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initHsv = remember(initialColorInt) { PassportCustomBgStore.argbToHsv(initialColorInt) }
    var hue by remember(initialColorInt) { mutableFloatStateOf(initHsv.first) }
    var sat by remember(initialColorInt) { mutableFloatStateOf(initHsv.second) }
    var value by remember(initialColorInt) { mutableFloatStateOf(initHsv.third) }

    val currentColorInt = PassportCustomBgStore.hsvToArgb(hue, sat, value)
    val currentHex = PassportCustomBgStore.formatHexColor(currentColorInt)
    var hexInput by remember(initialColorInt) { mutableStateOf(currentHex) }
    var hexInvalid by remember { mutableStateOf(false) }

    fun setFromColorInt(colorInt: Int) {
        val (h, s, v) = PassportCustomBgStore.argbToHsv(colorInt)
        hue = h
        sat = s
        value = v
        hexInput = PassportCustomBgStore.formatHexColor(colorInt)
        hexInvalid = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(20.dp),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("passport_color_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "কাস্টম ব্যাকগ্রাউন্ড রঙ",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlateText
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন", tint = SlateMuted)
                    }
                }

                // Live Preview + Editable Hex Field
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(currentColorInt))
                            .border(1.5.dp, SlateOutline, RoundedCornerShape(14.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw.take(9)
                            val parsed = PassportCustomBgStore.parseHexColor(raw)
                            if (parsed != null) {
                                val (h, s, v) = PassportCustomBgStore.argbToHsv(parsed)
                                hue = h
                                sat = s
                                value = v
                                hexInvalid = false
                            } else {
                                hexInvalid = raw.isNotBlank()
                            }
                        },
                        label = { Text("হেক্স কোড", fontSize = 11.sp) },
                        placeholder = { Text("#1E73BE") },
                        singleLine = true,
                        isError = hexInvalid,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("passport_picker_hex_input")
                    )
                }

                // 2D Saturation x Value Picker Box
                val pureHueColor = Color(PassportCustomBgStore.hsvToArgb(hue, 1f, 1f))
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, SlateOutline, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val nextS = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val nextV = (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                sat = nextS
                                value = nextV
                                hexInput = PassportCustomBgStore.formatHexColor(
                                    PassportCustomBgStore.hsvToArgb(hue, nextS, nextV)
                                )
                                hexInvalid = false
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val nextS = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val nextV = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                sat = nextS
                                value = nextV
                                hexInput = PassportCustomBgStore.formatHexColor(
                                    PassportCustomBgStore.hsvToArgb(hue, nextS, nextV)
                                )
                                hexInvalid = false
                            }
                        }
                        .testTag("passport_picker_sv_canvas")
                ) {
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color.White, pureHueColor))
                    )
                    drawRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black))
                    )
                    val cx = sat * size.width
                    val cy = (1f - value) * size.height
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.55f),
                        radius = 11.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 9.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                }

                // Rainbow Hue Bar
                val hueStops = remember {
                    listOf(
                        Color(0xFFFF0000),
                        Color(0xFFFFFF00),
                        Color(0xFF00FF00),
                        Color(0xFF00FFFF),
                        Color(0xFF0000FF),
                        Color(0xFFFF00FF),
                        Color(0xFFFF0000)
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, SlateOutline, RoundedCornerShape(999.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val nextH = ((offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                                hue = nextH
                                hexInput = PassportCustomBgStore.formatHexColor(
                                    PassportCustomBgStore.hsvToArgb(nextH, sat, value)
                                )
                                hexInvalid = false
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val nextH = ((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) * 360f
                                hue = nextH
                                hexInput = PassportCustomBgStore.formatHexColor(
                                    PassportCustomBgStore.hsvToArgb(nextH, sat, value)
                                )
                                hexInvalid = false
                            }
                        }
                        .testTag("passport_picker_hue_bar")
                ) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(hueStops),
                        cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                    )
                    val hx = ((hue / 360f).coerceIn(0f, 1f)) * size.width
                    drawCircle(
                        color = Color(PassportCustomBgStore.hsvToArgb(hue, 1f, 1f)),
                        radius = size.height * 0.44f,
                        center = Offset(hx, size.height * 0.5f)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = size.height * 0.44f,
                        center = Offset(hx, size.height * 0.5f),
                        style = Stroke(width = 2.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.25f),
                        radius = size.height * 0.48f,
                        center = Offset(hx, size.height * 0.5f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Studio Quick Presets
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "স্টুডিও রঙ (দ্রুত বাছাই)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMuted
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PassportCustomBgStore.STUDIO_PRESETS.forEach { presetInt ->
                            val selected = currentColorInt == presetInt
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { setFromColorInt(presetInt) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(presetInt))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) TealPrimary else SlateOutline,
                                            shape = CircleShape
                                        )
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (PassportCustomBgStore.isLightColor(presetInt)) TealDark else Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Saved Custom Colors with easy delete
                if (savedColors.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "সংরক্ষিত কাস্টম রঙ",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SlateMuted
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            savedColors.forEach { savedInt ->
                                val hexLabel = PassportCustomBgStore.formatHexColor(savedInt)
                                Surface(
                                    color = SlateBg,
                                    border = BorderStroke(
                                        width = if (currentColorInt == savedInt) 1.5.dp else 1.dp,
                                        color = if (currentColorInt == savedInt) TealPrimary else SlateOutline
                                    ),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clickable { setFromColorInt(savedInt) }
                                                .padding(horizontal = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(savedInt))
                                                    .border(1.dp, SlateOutline, CircleShape)
                                            )
                                            Text(
                                                text = hexLabel,
                                                fontSize = 10.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SlateText
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteSavedColor(savedInt) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "$hexLabel মুছুন",
                                                tint = RoseDanger,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveAndApplyColor(currentColorInt) },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("passport_picker_save_btn")
                    ) {
                        Icon(
                            Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = TealDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "রঙ সেভ করুন",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TealDark,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = { onApplyColor(currentColorInt) },
                        colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("passport_picker_apply_btn")
                    ) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "প্রয়োগ করুন",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
