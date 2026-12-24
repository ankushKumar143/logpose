package com.logpose.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import com.logpose.app.presentation.LogPoseApp
import com.logpose.app.presentation.theme.LogPoseTheme
import com.logpose.app.presentation.theme.Woodland

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val security by lazy { getSharedPreferences("security", MODE_PRIVATE) }
    private var locked by mutableStateOf(false)
    private var lockEnabled by mutableStateOf(false)
    private var enablingLock = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        locked = security.getBoolean("app_lock", false)
        lockEnabled = locked
        setContent {
            LogPoseTheme {
                if (locked) AppLockedScreen(::authenticate) else LogPoseApp(
                    appLockEnabled = lockEnabled,
                    onAppLockChange = { enabled ->
                        if (enabled) { enablingLock = true; authenticate() }
                        else { security.edit().putBoolean("app_lock", false).apply(); lockEnabled = false; locked = false }
                    }
                )
            }
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations && security.getBoolean("app_lock", false)) locked = true
        super.onStop()
    }

    private fun authenticate() {
        val manager = BiometricManager.from(this)
        if (manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) != BiometricManager.BIOMETRIC_SUCCESS) {
            enablingLock = false
            Toast.makeText(this, "Set up a strong fingerprint or face unlock in phone settings first.", Toast.LENGTH_LONG).show()
            return
        }
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                if (enablingLock) { security.edit().putBoolean("app_lock", true).apply(); lockEnabled = true }
                enablingLock = false
                locked = false
            }
            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                if (enablingLock) { enablingLock = false; Toast.makeText(this@MainActivity, "App lock was not enabled.", Toast.LENGTH_SHORT).show() }
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder().setTitle("Unlock LogPose")
            .setSubtitle("Verify it’s you to open your finance journal")
            .setNegativeButtonText("Cancel").setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build()
        prompt.authenticate(info)
    }
}

@androidx.compose.runtime.Composable
private fun AppLockedScreen(onUnlock: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("LogPose is locked", style = MaterialTheme.typography.headlineMedium, color = Woodland)
        Text("Use your phone’s biometric unlock to view your local finance journal.", modifier = Modifier.padding(vertical = 14.dp))
        Button(onClick = onUnlock) { Text("Unlock LogPose") }
    }
}
