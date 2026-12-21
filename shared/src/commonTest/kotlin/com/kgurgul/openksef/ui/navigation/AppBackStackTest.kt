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

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json

class AppBackStackTest {

    @Test
    fun restartAtLoginWithoutSession_noSession_restartsWithAutoLogin() {
        val backStack = mutableListOf<NavKey>(InvoiceListKey, InvoiceDetailKey("KSEF-1"))

        backStack.restartAtLoginWithoutSession(isSessionActive = false)

        assertEquals(listOf<NavKey>(LoginKey(autoLogin = true)), backStack)
    }

    @Test
    fun restartAtLoginWithoutSession_activeSession_keepsTheStack() {
        val screens = listOf<NavKey>(InvoiceListKey, SettingsKey, SellerConfigKey)
        val backStack = screens.toMutableList()

        backStack.restartAtLoginWithoutSession(isSessionActive = true)

        assertEquals(screens, backStack)
    }

    @Test
    fun restartAtLoginWithoutSession_alreadyOnLogin_keepsIt() {
        // After a logout the form must not sign in on its own.
        val backStack = mutableListOf<NavKey>(LoginKey(autoLogin = false))

        backStack.restartAtLoginWithoutSession(isSessionActive = false)

        assertEquals(listOf<NavKey>(LoginKey(autoLogin = false)), backStack)
    }

    @Test
    fun navKeySerializersModule_registersEveryKey() {
        val json = Json { serializersModule = navKeySerializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)

        ALL_KEYS.forEach { key ->
            val encoded = json.encodeToString(serializer, key)
            assertEquals(key, json.decodeFromString(serializer, encoded), encoded)
        }
    }

    companion object {
        val ALL_KEYS: List<AppNavKey> =
            listOf(
                LoginKey(autoLogin = true),
                InvoiceListKey,
                InvoiceDetailKey("9999999999-20261221-0123456789AB-CD"),
                SendInvoiceKey,
                SettingsKey,
                SellerConfigKey,
            )
    }
}
