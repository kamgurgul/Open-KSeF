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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.ui.invoicedetail.InvoiceDetailScreen
import com.kgurgul.openksef.ui.invoicedetail.InvoiceDetailViewModel
import com.kgurgul.openksef.ui.invoices.InvoiceListScreen
import com.kgurgul.openksef.ui.invoices.InvoiceListViewModel
import com.kgurgul.openksef.ui.login.LoginScreen
import com.kgurgul.openksef.ui.login.LoginViewModel
import com.kgurgul.openksef.ui.main.MainEvent
import com.kgurgul.openksef.ui.main.MainViewModel
import com.kgurgul.openksef.ui.sendinvoice.SendInvoiceScreen
import com.kgurgul.openksef.ui.sendinvoice.SendInvoiceViewModel
import com.kgurgul.openksef.ui.settings.SellerConfigScreen
import com.kgurgul.openksef.ui.settings.SellerConfigViewModel
import com.kgurgul.openksef.ui.settings.SettingsScreen
import com.kgurgul.openksef.ui.settings.SettingsViewModel
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Navigation keys
/**
 * Every destination of the app. Being sealed, the keys are all registered for saving the back stack
 * at once, see [navKeySerializersModule].
 */
@Serializable sealed interface AppNavKey : NavKey

/**
 * [autoLogin] is true only for the app-start entry, so remembered credentials sign in automatically
 * once — logout and session-expiry redirects show the form instead.
 */
@Serializable data class LoginKey(val autoLogin: Boolean = false) : AppNavKey

@Serializable data object InvoiceListKey : AppNavKey

@Serializable data class InvoiceDetailKey(val ksefRef: String) : AppNavKey

@Serializable data object SendInvoiceKey : AppNavKey

@Serializable data object SettingsKey : AppNavKey

@Serializable data object SellerConfigKey : AppNavKey

/**
 * Serializers of the keys. Outside Android, `rememberNavBackStack` can save only the [NavKey]
 * subtypes registered for polymorphic serialization.
 */
@OptIn(ExperimentalSerializationApi::class)
internal val navKeySerializersModule = SerializersModule {
    polymorphic(NavKey::class) { subclassesOfSealed(AppNavKey.serializer()) }
}

internal val navKeySavedStateConfiguration = SavedStateConfiguration {
    serializersModule = navKeySerializersModule
}

/**
 * Starts the back stack over at the login screen when no session is active. Every screen past the
 * login needs the session, which lives in memory only: after process death the restored screens
 * would otherwise call KSeF without it.
 */
internal fun MutableList<NavKey>.restartAtLoginWithoutSession(isSessionActive: Boolean) {
    if (isSessionActive || lastOrNull() is LoginKey) return
    clear()
    add(LoginKey(autoLogin = true))
}

/**
 * The back stack, saved across configuration changes (e.g. a theme change recreates the Android
 * activity) and process death, as in the Navigation 3 recipes.
 */
@Composable
private fun rememberAppBackStack(isSessionActive: () -> Boolean): NavBackStack<NavKey> {
    val backStack = rememberNavBackStack(navKeySavedStateConfiguration, LoginKey(autoLogin = true))
    // Checked before the first screen composes, so a restored screen never loads without a session.
    return remember(backStack) {
        backStack.apply { restartAtLoginWithoutSession(isSessionActive()) }
    }
}

@Composable
fun AppNavigation() {
    val mainViewModel = koinViewModel<MainViewModel>()
    val backStack = rememberAppBackStack(mainViewModel::isSessionActive)

    ObserveAsEvents(mainViewModel.events) { event ->
        when (event) {
            MainEvent.SessionExpired -> {
                backStack.clear()
                backStack.add(LoginKey())
            }
        }
    }

    val entries =
        rememberDecoratedNavEntries(
            backStack = backStack,
            entryDecorators =
                listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                    remember { navEntryKeyNavEntryDecorator() },
                ),
            entryProvider =
                entryProvider {
                    entry<LoginKey> { key ->
                        val viewModel = koinViewModel<LoginViewModel> { parametersOf(key) }
                        LoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = {
                                backStack.clear()
                                backStack.add(InvoiceListKey)
                            },
                        )
                    }

                    entry<InvoiceListKey> {
                        val viewModel = koinViewModel<InvoiceListViewModel>()
                        InvoiceListScreen(
                            viewModel = viewModel,
                            onInvoiceClick = { ksefRef ->
                                backStack.add(InvoiceDetailKey(ksefRef))
                            },
                            onSendInvoiceClick = { backStack.add(SendInvoiceKey) },
                            onSettingsClick = { backStack.add(SettingsKey) },
                        )
                    }

                    entry<InvoiceDetailKey> { key ->
                        // The ViewModel store decorator scopes the ViewModel to this entry.
                        val viewModel = koinViewModel<InvoiceDetailViewModel> { parametersOf(key) }
                        InvoiceDetailScreen(
                            viewModel = viewModel,
                            onNavigateBack = { backStack.removeLastOrNull() },
                        )
                    }

                    entry<SendInvoiceKey> {
                        val viewModel = koinViewModel<SendInvoiceViewModel>()
                        SendInvoiceScreen(
                            viewModel = viewModel,
                            onNavigateBack = { backStack.removeLastOrNull() },
                        )
                    }

                    entry<SettingsKey> {
                        val viewModel = koinViewModel<SettingsViewModel>()
                        SettingsScreen(
                            viewModel = viewModel,
                            onNavigateBack = { backStack.removeLastOrNull() },
                            onSellerConfigClick = { backStack.add(SellerConfigKey) },
                            onLoggedOut = {
                                backStack.clear()
                                backStack.add(LoginKey())
                            },
                        )
                    }

                    entry<SellerConfigKey> {
                        val viewModel = koinViewModel<SellerConfigViewModel>()
                        SellerConfigScreen(
                            viewModel = viewModel,
                            onNavigateBack = { backStack.removeLastOrNull() },
                        )
                    }
                },
        )

    NativeNavigationContainer {
        CompositionLocalProvider(LocalTopEntryKey provides entries.lastOrNull()?.contentKey) {
            NavDisplay(
                entries = entries,
                modifier = Modifier.fillMaxSize().fullScreenBackGesture(),
                onBack = { backStack.removeLastOrNull() },
                transitionSpec = screenTransitionSpec(),
                popTransitionSpec = screenPopTransitionSpec(),
                predictivePopTransitionSpec = screenPredictivePopTransitionSpec(),
            )
        }
    }
}

/**
 * While the platform lays its bars out down a side of the window, e.g. on iPhone Duo, the screens
 * keep clear of the safe area at the sides, so nothing of them is drawn behind the bars.
 */
@Composable
private fun NativeNavigationContainer(content: @Composable () -> Unit) {
    val areBarsVertical = LocalNativeNavigation.current?.insets?.areBarsVertical == true
    Box(
        modifier =
            Modifier.fillMaxSize()
                .then(
                    if (areBarsVertical) {
                        Modifier.background(MaterialTheme.colorScheme.background)
                            .windowInsetsPadding(
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                            )
                    } else {
                        Modifier
                    }
                )
    ) {
        content()
    }
}
