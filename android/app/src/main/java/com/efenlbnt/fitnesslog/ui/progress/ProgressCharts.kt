package com.efenlbnt.fitnesslog.ui.progress

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.efenlbnt.fitnesslog.ui.components.LocalWeightUnit
import com.efenlbnt.fitnesslog.ui.components.currentLocale
import com.efenlbnt.fitnesslog.ui.components.formatSkeleton
import com.efenlbnt.fitnesslog.ui.components.formatWholeNumber
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.compose.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerRangeProvider
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.cartesian.rememberVicoScrollState
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.ProvideVicoTheme
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.component.ShapeComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.m3.common.rememberM3VicoTheme
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/*
 * Vico charts of the progress tab. Both take a non-empty list (the caller shows an empty state instead) and use the
 * entry index as x, so every week / workout gets the same width and the whole chart fits without scrolling. The y
 * values are converted to the [LocalWeightUnit], so the axis gets round numbers in that unit.
 */

private const val PAST_WEEK_ALPHA = 0.4f
private const val AREA_ALPHA = 0.3f
private const val VOLUME_LABEL_EVERY_WEEKS = 3
private const val ONE_REP_MAX_LABELS = 4
private const val ONE_REP_MAX_MIN_PADDING = 5.0
private const val ONE_REP_MAX_PADDING_FRACTION = 0.1
private const val ONE_REP_MAX_ROUNDING = 10.0

/** Column chart of [weeks] (oldest first); the last one, the current week, is highlighted. */
@Composable
internal fun WeeklyVolumeChart(weeks: List<DatedValue>, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val unit = LocalWeightUnit.current
    val model = remember(weeks, unit) {
        CartesianChartModel(ColumnCartesianLayerModel.build { series(weeks.map { unit.fromKg(it.valueKg) }) })
    }
    val currentColor = MaterialTheme.colorScheme.primary
    val columnProvider = remember(currentColor, weeks.size) {
        val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
        val pastColor = currentColor.copy(alpha = PAST_WEEK_ALPHA)
        CurrentWeekColumnProvider(
            pastWeek = LineComponent(fill = Fill(pastColor), thickness = 16.dp, shape = shape),
            currentWeek = LineComponent(fill = Fill(currentColor), thickness = 16.dp, shape = shape),
            currentWeekX = weeks.lastIndex.toDouble(),
        )
    }
    val weekFormatter = remember(weeks, locale) { indexDateFormatter(weeks, "MMMd", locale) }
    val volumeFormatter = remember(locale) { CartesianValueFormatter { _, y, _ -> formatWholeNumber(y, locale) } }
    // Labels every third week, ending with the current one.
    val itemPlacer = remember(weeks.size) {
        HorizontalAxis.ItemPlacer.aligned(
            spacing = { VOLUME_LABEL_EVERY_WEEKS },
            offset = { weeks.lastIndex % VOLUME_LABEL_EVERY_WEEKS },
        )
    }
    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberColumnCartesianLayer(columnProvider = columnProvider),
                startAxis = VerticalAxis.rememberStart(valueFormatter = volumeFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = weekFormatter, itemPlacer = itemPlacer),
            ),
            model = model,
            modifier = modifier,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
        )
    }
}

