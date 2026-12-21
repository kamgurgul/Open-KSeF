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

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.navigation3.scene.Scene

actual fun <T : Any> screenTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    FadeScreenTransitions.fadeThrough()

actual fun <T : Any> screenPopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform =
    FadeScreenTransitions.fadeThrough()

actual fun <T : Any> screenPredictivePopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.(swipeEdge: Int) -> ContentTransform =
    FadeScreenTransitions.gestureFade()
