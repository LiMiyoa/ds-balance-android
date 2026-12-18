package com.lmy.dsbalance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lmy.dsbalance.data.ApiErrorKind
import com.lmy.dsbalance.data.BalanceApiException
import com.lmy.dsbalance.data.BalanceInfo
import com.lmy.dsbalance.data.BalanceResponse
import com.lmy.dsbalance.data.BalanceStore
import com.lmy.dsbalance.data.CredentialStore
import com.lmy.dsbalance.data.DeepSeekApi
import com.lmy.dsbalance.data.asSnapshot
import com.lmy.dsbalance.data.orderedInfos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger

class AppViewModel(
    application: Application,
    private val api: DeepSeekApi,
    private val credentials: CredentialStore,
    private val store: BalanceStore,
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        api = DeepSeekApi(),
        credentials = CredentialStore(application),
        store = BalanceStore(application),
    )

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    private var apiKey: String? = null
    private val dataMutex = Mutex()

    /** Changes whenever the credential is replaced or removed. */
    private val credentialGeneration = AtomicInteger(0)

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val key = credentials.readKey()
                val snapshot = if (key != null) store.readSnapshot() else null
                val history = if (key != null) store.readHistory() else emptyList()
                Triple(key, snapshot, history)
            }
            val key = loaded.first
            if (key == null) {
                _state.value = AppUiState(screen = AppScreen.Setup)
                return@launch
            }

            apiKey = key
            val cached = loaded.second
            val history = loaded.third
            val cachedResponse = cached?.let {
                BalanceResponse(isAvailable = it.isAvailable, balanceInfos = it.balances)
            }
            _state.value = AppUiState(
                screen = AppScreen.Dashboard,
                balance = cachedResponse,
                lastUpdatedAt = cached?.fetchedAt,
                history = history,
                selectedCurrency = defaultCurrency(cachedResponse?.orderedInfos(), current = null),
                keyHint = maskKey(key),
            )
            refresh()
        }
    }

    fun submitKey(rawKey: String) {
        if (_state.value.isSavingKey) return
        val key = rawKey.trim()
        val problem = when {
            key.isEmpty() -> "请先粘贴 DeepSeek API Key。"
            key.any { it.isWhitespace() } -> "API Key 中不能包含空格或换行，请重新复制。"
            else -> null
        }
        if (problem != null) {
            _state.update { it.copy(setupError = problem) }
            return
        }

        _state.update { it.copy(isSavingKey = true, setupError = null) }
        viewModelScope.launch {
            val response = try {
                withContext(Dispatchers.IO) { api.fetchBalance(key) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Exception) {
                _state.update {
                    if (it.isSavingKey) it.copy(isSavingKey = false, setupError = uiErrorFor(error).message) else it
                }
                return@launch
            }

            val fetchedAt = System.currentTimeMillis()
            val recorded = try {
                withContext(Dispatchers.IO) {
                    dataMutex.withLock {
                        // Do not let a slow, older balance refresh overwrite a
                        // newly saved account's cache.
                        credentialGeneration.incrementAndGet()
                        credentials.saveKey(key)
                        store.clearAll()
                        store.record(response.asSnapshot(fetchedAt))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _state.update {
                    if (it.isSavingKey) {
                        it.copy(isSavingKey = false, setupError = "无法安全保存 API Key，请重试。")
                    } else {
                        it
                    }
                }
                return@launch
            }

            apiKey = key
            _state.value = AppUiState(
                screen = AppScreen.Dashboard,
                balance = response,
                lastUpdatedAt = fetchedAt,
                history = recorded.history,
                selectedCurrency = defaultCurrency(response.orderedInfos(), current = null),
                keyHint = maskKey(key),
            )
        }
    }

    fun refresh() {
        val key = apiKey ?: return
        if (_state.value.isRefreshing) return
        val generation = credentialGeneration.get()

        _state.update { it.copy(isRefreshing = true, error = null) }
        viewModelScope.launch {
            val response = try {
                withContext(Dispatchers.IO) { api.fetchBalance(key) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (error: Exception) {
                if (credentialGeneration.get() == generation) {
                    _state.update {
                        if (credentialGeneration.get() == generation) {
                            it.copy(isRefreshing = false, error = uiErrorFor(error))
                        } else {
                            it
                        }
                    }
                }
                return@launch
            }

            ensureActive()
            val fetchedAt = System.currentTimeMillis()
            val recorded = withContext(Dispatchers.IO) {
                dataMutex.withLock {
                    if (credentialGeneration.get() != generation) {
                        null
                    } else {
                        store.record(response.asSnapshot(fetchedAt))
                    }
                }
            }
            if (recorded == null || credentialGeneration.get() != generation) return@launch

            _state.update { current ->
                if (credentialGeneration.get() != generation) return@update current
                current.copy(
                    isRefreshing = false,
                    error = null,
                    balance = response,
                    lastUpdatedAt = fetchedAt,
                    history = recorded.history,
                    selectedCurrency = defaultCurrency(
                        balances = response.orderedInfos(),
                        current = current.selectedCurrency,
                    ),
                )
            }
        }
    }

    fun selectCurrency(currency: String) {
        _state.update { current ->
            val available = current.balance?.orderedInfos()?.any { it.currency == currency } == true
            if (available) current.copy(selectedCurrency = currency) else current
        }
    }

    fun clearSetupError() {
        _state.update { if (it.setupError != null) it.copy(setupError = null) else it }
    }

    fun openSettings() {
        _state.update { if (it.screen == AppScreen.Dashboard) it.copy(screen = AppScreen.Settings) else it }
    }

    fun openDashboard() {
        _state.update {
            if (it.screen == AppScreen.Settings || it.screen == AppScreen.ChangeKey) {
                it.copy(screen = AppScreen.Dashboard, setupError = null, isSavingKey = false)
            } else {
                it
            }
        }
    }

    fun startChangeKey() {
        _state.update {
            if (it.screen == AppScreen.Settings || it.screen == AppScreen.Dashboard) {
                it.copy(screen = AppScreen.ChangeKey, setupError = null, isSavingKey = false)
            } else {
                it
            }
        }
    }

    fun backToSettings() {
        _state.update {
            if (it.screen == AppScreen.ChangeKey) {
                it.copy(screen = AppScreen.Settings, setupError = null, isSavingKey = false)
            } else {
                it
            }
        }
    }

    fun removeKey() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dataMutex.withLock {
                    credentialGeneration.incrementAndGet()
                    credentials.deleteKey()
                    store.clearAll()
                }
            }
            apiKey = null
            _state.value = AppUiState(screen = AppScreen.Setup)
        }
    }

    fun clearHistory() {
        val generation = credentialGeneration.get()
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dataMutex.withLock {
                    if (credentialGeneration.get() == generation) store.clearHistory()
                }
            }
            if (credentialGeneration.get() == generation) {
                _state.update { it.copy(history = emptyList()) }
            }
        }
    }

    private fun uiErrorFor(error: Exception): UiError = when (error) {
        is BalanceApiException -> when (error.kind) {
            ApiErrorKind.INVALID_KEY -> UiError(
                message = "API Key 无效或已失效，请检查后重新保存。",
                isAuthError = true,
            )
            ApiErrorKind.RATE_LIMITED -> UiError("请求过于频繁，请稍等片刻再试。")
            ApiErrorKind.SERVER_ERROR -> UiError(
                "DeepSeek 服务暂时不可用（HTTP ${error.httpCode}），请稍后重试。",
            )
            ApiErrorKind.CLIENT_ERROR -> UiError(
                "请求未被接受（HTTP ${error.httpCode}），请检查后重试。",
            )
            ApiErrorKind.INVALID_RESPONSE -> UiError("DeepSeek 返回了无法识别的数据，请稍后重试。")
        }
        is SocketTimeoutException -> UiError("连接 DeepSeek 超时，请检查网络后重试。")
        is UnknownHostException, is ConnectException -> UiError("无法连接 DeepSeek，请检查网络后重试。")
        is IOException -> UiError("网络连接失败，请检查网络后重试。")
        else -> UiError("获取余额失败，请稍后重试。")
    }

    private fun defaultCurrency(balances: List<BalanceInfo>?, current: String?): String? {
        val codes = balances.orEmpty().map { it.currency }
        return when {
            current != null && current in codes -> current
            "CNY" in codes -> "CNY"
            else -> codes.firstOrNull() ?: current
        }
    }

    private fun maskKey(key: String): String {
        val prefix = if (key.startsWith("sk-")) "sk-" else ""
        return "$prefix••••••••${key.takeLast(4)}"
    }
}
