package com.sox.contadorcalorias

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// el mismo dibujo del logo
const val BORDE = "M54,22C62.5,22 66,29 68.5,38C71,46.5 79,52 79,64.5C79,77.5 68,86.5 54,86.5" +
    "C40,86.5 29,77.5 29,64.5C29,52 37,46.5 39.5,38C42,29 45.5,22 54,22Z"
const val PULPA = "M54,27C60,27 62.3,33 64.3,40C67,49.5 74.5,54 74.5,64.5C74.5,74.8 65.5,82 54,82" +
    "C42.5,82 33.5,74.8 33.5,64.5C33.5,54 41,49.5 43.7,40C45.7,33 48,27 54,27Z"

// la cascara se va pintando a medida que te acercas a la meta del dia
@Composable
fun Palta(calorias: Int, meta: Int) {
    val borde = remember { PathParser().parsePathString(BORDE).toPath() }
    val pulpa = remember { PathParser().parsePathString(PULPA).toPath() }
    val avance by animateFloatAsState(
        targetValue = if (meta > 0) (calorias.toFloat() / meta).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(900),
        label = "avance"
    )

    Box(modifier = Modifier.size(width = 226.dp, height = 280.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // el dibujo original va de 24 a 84 y de 17 a 91.5
            val escala = size.height / 74.5f
            withTransform({
                scale(escala, escala, Offset.Zero)
                translate(-24f, -17f)
            }) {
                drawPath(borde, BosqueClaro, style = Stroke(width = 6f))
                drawPath(pulpa, Pulpa)

                if (avance > 0f) {
                    val medida = PathMeasure()
                    medida.setPath(borde, false)
                    val pintado = Path()
                    medida.getSegment(0f, medida.length * avance, pintado, true)
                    drawPath(pintado, Cascara, style = Stroke(width = 6f, cap = StrokeCap.Round))
                }
                drawCircle(Color(0xFFD5DB84), radius = 18.4f, center = Offset(54f, 63.6f))
                drawCircle(Cuesco, radius = 17f, center = Offset(54f, 63.6f))
                drawCircle(Color(0x22FFFFFF), radius = 5f, center = Offset(46.5f, 53.5f))
            }
        }
        Column(
            modifier = Modifier.offset(y = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("$calorias", style = MaterialTheme.typography.displayMedium, fontSize = 38.sp, color = Color.White)
            Text(
                if (meta > 0) "de $meta kcal" else "kcal",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}
