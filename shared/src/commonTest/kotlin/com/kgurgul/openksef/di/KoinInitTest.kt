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

package com.kgurgul.openksef.di

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import org.koin.core.context.stopKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.mp.KoinPlatform

class KoinInitTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun initKoin_calledAgain_keepsTheRunningInstance() {
        initKoin()
        val koin = KoinPlatform.getKoin()

        // A recreated Android activity used to start Koin again and crash.
        initKoin()

        assertSame(koin, KoinPlatform.getKoin())
    }

    @Test
    fun initKoin_appliesThePlatformConfiguration() {
        initKoin { modules(module { single(named("platform")) { "android" } }) }

        assertEquals("android", KoinPlatform.getKoin().get<String>(named("platform")))
    }
}
