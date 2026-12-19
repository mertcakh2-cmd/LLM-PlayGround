package com.mertcakh.llmplayground.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun BrandMark(size: Dp = 44.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * .29f))
            .background(Brush.linearGradient(listOf(Color(0xFF202B59), Color(0xFF596DFF), Color(0xFF16B8A6))))
    ) {
        Canvas(Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            drawCircle(Color.White.copy(alpha = .13f), radius = w * .39f, center = Offset(w * .5f, h * .5f))
            val p = Path().apply {
                moveTo(w*.24f,h*.30f); quadraticTo(w*.24f,h*.23f,w*.32f,h*.23f)
                lineTo(w*.68f,h*.23f); quadraticTo(w*.76f,h*.23f,w*.76f,h*.30f)
                lineTo(w*.76f,h*.70f); quadraticTo(w*.76f,h*.77f,w*.68f,h*.77f)
                lineTo(w*.32f,h*.77f); quadraticTo(w*.24f,h*.77f,w*.24f,h*.70f); close()
            }
            drawPath(p, Color.White)
            drawLine(Color(0xFF34477E), Offset(w*.39f,h*.39f), Offset(w*.39f,h*.61f), w*.07f)
            drawLine(Color(0xFF34477E), Offset(w*.50f,h*.39f), Offset(w*.50f,h*.48f), w*.07f)
            drawLine(Color(0xFF34477E), Offset(w*.61f,h*.52f), Offset(w*.61f,h*.61f), w*.07f)
            drawCircle(Color(0xFFFFD27D), radius=w*.045f, center=Offset(w*.78f,h*.20f))
        }
    }
}
