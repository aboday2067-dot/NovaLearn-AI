package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.core.AppStrings
import com.example.core.localizedTitle
import com.example.data.onGoogleSignInClicked
import com.example.data.trySilentGoogleSignIn
import com.example.model.NovaWorld
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.AuthMode
import com.example.viewmodel.AuthOtpStep
import com.example.viewmodel.AuthenticationViewModel
import com.example.viewmodel.RecoverySubMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    authViewModel: AuthenticationViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uiState by authViewModel.uiState.collectAsStateWithLifecycle()

    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        authViewModel.resetForSignedOut()
    }

    val anyLoading = uiState.isLoadingOtp || uiState.isLoadingGoogle || uiState.isLoadingLogin

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("auth_language_toggle")
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings.isArabic) "English" else "العربية")
                }
            }

            // Compact Hero Artwork Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_nova_hero),
                        contentDescription = "NovaLearn AI Hero",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_nova_avatar),
                            contentDescription = "Nova AI",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = strings.slogan,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD8F3FF)
                            )
                        }
                    }
                }
            }

            // 3 Clean Auth Modes: Register (OTP), Login (Password/Google), Recovery (OTP)
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_mode_selector")
            ) {
                AuthMode.entries.forEachIndexed { idx, mode ->
                    val label = when (mode) {
                        AuthMode.REGISTER -> strings.authTabRegister
                        AuthMode.LOGIN -> strings.authTabLogin
                        AuthMode.RECOVERY -> strings.authTabRecovery
                    }
                    SegmentedButton(
                        selected = uiState.mode == mode,
                        onClick = { authViewModel.selectMode(mode) },
                        enabled = !anyLoading,
                        shape = SegmentedButtonDefaults.itemShape(
                            index = idx,
                            count = AuthMode.entries.size
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("auth_tab_${mode.name.lowercase()}")
                    ) {
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (uiState.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.errorMessage!!,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }

            if (uiState.infoMessage != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.infoMessage!!,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Main Form Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (uiState.mode) {
                        AuthMode.REGISTER -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.step == AuthOtpStep.FORM_INPUT) Icons.Rounded.PersonAdd else Icons.Rounded.MarkEmailRead,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.authTabRegister,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.registerOtpSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (uiState.step == AuthOtpStep.FORM_INPUT) {
                                OutlinedTextField(
                                    value = uiState.fullName,
                                    onValueChange = { authViewModel.updateFullName(it) },
                                    label = { Text(strings.fullNameLabel) },
                                    placeholder = { Text(strings.fullNameHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_name_input")
                                )

                                OutlinedTextField(
                                    value = uiState.email,
                                    onValueChange = { authViewModel.updateEmail(it) },
                                    label = { Text(strings.emailLabel) },
                                    placeholder = { Text(strings.emailHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_email_input")
                                )

                                Text(
                                    text = strings.registerStageLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NovaWorld.entries.forEach { stage ->
                                        FilterChip(
                                            selected = uiState.selectedStage == stage,
                                            onClick = { authViewModel.selectStage(stage) },
                                            leadingIcon = {
                                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                            },
                                            label = { Text(stage.localizedTitle(strings.isArabic)) },
                                            modifier = Modifier.testTag("register_stage_${stage.name.lowercase()}")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = uiState.password,
                                    onValueChange = { authViewModel.updatePassword(it) },
                                    label = { Text(strings.passwordLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = strings.passwordLabel
                                            )
                                        }
                                    },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_password_input")
                                )

                                OutlinedTextField(
                                    value = uiState.confirmPassword,
                                    onValueChange = { authViewModel.updateConfirmPassword(it) },
                                    label = { Text(strings.confirmPasswordLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showConfirmPassword = !showConfirmPassword },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = strings.confirmPasswordLabel
                                            )
                                        }
                                    },
                                    visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_confirm_password_input")
                                )

                                Button(
                                    onClick = { authViewModel.sendRegistrationOtp(strings.isArabic) },
                                    enabled = !anyLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("send_register_otp_button")
                                ) {
                                    if (uiState.isLoadingOtp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(strings.sendingOtp)
                                    } else {
                                        Text(strings.sendRegisterOtpButton, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                OtpSentBanner(
                                    bannerText = strings.otpSentBanner,
                                    email = uiState.email,
                                    changeEmailText = strings.changeEmail,
                                    enabled = !anyLoading,
                                    onChangeEmail = { authViewModel.editFormInputs() }
                                )

                                OutlinedTextField(
                                    value = uiState.otpCode,
                                    onValueChange = { authViewModel.updateOtpCode(it) },
                                    label = { Text(strings.otpCodeLabel) },
                                    placeholder = { Text(strings.otpCodeHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null) },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            authViewModel.verifyRegistrationOtpAndSave(
                                                invalidOtpError = strings.otpInvalidCodeError,
                                                isArabic = strings.isArabic,
                                                onAuthSuccess = onAuthSuccess
                                            )
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("register_otp_code_input")
                                )

                                Button(
                                    onClick = {
                                        authViewModel.verifyRegistrationOtpAndSave(
                                            invalidOtpError = strings.otpInvalidCodeError,
                                            isArabic = strings.isArabic,
                                            onAuthSuccess = onAuthSuccess
                                        )
                                    },
                                    enabled = !anyLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("verify_register_otp_button")
                                ) {
                                    if (uiState.isLoadingOtp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(strings.verifyingOtp)
                                    } else {
                                        Text(strings.verifyAndCreateAccountButton, fontWeight = FontWeight.Bold)
                                    }
                                }

                                ResendOtpRow(
                                    seconds = uiState.resendSecondsRemaining,
                                    resendLabel = strings.resendOtpButton,
                                    countdownLabel = strings.resendOtpCountdown,
                                    enabled = !anyLoading,
                                    onResend = { authViewModel.resendOtp(strings.isArabic) }
                                )
                            }
                        }

                        AuthMode.LOGIN -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = strings.loginSectionTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.loginSectionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (uiState.knownAccounts.isNotEmpty()) {
                                Text(
                                    text = strings.savedAccountsOnDeviceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    uiState.knownAccounts.forEach { hint ->
                                        AssistChip(
                                            onClick = { authViewModel.selectKnownAccountHint(hint) },
                                            label = { Text("${hint.displayName} (${hint.maskedEmail})") }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = uiState.email,
                                onValueChange = { authViewModel.updateEmail(it) },
                                label = { Text(strings.emailLabel) },
                                placeholder = { Text(strings.emailHint) },
                                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                singleLine = true,
                                enabled = !anyLoading,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_email_input")
                            )

                            OutlinedTextField(
                                value = uiState.password,
                                onValueChange = { authViewModel.updatePassword(it) },
                                label = { Text(strings.passwordLabel) },
                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showPassword = !showPassword },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = strings.passwordLabel
                                        )
                                    }
                                },
                                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                singleLine = true,
                                enabled = !anyLoading,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_password_input")
                            )

                            Button(
                                onClick = {
                                    authViewModel.signInWithEmailPassword(
                                        isArabic = strings.isArabic,
                                        trySilentCredentialSignIn = { trySilentGoogleSignIn(context, credentialManager) },
                                        onAuthSuccess = onAuthSuccess
                                    )
                                },
                                enabled = !anyLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (uiState.isLoadingLogin) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(strings.signingIn)
                                } else {
                                    Text(strings.signInEmailPasswordButton, fontWeight = FontWeight.Bold)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { authViewModel.selectMode(AuthMode.RECOVERY) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("forgot_credentials_link")
                                ) {
                                    Text(strings.forgotPasswordLink)
                                }
                            }
                        }

                        AuthMode.RECOVERY -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = strings.recoverySectionTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = strings.recoverySectionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilterChip(
                                    selected = uiState.recoverySubMode == RecoverySubMode.FORGOT_PASSWORD,
                                    onClick = { authViewModel.selectRecoverySubMode(RecoverySubMode.FORGOT_PASSWORD) },
                                    label = { Text(strings.recoverySubForgotPassword) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("recovery_sub_forgot_password")
                                )
                                FilterChip(
                                    selected = uiState.recoverySubMode == RecoverySubMode.FORGOT_EMAIL,
                                    onClick = { authViewModel.selectRecoverySubMode(RecoverySubMode.FORGOT_EMAIL) },
                                    label = { Text(strings.recoverySubForgotEmail) },
                                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("recovery_sub_forgot_email")
                                )
                            }

                            if (uiState.recoverySubMode == RecoverySubMode.FORGOT_EMAIL && uiState.knownAccounts.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.savedAccountsOnDeviceLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        uiState.knownAccounts.forEach { hint ->
                                            OutlinedButton(
                                                onClick = { authViewModel.selectKnownAccountHint(hint) },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text(
                                                    text = "${hint.displayName} • ${hint.educationLevel.localizedTitle(strings.isArabic)} • ${hint.maskedEmail}",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.step == AuthOtpStep.FORM_INPUT) {
                                OutlinedTextField(
                                    value = uiState.email,
                                    onValueChange = { authViewModel.updateEmail(it) },
                                    label = { Text(strings.emailLabel) },
                                    placeholder = { Text(strings.emailHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_email_input")
                                )

                                Button(
                                    onClick = { authViewModel.sendRecoveryOtp(strings.isArabic) },
                                    enabled = !anyLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("send_recovery_otp_button")
                                ) {
                                    if (uiState.isLoadingOtp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(strings.sendingOtp)
                                    } else {
                                        Text(strings.sendRecoveryOtpButton, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            } else {
                                OtpSentBanner(
                                    bannerText = if (uiState.recoverySubMode == RecoverySubMode.FORGOT_EMAIL) {
                                        strings.recoveredEmailBanner
                                    } else {
                                        strings.otpSentBanner
                                    },
                                    email = uiState.email,
                                    changeEmailText = strings.changeEmail,
                                    enabled = !anyLoading,
                                    onChangeEmail = { authViewModel.editFormInputs() }
                                )

                                OutlinedTextField(
                                    value = uiState.otpCode,
                                    onValueChange = { authViewModel.updateOtpCode(it) },
                                    label = { Text(strings.otpCodeLabel) },
                                    placeholder = { Text(strings.otpCodeHint) },
                                    leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null) },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    textStyle = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_otp_code_input")
                                )

                                OutlinedTextField(
                                    value = uiState.newPassword,
                                    onValueChange = { authViewModel.updateNewPassword(it) },
                                    label = { Text(strings.newPasswordLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showPassword = !showPassword },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = strings.newPasswordLabel
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_new_password_input")
                                )

                                OutlinedTextField(
                                    value = uiState.confirmNewPassword,
                                    onValueChange = { authViewModel.updateConfirmNewPassword(it) },
                                    label = { Text(strings.confirmNewPasswordLabel) },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                    visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    enabled = !anyLoading,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("recovery_confirm_password_input")
                                )

                                Button(
                                    onClick = {
                                        authViewModel.verifyRecoveryOtpAndReset(
                                            invalidOtpError = strings.otpInvalidCodeError,
                                            isArabic = strings.isArabic,
                                            onAuthSuccess = onAuthSuccess
                                        )
                                    },
                                    enabled = !anyLoading,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("verify_recovery_otp_button")
                                ) {
                                    if (uiState.isLoadingOtp) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(strings.verifyingOtp)
                                    } else {
                                        Text(strings.resetPasswordWithOtpButton, fontWeight = FontWeight.Bold)
                                    }
                                }

                                ResendOtpRow(
                                    seconds = uiState.resendSecondsRemaining,
                                    resendLabel = strings.resendOtpButton,
                                    countdownLabel = strings.resendOtpCountdown,
                                    enabled = !anyLoading,
                                    onResend = { authViewModel.resendOtp(strings.isArabic) }
                                )
                            }
                        }
                    }

                    if (uiState.isLoadingOtp) {
                        Text(
                            text = strings.otpServerWakeHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text(
                    text = strings.orDivider,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.weight(1f))
            }

            OutlinedButton(
                onClick = {
                    authViewModel.setGoogleLoading(true)
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            authViewModel.setGoogleLoading(false)
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            authViewModel.setGoogleLoading(false)
                            authViewModel.setErrorMessage(msg)
                        },
                        scope = scope,
                        onAuthCancelled = {
                            authViewModel.setGoogleLoading(false)
                        }
                    )
                },
                enabled = !anyLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (uiState.isLoadingGoogle) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(strings.signingIn)
                } else {
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun OtpSentBanner(
    bannerText: String,
    email: String,
    changeEmailText: String,
    enabled: Boolean,
    onChangeEmail: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onChangeEmail,
                enabled = enabled,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_otp_email_button")
            ) {
                Text(changeEmailText)
            }
        }
    }
}

@Composable
private fun ResendOtpRow(
    seconds: Int,
    resendLabel: String,
    countdownLabel: String,
    enabled: Boolean,
    onResend: () -> Unit
) {
    OutlinedButton(
        onClick = onResend,
        enabled = enabled && seconds == 0,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("resend_otp_button")
    ) {
        Text(
            text = if (seconds > 0) "$countdownLabel ${seconds}s" else resendLabel
        )
    }
}
