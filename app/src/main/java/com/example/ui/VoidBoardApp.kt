package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.arqoven.data.BeryDeviceAccountStore
import com.example.arqoven.ui.screens.BeryPrivacyPolicyScreen
import com.example.arqoven.ui.screens.BeryPromoVideoScreen
import com.example.ui.screens.BeryDeviceSetupScreen
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

@Composable
fun VoidBoardApp(
  container: VoidBoardContainer,
  deepLink: Pair<String, String?>? = null,
  onDeepLinkConsumed: () -> Unit = {},
) {
  val deviceStore = remember(container.appContext) { BeryDeviceAccountStore(container.appContext) }
  val vaultOrNull by deviceStore.vaultFlow.collectAsStateWithLifecycle(initialValue = null)
  val scope = rememberCoroutineScope()

  var showPreSetupPromo by remember { mutableStateOf(false) }
  var showPreSetupPrivacy by remember { mutableStateOf(false) }

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    val vault = vaultOrNull
    if (vault == null) {
      Box(modifier = Modifier.fillMaxSize().background(VoidBlack))
      return@CompositionLocalProvider
    }

    val activeAccount = vault.activeAccount
    if (activeAccount == null) {
      when {
        showPreSetupPromo -> {
          BeryPromoVideoScreen(
            ctaLabel = "ابدأ في Bery",
            onDismiss = { showPreSetupPromo = false },
          )
        }
        showPreSetupPrivacy -> {
          BeryPrivacyPolicyScreen(onBack = { showPreSetupPrivacy = false })
        }
        else -> {
          BeryDeviceSetupScreen(
            onCreateAccount = { fullName, username, phone, email, onError ->
              scope.launch {
                val res =
                  deviceStore.createOrRegisterAccount(
                    fullName = fullName,
                    username = username,
                    phone = phone,
                    email = email,
                    country = null,
                  )
                res.exceptionOrNull()?.let { onError(it.message ?: "تعذر إنشاء حساب الجهاز") }
              }
            },
            onTransferWithCode = { code, confirmedByOwner, onError ->
              scope.launch {
                val res =
                  deviceStore.linkAccountByTransferCode(
                    rawCode = code,
                    confirmedByOwnerDevice = confirmedByOwner,
                  )
                res.exceptionOrNull()?.let { err ->
                  if (err.message == "CONFIRM_REQUIRED") {
                    onError("CONFIRM_REQUIRED")
                  } else {
                    onError(err.message ?: "رمز النقل غير صالح")
                  }
                }
              }
            },
            onWatchPromo = { showPreSetupPromo = true },
            onOpenPrivacyPolicy = { showPreSetupPrivacy = true },
          )
        }
      }
    } else {
      key(activeAccount.accountId) {
        BeryDeviceAppShell(
          container = container,
          deviceStore = deviceStore,
          vault = vault,
          account = activeAccount,
          deepLink = deepLink,
          onDeepLinkConsumed = onDeepLinkConsumed,
        )
      }
    }
  }
}
