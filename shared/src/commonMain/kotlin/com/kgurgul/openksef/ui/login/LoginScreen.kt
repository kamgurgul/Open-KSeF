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

package com.kgurgul.openksef.ui.login

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.common.asString
import com.kgurgul.openksef.domain.biometric.BiometricPromptText
import com.kgurgul.openksef.domain.model.KsefEnvironment
import com.kgurgul.openksef.ui.components.LoadingButtonContent
import com.kgurgul.openksef.ui.components.LoadingOverlay
import com.kgurgul.openksef.ui.components.SegmentLabel
import kotlinx.coroutines.flow.drop
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_cancel
import openksef.shared.generated.resources.app_name
import openksef.shared.generated.resources.app_subtitle
import openksef.shared.generated.resources.biometric_prompt_subtitle
import openksef.shared.generated.resources.biometric_prompt_title
import openksef.shared.generated.resources.login_environment_label
import openksef.shared.generated.resources.login_nip_label
import openksef.shared.generated.resources.login_nip_placeholder
import openksef.shared.generated.resources.login_remember_credentials
import openksef.shared.generated.resources.login_require_biometrics
import openksef.shared.generated.resources.login_sign_in
import openksef.shared.generated.resources.login_token_label
import org.jetbrains.compose.resources.stringResource

@Composable
fun LoginScreen(viewModel: LoginViewModel, onLoginSuccess: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            LoginEvent.LoginSuccess -> onLoginSuccess()
        }
    }

    val errorMessage = uiState.error?.asString()
    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // The prompt copy is resolved here so the ViewModel stays free of resource lookups.
    val promptText =
        BiometricPromptText(
            title = stringResource(Res.string.biometric_prompt_title),
            subtitle = stringResource(Res.string.biometric_prompt_subtitle),
            cancelLabel = stringResource(Res.string.action_cancel),
        )
    val onUnlockClick = { viewModel.onBiometricUnlockClick(promptText) }
    // Show the system prompt as soon as the screen locks - the user can retry with the button.
    LaunchedEffect(uiState.isLocked) {
        if (uiState.isLocked) onUnlockClick()
    }

    LoginScreen(
        uiState = uiState,
        onNipChanged = viewModel::onNipChanged,
        onTokenChanged = viewModel::onTokenChanged,
        onEnvironmentChanged = viewModel::onEnvironmentChanged,
        onRememberChanged = viewModel::onRememberChanged,
        onRequireBiometricsChanged = viewModel::onRequireBiometricsChanged,
        onLoginClick = viewModel::login,
        onUnlockClick = onUnlockClick,
        onUseCredentialsClick = viewModel::onUseCredentialsClick,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onNipChanged: (String) -> Unit,
    onTokenChanged: (String) -> Unit,
    onEnvironmentChanged: (KsefEnvironment) -> Unit,
    onRememberChanged: (Boolean) -> Unit,
    onRequireBiometricsChanged: (Boolean) -> Unit,
    onLoginClick: () -> Unit,
    onUnlockClick: () -> Unit,
    onUseCredentialsClick: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val focusManager = LocalFocusManager.current

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        if (uiState.isLocked) {
            BiometricLockContent(
                isLoading = uiState.isLoading,
                onUnlockClick = onUnlockClick,
                onUseCredentialsClick = onUseCredentialsClick,
                modifier = Modifier.fillMaxSize().padding(padding),
            )
            return@Scaffold
        }

        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .padding(padding)
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(modifier = Modifier.height(48.dp))

                Text(
                    text = stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { heading() },
                )

                Text(
                    text = stringResource(Res.string.app_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(48.dp))

                OutlinedTextField(
                    value = uiState.nip,
                    onValueChange = {
                        val trimmed = it.filter { char -> char.isDigit() }
                        if (trimmed.length <= 10) onNipChanged(it)
                    },
                    label = { Text(stringResource(Res.string.login_nip_label)) },
                    placeholder = { Text(stringResource(Res.string.login_nip_placeholder)) },
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next,
                        ),
                    keyboardActions =
                        KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                TokenTextField(
                    token = uiState.token,
                    onTokenChanged = onTokenChanged,
                    onDone = {
                        focusManager.clearFocus()
                        onLoginClick()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(Res.string.login_environment_label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.Start),
                )

                Spacer(modifier = Modifier.height(4.dp))

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    KsefEnvironment.entries.forEachIndexed { index, env ->
                        SegmentedButton(
                            shape =
                                SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = KsefEnvironment.entries.size,
                                ),
                            onClick = { onEnvironmentChanged(env) },
                            selected = uiState.environment == env,
                            label = {
                                SegmentLabel(
                                    text = env.name,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                CheckboxRow(
                    text = stringResource(Res.string.login_remember_credentials),
                    checked = uiState.rememberCredentials,
                    onCheckedChange = onRememberChanged,
                )

                // Only remembered credentials can be guarded, and only where the OS supports it
                // (Android / iOS).
                if (uiState.biometricsAvailable && uiState.rememberCredentials) {
                    CheckboxRow(
                        text = stringResource(Res.string.login_require_biometrics),
                        checked = uiState.requireBiometrics,
                        onCheckedChange = onRequireBiometricsChanged,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = onLoginClick,
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    LoadingButtonContent(
                        text = stringResource(Res.string.login_sign_in),
                        loading = uiState.isLoading,
                    )
                }

                Spacer(modifier = Modifier.height(48.dp))
            }

            LoadingOverlay(isLoading = uiState.isLoading)
        }
    }
}

/** A checkbox switched by its whole row, so screen readers read it with its [text]. */
@Composable
private fun CheckboxRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 48.dp)
                .toggleable(
                    value = checked,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * KSeF token input. [OutlinedSecureTextField] keeps its text in a [TextFieldState], so it is synced
 * with [token] from the UI state in both directions: user edits are reported via [onTokenChanged]
 * and tokens set by the ViewModel (e.g. remembered credentials) are pushed into the field.
 */
@Composable
private fun TokenTextField(
    token: String,
    onTokenChanged: (String) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Not saveable on purpose: the token must not land in the saved instance state. The ViewModel
    // keeps it across configuration changes and the field is restored from there.
    val state = remember { TextFieldState(token) }
    val sync = remember { TokenSync(lastToken = token) }
    LaunchedEffect(token) {
        val text = state.text.toString()
        // The UI state can lag behind fast typing. Only a change made while the field still matched
        // the previous token comes from the ViewModel - anything else is an echo of a user edit.
        if (text != token && text == sync.lastToken) {
            sync.pushedText = token
            state.setTextAndPlaceCursorAtEnd(token)
        }
        sync.lastToken = token
    }
    val currentOnTokenChanged by rememberUpdatedState(onTokenChanged)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }
            .drop(1)
            .collect { text ->
                val pushedByViewModel = text == sync.pushedText
                sync.pushedText = null
                if (!pushedByViewModel) currentOnTokenChanged(text)
            }
    }
    OutlinedSecureTextField(
        state = state,
        label = { Text(stringResource(Res.string.login_token_label)) },
        keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        onKeyboardAction = { onDone() },
        modifier = modifier,
    )
}

private class TokenSync(var lastToken: String) {
    var pushedText: String? = null
}
