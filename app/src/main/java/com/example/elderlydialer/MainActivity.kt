package com.example.elderlydialer

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.compose.rememberNavController
import com.example.elderlydialer.config.ThemeMode
import com.example.elderlydialer.data.datastore.SettingsDataStore
import com.example.elderlydialer.ui.components.LargeButton
import com.example.elderlydialer.ui.navigation.AppNavigation
import com.example.elderlydialer.ui.screens.PermissionRequestScreen
import com.example.elderlydialer.ui.theme.ElderlyDialerTheme
import com.example.elderlydialer.util.PermissionHelper
import com.example.elderlydialer.util.RoleHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var settingsDataStore: SettingsDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        setContent {
            val themeModeString by settingsDataStore.themeMode.collectAsState(initial = ThemeMode.SYSTEM.name)
            val systemIsDark = isSystemInDarkTheme()
            val isDark = try {
                when (ThemeMode.valueOf(themeModeString)) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> systemIsDark
                }
            } catch (_: Exception) {
                systemIsDark
            }

            val context = LocalContext.current

            var allPermissionsGranted by remember {
                mutableStateOf(
                    PermissionHelper.REQUIRED_PERMISSIONS.all {
                        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                    }
                )
            }

            var isDefaultDialer by remember {
                mutableStateOf(RoleHelper.isDefaultDialer(context))
            }

            var skipDefaultDialer by rememberSaveable {
                mutableStateOf(false)
            }

            var showNotDetectedMessage by remember {
                mutableStateOf(false)
            }

            var navigateToCall by rememberSaveable {
                mutableStateOf(intent?.getBooleanExtra("NAVIGATE_TO_CALL", false) ?: false)
            }

            DisposableEffect(Unit) {
                val listener = Consumer<Intent> { newIntent ->
                    if (newIntent.getBooleanExtra("NAVIGATE_TO_CALL", false)) {
                        navigateToCall = true
                    }
                }
                addOnNewIntentListener(listener)
                onDispose { removeOnNewIntentListener(listener) }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        isDefaultDialer = RoleHelper.isDefaultDialer(context)
                        showNotDetectedMessage = false
                        allPermissionsGranted = PermissionHelper.REQUIRED_PERMISSIONS.all {
                            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            ElderlyDialerTheme(darkTheme = isDark) {
                when {
                    !allPermissionsGranted -> {
                        PermissionRequestScreen(
                            onAllPermissionsGranted = {
                                allPermissionsGranted = true
                            }
                        )
                    }
                    !isDefaultDialer && !skipDefaultDialer -> {
                        DefaultDialerSetupScreen(
                            notDetectedMessage = showNotDetectedMessage,
                            onOpenSettings = {
                                showNotDetectedMessage = false
                                RoleHelper.openDialerSwitchScreen(context)
                            },
                            onRecheck = {
                                isDefaultDialer = RoleHelper.isDefaultDialer(context)
                                showNotDetectedMessage = !isDefaultDialer
                            },
                            onSkip = {
                                skipDefaultDialer = true
                            }
                        )
                    }
                    else -> {
                        val navController = rememberNavController()
                        AppNavigation(
                            navController = navController,
                            navigateToCall = navigateToCall,
                            onNavigateToCallConsumed = { navigateToCall = false }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DefaultDialerSetupScreen(
    notDetectedMessage: Boolean,
    onOpenSettings: () -> Unit,
    onRecheck: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Switch Phone App",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "ElderlyDialer works best as your default Phone app.\n" +
                    "1. Tap the button below.\n" +
                    "2. Choose ElderlyDialer as the Phone app.\n" +
                    "3. Return to this app.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center
        )

        if (notDetectedMessage) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "ElderlyDialer is not the default Phone app yet.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        LargeButton(
            text = "Open Phone App Settings",
            onClick = onOpenSettings
        )

        Spacer(modifier = Modifier.height(16.dp))

        LargeButton(
            text = "Check Again",
            onClick = onRecheck,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        LargeButton(
            text = "Continue without default dialer",
            onClick = onSkip,
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun DefaultDialerSetupScreenPreview() {
    ElderlyDialerTheme {
        DefaultDialerSetupScreen(
            notDetectedMessage = false,
            onOpenSettings = {},
            onRecheck = {},
            onSkip = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 400, heightDp = 800)
@Composable
fun DefaultDialerSetupScreenNotDetectedPreview() {
    ElderlyDialerTheme {
        DefaultDialerSetupScreen(
            notDetectedMessage = true,
            onOpenSettings = {},
            onRecheck = {},
            onSkip = {}
        )
    }
}