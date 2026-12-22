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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.patrykandpatrick.vico.compose.cartesian.CartesianChart
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.CartesianDrawingContext
import com.patrykandpatrick.vico.compose.cartesian.CartesianMeasuringContext
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.VicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.VicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartRanges
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.compose.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.LineCartesianLayerModel
import com.patrykandpatrick.vico.compose.cartesian.data.MutableCartesianChartRanges
import com.patrykandpatrick.vico.compose.cartesian.layer.CartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.LineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.layer.MutableCartesianLayerDimensions
import com.patrykandpatrick.vico.compose.cartesian.marker.CartesianMarker
import com.patrykandpatrick.vico.compose.common.Fill
import com.patrykandpatrick.vico.compose.common.component.LineComponent
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import com.patrykandpatrick.vico.compose.common.data.MutableExtraStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
@Suppress("DEPRECATION")
class CartesianChartSemanticsTest {

  private val wholeNumberFormatter = CartesianValueFormatter { _, value, _ ->
    value.toInt().toString()
  }

  private val provider =
    CartesianDescriptionProvider.default(
      xValueFormatter = wholeNumberFormatter,
      yValueFormatter = wholeNumberFormatter,
    )

  private fun createLineLayer() =
    LineCartesianLayer(
      lineProvider =
        LineCartesianLayer.LineProvider.series(
          LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill.Black))
        )
    )

  private fun createColumnLayer() =
    ColumnCartesianLayer(
      columnProvider = ColumnCartesianLayer.ColumnProvider.series(LineComponent(Fill.Black))
    )

  @Test
  fun initialDisplayPopulatesChartSummaryAndIntervalNodes() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(10, 20, 30, 40, 50)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    onNodeWithContentDescription(
        "Line chart. X from 0 to 4. Min: 10 at 0, max: 50 at 4, first: 10, last: 50 (change: +40)."
      )
      .assertExists()

    onNodeWithContentDescription("X: 0. Y: 10.").assertExists()
    onNodeWithContentDescription("X: 1. Y: 20.").assertExists()
    onNodeWithContentDescription("X: 2. Y: 30.").assertExists()
    onNodeWithContentDescription("X: 3. Y: 40.").assertExists()
    onNodeWithContentDescription("X: 4. Y: 50.").assertExists()
  }

  @Test
  fun modelUpdateUpdatesSummaryAndIntervalNodes() = runComposeUiTest {
    var model by
      mutableStateOf(
        CartesianChartModel(
          LineCartesianLayerModel.build {
            series(10, 20, 30)
          }
        )
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    onNodeWithContentDescription(
        "Line chart. X from 0 to 2. Min: 10 at 0, max: 30 at 2, first: 10, last: 30 (change: +20)."
      )
      .assertExists()
    onNodeWithContentDescription("X: 0. Y: 10.").assertExists()
    onNodeWithContentDescription("X: 1. Y: 20.").assertExists()
    onNodeWithContentDescription("X: 2. Y: 30.").assertExists()

    model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(15, 25, 35, 45)
        }
      )

    waitForIdle()

    onNodeWithContentDescription(
        "Line chart. X from 0 to 3. Min: 15 at 0, max: 45 at 3, first: 15, last: 45 (change: +30)."
      )
      .assertExists()
    onNodeWithContentDescription("X: 0. Y: 15.").assertExists()
    onNodeWithContentDescription("X: 1. Y: 25.").assertExists()
    onNodeWithContentDescription("X: 2. Y: 35.").assertExists()
    onNodeWithContentDescription("X: 3. Y: 45.").assertExists()
  }

  @Test
  fun scrollingUpdatesVisibleIntervalNodes() = runComposeUiTest {
    val values = (0..50).map { it * 10 }
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(values)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(300.dp, 300.dp),
      )
    }

    waitForIdle()

    onNodeWithContentDescription("X: 0 to 1.", substring = true).assertExists()

    kotlinx.coroutines.runBlocking {
      scrollState.scroll(Scroll.Absolute.End)
    }
    waitForIdle()

    val initialNodeExists =
      onAllNodes(hasContentDescription("X: 0 to 1.", substring = true))
        .fetchSemanticsNodes()
        .isNotEmpty()

    assertTrue(
      !initialNodeExists,
      "Initial point should no longer be in visible interval nodes after scrolling",
    )

    val lastXRegex = Regex("""^X: (\d+ to )?50\.""")
    val endNodeExists =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().any { node ->
        node.config[SemanticsProperties.ContentDescription].any(lastXRegex::containsMatchIn)
      }

    assertTrue(endNodeExists, "Last point should be in visible interval nodes after scrolling")
  }

  @Test
  fun intervalsHaveUniformSizeAndStayFixedWhileScrolling() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..59).toList()) })
    val layer =
      LineCartesianLayer(
        lineProvider =
          LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill.Black))
          ),
        pointSpacing = 32.dp,
      )
    val chart = CartesianChart(layer, descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(400.dp, 200.dp),
      )
    }

    val xRangeRegex = Regex("""^X: (\d+)(?: to (\d+))?\.""")
    for (scroll in listOf(0f, 37f, 500f)) {
      kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Absolute.pixels(scroll)) }
      waitForIdle()
      val xRanges =
        onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().map { node
          ->
          val match =
            xRangeRegex.find(node.config[SemanticsProperties.ContentDescription].first())!!
          val start = match.groupValues[1].toInt()
          start to (match.groupValues[2].toIntOrNull() ?: start)
        }
      assertTrue(xRanges.isNotEmpty())
      xRanges.forEach { (start, end) ->
        assertEquals(0, start % 2, "Scroll $scroll: $xRanges")
        assertEquals(start + 1, end, "Scroll $scroll: $xRanges")
      }
    }
  }

  @Test
  fun intervalGroupSizeCoversMinimumWidth() {
    fun getGroupSize(xSpacing: Float, xValues: List<Double> = (0..9).map(Int::toDouble)) =
      AccessibilityMapping(
          layerBounds = Rect(0f, 0f, 400f, 200f),
          xSpacing = xSpacing,
          startPadding = 0f,
          minX = 0.0,
          xStep = 1.0,
          layoutDirectionMultiplier = 1f,
        )
        .getIntervalGroupSize(xValues, minIntervalWidthPx = 48f)

    assertEquals(2, getGroupSize(32f))
    assertEquals(1, getGroupSize(48f))
    assertEquals(1, getGroupSize(130f))
    assertEquals(5, getGroupSize(10f))
    assertEquals(1, getGroupSize(32f, listOf(3.0)))
    assertEquals(1, getGroupSize(16f, listOf(0.0, 4.0, 8.0)))
  }

  @Test
  fun intervalCountChangesWhileScrollingWithoutRecomposition() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..40).toList()) })
    val layer =
      LineCartesianLayer(
        lineProvider =
          LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill.Black))
          ),
        pointSpacing = 130.dp,
      )
    val chart = CartesianChart(layer, descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)
    mainClock.autoAdvance = false

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(400.dp, 200.dp),
      )
    }

    mainClock.advanceTimeByFrame()
    mainClock.advanceTimeByFrame()

    // Apply each scroll step before the next frame, so that layout can run before recomposition.
    val intervalCounts = mutableSetOf<Int>()
    repeat(80) {
      kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Relative.pixels(23f)) }
      waitForIdle()
      mainClock.advanceTimeByFrame()
      intervalCounts +=
        onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().size
    }

    assertTrue(intervalCounts.size > 1, "The interval count should change while scrolling.")
  }

  @Test
  fun intervalNodesAreNotMergedIntoClickableAncestor() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..29).toList()) })
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      Box(Modifier.testTag("card").clickable {}) {
        CartesianChartHost(
          chart = chart,
          model = model,
          modifier = Modifier.size(400.dp, 200.dp),
        )
      }
    }

    waitForIdle()

    val cardDescriptions =
      onNodeWithTag("card")
        .fetchSemanticsNode()
        .config
        .getOrNull(SemanticsProperties.ContentDescription)
        .orEmpty()
    assertEquals(1, cardDescriptions.size)
    assertTrue(cardDescriptions.single().startsWith("Line chart."))
    assertTrue(
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().size > 1
    )
  }

  @Test
  fun chartXValuesCombineLayers() {
    val chart = CartesianChart(createColumnLayer(), createLineLayer())
    val model =
      CartesianChartModel(
        ColumnCartesianLayerModel.build { series(listOf(0, 1, 2), listOf(1, 1, 1)) },
        LineCartesianLayerModel.build { series(listOf(1, 2, 3.5), listOf(1, 1, 1)) },
      )

    assertEquals(listOf(0.0, 1.0, 2.0, 3.5), chart.getXValues(model))
  }

  @Test
  fun whenDescriptionProviderIsNullNoAccessibilityNodesAreProduced() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(10, 20, 30)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = null)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    onAllNodes(hasContentDescription("Line chart", substring = true)).assertCountEquals(0)
    onAllNodes(hasContentDescription("X:", substring = true)).assertCountEquals(0)
  }

  @Test
  fun zoomOutMatchesFreshComposition() = runComposeUiTest {
    val values = (0..59).map { it * 10 }
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(values)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)
    val zoomState1 =
      VicoZoomState(
        zoomEnabled = true,
        initialZoom = Zoom.fixed(1f),
        minZoom = Zoom.fixed(0.1f),
        maxZoom = Zoom.fixed(10f),
      )
    val zoomState2 =
      VicoZoomState(
        zoomEnabled = true,
        initialZoom = Zoom.fixed(0.4f),
        minZoom = Zoom.fixed(0.1f),
        maxZoom = Zoom.fixed(10f),
      )

    var showFresh by mutableStateOf(false)

    setContent {
      if (!showFresh) {
        CartesianChartHost(
          chart = chart,
          model = model,
          zoomState = zoomState1,
          modifier = Modifier.size(400.dp, 220.dp),
        )
      } else {
        CartesianChartHost(
          chart = chart,
          model = model,
          zoomState = zoomState2,
          modifier = Modifier.size(400.dp, 220.dp),
        )
      }
    }

    waitForIdle()

    kotlinx.coroutines.runBlocking {
      zoomState1.zoom(Zoom.fixed(0.4f))
    }
    waitForIdle()

    val zoomedNodes =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes()
    val zoomedDescriptions = zoomedNodes.map {
      it.config[SemanticsProperties.ContentDescription].first()
    }
    val zoomedBounds = zoomedNodes.map { it.boundsInRoot.left to it.boundsInRoot.width }

    showFresh = true
    waitForIdle()

    val freshNodes = onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes()
    val freshDescriptions = freshNodes.map {
      it.config[SemanticsProperties.ContentDescription].first()
    }
    val freshBounds = freshNodes.map { it.boundsInRoot.left to it.boundsInRoot.width }

    assertTrue(freshDescriptions.isNotEmpty())
    assertEquals(freshDescriptions, zoomedDescriptions)
    assertEquals(freshBounds.size, zoomedBounds.size)
    for (i in freshBounds.indices) {
      assertEquals(freshBounds[i].first, zoomedBounds[i].first, 1f)
      assertEquals(freshBounds[i].second, zoomedBounds[i].second, 1f)
    }
  }

  @Test
  fun intervalNodeCountDoesNotExceedMaxIntervals() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series((0..50).toList())
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(200.dp, 200.dp),
      )
    }

    waitForIdle()
    val nodeCount =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().size

    // Up to 4 visible intervals (200 dp / 48 dp) plus 1 edge-buffer interval beyond the end.
    assertTrue(nodeCount in 1..5)
  }

  @Test
  fun intervalNodesHaveDistinctAndAccurateBounds() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(10, 20, 30)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    waitForIdle()

    val node0 = onNodeWithContentDescription("X: 0. Y: 10.").fetchSemanticsNode()
    val node1 = onNodeWithContentDescription("X: 1. Y: 20.").fetchSemanticsNode()
    val node2 = onNodeWithContentDescription("X: 2. Y: 30.").fetchSemanticsNode()

    assertTrue(node0.boundsInRoot.left < node1.boundsInRoot.left)
    assertTrue(node1.boundsInRoot.left < node2.boundsInRoot.left)
    assertEquals(node0.boundsInRoot.right, node1.boundsInRoot.left, 1f)
    assertEquals(node1.boundsInRoot.right, node2.boundsInRoot.left, 1f)
    assertTrue(node0.boundsInRoot.width > 0f)
    assertTrue(node1.boundsInRoot.width > 0f)
    assertTrue(node2.boundsInRoot.width > 0f)
    assertTrue(node0.boundsInRoot.width < node2.boundsInRoot.right - node0.boundsInRoot.left)
    assertTrue(node1.boundsInRoot.width < node2.boundsInRoot.right - node0.boundsInRoot.left)
    assertTrue(node2.boundsInRoot.width < node2.boundsInRoot.right - node0.boundsInRoot.left)
    assertEquals(node0.boundsInRoot.width, node2.boundsInRoot.width, 1f)
  }

  @Test
  fun intervalNodesHaveDistinctWidthsForNonUniformSpacing() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(listOf(0.0, 1.0, 5.0), listOf(10, 20, 30))
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    waitForIdle()

    val node0 = onNodeWithContentDescription("X: 0. Y: 10.").fetchSemanticsNode()
    val node1 = onNodeWithContentDescription("X: 1. Y: 20.").fetchSemanticsNode()
    val node2 = onNodeWithContentDescription("X: 5. Y: 30.").fetchSemanticsNode()

    assertTrue(node0.boundsInRoot.left < node1.boundsInRoot.left)
    assertTrue(node1.boundsInRoot.left < node2.boundsInRoot.left)
    assertEquals(node0.boundsInRoot.right, node1.boundsInRoot.left, 1f)
    assertEquals(node1.boundsInRoot.right, node2.boundsInRoot.left, 1f)
    assertTrue(node0.boundsInRoot.width < node1.boundsInRoot.width)
  }

  @Test
  fun rtlLayoutMirrorsIntervalNodePositions() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(10, 20, 30)
        }
      )
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)

    setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CartesianChartHost(
          chart = chart,
          model = model,
          modifier = Modifier.size(600.dp, 300.dp),
        )
      }
    }

    waitForIdle()

    val node0 = onNodeWithContentDescription("X: 0. Y: 10.").fetchSemanticsNode()
    val node1 = onNodeWithContentDescription("X: 1. Y: 20.").fetchSemanticsNode()
    val node2 = onNodeWithContentDescription("X: 2. Y: 30.").fetchSemanticsNode()

    assertTrue(node0.boundsInRoot.left > node1.boundsInRoot.left)
    assertTrue(node1.boundsInRoot.left > node2.boundsInRoot.left)
    assertTrue(node0.boundsInRoot.width > 0f)
    assertTrue(node1.boundsInRoot.width > 0f)
    assertTrue(node2.boundsInRoot.width > 0f)
  }

  @Test
  fun modelUpdateChangingXSpacingMatchesFreshComposition() = runComposeUiTest {
    val model1 =
      CartesianChartModel(
        ColumnCartesianLayerModel.build {
          series(10, 20, 30, 40)
        }
      )
    val model2 =
      CartesianChartModel(
        ColumnCartesianLayerModel.build {
          series(10, 20, 30, 40)
          series(20, 30, 40, 50)
          series(30, 40, 50, 60)
        }
      )
    val chart = CartesianChart(createColumnLayer(), descriptionProvider = provider)

    var currentModel by mutableStateOf(model1)
    var showFresh by mutableStateOf(false)

    setContent {
      if (!showFresh) {
        CartesianChartHost(
          chart = chart,
          model = currentModel,
          modifier = Modifier.size(400.dp, 220.dp),
        )
      } else {
        CartesianChartHost(
          chart = chart,
          model = model2,
          modifier = Modifier.size(400.dp, 220.dp),
        )
      }
    }

    waitForIdle()
    currentModel = model2
    waitForIdle()

    val updatedNodes =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes()
    val updatedDescriptions = updatedNodes.map {
      it.config[SemanticsProperties.ContentDescription].first()
    }
    val updatedBounds = updatedNodes.map { it.boundsInRoot.left to it.boundsInRoot.width }

    showFresh = true
    waitForIdle()

    val freshNodes = onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes()
    val freshDescriptions = freshNodes.map {
      it.config[SemanticsProperties.ContentDescription].first()
    }
    val freshBounds = freshNodes.map { it.boundsInRoot.left to it.boundsInRoot.width }

    assertTrue(freshDescriptions.isNotEmpty())
    assertEquals(freshDescriptions, updatedDescriptions)
    assertEquals(freshBounds.size, updatedBounds.size)
    for (i in freshBounds.indices) {
      assertEquals(freshBounds[i].first, updatedBounds[i].first, 1f)
      assertEquals(freshBounds[i].second, updatedBounds[i].second, 1f)
    }
  }

  @Test
  fun providerChangeUpdatesDescriptions() = runComposeUiTest {
    val model =
      CartesianChartModel(
        LineCartesianLayerModel.build {
          series(10, 20, 30)
        }
      )
    val customProvider =
      CartesianDescriptionProvider.default(
        xValueFormatter = wholeNumberFormatter,
        yValueFormatter = wholeNumberFormatter,
        seriesLabel = { _, _, _ -> "Custom series" },
      )
    var chart by mutableStateOf(CartesianChart(createLineLayer(), descriptionProvider = provider))

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    waitForIdle()
    onNodeWithContentDescription(
        "Line chart. X from 0 to 2. Min: 10 at 0, max: 30 at 2, first: 10, last: 30 (change: +20)."
      )
      .assertExists()

    chart = chart.copy(descriptionProvider = customProvider)
    waitForIdle()

    onNodeWithContentDescription(
        "Line chart. X from 0 to 2. Custom series: Min: 10 at 0, max: 30 at 2, first: 10, last: 30 (change: +20)."
      )
      .assertExists()
    onNodeWithContentDescription("X: 0. Custom series: Y: 10.").assertExists()
    onNodeWithContentDescription("X: 1. Custom series: Y: 20.").assertExists()
    onNodeWithContentDescription("X: 2. Custom series: Y: 30.").assertExists()

    chart = chart.copy(descriptionProvider = null)
    waitForIdle()

    onAllNodes(hasContentDescription("Line chart", substring = true)).assertCountEquals(0)
    onAllNodes(hasContentDescription("X:", substring = true)).assertCountEquals(0)
  }

  @Test
  fun multiLayerModelOrderDiffersFromLayerOrder() = runComposeUiTest {
    val columnLayer = createColumnLayer()
    val lineLayer = createLineLayer()
    val chart = CartesianChart(columnLayer, lineLayer, descriptionProvider = provider)

    val lineModel = LineCartesianLayerModel.build { series(10, 20) }
    val columnModel = ColumnCartesianLayerModel.build {
      series(30, 40)
      series(50, 60)
    }
    val model = CartesianChartModel(listOf(lineModel, columnModel))

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    waitForIdle()

    onNodeWithContentDescription("Series 1: Min: 30 at 0, max: 40 at 1", substring = true)
      .assertExists()
    onNodeWithContentDescription("Series 2: Min: 50 at 0, max: 60 at 1", substring = true)
      .assertExists()
    onNodeWithContentDescription("Series 3: Min: 10 at 0, max: 20 at 1", substring = true)
      .assertExists()

    onNodeWithContentDescription("X: 0. Series 1: Y: 30. Series 2: Y: 50. Series 3: Y: 10.")
      .assertExists()
    onNodeWithContentDescription("X: 1. Series 1: Y: 40. Series 2: Y: 60. Series 3: Y: 20.")
      .assertExists()
  }

  @Test
  fun customLayerContributesIntervals() = runComposeUiTest {
    val customLayer = CustomCartesianLayer()
    val lineLayer = createLineLayer()
    val chart = CustomCartesianChart(customLayer, lineLayer, descriptionProvider = provider)

    val customModel = CustomLayerModel()
    val lineModel = LineCartesianLayerModel.build { series(20, 30, 40) }
    val model = CartesianChartModel(customModel, lineModel)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        modifier = Modifier.size(600.dp, 300.dp),
      )
    }

    waitForIdle()

    onNodeWithContentDescription(
        "Series 1: Min: 5 at 0, max: 15 at 2, first: 5, last: 15 (change: +10).",
        substring = true,
      )
      .assertExists()
    onNodeWithContentDescription(
        "Series 2: Min: 20 at 0, max: 40 at 2, first: 20, last: 40 (change: +20).",
        substring = true,
      )
      .assertExists()

    onNodeWithContentDescription("X: 0. Series 1: Y: 5. Series 2: Y: 20.").assertExists()
    onNodeWithContentDescription("X: 1. Series 1: Y: 10. Series 2: Y: 30.").assertExists()
    onNodeWithContentDescription("X: 2. Series 1: Y: 15. Series 2: Y: 40.").assertExists()
  }

  @Test
  fun scrollSemanticsExposeAxisRangeScrollByAndPaging() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..50).toList()) })
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(300.dp, 200.dp).testTag("chart"),
      )
    }

    waitForIdle()

    val startNode = onNodeWithTag("chart").fetchSemanticsNode()
    val range = startNode.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange)
    assertTrue(range != null && range.maxValue() > 0f)
    assertEquals(0f, range.value(), 0.5f)
    assertTrue(startNode.config.getOrNull(SemanticsActions.PageLeft) == null)
    val pageRight = startNode.config.getOrNull(SemanticsActions.PageRight)
    assertTrue(pageRight != null)

    assertTrue(pageRight.action!!.invoke())
    waitForIdle()
    assertTrue(scrollState.value > 0f)

    val midNode = onNodeWithTag("chart").fetchSemanticsNode()
    assertTrue(midNode.config.getOrNull(SemanticsActions.PageLeft) != null)
    assertTrue(midNode.config.getOrNull(SemanticsActions.PageRight) != null)

    val beforeScrollBy = scrollState.value
    val scrollBy = midNode.config.getOrNull(SemanticsActions.ScrollBy)
    assertTrue(scrollBy != null)
    assertTrue(scrollBy.action!!.invoke(50f, 0f))
    waitForIdle()
    assertEquals(beforeScrollBy + 50f, scrollState.value, 1f)

    kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Absolute.End) }
    waitForIdle()

    val endNode = onNodeWithTag("chart").fetchSemanticsNode()
    assertTrue(endNode.config.getOrNull(SemanticsActions.PageLeft) != null)
    assertTrue(endNode.config.getOrNull(SemanticsActions.PageRight) == null)
    assertTrue(endNode.config[SemanticsActions.PageLeft].action!!.invoke())
    waitForIdle()
    assertTrue(scrollState.value < scrollState.maxValue)
  }

  @Test
  fun scrollSemanticsOmittedWhenScrollDisabled() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..50).toList()) })
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = false)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(300.dp, 200.dp).testTag("chart"),
      )
    }

    waitForIdle()

    val node = onNodeWithTag("chart").fetchSemanticsNode()
    assertTrue(node.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) == null)
    assertTrue(node.config.getOrNull(SemanticsActions.ScrollBy) == null)
    assertTrue(node.config.getOrNull(SemanticsActions.PageLeft) == null)
    assertTrue(node.config.getOrNull(SemanticsActions.PageRight) == null)
  }

  @Test
  fun rtlScrollSemanticsExposeCorrectPagingAndScrollBy() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..50).toList()) })
    val chart = CartesianChart(createLineLayer(), descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CartesianChartHost(
          chart = chart,
          model = model,
          scrollState = scrollState,
          modifier = Modifier.size(300.dp, 200.dp).testTag("chart"),
        )
      }
    }

    waitForIdle()

    val startNode = onNodeWithTag("chart").fetchSemanticsNode()
    val range = startNode.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange)
    assertTrue(range != null && range.maxValue() > 0f)
    assertEquals(0f, range.value(), 0.5f)
    assertTrue(startNode.config.getOrNull(SemanticsActions.PageRight) == null)
    val pageLeft = startNode.config.getOrNull(SemanticsActions.PageLeft)
    assertTrue(pageLeft != null)

    assertTrue(pageLeft.action!!.invoke())
    waitForIdle()
    assertTrue(scrollState.value < 0f)
    assertTrue(range.value() > 0f)

    val midNode = onNodeWithTag("chart").fetchSemanticsNode()
    assertTrue(midNode.config.getOrNull(SemanticsActions.PageRight) != null)
  }

  @Test
  fun scrollableChartExposesOneBufferIntervalBeyondVisibleEdges() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..39).toList()) })
    val layer =
      LineCartesianLayer(
        lineProvider =
          LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill.Black))
          ),
        pointSpacing = 100.dp,
      )
    val chart = CartesianChart(layer, descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(400.dp, 200.dp),
      )
    }

    waitForIdle()

    val xRegex = Regex("""^X: (\d+)\.""")
    fun visibleIntervalXs(): List<Int> =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().map { node ->
        xRegex
          .find(node.config[SemanticsProperties.ContentDescription].first())!!
          .groupValues[1]
          .toInt()
      }

    // At scroll = 0 with 400 dp width and 100 dp spacing, x = 0..4 are visible; x = 5 is the
    // trailing edge buffer.
    val atStart = visibleIntervalXs()
    assertEquals(0, atStart.first())
    assertTrue(atStart.last() >= 5, "Expected trailing edge-buffer interval, got $atStart")

    // Scroll to the middle: expect one buffer interval before the first visible x and one after.
    kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Absolute.pixels(1000f)) }
    waitForIdle()
    val inMiddle = visibleIntervalXs()
    assertTrue(inMiddle.first() <= 9, "Expected leading edge-buffer interval, got $inMiddle")
    assertTrue(inMiddle.last() >= 15, "Expected trailing edge-buffer interval, got $inMiddle")

    // At scroll = End, no buffer beyond the last x (39).
    kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Absolute.End) }
    waitForIdle()
    val atEnd = visibleIntervalXs()
    assertEquals(39, atEnd.last())
  }

  @Test
  fun edgeBufferIntervalsKeepTheirGeometryOutsideTheClippedLayer() = runComposeUiTest {
    val model = CartesianChartModel(LineCartesianLayerModel.build { series((0..39).toList()) })
    val layer =
      LineCartesianLayer(
        lineProvider =
          LineCartesianLayer.LineProvider.series(
            LineCartesianLayer.Line(LineCartesianLayer.LineFill.single(Fill.Black))
          ),
        pointSpacing = 100.dp,
      )
    val chart = CartesianChart(layer, descriptionProvider = provider)
    val scrollState = VicoScrollState(scrollEnabled = true)

    setContent {
      CartesianChartHost(
        chart = chart,
        model = model,
        scrollState = scrollState,
        modifier = Modifier.size(400.dp, 200.dp),
      )
    }

    kotlinx.coroutines.runBlocking { scrollState.scroll(Scroll.Absolute.pixels(1000f)) }
    waitForIdle()

    val nodes =
      onAllNodes(hasContentDescription("X:", substring = true)).fetchSemanticsNodes().sortedBy {
        it.positionInRoot.x
      }
    val layerBounds = nodes.first().parent!!.boundsInRoot

    val leading = nodes.first()
    val trailing = nodes.last()
    // The edge-buffer nodes keep their full width and lie beyond the layer, so screen readers that
    // scroll the focused node into view can do so.
    assertTrue(
      leading.size.width > 1 && leading.positionInRoot.x + leading.size.width <= layerBounds.left
    )
    assertTrue(trailing.size.width > 1 && trailing.positionInRoot.x >= layerBounds.right)
    // Their visible bounds are clipped to the layer, so they don't cover the axes.
    assertTrue(leading.boundsInRoot.width == 0f && trailing.boundsInRoot.width == 0f)
    nodes.forEach {
      assertTrue(
        it.boundsInRoot.left >= layerBounds.left && it.boundsInRoot.right <= layerBounds.right
      )
    }
    // Off-screen nodes are ordered next to the visible intervals, not the rest of the screen.
    assertEquals(
      true,
      nodes.first().parent!!.config.getOrNull(SemanticsProperties.IsTraversalGroup),
    )
  }

  private class CustomLayerModel(
    override val minX: Double = 0.0,
    override val maxX: Double = 2.0,
    override val minY: Double = 5.0,
    override val maxY: Double = 15.0,
    override val extraStore: ExtraStore = ExtraStore.Empty,
  ) : CartesianLayerModel {
    override fun getXDeltaGcd(): Double = 1.0

    override fun copy(extraStore: ExtraStore): CartesianLayerModel = this

    override fun equals(other: Any?): Boolean = other is CustomLayerModel

    override fun hashCode(): Int = javaClass.hashCode()
  }

  private class CustomCartesianLayer : CartesianLayer<CustomLayerModel> {
    override val markerTargets: Map<Double, List<CartesianMarker.Target>> = emptyMap()

    override fun draw(
      context: CartesianDrawingContext,
      model: CustomLayerModel,
    ) {}

    override fun updateDimensions(
      context: CartesianMeasuringContext,
      dimensions: MutableCartesianLayerDimensions,
      model: CustomLayerModel,
    ) {
      dimensions.ensureValuesAtLeast(xSpacing = 50f)
    }

    override fun updateChartRanges(
      chartRanges: MutableCartesianChartRanges,
      model: CustomLayerModel,
    ) {
      chartRanges.tryUpdate(model.minX, model.maxX, model.minY, model.maxY, null)
    }

    override fun prepareForTransformation(
      model: CustomLayerModel?,
      ranges: CartesianChartRanges,
      extraStore: MutableExtraStore,
    ) {}

    override suspend fun transform(extraStore: MutableExtraStore, fraction: Float) {}

    override fun getSeriesCount(model: CustomLayerModel): Int = 1

    override fun getXValues(model: CustomLayerModel): List<Double> = listOf(0.0, 1.0, 2.0)

    override fun getAggregation(
      model: CustomLayerModel,
      xRange: ClosedFloatingPointRange<Double>,
    ): CartesianLayerAggregation? {
      val entries =
        listOf(
            LineCartesianLayerModel.Entry(0.0, 5.0),
            LineCartesianLayerModel.Entry(1.0, 10.0),
            LineCartesianLayerModel.Entry(2.0, 15.0),
          )
          .filter { it.x in xRange }
      if (entries.isEmpty()) return null
      val min = entries.minBy { it.y }
      val max = entries.maxBy { it.y }
      val first = entries.first()
      val last = entries.last()
      return LineCartesianLayerAggregation(
        series =
          listOf(
            LineCartesianLayerAggregation.Series(
              key = "customKey",
              index = 0,
              min = min,
              max = max,
              first = first,
              last = last,
              count = entries.size,
            )
          ),
        verticalAxisPosition = null,
      )
    }
  }

  private class CustomCartesianChart(
    customLayer: CustomCartesianLayer,
    lineLayer: LineCartesianLayer,
    descriptionProvider: CartesianDescriptionProvider?,
  ) : CartesianChart(customLayer, lineLayer, descriptionProvider = descriptionProvider) {
    override fun CartesianChartModel.forEachWithLayer(consumer: ModelAndLayerConsumer) {
      val freeModels = models.toMutableList()
      layers.forEach { layer ->
        when (layer) {
          is CustomCartesianLayer -> freeModels.consume(layer, consumer)
          is LineCartesianLayer -> freeModels.consume(layer, consumer)
          else -> throw IllegalArgumentException("Unexpected layer")
        }
      }
    }
  }
}
