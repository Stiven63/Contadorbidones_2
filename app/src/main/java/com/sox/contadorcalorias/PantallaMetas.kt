package com.sox.contadorcalorias

import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.AlarmClock
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.math.abs

val Lila = Color(0xFFE6E3F5)
val Noche = Color(0xFF4B4585)
val AzulAgua = Color(0xFF1F6F93)

// el agua se guarda en vasos de 250 ml
const val VASOS_MAXIMO = 20
val METAS_AGUA = listOf(6, 8, 10, 12, 14)

fun metaVasos(ajustes: SharedPreferences) =
    ajustes.getInt("metaAgua", if (ajustes.getString("sexo", "") == "Mujer") 8 else 10)

fun textoLitros(vasos: Int) = "%.2f".format(java.util.Locale.US, vasos * 0.25).trimEnd('0').trimEnd('.').replace(".", ",") + " L"

fun avisoDe(clave: String) = AVISOS.first { it.clave == clave }

// minutos entre acostarse y levantarse, aunque pase la medianoche
fun minutosSueno(dormir: Int, despertar: Int) = (despertar - dormir + 24 * 60) % (24 * 60)

fun elegirHora(context: Context, minutos: Int, alElegir: (Int) -> Unit) {
    TimePickerDialog(context, { _, h, m -> alElegir(h * 60 + m) }, minutos / 60, minutos % 60, true).show()
}

// crea la alarma en el reloj del celular, que es el que suena fuerte y no falla
fun ponerAlarma(context: Context, minutos: Int) {
    val todos = arrayListOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY,
        Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    )
    val intento = Intent(AlarmClock.ACTION_SET_ALARM)
        .putExtra(AlarmClock.EXTRA_HOUR, minutos / 60)
        .putExtra(AlarmClock.EXTRA_MINUTES, minutos % 60)
        .putExtra(AlarmClock.EXTRA_MESSAGE, "Buenos días")
        .putExtra(AlarmClock.EXTRA_DAYS, todos)
    try {
        context.startActivity(intento)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No encontré la app de reloj", Toast.LENGTH_LONG).show()
    }
}

// las metas del dia juntas, para ver de un vistazo como va
@Composable
fun TarjetaMetas(plan: Plan, total: Int, vasos: Int, metaAgua: Int, quemadasSemana: Int, sueno: Int?) {
    val caloriasListas = abs(plan.calorias - total) <= plan.calorias * 0.05
    val listas = listOf(
        caloriasListas, vasos >= metaAgua, quemadasSemana >= plan.quemarSemana, sueno != null && sueno >= 7 * 60
    ).count { it }
    Tarjeta {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tus metas", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("$listas de 4", style = MaterialTheme.typography.titleMedium, color = TintaSuave)
        }
        FilaMeta(
            R.drawable.ic_comida, Pulpa, Cascara, "Comer hoy", "$total de ${plan.calorias} kcal",
            total / plan.calorias.toDouble(), caloriasListas
        )
        FilaMeta(
            R.drawable.ic_vaso, Celeste, AzulAgua, "Agua", "${textoLitros(vasos)} de ${textoLitros(metaAgua)}",
            vasos / metaAgua.toDouble(), vasos >= metaAgua
        )
        FilaMeta(
            R.drawable.ic_fuego, Durazno, Fuego, "Quemar en la semana", "$quemadasSemana de ${plan.quemarSemana} kcal",
            quemadasSemana / plan.quemarSemana.toDouble(), quemadasSemana >= plan.quemarSemana
        )
        FilaMeta(
            R.drawable.ic_luna, Lila, Noche, "Dormir", if (sueno == null) "Sin anotar" else textoMinutos(sueno),
            (sueno ?: 0) / (7 * 60.0), sueno != null && sueno >= 7 * 60
        )
    }
}

@Composable
fun FilaMeta(
    @DrawableRes icono: Int, fondo: Color, color: Color, titulo: String, valor: String, avance: Double, lista: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Redondo(if (lista) R.drawable.ic_listo else icono, if (lista) color else fondo, if (lista) Color.White else Tinta)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(titulo, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(valor)
            }
            Barra(avance, color)
        }
    }
}

@Composable
fun TarjetaAgua(vasos: Int, meta: Int, alVasos: (Int) -> Unit) {
    Tarjeta(fondo = Celeste) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Agua", style = MaterialTheme.typography.titleLarge)
                Text("${textoLitros(vasos)} de ${textoLitros(meta)}", style = MaterialTheme.typography.headlineMedium, color = AzulAgua)
            }
            FilledIconButton(onClick = { alVasos(vasos - 1) }, enabled = vasos > 0) {
                Icono(R.drawable.ic_menos, Color.White, texto = "Quitar un vaso")
            }
        }
        Barra(vasos / meta.toDouble(), AzulAgua, Color.White)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonAgua("Vaso", "250 ml", Modifier.weight(1f), vasos + 1 <= VASOS_MAXIMO) { alVasos(vasos + 1) }
            BotonAgua("Botella", "500 ml", Modifier.weight(1f), vasos + 2 <= VASOS_MAXIMO) { alVasos(vasos + 2) }
            BotonAgua("Litro", "1000 ml", Modifier.weight(1f), vasos + 4 <= VASOS_MAXIMO) { alVasos(vasos + 4) }
        }
        if (vasos >= meta) Text("Meta de agua lista. De aquí en adelante, según la sed.")
    }
}

