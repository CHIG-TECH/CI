package com.example.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.CoapIdentity
import com.example.i18n.LocalCoapI18n
import com.example.ui.components.CoapOfficialLogoCard
import com.example.ui.components.NoticeBanner
import com.example.ui.components.OverlayTopBar
import com.example.ui.theme.CoapGold
import com.example.ui.theme.CoapNavy
import com.example.ui.theme.CoapNavyDeep
import com.example.ui.viewmodel.AdminFeedback

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminAuthScreen(
    hasSuperAdmin: Boolean?,
    feedback: AdminFeedback?,
    onBack: () -> Unit,
    onClaimSuperAdmin: (fullName: String, email: String, passphrase: String, confirm: String) -> Unit,
    onRegister: (fullName: String, email: String, passphrase: String, confirm: String) -> Unit,
    onSignIn: (email: String, passphrase: String) -> Unit,
    onRecover: (email: String, recoveryCode: String, newPassphrase: String, confirm: String) -> Unit,
) {
    // mode: "signin" | "register" | "recover" | "setup"
    var mode by rememberSaveable { mutableStateOf("signin") }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var passphrase by rememberSaveable { mutableStateOf("") }
    var confirmPassphrase by rememberSaveable { mutableStateOf("") }
    var recoveryCode by rememberSaveable { mutableStateOf("") }
    val i18n = LocalCoapI18n.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        OverlayTopBar(
            title = when (mode) {
                "register" -> i18n.t("auth.create_title")
                "recover" -> i18n.t("auth.recover_title")
                "setup" -> i18n.t("auth.setup_title")
                else -> i18n.t("auth.login_title")
            },
            subtitle = i18n.t("auth.subtitle"),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CoapOfficialLogoCard(
                    logoHeight = 96.dp,
                    modifier = Modifier.fillMaxWidth(),
                )

                NoticeBanner(
                    text = i18n.t("auth.info_banner"),
                    isWarning = false,
                )

                if (feedback != null) {
                    NoticeBanner(text = feedback.message, isWarning = feedback.isError)
                }

                if (hasSuperAdmin == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = mode == "signin",
                            onClick = { mode = "signin" },
                            label = { Text(i18n.t("auth.login_title")) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            modifier = Modifier.testTag("auth_mode_login"),
                        )
                        FilterChip(
                            selected = mode == "register",
                            onClick = { mode = "register" },
                            label = { Text(i18n.t("auth.create_title")) },
                            leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                            modifier = Modifier.testTag("auth_mode_register"),
                        )
                        FilterChip(
                            selected = mode == "recover",
                            onClick = { mode = "recover" },
                            label = { Text(i18n.t("auth.recover_title")) },
                            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                            modifier = Modifier.testTag("auth_mode_recover"),
                        )
                    }

                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (mode == "setup") CoapGold.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (mode) {
                                "register" -> {
                                    Text(i18n.t("auth.create_title"), style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = i18n.t("auth.info_banner"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it },
                                        label = { Text(i18n.t("auth.full_name")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_name"),
                                    )
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(i18n.t("auth.email")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_email"),
                                    )
                                    OutlinedTextField(
                                        value = passphrase,
                                        onValueChange = { passphrase = it },
                                        label = { Text(i18n.t("auth.passphrase")) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_pass"),
                                    )
                                    OutlinedTextField(
                                        value = confirmPassphrase,
                                        onValueChange = { confirmPassphrase = it },
                                        label = { Text(i18n.t("auth.confirm_pass")) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("register_confirm"),
                                    )
                                    Button(
                                        onClick = { onRegister(fullName, email, passphrase, confirmPassphrase) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("register_submit"),
                                    ) {
                                        Text(i18n.t("auth.register_btn"))
                                    }
                                }

                                "setup" -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoapGold)
                                        Text("Initial Super Administrator Setup", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "No Super Administrator exists yet on this device. Claim it once with your own strong passphrase (8+ characters). This setup locks permanently afterward.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedTextField(
                                        value = fullName.ifBlank { CoapIdentity.FOUNDER },
                                        onValueChange = { fullName = it },
                                        label = { Text("Full Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_name"),
                                    )
                                    OutlinedTextField(
                                        value = email.ifBlank { CoapIdentity.EMAIL },
                                        onValueChange = { email = it },
                                        label = { Text("Administrator Email") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_email"),
                                    )
                                    OutlinedTextField(
                                        value = passphrase,
                                        onValueChange = { passphrase = it },
                                        label = { Text("Choose Passphrase (8+ chars)") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_pass"),
                                    )
                                    OutlinedTextField(
                                        value = confirmPassphrase,
                                        onValueChange = { confirmPassphrase = it },
                                        label = { Text("Confirm Passphrase") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_setup_confirm"),
                                    )
                                    Button(
                                        onClick = {
                                            onClaimSuperAdmin(
                                                fullName.ifBlank { CoapIdentity.FOUNDER },
                                                email.ifBlank { CoapIdentity.EMAIL },
                                                passphrase,
                                                confirmPassphrase,
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoapNavy),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_setup_submit"),
                                    ) {
                                        Text("Create Super Admin Account")
                                    }
                                }

                                "recover" -> {
                                    Text(i18n.t("auth.recover_title"), style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(i18n.t("auth.email")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_email"),
                                    )
                                    OutlinedTextField(
                                        value = recoveryCode,
                                        onValueChange = { recoveryCode = it },
                                        label = { Text(i18n.t("auth.recovery_code")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_recover_code"),
                                    )
                                    OutlinedTextField(
                                        value = passphrase,
                                        onValueChange = { passphrase = it },
                                        label = { Text(i18n.t("auth.passphrase")) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_pass"),
                                    )
                                    OutlinedTextField(
                                        value = confirmPassphrase,
                                        onValueChange = { confirmPassphrase = it },
                                        label = { Text(i18n.t("auth.confirm_pass")) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Button(
                                        onClick = { onRecover(email, recoveryCode, passphrase, confirmPassphrase) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoapNavyDeep),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_login_submit"),
                                    ) {
                                        Text(i18n.t("auth.reset_btn"))
                                    }
                                }

                                else -> {
                                    Text(i18n.t("auth.login_title"), style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(i18n.t("auth.email")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_email"),
                                    )
                                    OutlinedTextField(
                                        value = passphrase,
                                        onValueChange = { passphrase = it },
                                        label = { Text(i18n.t("auth.passphrase")) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("admin_login_pass"),
                                    )
                                    Button(
                                        onClick = { onSignIn(email, passphrase) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CoapNavyDeep),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_login_submit"),
                                    ) {
                                        Text(i18n.t("auth.sign_in_btn"))
                                    }
                                }
                            }
                        }
                    }

                    if (!hasSuperAdmin && mode != "setup") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, CoapGold.copy(alpha = 0.45f)),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = CoapGold)
                                    Text("First-time organisation owner?", style = MaterialTheme.typography.labelLarge)
                                }
                                Text(
                                    text = "No Super Administrator is configured on this device yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                OutlinedButton(
                                    onClick = { mode = "setup" },
                                    modifier = Modifier.fillMaxWidth().testTag("open_super_admin_setup"),
                                ) {
                                    Text("Set Up Super Administrator")
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
