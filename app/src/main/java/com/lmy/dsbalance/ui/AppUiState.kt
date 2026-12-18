package com.lmy.dsbalance.ui

import com.lmy.dsbalance.data.BalanceResponse
import com.lmy.dsbalance.data.BalanceSnapshot

enum class AppScreen {
    Loading,
    Setup,
    Dashboard,
    Settings,
    ChangeKey,
}

data class UiError(
    val message: String,
    val isAuthError: Boolean = false,
)

data class AppUiState(
    val screen: AppScreen = AppScreen.Loading,
    val balance: BalanceResponse? = null,
    val lastUpdatedAt: Long? = null,
    val isRefreshing: Boolean = false,
    val error: UiError? = null,
    val selectedCurrency: String? = null,
    val history: List<BalanceSnapshot> = emptyList(),
    val keyHint: String? = null,
    val isSavingKey: Boolean = false,
    val setupError: String? = null,
)
