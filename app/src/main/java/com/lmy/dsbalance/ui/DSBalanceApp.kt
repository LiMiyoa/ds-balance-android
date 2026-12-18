package com.lmy.dsbalance.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lmy.dsbalance.ui.components.BrandMark
import com.lmy.dsbalance.ui.screens.DashboardScreen
import com.lmy.dsbalance.ui.screens.SettingsScreen
import com.lmy.dsbalance.ui.screens.SetupScreen

@Composable
fun DSBalanceApp(viewModel: AppViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val openUrl: (String) -> Unit = remember(context) {
        { url ->
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, "没有可用的浏览器来打开链接", Toast.LENGTH_SHORT).show()
            }
        }
    }

    BackHandler(
        enabled = state.screen == AppScreen.Settings || state.screen == AppScreen.ChangeKey,
    ) {
        if (state.screen == AppScreen.ChangeKey) {
            if (!state.isSavingKey) viewModel.backToSettings()
        } else {
            viewModel.openDashboard()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (state.screen) {
            AppScreen.Loading -> LaunchScreen()
            AppScreen.Setup -> SetupScreen(
                state = state,
                editing = false,
                onSubmit = viewModel::submitKey,
                onKeyChanged = viewModel::clearSetupError,
                onBack = null,
                onOpenUrl = openUrl,
            )
            AppScreen.ChangeKey -> SetupScreen(
                state = state,
                editing = true,
                onSubmit = viewModel::submitKey,
                onKeyChanged = viewModel::clearSetupError,
                onBack = viewModel::backToSettings,
                onOpenUrl = openUrl,
            )
            AppScreen.Dashboard -> DashboardScreen(
                state = state,
                onRefresh = viewModel::refresh,
                onOpenSettings = viewModel::openSettings,
                onSelectCurrency = viewModel::selectCurrency,
                onOpenUrl = openUrl,
                onChangeKey = viewModel::startChangeKey,
            )
            AppScreen.Settings -> SettingsScreen(
                state = state,
                onBack = viewModel::openDashboard,
                onChangeKey = viewModel::startChangeKey,
                onRemoveKey = viewModel::removeKey,
                onClearHistory = viewModel::clearHistory,
                onOpenUrl = openUrl,
            )
        }
    }
}

@Composable
private fun LaunchScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMark(size = 64.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "DS 余额",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "正在打开本机凭据…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(18.dp))
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.2.dp)
        }
    }
}
