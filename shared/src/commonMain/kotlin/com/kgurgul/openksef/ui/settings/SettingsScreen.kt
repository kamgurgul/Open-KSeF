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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kgurgul.openksef.common.ObserveAsEvents
import com.kgurgul.openksef.ui.components.BackNavigationIconButton
import com.kgurgul.openksef.ui.components.PrimaryTopAppBar
import com.kgurgul.openksef.ui.components.SectionHeader
import com.kgurgul.openksef.ui.theme.jetBrainsMonoFamily
import openksef.shared.generated.resources.Res
import openksef.shared.generated.resources.action_logout
import openksef.shared.generated.resources.login_environment_label
import openksef.shared.generated.resources.login_nip_label
import openksef.shared.generated.resources.settings_account
import openksef.shared.generated.resources.settings_seller_info
import openksef.shared.generated.resources.settings_seller_info_description
import openksef.shared.generated.resources.settings_title
import openksef.shared.generated.resources.settings_value_unknown
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    onSellerConfigClick: () -> Unit,
    onLoggedOut: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            SettingsEvent.LoggedOut -> onLoggedOut()
        }
    }
    SettingsScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onSellerConfigClick = onSellerConfigClick,
        onLogoutClick = viewModel::onLogoutClick,
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onNavigateBack: () -> Unit,
    onSellerConfigClick: () -> Unit,
    onLogoutClick: () -> Unit,
) {
    Scaffold(
        topBar = {
            PrimaryTopAppBar(
                title = stringResource(Res.string.settings_title),
                navigationIcon = { BackNavigationIconButton(onClick = onNavigateBack) },
            )
        }
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            val unknown = stringResource(Res.string.settings_value_unknown)
            SectionHeader(
                title = stringResource(Res.string.settings_account),
                // Aligns the header with the icons inside the list items.
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            SettingsGroup {
                ListItem(
                    supportingContent = {
                        Text(
                            text = uiState.nip.ifBlank { unknown },
                            fontFamily = jetBrainsMonoFamily(),
                        )
                    },
                    leadingContent = { Icon(Icons.Default.Badge, contentDescription = null) },
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                    colors = ListItemDefaults.segmentedColors(),
                ) {
                    Text(stringResource(Res.string.login_nip_label))
                }
                ListItem(
                    supportingContent = { Text(uiState.environment?.name ?: unknown) },
                    leadingContent = { Icon(Icons.Default.Cloud, contentDescription = null) },
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                    colors = ListItemDefaults.segmentedColors(),
                ) {
                    Text(stringResource(Res.string.login_environment_label))
                }
            }
            Spacer(modifier = Modifier.height(GROUP_SPACING))
            SettingsGroup {
                ListItem(
                    onClick = onSellerConfigClick,
                    supportingContent = {
                        Text(stringResource(Res.string.settings_seller_info_description))
                    },
                    leadingContent = { Icon(Icons.Default.Store, contentDescription = null) },
                    trailingContent = {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                        )
                    },
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                    colors = ListItemDefaults.segmentedColors(),
                ) {
                    Text(stringResource(Res.string.settings_seller_info))
                }
            }
            Spacer(modifier = Modifier.height(GROUP_SPACING))
            SettingsGroup {
                LogoutItem(isLoggingOut = uiState.isLoggingOut, onClick = onLogoutClick)
            }
        }
    }
}

/** Ends the session; in the error color, as it leaves the signed-in part of the app. */
@Composable
private fun LogoutItem(isLoggingOut: Boolean, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        enabled = !isLoggingOut,
        leadingContent = {
            if (isLoggingOut) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(),
    ) {
        Text(stringResource(Res.string.action_logout), color = MaterialTheme.colorScheme.error)
    }
}

/** A group of segmented list items: rounded outer corners and a small gap between the rows. */
@Composable
private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        content = content,
    )
}

private val GROUP_SPACING = 16.dp
