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

import com.kgurgul.openksef.common.TestDispatchersProvider
import com.kgurgul.openksef.data.repository.SellerConfigRepository
import com.kgurgul.openksef.domain.invoice.SellerConfig
import com.kgurgul.openksef.domain.observable.SellerConfigObservable
import com.kgurgul.openksef.domain.result.SaveSellerConfigInteractor
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class SellerConfigViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_prefillsExistingConfig() = runTest {
        val repository = FakeSellerConfigRepository(SellerConfig(name = "ACME", address = "ul. 1"))
        val viewModel = createViewModel(repository)

        val state = viewModel.uiState.first { it.name.isNotEmpty() }

        assertEquals("ACME", state.name)
        assertEquals("ul. 1", state.address)
    }

    @Test
    fun edits_overridePersistedConfig() = runTest {
        val repository =
            FakeSellerConfigRepository(SellerConfig(name = "Old", address = "ul. Stara 1"))
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        viewModel.uiState.first { it.name == "Old" }

        viewModel.onNameChanged("New")

        val state = viewModel.uiState.first { it.name == "New" }
        assertEquals("ul. Stara 1", state.address)
    }

    @Test
    fun onSaveClicked_persistsTrimmedConfigAndEmitsSaved() = runTest {
        val repository = FakeSellerConfigRepository()
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onNameChanged("  ACME  ")
        viewModel.onAddressChanged("  ul. Testowa 1  ")
        viewModel.uiState.first { it.name == "  ACME  " && it.address == "  ul. Testowa 1  " }
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()

        val saved = repository.config.first()
        assertEquals(SellerConfig(name = "ACME", address = "ul. Testowa 1"), saved)
        assertEquals(SellerConfigEvent.Saved, viewModel.events.first())
    }

    @Test
    fun uiState_prefillsBankAccount() = runTest {
        val repository =
            FakeSellerConfigRepository(
                SellerConfig(
                    name = "ACME",
                    bankAccount = "61 1090 1014 0000 0712 1981 2874",
                    bankSwift = "WBKPPLPP",
                    bankName = "Santander",
                )
            )
        val viewModel = createViewModel(repository)

        val state = viewModel.uiState.first { it.name.isNotEmpty() }

        assertEquals("61 1090 1014 0000 0712 1981 2874", state.bankAccount)
        assertEquals("WBKPPLPP", state.bankSwift)
        assertEquals("Santander", state.bankName)
    }

    @Test
    fun onSaveClicked_persistsBankAccountWithNormalizedSwift() = runTest {
        val repository = FakeSellerConfigRepository()
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onNameChanged("ACME")
        viewModel.onBankAccountChanged(" 61 1090 1014 0000 0712 1981 2874 ")
        viewModel.onBankSwiftChanged("wbkp plpp")
        viewModel.onBankNameChanged(" Santander ")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()

        val saved = repository.config.first()
        assertEquals("61 1090 1014 0000 0712 1981 2874", saved?.bankAccount)
        assertEquals("WBKPPLPP", saved?.bankSwift)
        assertEquals("Santander", saved?.bankName)
        assertEquals(SellerConfigEvent.Saved, viewModel.events.first())
    }

    @Test
    fun onSaveClicked_invalidBankData_setsErrorsAndSkipsSaving() = runTest {
        val repository = FakeSellerConfigRepository()
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onBankAccountChanged("61 1090 1014 0000 0712 1981 2875")
        viewModel.onBankSwiftChanged("BPKO")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.bankAccountError)
        assertNotNull(state.bankSwiftError)
        assertNull(repository.config.first())
    }

    @Test
    fun onBankAccountChanged_clearsBankAccountError() = runTest {
        val viewModel = createViewModel(FakeSellerConfigRepository())
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onBankAccountChanged("123")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.bankAccountError)

        viewModel.onBankAccountChanged("61 1090 1014 0000 0712 1981 2874")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.bankAccountError)
    }

    @Test
    fun uiState_prefillsPlaceOfIssueAndRegon() = runTest {
        val repository =
            FakeSellerConfigRepository(
                SellerConfig(name = "ACME", placeOfIssue = "Tuchów", regon = "364915157")
            )
        val viewModel = createViewModel(repository)

        val state = viewModel.uiState.first { it.name.isNotEmpty() }

        assertEquals("Tuchów", state.placeOfIssue)
        assertEquals("364915157", state.regon)
    }

    @Test
    fun onSaveClicked_persistsTrimmedPlaceOfIssueAndNormalizedRegon() = runTest {
        val repository = FakeSellerConfigRepository()
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onNameChanged("ACME")
        viewModel.onPlaceOfIssueChanged(" Tuchów ")
        viewModel.onRegonChanged(" 364-915-157 ")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()

        val saved = repository.config.first()
        assertEquals("Tuchów", saved?.placeOfIssue)
        assertEquals("364915157", saved?.regon)
        assertEquals(SellerConfigEvent.Saved, viewModel.events.first())
    }

    @Test
    fun onSaveClicked_invalidRegon_setsErrorAndSkipsSaving() = runTest {
        val repository = FakeSellerConfigRepository()
        val viewModel = createViewModel(repository)
        backgroundScope.launch { viewModel.uiState.collect {} }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onRegonChanged("123456784")
        testDispatcher.scheduler.advanceUntilIdle()
        viewModel.onSaveClicked()
        testDispatcher.scheduler.advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.regonError)
        assertNull(repository.config.first())

        viewModel.onRegonChanged("123456785")
        testDispatcher.scheduler.advanceUntilIdle()

        assertNull(viewModel.uiState.value.regonError)
    }

    private fun createViewModel(repository: SellerConfigRepository): SellerConfigViewModel {
        val dispatchers = TestDispatchersProvider(testDispatcher)
        return SellerConfigViewModel(
            sellerConfigObservable = SellerConfigObservable(dispatchers, repository),
            saveSellerConfigInteractor = SaveSellerConfigInteractor(dispatchers, repository),
        )
    }

    private class FakeSellerConfigRepository(initial: SellerConfig? = null) :
        SellerConfigRepository {
        private val state = MutableStateFlow(initial)
        override val config: Flow<SellerConfig?> = state

        override suspend fun save(config: SellerConfig) {
            state.value = config
        }
    }
}
