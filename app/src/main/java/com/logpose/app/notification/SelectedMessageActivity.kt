package com.logpose.app.notification

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.logpose.app.data.TransactionRepository
import com.logpose.app.data.AccountBalanceStore
import com.logpose.app.data.local.TransactionEntity
import com.logpose.app.data.local.TransactionType
import com.logpose.app.presentation.theme.LogPoseTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SelectedMessageActivity : FragmentActivity() {
    @Inject lateinit var repository: TransactionRepository
    private var parsed by mutableStateOf<TransactionEntity?>(null)
    private var parsedBalance by mutableStateOf<Long?>(null)
    private var amount by mutableStateOf("")
    private var type by mutableStateOf(TransactionType.EXPENSE)
    private var messageError by mutableStateOf(false)
    private var authorized by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        authorized = !getSharedPreferences("security", MODE_PRIVATE).getBoolean("app_lock", false)
        val sharedText = when (intent?.action) {
            Intent.ACTION_SEND -> intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()
            else -> ""
        }
        parsed = NotificationParser.parse("Shared message", sharedText, "USER_SELECTED_MESSAGE", System.currentTimeMillis())
        parsedBalance = AccountBalanceParser.parsePaise(sharedText)
        parsed?.let { amount = java.math.BigDecimal.valueOf(it.amountPaise, 2).toPlainString(); type = it.type }
        messageError = parsed == null && parsedBalance == null
        setContent {
            LogPoseTheme {
                if (!authorized) Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("LogPose is locked", style = MaterialTheme.typography.headlineMedium)
                    Button(onClick = ::authenticate) { Text("Unlock to review") }
                    TextButton(onClick = { finish() }) { Text("Cancel") }
                } else AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text(when { messageError -> "Couldn’t read this message"; parsed == null -> "Review account balance"; else -> "Review shared transaction" }) },
                    text = {
                        if (messageError) Text("No supported amount and payment direction were found. Nothing was saved.")
                        else Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("This message was shared by you. Review the details before saving; it stays on this device.")
                            parsedBalance?.let { Text("Available balance found · ₹${java.math.BigDecimal.valueOf(it, 2).toPlainString()}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                            if (parsed != null) {
                                OutlinedTextField(amount, { amount = it }, label = { Text("Transaction amount (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(type == TransactionType.EXPENSE, { type = TransactionType.EXPENSE }, label = { Text("Expense") })
                                    FilterChip(type == TransactionType.INCOME, { type = TransactionType.INCOME }, label = { Text("Income") })
                                }
                                Text("Category: ${parsed?.category ?: "Uncategorized"}")
                            }
                        }
                    },
                    confirmButton = {
                        if (!messageError) Button(enabled = parsed == null || amount.toBigDecimalOrNull()?.let { it > java.math.BigDecimal.ZERO } == true, onClick = {
                            parsedBalance?.let { AccountBalanceStore.save(this@SelectedMessageActivity, it, System.currentTimeMillis(), "Shared bank message") }
                            val row = parsed
                            if (row == null) { finish(); return@Button }
                            val paise = amount.toBigDecimal().setScale(2, java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact()
                            lifecycleScope.launch {
                                repository.addIfNotDuplicate(row.copy(amountPaise = paise, type = type, description = "Imported from a message you shared", source = "USER_SELECTED_MESSAGE", reviewStatus = "CONFIRMED"))
                                finish()
                            }
                        }) { Text("Save on device") }
                    },
                    dismissButton = { TextButton(onClick = { finish() }) { Text(if (messageError) "Close" else "Cancel") } }
                )
            }
        }
    }

    private fun authenticate() {
        if (BiometricManager.from(this).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) != BiometricManager.BIOMETRIC_SUCCESS) return
        val prompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { authorized = true }
        })
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("Unlock LogPose")
            .setSubtitle("Verify it’s you to review this transaction").setNegativeButtonText("Cancel")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG).build())
    }
}
