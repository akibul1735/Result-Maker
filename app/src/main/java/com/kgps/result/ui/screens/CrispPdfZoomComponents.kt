package com.kgps.result.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import com.kgps.result.DocPreviewTheme
import com.kgps.result.bn
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.TealPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private data class PdfViewportDetailPatch(
    val bitmap: ImageBitmap,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float
)

@Composable
internal fun PdfZoomControlPill(
    zoomScale: Float,
    minScale: Float = 1f,
    maxScale: Float = 6f,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { onZoomChange((zoomScale - 0.5f).coerceIn(minScale, maxScale)) },
                enabled = zoomScale > minScale + 0.02f,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    Icons.Rounded.ZoomOut,
                    contentDescription = "জুম আউট",
                    tint = if (zoomScale > minScale + 0.02f) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "${bn((zoomScale * 100f).roundToInt().toString())}%",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(
                onClick = { onZoomChange((zoomScale + 0.6f).coerceIn(minScale, maxScale)) },
                enabled = zoomScale < maxScale - 0.05f,
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    Icons.Rounded.ZoomIn,
                    contentDescription = "জুম ইন",
                    tint = if (zoomScale < maxScale - 0.05f) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun CrispZoomablePdfPage(
    pageWidthPt: Float,
    pageHeightPt: Float,
    renderKey: Any,
    zoomScale: Float,
    panOffset: Offset,
    isActivePage: Boolean,
    renderBasePage: suspend (scale: Float, darkPreview: Boolean) -> Bitmap,
    renderRegionPage: suspend (u0: Float, v0: Float, u1: Float, v1: Float, scale: Float, darkPreview: Boolean) -> Bitmap?,
    modifier: Modifier = Modifier
) {
    val aspect = (pageWidthPt / pageHeightPt).coerceAtLeast(0.4f)
    val baseRenderScale = 3.0f
    val isDarkPreview = AppThemeState.isDark

    val baseBmp by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = renderKey,
        key2 = isDarkPreview
    ) {
        value = withContext(Dispatchers.Default) {
            renderBasePage(baseRenderScale, isDarkPreview).asImageBitmap()
        }
    }

    var detailPatch by remember(renderKey, isDarkPreview) {
        mutableStateOf<PdfViewportDetailPatch?>(null)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer(
                scaleX = zoomScale,
                scaleY = zoomScale,
                translationX = panOffset.x,
                translationY = panOffset.y,
                transformOrigin = TransformOrigin.Center
            ),
        contentAlignment = Alignment.Center
    ) {
        val availW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val availH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val availableRatio = availW / availH
        val isWidthConstrained = availableRatio <= aspect
        val paperW = if (isWidthConstrained) availW else availH * aspect
        val paperH = if (isWidthConstrained) availW / aspect else availH
        val paperLeft = (availW - paperW) / 2f
        val paperTop = (availH - paperH) / 2f

        LaunchedEffect(
            isActivePage,
            zoomScale,
            panOffset,
            availW,
            availH,
            paperW,
            paperH,
            renderKey,
            isDarkPreview
        ) {
            if (!isActivePage || zoomScale <= 1.15f || paperW <= 1f || paperH <= 1f) {
                detailPatch = null
                return@LaunchedEffect
            }
            val baseFitScale = (paperW / pageWidthPt).coerceAtLeast(0.5f)
            val targetScale = (baseFitScale * zoomScale * 1.45f).coerceIn(baseRenderScale + 0.5f, 10.0f)
            if (targetScale <= baseRenderScale + 0.35f) {
                detailPatch = null
                return@LaunchedEffect
            }
            delay(80L)

            val pivotX = availW / 2f
            val pivotY = availH / 2f
            val rawU0 = (((0f - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawU1 = (((availW - pivotX - panOffset.x) / zoomScale + pivotX - paperLeft) / paperW).coerceIn(0f, 1f)
            val rawV0 = (((0f - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            val rawV1 = (((availH - pivotY - panOffset.y) / zoomScale + pivotY - paperTop) / paperH).coerceIn(0f, 1f)
            if (rawU1 - rawU0 < 0.01f || rawV1 - rawV0 < 0.01f) {
                detailPatch = null
                return@LaunchedEffect
            }

            val padU = (rawU1 - rawU0) * 0.12f
            val padV = (rawV1 - rawV0) * 0.12f
            val mu0 = (rawU0 - padU).coerceIn(0f, 1f)
            val mu1 = (rawU1 + padU).coerceIn(0f, 1f)
            val mv0 = (rawV0 - padV).coerceIn(0f, 1f)
            val mv1 = (rawV1 + padV).coerceIn(0f, 1f)

            val rendered = withContext(Dispatchers.Default) {
                renderRegionPage(mu0, mv0, mu1, mv1, targetScale, isDarkPreview)?.asImageBitmap()
            }
            detailPatch = rendered?.let {
                PdfViewportDetailPatch(bitmap = it, u0 = mu0, v0 = mv0, u1 = mu1, v1 = mv1)
            }
        }

        val paperModifier = if (!isWidthConstrained) {
            Modifier.fillMaxHeight().aspectRatio(aspect)
        } else {
            Modifier.fillMaxWidth().aspectRatio(aspect)
        }

        Surface(
            color = if (isDarkPreview) Color(DocPreviewTheme.DARK_PAPER_BG) else Color.White,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            shape = RoundedCornerShape(6.dp),
            modifier = paperModifier
        ) {
            val loaded = baseBmp
            if (loaded != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cw = size.width.roundToInt().coerceAtLeast(1)
                    val ch = size.height.roundToInt().coerceAtLeast(1)
                    drawImage(
                        image = loaded,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(cw, ch),
                        filterQuality = FilterQuality.High
                    )
                    val patch = if (isActivePage && zoomScale > 1.15f) detailPatch else null
                    if (patch != null) {
                        val dstLeft = (patch.u0 * size.width).roundToInt()
                        val dstTop = (patch.v0 * size.height).roundToInt()
                        val dstRight = (patch.u1 * size.width).roundToInt()
                        val dstBottom = (patch.v1 * size.height).roundToInt()
                        val dw = (dstRight - dstLeft).coerceAtLeast(1)
                        val dh = (dstBottom - dstTop).coerceAtLeast(1)
                        drawImage(
                            image = patch.bitmap,
                            dstOffset = IntOffset(dstLeft, dstTop),
                            dstSize = IntSize(dw, dh),
                            filterQuality = FilterQuality.High
                        )
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealPrimary, modifier = Modifier.size(30.dp))
                }
            }
        }
    }
}
