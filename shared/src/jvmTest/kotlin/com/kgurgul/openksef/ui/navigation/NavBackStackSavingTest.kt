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

package com.kgurgul.openksef.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.PolymorphicSerializer

/** The back stack goes through the same serializer and configuration as `rememberNavBackStack`. */
class NavBackStackSavingTest {

    @Test
    fun backStack_survivesSavingAndRestoring() {
        val serializer = NavBackStackSerializer(PolymorphicSerializer(NavKey::class))
        val backStack = NavBackStack<NavKey>(*AppBackStackTest.ALL_KEYS.toTypedArray())

        val saved = encodeToSavedState(serializer, backStack, navKeySavedStateConfiguration)
        val restored = decodeFromSavedState(serializer, saved, navKeySavedStateConfiguration)

        assertEquals(AppBackStackTest.ALL_KEYS, restored.toList())
    }
}