@Composable
fun BotonAgua(titulo: String, cuanto: String, modifier: Modifier, activo: Boolean, alTocar: () -> Unit) {
    OutlinedButton(onClick = alTocar, modifier = modifier.height(60.dp), enabled = activo, shape = MaterialTheme.shapes.medium) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo)
            Text(cuanto, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun TarjetaSueno(ajustes: SharedPreferences, anotado: Int?, alGuardar: (Int?) -> Unit) {
    val context = LocalContext.current
    var dormir by remember { mutableStateOf(horaAviso(ajustes, avisoDe("dormir"))) }
    var despertar by remember { mutableStateOf(horaAviso(ajustes, avisoDe("despertar"))) }
    val minutos = minutosSueno(dormir, despertar)

    Tarjeta(fondo = Lila) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icono(R.drawable.ic_luna, Noche, Modifier.size(26.dp))
            Text("Sueño", style = MaterialTheme.typography.titleLarge)
        }
        if (anotado != null) {
            Text(textoMinutos(anotado), style = MaterialTheme.typography.headlineMedium, color = Noche)
            Text(
                if (anotado >= 7 * 60) "Buen descanso. Dormir bien ayuda a cuidar el músculo y a tener menos hambre."
                else "Dormiste menos de 7 horas. Hoy anda con calma y trata de acostarte antes."
            )
            OutlinedButton(onClick = { alGuardar(null) }) { Text("Corregir sueño") }
        } else {
            Text("¿Cómo dormiste anoche?")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { elegirHora(context, dormir) { dormir = it } }, modifier = Modifier.weight(1f)) {
                    Text("Me dormí ${textoHora(dormir)}")
                }
                OutlinedButton(onClick = { elegirHora(context, despertar) { despertar = it } }, modifier = Modifier.weight(1f)) {
                    Text("Desperté ${textoHora(despertar)}")
                }
            }
            Button(
                onClick = { alGuardar(minutos) }, enabled = minutos in 1..960,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Anotar ${textoMinutos(minutos)}") }
        }
    }
}

// donde se cambian las metas
@Composable
fun PantallaMetas(ajustes: SharedPreferences, plan: Plan?, alCambiar: () -> Unit) {
    val context = LocalContext.current
    var agua by remember { mutableStateOf(metaVasos(ajustes)) }
    var dormir by remember { mutableStateOf(horaAviso(ajustes, avisoDe("dormir"))) }
    var despertar by remember { mutableStateOf(horaAviso(ajustes, avisoDe("despertar"))) }
    val minutos = minutosSueno(dormir, despertar)

    fun guardarHora(clave: String, valor: Int) {
        ajustes.edit().putInt("hora_$clave", valor).putBoolean("aviso_$clave", true).apply()
        programarAvisos(context)
        alCambiar()
    }

    if (plan != null) {
        Tarjeta(fondo = Pulpa) {
            Text("Calorías por día", style = MaterialTheme.typography.titleLarge)
            Text("${miles(plan.calorias)} kcal", style = MaterialTheme.typography.displayMedium)
            Text("Salen de tu peso ideal de ${aTexto(plan.pesoMeta)} kg. Si mueves ese peso en Plan, esta meta cambia sola.")
        }
    }
    Tarjeta(fondo = Celeste) {
        Text("Agua por día", style = MaterialTheme.typography.titleLarge)
        Text(textoLitros(agua), style = MaterialTheme.typography.displayMedium, color = AzulAgua)
        Opciones("Elige tu meta", METAS_AGUA.map { textoLitros(it) }, textoLitros(agua)) { elegido ->
            agua = METAS_AGUA.first { textoLitros(it) == elegido }
            ajustes.edit().putInt("metaAgua", agua).apply()
            alCambiar()
        }
        Text(
            "Repártela en el día, no de una vez. Si tienes problemas de riñón o corazón, pregúntale a tu médico cuánto te conviene.",
            style = MaterialTheme.typography.bodySmall
        )
    }
    Tarjeta(fondo = Lila) {
        Text("Sueño", style = MaterialTheme.typography.titleLarge)
        Text(textoMinutos(minutos), style = MaterialTheme.typography.displayMedium, color = Noche)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { elegirHora(context, dormir) { dormir = it; guardarHora("dormir", it) } },
                modifier = Modifier.weight(1f)
            ) { Text("Dormir ${textoHora(dormir)}") }
            OutlinedButton(
                onClick = { elegirHora(context, despertar) { despertar = it; guardarHora("despertar", it) } },
                modifier = Modifier.weight(1f)
            ) { Text("Despertar ${textoHora(despertar)}") }
        }
        Text(
            if (minutos in 7 * 60..9 * 60 + 30) "Bien: a un adulto le hacen falta 7 horas o más."
            else if (minutos < 7 * 60) "Es poco. A un adulto le hacen falta 7 horas o más."
            else "Es harto rato en cama. Con 7 a 9 horas suele bastar."
        )
        Button(
            onClick = { ponerAlarma(context, despertar) },
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) { Text("Poner alarma a las ${textoHora(despertar)}") }
        Text(
            "La alarma queda en el reloj de tu celular, todos los días. El aviso de la app es suave y no te va a despertar.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
