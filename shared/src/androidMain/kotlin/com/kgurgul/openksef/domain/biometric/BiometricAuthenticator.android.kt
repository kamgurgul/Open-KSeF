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

package com.kgurgul.openksef.domain.biometric

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.biometric.AuthenticationRequest
import androidx.biometric.AuthenticationResult
import androidx.biometric.AuthenticationResultLauncher
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.koin.mp.KoinPlatform

class AndroidBiometricAuthenticator(context: Context) : BiometricAuthenticator {

    private val appContext = context.applicationContext

    /**
     * Launcher bound to the active composition by [RegisterBiometricHost]. Null while no host is
     * attached, which makes the prompt report [BiometricResult.Unavailable].
     */
    var launcher: AuthenticationResultLauncher? = null

    private var pendingContinuation: CancellableContinuation<BiometricResult>? = null

    override suspend fun isAvailable(): Boolean =
        BiometricManager.from(appContext).canAuthenticate(AUTHENTICATORS) ==
            BiometricManager.BIOMETRIC_SUCCESS

    override suspend fun authenticate(promptText: BiometricPromptText): BiometricResult =
        withContext(Dispatchers.Main) {
            val activeLauncher = launcher ?: return@withContext BiometricResult.Unavailable
            suspendCancellableCoroutine<BiometricResult> { continuation ->
                pendingContinuation = continuation
                val request =
                    AuthenticationRequest.biometricRequest(
                        title = promptText.title,
                        AuthenticationRequest.Biometric.Fallback.CustomOption(
                            promptText.cancelLabel
                        ),
                    ) {
                        setSubtitle(promptText.subtitle)
                        setMinStrength(AuthenticationRequest.Biometric.Strength.Class3())
                        setIsConfirmationRequired(false)
                    }
                continuation.invokeOnCancellation {
                    Handler(Looper.getMainLooper()).post {
                        if (pendingContinuation === continuation) {
                            pendingContinuation = null
                        }
                        activeLauncher.cancel()
                    }
                }
                activeLauncher.launch(request)
            }
        }

    internal fun onAuthenticationResult(result: AuthenticationResult) {
        val continuation = pendingContinuation ?: return
        pendingContinuation = null
        if (!continuation.isActive) return
        val biometricResult =
            when (result) {
                is AuthenticationResult.Success -> BiometricResult.Success
                is AuthenticationResult.CustomFallbackSelected -> BiometricResult.Cancelled
                is AuthenticationResult.Error -> toResult(result.errorCode, result.errString)
            }
        continuation.resume(biometricResult)
    }

    private fun toResult(errorCode: Int, errString: CharSequence): BiometricResult =
        when (errorCode) {
            BiometricPrompt.ERROR_NEGATIVE_BUTTON,
            BiometricPrompt.ERROR_USER_CANCELED,
            BiometricPrompt.ERROR_CANCELED -> BiometricResult.Cancelled
            BiometricPrompt.ERROR_NO_BIOMETRICS,
            BiometricPrompt.ERROR_HW_NOT_PRESENT,
            BiometricPrompt.ERROR_HW_UNAVAILABLE -> BiometricResult.Unavailable
            else -> BiometricResult.Failed(errString.toString())
        }

    private companion object {
        // Class 3 biometrics only - the prompt guards the remembered KSeF token.
        const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_STRONG
    }
}

actual fun defaultBiometricAuthenticator(): BiometricAuthenticator =
    AndroidBiometricAuthenticator(KoinPlatform.getKoin().get<Context>())
