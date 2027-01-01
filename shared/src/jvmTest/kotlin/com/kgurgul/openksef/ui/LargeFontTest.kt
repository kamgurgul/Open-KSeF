/*
 * Copyright KG Soft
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

package com.kgurgul.openksef.ui

import androidx.compose.foundation.layout.width
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.kgurgul.openksef.ui.components.SegmentLabel
import com.kgurgul.openksef.ui.theme.OpenKsefTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** Texts that have to stay readable with the largest system font. */
@OptIn(ExperimentalTestApi::class)
class LargeFontTest {

    @Test
    fun segmentLabel_selected_fitsNextToTheCheckMark() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                OpenKsefTheme { Segments(selected = "PRODUCTION") }
            }
        }

        val button = onNode(isSelected()).getUnclippedBoundsInRoot()
        val label = onNodeWithText("PRODUCTION", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue(label.right <= button.right - 4.dp, "label $label in button $button")
        assertTrue(label.width > 60.dp, "label $label")
    }

    @Test
    fun segmentLabel_short_growsWithTheFont() = runComposeUiTest {
        setContent {
            OpenKsefTheme {
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 1f)) {
                    Segments(selected = "A")
                }
                CompositionLocalProvider(LocalDensity provides Density(1f, fontScale = 2f)) {
                    Segments(selected = "B")
                }
            }
        }

        val labels = onAllNodesWithText("TEST", useUnmergedTree = true)
        val normal = labels[0].getUnclippedBoundsInRoot()
        val large = labels[1].getUnclippedBoundsInRoot()

        assertTrue(large.height > normal.height * 1.8f, "$normal, $large")
        assertTrue(large.width > normal.width * 1.8f, "$normal, $large")
    }

    @Composable
    private fun Segments(selected: String) {
        val labels = listOf("TEST", "DEMO", "PRODUCTION")
        SingleChoiceSegmentedButtonRow(modifier = Modifier.width(360.dp)) {
            labels.forEachIndexed { index, label ->
                SegmentedButton(
                    selected = label == selected,
                    onClick = {},
                    shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                    label = { SegmentLabel(label) },
                )
            }
        }
    }
}
