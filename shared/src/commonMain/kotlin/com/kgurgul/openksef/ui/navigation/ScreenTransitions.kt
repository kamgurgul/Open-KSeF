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
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.navigation3.scene.Scene

/**
 * Transition when a screen is pushed. Android and desktop fade, iOS slides on a spring like UIKit
 * navigation.
 */
expect fun <T : Any> screenTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform

/** Transition when a screen is popped, e.g. with the back button. */
expect fun <T : Any> screenPopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform

/** Transition driven by a back gesture; it receives the edge the swipe started from. */
expect fun <T : Any> screenPredictivePopTransitionSpec():
    AnimatedContentTransitionScope<Scene<T>>.(swipeEdge: Int) -> ContentTransform

/** The fade transitions of Android and desktop. */
internal object FadeScreenTransitions {

    const val FADE_OUT_MILLIS = 90
    const val FADE_IN_MILLIS = 210
    const val GESTURE_FADE_MILLIS = 300

    /**
     * Fade through: the old screen fades out first and the new one fades in after it, so the two
     * opaque screens never show through each other.
     */
    fun <T : Any> fadeThrough(): AnimatedContentTransitionScope<Scene<T>>.() -> ContentTransform = {
        fadeIn(
            tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS, easing = LinearOutSlowInEasing)
        ) togetherWith fadeOut(tween(FADE_OUT_MILLIS, easing = FastOutLinearInEasing))
    }

    /**
     * Back gesture: the gesture progress seeks the transition, so both screens fade linearly and at
     * once to follow the finger.
     */
    fun <T : Any> gestureFade():
        AnimatedContentTransitionScope<Scene<T>>.(Int) -> ContentTransform = {
        fadeIn(tween(GESTURE_FADE_MILLIS, easing = LinearEasing)) togetherWith
            fadeOut(tween(GESTURE_FADE_MILLIS, easing = LinearEasing))
    }
}
