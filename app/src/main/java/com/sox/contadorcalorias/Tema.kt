package com.sox.contadorcalorias

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// los colores salen de una palta: cascara, pulpa y cuesco, mas el fuego del logo
val Bosque = Color(0xFF12352A)
val BosqueClaro = Color(0xFF235040)
val Cascara = Color(0xFF6FA83A)
val Pulpa = Color(0xFFEDF2A6)
val Cuesco = Color(0xFF75401F)
val Fuego = Color(0xFFF2542D)
val FuegoOscuro = Color(0xFFC23A17)
val Sol = Color(0xFFFFC145)
val Celeste = Color(0xFFDCEFF5)
val Fondo = Color(0xFFF3F6E6)
val Tinta = Color(0xFF16251E)
val TintaSuave = Color(0xFF55655C)

val Titulos = FontFamily(
    Font(R.font.titulo_700, FontWeight.Bold),
    Font(R.font.titulo_800, FontWeight.ExtraBold)
)
val Textos = FontFamily(
    Font(R.font.texto_400, FontWeight.Normal),
    Font(R.font.texto_500, FontWeight.Medium),
    Font(R.font.texto_700, FontWeight.Bold)
)

val colores = lightColorScheme(
    primary = Bosque,
    onPrimary = Color.White,
    secondaryContainer = Pulpa, // opcion elegida
    onSecondaryContainer = Bosque,
    background = Fondo,
    onBackground = Tinta,
    surface = Fondo,
    onSurface = Tinta,
    onSurfaceVariant = TintaSuave,
    surfaceContainerHighest = Color.White, // fondo de las tarjetas
    outline = Color(0xFF9AA79F),
    error = FuegoOscuro
)

val letras = Typography(
    displayMedium = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.ExtraBold, fontSize = 50.sp, lineHeight = 52.sp),
    headlineMedium = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = Titulos, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Textos, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Textos, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Textos, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Textos, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Textos, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    labelSmall = TextStyle(fontFamily = Textos, fontWeight = FontWeight.Medium, fontSize = 12.sp)
)

val formas = Shapes(
    extraSmall = RoundedCornerShape(14.dp), // campos de texto
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(24.dp) // tarjetas
)

@Composable
fun TemaPalta(contenido: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colores, typography = letras, shapes = formas, content = contenido)
}

@Composable
fun Icono(@DrawableRes dibujo: Int, color: Color, modifier: Modifier = Modifier, texto: String? = null) {
    Icon(painterResource(dibujo), contentDescription = texto, tint = color, modifier = modifier)
}

// icono dentro de un circulo de color
@Composable
fun Redondo(@DrawableRes dibujo: Int, fondo: Color, color: Color) {
    Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(fondo),
        contentAlignment = Alignment.Center
    ) {
        Icono(dibujo, color, Modifier.size(21.dp))
    }
}

// la parte verde oscura de arriba de cada pantalla
@Composable
fun Cabecera(
    titulo: String,
    detalle: String = "",
    alVolver: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(Bosque)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (alVolver != null) {
                IconButton(onClick = alVolver) { Icono(R.drawable.ic_volver, Color.White, texto = "Volver") }
            }
            Text(titulo, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }
        if (detalle.isNotEmpty()) {
            Text(detalle, color = Color(0xFFCFDDD4))
        }
        contenido()
    }
}

@Composable
fun Cuerpo(contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = contenido
    )
}

@Composable
fun Tarjeta(fondo: Color = Color.White, contenido: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = fondo, contentColor = Tinta)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = contenido
        )
    }
}

@Composable
fun Barra(avance: Double, color: Color, fondo: Color = Color(0xFFE6EBD9)) {
    Box(
        modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(fondo)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(avance.toFloat().coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color)
        )
    }
}
