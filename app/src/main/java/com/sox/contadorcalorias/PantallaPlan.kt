package com.sox.contadorcalorias

import android.app.TimePickerDialog
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

val MESES = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")

// 16380 -> 16.380
fun miles(numero: Int): String = numero.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
fun PantallaPlan(perfil: Perfil, guardado: Boolean, alMover: (Double) -> Unit, alUsar: () -> Unit, alCambiar: () -> Unit) {
    val plan = calcularPlan(perfil)
    val sePuedeMover = plan.metaMaxima - plan.metaMinima >= 0.5

    Tarjeta(fondo = Pulpa) {
        Text(
            if (perfil.objetivo == "Mantener") "Tu peso a mantener" else "Tu peso ideal en ${perfil.objetivo.lowercase()}",
            style = MaterialTheme.typography.titleMedium
        )
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (sePuedeMover) {
                FilledIconButton(
                    onClick = { alMover(plan.pesoMeta - 0.5) },
                    enabled = plan.pesoMeta - 0.5 >= plan.metaMinima
                ) { Icono(R.drawable.ic_menos, Color.White, texto = "Bajar peso meta") }
            }
            Text(
                "${aTexto(plan.pesoMeta)} kg", style = MaterialTheme.typography.displayMedium,
                textAlign = if (sePuedeMover) TextAlign.Center else TextAlign.Start, modifier = Modifier.weight(1f)
            )
            if (sePuedeMover) {
                FilledIconButton(
                    onClick = { alMover(plan.pesoMeta + 0.5) },
                    enabled = plan.pesoMeta + 0.5 <= plan.metaMaxima
                ) { Icono(R.drawable.ic_mas, Color.White, texto = "Subir peso meta") }
            }
        }
        Text(
            when {
                plan.aviso.isNotEmpty() -> plan.aviso
                plan.llego -> "¡Ya llegaste! Ahora comes para mantenerte."
                plan.semanas != null -> {
                    val fecha = LocalDate.now().plusWeeks(plan.semanas.toLong())
                    "Hoy pesas ${aTexto(perfil.peso)} kg. A unos ${(abs(plan.cambioSemana) * 1000 / 10).roundToInt() * 10} gramos por semana, " +
                        "llegas cerca de ${MESES[fecha.monthValue - 1]} de ${fecha.year}."
                }
                else -> "Comes lo mismo que gastas."
            }
        )
    }

    Tarjeta {
        Text("Lo que te toca", style = MaterialTheme.typography.titleLarge)
        FilaTabla("", "Comer", "Quemar", MaterialTheme.typography.bodySmall)
        FilaTabla("Al día", miles(plan.calorias), miles((plan.quemarSemana / 7.0).roundToInt()), MaterialTheme.typography.titleMedium)
        FilaTabla("A la semana", miles(plan.calorias * 7), miles(plan.quemarSemana), MaterialTheme.typography.titleMedium)
        FilaTabla("Al mes", miles(plan.calorias * 30), miles(redondear10(plan.quemarSemana * 30 / 7.0)), MaterialTheme.typography.titleMedium)
        Text(
            "En kcal. Un día perfecto es estar entre ${miles(redondear10(plan.calorias * 0.95))} y ${miles(redondear10(plan.calorias * 1.05))}. " +
                "Quemar es con ejercicio, en promedio: ${textoMinutos(plan.minutosSemana)} a la semana repartidos como quieras.",
            color = TintaSuave
        )
    }

    Tarjeta {
        Text("Tus macros al día", style = MaterialTheme.typography.titleLarge)
        DatoIcono(R.drawable.ic_proteina, Fuego, "Proteínas", "${plan.proteinas} g")
        DatoIcono(R.drawable.ic_carbo, Sol, "Carbos", "${plan.carbos} g")
        DatoIcono(R.drawable.ic_grasa, Cascara, "Grasas", "${plan.grasas} g")
    }

    Tarjeta {
        Text("Tu cuerpo", style = MaterialTheme.typography.titleLarge)
        Dato("Grasa corporal estimada", "${plan.grasaCorporal.roundToInt()} %")
        Dato("Peso saludable para tu estatura", "${plan.pesoMin.roundToInt()} a ${plan.pesoMax.roundToInt()} kg")
        Dato("Gastas al día en promedio", "${miles(plan.mantencion)} kcal")
        BarraGasto(plan.reposo, plan.mantencion)
        if (!plan.conMedidas) {
            Text("La grasa la saqué de tu peso, estatura y edad. Con cintura y cuello es más exacta.", color = TintaSuave)
        }
    }
    Text(
        "Son estimaciones para adultos sanos. Si estás embarazada o tienes alguna enfermedad, míralo con un nutricionista.",
        style = MaterialTheme.typography.bodySmall
    )
    if (!guardado) {
        Button(onClick = alUsar, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Usar este plan") }
    }
    OutlinedButton(onClick = alCambiar, modifier = Modifier.fillMaxWidth().height(54.dp)) { Text("Cambiar mis datos") }
}

@Composable
fun FilaTabla(titulo: String, comer: String, quemar: String, letra: androidx.compose.ui.text.TextStyle) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(titulo, modifier = Modifier.weight(1.2f))
        Text(comer, style = letra, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        Text(quemar, style = letra, color = FuegoOscuro, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
    }
}

@Composable
fun DatoIcono(@DrawableRes icono: Int, color: Color, titulo: String, valor: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Redondo(icono, color.copy(alpha = 0.22f), Tinta)
        Text(titulo, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun Dato(titulo: String, valor: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(titulo, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun PantallaAvisos(ajustes: SharedPreferences, conPermiso: Boolean, alPedirPermiso: () -> Unit) {
    val context = LocalContext.current
    var cambios by remember { mutableStateOf(0) } // para volver a dibujar cuando cambia algo

    if (!conPermiso) {
        Tarjeta(fondo = Pulpa) {
            Text("Tu celular los tiene bloqueados", style = MaterialTheme.typography.titleMedium)
            Button(onClick = alPedirPermiso) { Text("Activar notificaciones") }
        }
    }
    Tarjeta {
        for (a in AVISOS) {
            val activo = remember(cambios) { avisoActivo(ajustes, a) }
            val hora = remember(cambios) { horaAviso(ajustes, a) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Redondo(a.icono, Pulpa, Bosque)
                Column(
                    modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.small).clickable {
                        TimePickerDialog(context, { _, h, m ->
                            ajustes.edit().putInt("hora_${a.clave}", h * 60 + m).apply()
                            programarAvisos(context)
                            cambios++
                        }, hora / 60, hora % 60, true).show()
                    }
                ) {
                    Text("${a.titulo}, ${textoHora(hora)}", style = MaterialTheme.typography.titleMedium)
                    Text(a.detalle, style = MaterialTheme.typography.bodySmall, color = TintaSuave)
                }
                Switch(checked = activo, onCheckedChange = {
                    ajustes.edit().putBoolean("aviso_${a.clave}", it).apply()
                    programarAvisos(context)
                    cambios++
                })
            }
        }
    }
    Text("Toca la hora para cambiarla. Pueden llegar unos minutos después, según cómo tu celular ahorre batería.", color = TintaSuave)
}

@Composable
fun BotonGrande(texto: String, @DrawableRes icono: Int, alTocar: () -> Unit) {
    BotonIcono(texto, icono, Modifier.fillMaxWidth().height(54.dp), true, alTocar)
}
