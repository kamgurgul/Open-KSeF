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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.ui.components.BackNavigationIconButton
import com.kgurgul.openksef.ui.components.FormTextField
import com.kgurgul.openksef.ui.components.PrimaryTopAppBar
import com.kgurgul.openksef.ui.components.SectionHeader
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.address_hint
import openksef.shared.generated.resources.bank_account_number
import openksef.shared.generated.resources.bank_account_section
import openksef.shared.generated.resources.bank_name
import openksef.shared.generated.resources.bank_swift
import openksef.shared.generated.resources.place_of_issue
import openksef.shared.generated.resources.regon
import openksef.shared.generated.resources.seller_config_address
import openksef.shared.generated.resources.seller_config_name
import openksef.shared.generated.resources.seller_config_save
import openksef.shared.generated.resources.seller_config_saved
import openksef.shared.generated.resources.settings_seller_info
import org.jetbrains.compose.resources.stringResource

@Composable
fun SellerConfigScreen(viewModel: SellerConfigViewModel, onNavigateBack: () -> Unit) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(Res.string.seller_config_saved)

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SellerConfigEvent.Saved -> snackbarHostState.showSnackbar(savedMessage)
        }
    }

    SellerConfigScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNameChanged = viewModel::onNameChanged,
        onAddressChanged = viewModel::onAddressChanged,
        onBankAccountChanged = viewModel::onBankAccountChanged,
        onBankSwiftChanged = viewModel::onBankSwiftChanged,
        onBankNameChanged = viewModel::onBankNameChanged,
        onPlaceOfIssueChanged = viewModel::onPlaceOfIssueChanged,
        onRegonChanged = viewModel::onRegonChanged,
        onSaveClicked = viewModel::onSaveClicked,
        snackbarHostState = snackbarHostState,
    )
}

@Composable
fun SellerConfigScreen(
    uiState: SellerConfigUiState,
    onNavigateBack: () -> Unit,
    onNameChanged: (String) -> Unit,
    onAddressChanged: (String) -> Unit,
    onBankAccountChanged: (String) -> Unit,
    onBankSwiftChanged: (String) -> Unit,
    onBankNameChanged: (String) -> Unit,
    onPlaceOfIssueChanged: (String) -> Unit,
    onRegonChanged: (String) -> Unit,
    onSaveClicked: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        topBar = {
            PrimaryTopAppBar(
                title = stringResource(Res.string.settings_seller_info),
                navigationIcon = { BackNavigationIconButton(onClick = onNavigateBack) },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
        ) {
            FormTextField(
                value = uiState.name,
                onValueChange = onNameChanged,
                label = stringResource(Res.string.seller_config_name),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormTextField(
                value = uiState.address,
                onValueChange = onAddressChanged,
                label = stringResource(Res.string.seller_config_address),
                supportingText = stringResource(Res.string.address_hint),
                singleLine = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormTextField(
                value = uiState.placeOfIssue,
                onValueChange = onPlaceOfIssueChanged,
                label = stringResource(Res.string.place_of_issue),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormTextField(
                value = uiState.regon,
                onValueChange = onRegonChanged,
                label = stringResource(Res.string.regon),
                error = uiState.regonError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(24.dp))
            SectionHeader(stringResource(Res.string.bank_account_section))
            FormTextField(
                value = uiState.bankAccount,
                onValueChange = onBankAccountChanged,
                label = stringResource(Res.string.bank_account_number),
                error = uiState.bankAccountError,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormTextField(
                value = uiState.bankSwift,
                onValueChange = onBankSwiftChanged,
                label = stringResource(Res.string.bank_swift),
                error = uiState.bankSwiftError,
                keyboardOptions =
                    KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(12.dp))
            FormTextField(
                value = uiState.bankName,
                onValueChange = onBankNameChanged,
                label = stringResource(Res.string.bank_name),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onSaveClicked, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.seller_config_save))
            }
        }
    }
}