/** Line chart of the e1RM [points] (oldest first). A single point is drawn as a dot. */
@Composable
internal fun OneRepMaxChart(points: List<DatedValue>, modifier: Modifier = Modifier) {
    val locale = currentLocale()
    val unit = LocalWeightUnit.current
    val model = remember(points, unit) {
        CartesianChartModel(LineCartesianLayerModel.build { series(points.map { unit.fromKg(it.valueKg) }) })
    }
    val color = MaterialTheme.colorScheme.primary
    val line = LineCartesianLayer.rememberLine(
        fill = remember(color) { LineCartesianLayer.LineFill.single(Fill(color)) },
        areaFill = remember(color) {
            LineCartesianLayer.AreaFill.single(
                Fill(Brush.verticalGradient(listOf(color.copy(alpha = AREA_ALPHA), Color.Transparent))),
            )
        },
        pointProvider = remember(color) {
            LineCartesianLayer.PointProvider.single(
                LineCartesianLayer.Point(ShapeComponent(fill = Fill(color), shape = CircleShape), 8.dp),
            )
        },
    )
    // Over a year boundary, "Mar 4" would be ambiguous.
    val skeleton = if (points.first().date.year == points.last().date.year) "MMMd" else "yMMM"
    val dateFormatter = remember(points, locale) { indexDateFormatter(points, skeleton, locale) }
    val weightFormatter = remember(locale) { CartesianValueFormatter { _, y, _ -> formatWholeNumber(y, locale) } }
    val itemPlacer = remember(points.size) {
        if (points.size == 1) {
            // The x range is -1..1 (see OneRepMaxRangeProvider): label only the point in the middle.
            HorizontalAxis.ItemPlacer.aligned(spacing = { 2 }, offset = { 1 })
        } else {
            // About ONE_REP_MAX_LABELS date labels, ending with the latest workout.
            val spacing = ceil(points.size / ONE_REP_MAX_LABELS.toDouble()).toInt()
            HorizontalAxis.ItemPlacer.aligned(spacing = { spacing }, offset = { points.lastIndex % spacing })
        }
    }
    ProvideVicoTheme(rememberM3VicoTheme()) {
        CartesianChartHost(
            chart = rememberCartesianChart(
                rememberLineCartesianLayer(
                    lineProvider = LineCartesianLayer.LineProvider.series(line),
                    rangeProvider = OneRepMaxRangeProvider,
                ),
                startAxis = VerticalAxis.rememberStart(valueFormatter = weightFormatter),
                bottomAxis = HorizontalAxis.rememberBottom(valueFormatter = dateFormatter, itemPlacer = itemPlacer),
            ),
            model = model,
            modifier = modifier,
            scrollState = rememberVicoScrollState(scrollEnabled = false),
        )
    }
}

/** Formats the x value (an index into [values]) as the date of that entry. */
private fun indexDateFormatter(values: List<DatedValue>, skeleton: String, locale: Locale) =
    CartesianValueFormatter { _, x, _ ->
        // Vico throws on blank labels and may format x values outside the data (e.g. the padding of a single point
        // while measuring), so those get the nearest entry's date.
        formatSkeleton(values[x.roundToInt().coerceIn(values.indices)].date, skeleton, locale)
    }

/** Highlights the column at [currentWeekX]. */
private class CurrentWeekColumnProvider(
    private val pastWeek: LineComponent,
    private val currentWeek: LineComponent,
    private val currentWeekX: Double,
) : ColumnCartesianLayer.ColumnProvider {
    override fun getColumn(entry: ColumnCartesianLayerModel.Entry, extraStore: ExtraStore): LineComponent =
        if (entry.x == currentWeekX) currentWeek else pastWeek

    override fun getWidestSeriesColumn(seriesKey: Any, seriesIndex: Int, extraStore: ExtraStore): LineComponent =
        pastWeek
}

/**
 * Y range around the data instead of from 0, so progress is visible, rounded to whole multiples of 10. Padding
 * keeps a single point (or a flat line) inside a non-empty range; a single point is also centered horizontally
 * (the x positions around it are not labeled, see the item placer).
 */
private object OneRepMaxRangeProvider : CartesianLayerRangeProvider {
    override fun getMinX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
        if (minX == maxX) minX - 1 else minX

    override fun getMaxX(minX: Double, maxX: Double, extraStore: ExtraStore): Double =
        if (minX == maxX) maxX + 1 else maxX

    override fun getMinY(minY: Double, maxY: Double, extraStore: ExtraStore): Double =
        (floor((minY - padding(minY, maxY)) / ONE_REP_MAX_ROUNDING) * ONE_REP_MAX_ROUNDING).coerceAtLeast(0.0)

    override fun getMaxY(minY: Double, maxY: Double, extraStore: ExtraStore): Double =
        ceil((maxY + padding(minY, maxY)) / ONE_REP_MAX_ROUNDING) * ONE_REP_MAX_ROUNDING

    private fun padding(minY: Double, maxY: Double) =
        maxOf((maxY - minY) * ONE_REP_MAX_PADDING_FRACTION, ONE_REP_MAX_MIN_PADDING)
}
