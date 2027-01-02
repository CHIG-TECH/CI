package com.example

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.ai.CoapAiClient
import com.example.ai.FirebaseBootstrap
import com.example.ai.FirebaseConfigInspection
import com.example.ai.FirebaseInitStatus
import com.example.ai.FirebaseNotInitializedException
import com.example.ai.configureAppCheck
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.NetworkStatus
import com.example.offline.ConnectivityProvider
import com.example.ui.viewmodel.AiChatUiStatus
import com.example.ui.viewmodel.AiErrorKind
import com.example.ui.viewmodel.CoapAiViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FirebaseInitializationTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeConnectivityProvider(initialOnline: Boolean) : ConnectivityProvider {
        private val _networkStatus = MutableStateFlow(
            NetworkStatus(
                isOnline = initialOnline,
                isWifi = initialOnline,
                isMetered = false,
                transportLabel = if (initialOnline) "Wi-Fi" else "Offline",
            )
        )
        override val networkStatus: StateFlow<NetworkStatus> = _networkStatus
        var online: Boolean = initialOnline

        override fun refreshNow(): NetworkStatus {
            val next = NetworkStatus(
                isOnline = online,
                isWifi = online,
                isMetered = false,
                transportLabel = if (online) "Wi-Fi" else "Offline",
            )
            _networkStatus.value = next
            return next
        }
    }

    private class FakeAiClient(
        private val behavior: suspend (
            attempt: Int,
            history: List<ChatMessage>,
            prompt: String,
            onChunk: (String) -> Unit,
        ) -> String,
    ) : CoapAiClient {
        var callCount: Int = 0
        val receivedHistories: MutableList<List<ChatMessage>> = mutableListOf()

        override suspend fun sendMessageStream(
            historyMessages: List<ChatMessage>,
            userPrompt: String,
            language: AppLanguage,
            onChunk: (accumulated: String) -> Unit,
        ): String {
            callCount += 1
            receivedHistories += historyMessages
            return behavior(callCount, historyMessages, userPrompt, onChunk)
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        FirebaseBootstrap.resetForTests()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        FirebaseBootstrap.resetForTests()
    }

    @Test
    fun `config inspection detects missing placeholder and valid values`() {
        val missing = FirebaseConfigInspection(null, " ", "").validate()
        assertTrue(missing is FirebaseInitStatus.MissingConfig)
        assertEquals(
            listOf("google_app_id", "google_api_key", "project_id"),
            (missing as FirebaseInitStatus.MissingConfig).missingKeys,
        )

        val placeholder = FirebaseConfigInspection(
            googleAppId = "1:123456:android:abcdef",
            googleApiKey = "AIzaSyFakeKey",
            projectId = "remixed-project-id",
        ).validate()
        assertTrue(placeholder is FirebaseInitStatus.InvalidConfig)

        val nonAndroidId = FirebaseConfigInspection(
            googleAppId = "1:123456:web:abcdef",
            googleApiKey = "AIzaSyRealFormatKey",
            projectId = "coap-real-project",
        ).validate()
        assertTrue(nonAndroidId is FirebaseInitStatus.InvalidConfig)

        val valid = FirebaseConfigInspection(
            googleAppId = "1:895563232987:android:990e248d25c6408e0abefe",
            googleApiKey = "AIzaSyTestKeyValueForValidationOnly",
            projectId = "gen-lang-client-0329654137",
        ).validate()
        assertNull(valid)
    }

    @Test
    fun `firebase bootstrap handles generated google services config and is idempotent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val inspection = FirebaseBootstrap.inspectResources(context)
        assertNotNull("Expected google_app_id from google-services.json", inspection.googleAppId)
        assertNotNull("Expected google_api_key from google-services.json", inspection.googleApiKey)
        assertNotNull("Expected project_id from google-services.json", inspection.projectId)
        assertNull("Expected valid resource config", inspection.validate())

        val first = FirebaseBootstrap.ensureInitialized(context)
        val second = FirebaseBootstrap.ensureInitialized(context)
        assertEquals(first, second)
        assertTrue(first is FirebaseInitStatus.Initialized)

        // Calling App Check twice must not throw or crash.
        configureAppCheck(context, Intent())
        configureAppCheck(context, Intent())
    }

    @Test
    fun `viewModel maps uninitialized firebase error cleanly without leaking raw exception`() = runTest {
        val connectivity = FakeConnectivityProvider(initialOnline = true)
        val failingClient = FakeAiClient { _, _, _, _ ->
            throw IllegalStateException(
                "Default FirebaseApp is not initialized in this process com.aistudio.coapdaawah.kzwmra. Make sure to call FirebaseApp.initializeApp(Context) first."
            )
        }
        val vm = CoapAiViewModel(aiService = failingClient, connectivityProvider = connectivity)

        vm.sendPrompt("Explain Tawheed simply")
        advanceUntilIdle()

        val status = vm.state.value.status
        assertTrue(status is AiChatUiStatus.Error)
        val err = status as AiChatUiStatus.Error
        assertEquals(AiErrorKind.FIREBASE_NOT_INITIALIZED, err.kind)
        assertFalse("Must not leak raw package/process crash text", err.message.contains("kzwmra"))
        assertEquals("Explain Tawheed simply", err.failedPrompt)
    }

    @Test
    fun `retry after firebase failure does not duplicate prompt and succeeds`() = runTest {
        val connectivity = FakeConnectivityProvider(initialOnline = true)
        val client = FakeAiClient { attempt, _, _, onChunk ->
            if (attempt == 1) {
                throw FirebaseNotInitializedException(
                    message = "COAP AI is unavailable because cloud services are not configured in this APK build.",
                    status = FirebaseInitStatus.MissingConfig(listOf("google_app_id"), "missing"),
                )
            }
            val reply = "Tawheed is the Oneness of Allah."
            onChunk(reply)
            reply
        }
        val vm = CoapAiViewModel(aiService = client, connectivityProvider = connectivity)

        vm.sendPrompt("What is Tawheed?")
        advanceUntilIdle()
        assertEquals(1, client.callCount)
        assertTrue(vm.state.value.status is AiChatUiStatus.Error)
        assertEquals(1, vm.state.value.messages.count { it.isUser })

        vm.retryLastFailedPrompt()
        advanceUntilIdle()

        assertEquals(2, client.callCount)
        assertEquals(AiChatUiStatus.Idle, vm.state.value.status)
        assertEquals("Retrying must not duplicate user prompt", 1, vm.state.value.messages.count { it.isUser })
        assertEquals("Expected assistant reply after retry", 1, vm.state.value.messages.count { !it.isUser })
        assertTrue("Retried prompt must not be duplicated in prior history", client.receivedHistories[1].isEmpty())
    }

    @Test
    fun `retry after offline error appends prompt once when connectivity returns`() = runTest {
        val connectivity = FakeConnectivityProvider(initialOnline = false)
        val client = FakeAiClient { _, _, _, onChunk ->
            val reply = "Welcome to ATAW-HID!"
            onChunk(reply)
            reply
        }
        val vm = CoapAiViewModel(aiService = client, connectivityProvider = connectivity)

        vm.sendPrompt("Walk me through ATAW-HID")
        advanceUntilIdle()
        val offlineErr = vm.state.value.status as AiChatUiStatus.Error
        assertEquals(AiErrorKind.OFFLINE, offlineErr.kind)
        assertEquals(0, vm.state.value.messages.size)
        assertEquals(0, client.callCount)

        connectivity.online = true
        vm.retryLastFailedPrompt()
        advanceUntilIdle()

        assertEquals(1, client.callCount)
        assertEquals(AiChatUiStatus.Idle, vm.state.value.status)
        assertEquals(1, vm.state.value.messages.count { it.isUser })
        assertEquals(1, vm.state.value.messages.count { !it.isUser })
    }
}
