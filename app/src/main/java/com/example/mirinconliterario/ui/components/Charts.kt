/**
 * Mi Rincón Literario
 * Fichero: Charts.kt
 * Funcionalidad: Gráfico de barras reutilizable basado en Vico para las estadísticas.
 * Autora: Marta Gómez Palencia
 */
package com.example.mirinconliterario.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer

/** Gráfico de barras: una barra por etiqueta, con el color principal de la app. */
@Composable
fun BarChart(labels: List<String>, values: List<Number>, modifier: Modifier = Modifier) {
    val producer = remember { CartesianChartModelProducer() }
    LaunchedEffect(labels, values) {
        if (values.isNotEmpty()) producer.runTransaction { columnSeries { series(values) } }
    }
    val xFormatter = remember(labels) {
        CartesianValueFormatter { _, x, _ -> labels.getOrNull(x.toInt()).orEmpty() }
    }
    // Sin decimales en el eje vertical (son recuentos)
    val yFormatter = remember { CartesianValueFormatter { _, y, _ -> y.toInt().toString() } }
    val column = rememberLineComponent(fill = fill(MaterialTheme.colorScheme.primary), thickness = 24.dp)
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(ColumnCartesianLayer.ColumnProvider.series(column)),
            startAxis = VerticalAxis.rememberStart(
                valueFormatter = yFormatter,
                // Con valores pequeños, marcas de 1 en 1 para no repetir el mismo número
                itemPlacer = remember(values) {
                    if ((values.maxOfOrNull { it.toDouble() } ?: 0.0) <= 10.0) VerticalAxis.ItemPlacer.step({ 1.0 })
                    else VerticalAxis.ItemPlacer.step()
                }
            ),
            bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = xFormatter)
        ),
        modelProducer = producer,
        modifier = modifier.fillMaxWidth().height(200.dp)
    )
}
