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

package com.kgurgul.openksef.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kgurgul.openksef.domain.invoke
import com.kgurgul.openksef.domain.model.KsefEnvironment
import com.kgurgul.openksef.domain.result.CloseSessionInteractor
import com.kgurgul.openksef.domain.result.GetSessionEnvironmentInteractor
import com.kgurgul.openksef.domain.result.GetSessionNipInteractor
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @property nip NIP of the signed-in context, empty when unknown
 * @property environment KSeF environment the session is bound to, null when unknown
 * @property isLoggingOut the session is being closed
 */
data class SettingsUiState(
    val nip: String = "",
    val environment: KsefEnvironment? = null,
    val isLoggingOut: Boolean = false,
)

sealed interface SettingsEvent {
    /** The session is closed; the app returns to the login screen. */
    data object LoggedOut : SettingsEvent
}

class SettingsViewModel(
    getSessionNipInteractor: GetSessionNipInteractor,
    getSessionEnvironmentInteractor: GetSessionEnvironmentInteractor,
    private val closeSessionInteractor: CloseSessionInteractor,
) : ViewModel() {

    private val isLoggingOut = MutableStateFlow(false)

    private val session = flow {
        emit(
            SettingsUiState(
                nip = getSessionNipInteractor().orEmpty(),
                environment = getSessionEnvironmentInteractor(),
            )
        )
    }

    val uiState: StateFlow<SettingsUiState> =
        combine(session, isLoggingOut) { session, isLoggingOut ->
                session.copy(isLoggingOut = isLoggingOut)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)
    val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

    /**
     * Closes the KSeF session. The remembered credentials stay, so the login screen can sign in
     * again.
     */
    fun onLogoutClick() {
        if (isLoggingOut.value) return
        isLoggingOut.value = true
        viewModelScope.launch {
            closeSessionInteractor()
            eventChannel.send(SettingsEvent.LoggedOut)
        }
    }
}
