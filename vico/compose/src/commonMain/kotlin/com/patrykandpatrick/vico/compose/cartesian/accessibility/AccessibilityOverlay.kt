/*
 * Copyright 2026 by Patryk Goworowski and Patrick Michalik.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.patrykandpatrick.vico.compose.cartesian.accessibility

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChart
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.VicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayerDimensions
import com.patrykandpatrick.vico.compose.common.getStart
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
internal data class AccessibilityMapping(
  val layerBounds: Rect,
  val xSpacing: Float,
  val startPadding: Float,
  val minX: Double,
  val xStep: Double,
  val layoutDirectionMultiplier: Float,
) {
  val isLtr: Boolean
    get() = layoutDirectionMultiplier > 0f

  fun visibleXRange(scroll: Float): ClosedFloatingPointRange<Double> {
    val fullRangeStart = minX - (startPadding / xSpacing) * xStep
    val start = fullRangeStart + (layoutDirectionMultiplier * scroll / xSpacing) * xStep
    val end = start + (layerBounds.width / xSpacing) * xStep
    return start..end
  }

  fun canvasX(x: Double, scroll: Float): Float {
    val drawingStart =
      layerBounds.getStart(isLtr) + layoutDirectionMultiplier * startPadding - scroll
    return drawingStart + layoutDirectionMultiplier * xSpacing * ((x - minX) / xStep).toFloat()
  }
}

internal fun AccessibilityMapping(
  layerBounds: Rect,
  layerDimensions: CartesianLayerDimensions,
  context: CartesianMeasuringContext,
): AccessibilityMapping =
  AccessibilityMapping(
    layerBounds = layerBounds,
    xSpacing = layerDimensions.xSpacing,
    startPadding = layerDimensions.startPadding,
    minX = context.ranges.minX,
    xStep = context.ranges.xStep,
    layoutDirectionMultiplier = context.layoutDirectionMultiplier.toFloat(),
  )

/**
 * Returns the number of consecutive _x_ values per interval, chosen so that an interval spans at
 * least [minIntervalWidthPx] on average.
 */
internal fun AccessibilityMapping.getIntervalGroupSize(
  xValues: List<Double>,
  minIntervalWidthPx: Float,
): Int {
  if (xValues.size < 2) return 1
  val averageDistancePx =
    xSpacing * ((xValues.last() - xValues.first()) / xStep / (xValues.size - 1)).toFloat()
  if (averageDistancePx <= 0f) return 1
  return ceil(minIntervalWidthPx / averageDistancePx).toInt().coerceIn(1, xValues.size)
}

@Composable
internal fun AccessibilityOverlay(
  chart: CartesianChart,
  model: CartesianChartModel,
  mapping: State<AccessibilityMapping?>,
  scrollState: VicoScrollState,
  measuringContext: State<CartesianMeasuringContext>,
) {
  val provider = chart.descriptionProvider ?: return
  if (model.models.isEmpty()) return

  val density = LocalDensity.current
  val allXValues = remember(chart, model) { chart.getXValues(model) }
  if (allXValues.isEmpty()) return

  val minIntervalWidthPx = with(density) { 48.dp.toPx() }

  val intervals by
    remember(allXValues, mapping, scrollState, minIntervalWidthPx) {
      derivedStateOf {
        val currentMapping = mapping.value ?: return@derivedStateOf emptyList<ChartInterval>()
        val scroll = scrollState.value
        val layerBounds = currentMapping.layerBounds
        if (layerBounds.isEmpty || currentMapping.xSpacing <= 0f || currentMapping.xStep <= 0.0) {
          return@derivedStateOf emptyList<ChartInterval>()
        }
        val visibleXRange = currentMapping.visibleXRange(scroll)
        if (
          visibleXRange.start > allXValues.last() || visibleXRange.endInclusive < allXValues.first()
        ) {
          return@derivedStateOf emptyList<ChartInterval>()
        }

        var fromIndex = allXValues.binarySearch(visibleXRange.start)
        if (fromIndex < 0) {
          fromIndex = -fromIndex - 1
        } else {
          while (fromIndex > 0 && allXValues[fromIndex - 1] >= visibleXRange.start) {
            fromIndex -= 1
          }
        }

        var toIndex = allXValues.binarySearch(visibleXRange.endInclusive)
        if (toIndex < 0) {
          toIndex = -toIndex - 2
        } else {
          while (
            toIndex < allXValues.size - 1 && allXValues[toIndex + 1] <= visibleXRange.endInclusive
          ) {
            toIndex += 1
          }
        }

        if (fromIndex > toIndex || fromIndex >= allXValues.size || toIndex < 0) {
          return@derivedStateOf emptyList<ChartInterval>()
        }

        // Group the x values into runs of equal length, anchored at the first x value, so that each
        // x value stays in the same interval while the chart is scrolled. When scrolling is
        // enabled, include one interval beyond each visible edge so that screen-reader focus can
        // step onto it and trigger a scroll.
        val groupSize = currentMapping.getIntervalGroupSize(allXValues, minIntervalWidthPx)
        val maxGroup = (allXValues.size - 1) / groupSize
        val edgeBuffer = if (scrollState.scrollEnabled) 1 else 0
        val firstGroup = (fromIndex / groupSize - edgeBuffer).coerceAtLeast(0)
        val lastGroup = (toIndex / groupSize + edgeBuffer).coerceAtMost(maxGroup)

        List(lastGroup - firstGroup + 1) { i ->
          val sliceStart = (firstGroup + i) * groupSize
          val sliceEnd = min(sliceStart + groupSize, allXValues.size) - 1
          val startX = allXValues[sliceStart]
          val endX = allXValues[sliceEnd]
          val startXBound =
            if (sliceStart == 0) {
              startX - currentMapping.xStep / 2.0
            } else {
              (allXValues[sliceStart - 1] + startX) / 2.0
            }
          val endXBound =
            if (sliceEnd == allXValues.lastIndex) {
              endX + currentMapping.xStep / 2.0
            } else {
              (endX + allXValues[sliceEnd + 1]) / 2.0
            }
          ChartInterval(
            startX = startX,
            endX = endX,
            startXBound = startXBound,
            endXBound = endXBound,
          )
        }
      }
    }

  // The measure block can run before recomposition, so it must use the intervals from which the
  // children were composed.
  val composedIntervals = intervals
  if (composedIntervals.isEmpty()) return

  Layout(
    content = {
      for (interval in composedIntervals) {
        Box(
          modifier =
            // Keep interval descriptions out of merging ancestors, such as clickable cards.
            Modifier.semantics(mergeDescendants = true) {
              val aggregation = chart.getAggregation(model, interval.startX..interval.endX)
              val description = provider.getIntervalDescription(measuringContext.value, aggregation)
              if (description.isNotEmpty()) {
                contentDescription = description.toString()
              }
            }
        )
      }
    },
    modifier =
      Modifier.fillMaxSize()
        // Occupy the layer bounds, and clip the interval nodes to them. The nodes are placed at
        // their actual positions, so those beyond the visible edges keep their size and lie outside
        // of the clip. Screen readers can then move focus onto them, and platforms that scroll the
        // focused node into view (such as Compose on iOS) scroll the chart.
        .layout { measurable, constraints ->
          val layerBounds = mapping.value?.layerBounds ?: Rect.Zero
          val placeable =
            measurable.measure(
              Constraints.fixed(
                layerBounds.width.roundToInt().coerceAtLeast(0),
                layerBounds.height.roundToInt().coerceAtLeast(0),
              )
            )
          layout(constraints.maxWidth, constraints.maxHeight) {
            placeable.place(layerBounds.left.roundToInt(), layerBounds.top.roundToInt())
          }
        }
        .clipToBounds()
        // Keep off-screen interval nodes next to the visible ones in the traversal order.
        .semantics { isTraversalGroup = true },
  ) { measurables, constraints ->
    val currentMapping = mapping.value
    val layerBounds = currentMapping?.layerBounds ?: Rect.Zero
    val scroll = scrollState.value

    val placeableData = measurables.mapIndexed { index, measurable ->
      val interval = composedIntervals[index]
      val c1 = currentMapping?.canvasX(interval.startXBound, scroll) ?: 0f
      val c2 = currentMapping?.canvasX(interval.endXBound, scroll) ?: 0f
      val leftInt = (min(c1, c2) - layerBounds.left).roundToInt()
      val rightInt = (max(c1, c2) - layerBounds.left).roundToInt()
      val placeable =
        measurable.measure(
          Constraints.fixed((rightInt - leftInt).coerceAtLeast(1), constraints.maxHeight)
        )
      placeable to leftInt
    }

    layout(constraints.maxWidth, constraints.maxHeight) {
      placeableData.forEach { (placeable, leftInt) -> placeable.place(leftInt, 0) }
    }
  }
}

private data class ChartInterval(
  val startX: Double,
  val endX: Double,
  val startXBound: Double,
  val endXBound: Double,
)
