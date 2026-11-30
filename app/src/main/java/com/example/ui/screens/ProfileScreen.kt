package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.AvatarImageProcessor
import com.example.core.AvatarProcessResult
import com.example.core.BackendSessionUser
import com.example.core.localizedTitle
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView
import com.example.viewmodel.AuthOtpStep
import com.example.viewmodel.ProfileSecurityUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    isSaving: Boolean,
    isAdmin: Boolean = false,
    onOpenAdminDashboard: () -> Unit = {},
    onUpdateAvatarOnly: (String?) -> Unit,
    onSaveProfile: (
        displayName: String,
        avatarBase64: String?,
        bio: String?,
        birthDate: String?,
        country: String?,
        city: String?,
        educationLevel: NovaWorld,
        institution: String?,
        department: String?,
        interests: List<String>,
        learningGoals: List<String>,
        preferredSubjects: List<String>,
        preferredWorld: NovaWorld,
        preferredLanguage: String,
        themeMode: String,
        novaLiteMode: Boolean
    ) -> Unit,
    sessionUser: BackendSessionUser? = null,
    sessionExpiresAt: String? = null,
    securityState: ProfileSecurityUiState = ProfileSecurityUiState(),
    onRefreshSecurityOverview: () -> Unit = {},
    onResetOtpChange: (String) -> Unit = {},
    onResetNewPasswordChange: (String) -> Unit = {},
    onResetConfirmPasswordChange: (String) -> Unit = {},
    onRequestPasswordReset: () -> Unit = {},
    onConfirmPasswordReset: () -> Unit = {},
    onCancelPasswordReset: () -> Unit = {},
    onRevokeSession: (String) -> Unit = {},
    onRevokeOtherSessions: () -> Unit = {},
    onRevokeAllSessions: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data

    if (profileState is UiState.Loading && profile == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var displayName by remember(profile?.userId, profile?.displayName) {
        mutableStateOf(profile?.displayName ?: "Nova Learner")
    }
    var avatarBase64 by remember(profile?.userId, profile?.avatarBase64) {
        mutableStateOf(profile?.avatarBase64)
    }
    var photoError by remember { mutableStateOf<String?>(null) }

    var bio by remember(profile?.userId, profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var birthDate by remember(profile?.userId, profile?.birthDate) { mutableStateOf(profile?.birthDate.orEmpty()) }
    var country by remember(profile?.userId, profile?.country) { mutableStateOf(profile?.country.orEmpty()) }
    var city by remember(profile?.userId, profile?.city) { mutableStateOf(profile?.city.orEmpty()) }
    var educationLevel by remember(profile?.userId, profile?.educationLevel) {
        mutableStateOf(NovaWorld.fromRaw(profile?.educationLevel))
    }
    var preferredWorld by remember(profile?.userId, profile?.preferredWorld) {
        mutableStateOf(NovaWorld.fromRaw(profile?.preferredWorld))
    }
    var institution by remember(profile?.userId, profile?.institution) {
        mutableStateOf(profile?.institution.orEmpty())
    }
    var department by remember(profile?.userId, profile?.department) {
        mutableStateOf(profile?.department.orEmpty())
    }
    var interests by remember(profile?.userId, profile?.interests) {
        mutableStateOf(profile?.interests.orEmpty())
    }
    var learningGoals by remember(profile?.userId, profile?.learningGoals) {
        mutableStateOf(profile?.learningGoals.orEmpty())
    }
    var preferredSubjects by remember(profile?.userId, profile?.preferredSubjects) {
        mutableStateOf(profile?.preferredSubjects.orEmpty())
    }
    var preferredLanguage by remember(profile?.userId, profile?.preferredLanguage) {
        mutableStateOf(profile?.preferredLanguage ?: if (strings.isArabic) "ar" else "en")
    }
    var themeMode by remember(profile?.userId, profile?.themeMode) {
        mutableStateOf(profile?.themeMode ?: "system")
    }
    var novaLiteMode by remember(profile?.userId, profile?.novaLiteMode) {
        mutableStateOf(profile?.novaLiteMode ?: false)
    }

    // Zero-permission Android Photo Picker (Google Play compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (val result = AvatarImageProcessor.processPickedImage(context, uri)) {
                is AvatarProcessResult.Success -> {
                    photoError = null
                    avatarBase64 = result.dataUri
                    // Persist immediately to Firestore so reload/restart always preserves it!
                    onUpdateAvatarOnly(result.dataUri)
                }
                is AvatarProcessResult.Error -> {
                    photoError = if (strings.isArabic) result.messageAr else result.messageEn
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.profileHeader,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        if (isAdmin) {
            Card(
                onClick = onOpenAdminDashboard,
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_admin_dashboard_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = if (strings.isArabic) "لوحة إدارة المنصة (للمدير فقط)" else "Platform Admin Console",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isArabic) {
                                    "إدارة المستخدمين، الإعلانات، رمز App Check، والرقابة"
                                } else {
                                    "Manage users, announcements, App Check debug UUID & moderation"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                    Button(
                        onClick = onOpenAdminDashboard,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (strings.isArabic) "فتح" else "Open")
                    }
                }
            }
        }

        // Avatar Photo Card (with immediate Firestore cloud persistence)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UserAvatarView(
                    displayName = displayName,
                    avatarBase64 = avatarBase64,
                    size = 92.dp
                )
                Text(
                    text = strings.photoRulesHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (photoError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = photoError!!,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_choose_photo_button")
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.changePhoto)
                    }

                    if (!avatarBase64.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                avatarBase64 = null
                                photoError = null
                                onUpdateAvatarOnly(null)
                            },
                            enabled = !isSaving,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("profile_remove_photo_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.removePhoto)
                        }
                    }
                }
            }
        }

        // Core Identity & Academic Fields
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text(strings.displayNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_display_name_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text(strings.bioLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .testTag("profile_bio_input")
                )
                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(strings.birthDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.countryLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(strings.cityLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = strings.educationLevelLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NovaWorld.entries.forEach { level ->
                        FilterChip(
                            selected = educationLevel == level,
                            onClick = {
                                educationLevel = level
                                preferredWorld = level
                            },
                            label = { Text(level.localizedTitle(strings.isArabic)) }
                        )
                    }
                }

                OutlinedTextField(
                    value = institution,
                    onValueChange = { institution = it },
                    label = { Text(strings.institutionLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text(strings.departmentLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Flexible Personalization Lists (Interests, Goals, Preferred Subjects)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TagEditorSection(
                    title = strings.interestsLabel,
                    hint = strings.addTagHint,
                    tags = interests,
                    onTagsChange = { interests = it }
                )
                TagEditorSection(
                    title = strings.goalsLabel,
                    hint = strings.addTagHint,
                    tags = learningGoals,
                    onTagsChange = { learningGoals = it }
                )
                TagEditorSection(
                    title = strings.subjectsLabel,
                    hint = strings.addTagHint,
                    tags = preferredSubjects,
                    onTagsChange = { preferredSubjects = it }
                )
            }
        }

        // Preferences: Language, Theme, Nova Lite
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferredLanguage == "en",
                        onClick = { preferredLanguage = "en" },
                        label = { Text("English") }
                    )
                    FilterChip(
                        selected = preferredLanguage == "ar",
                        onClick = { preferredLanguage = "ar" },
                        label = { Text("العربية") }
                    )
                }

                Text(strings.themeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = themeMode == "system",
                        onClick = { themeMode = "system" },
                        label = { Text(strings.themeSystem) }
                    )
                    FilterChip(
                        selected = themeMode == "light",
                        onClick = { themeMode = "light" },
                        label = { Text(strings.themeLight) }
                    )
                    FilterChip(
                        selected = themeMode == "dark",
                        onClick = { themeMode = "dark" },
                        label = { Text(strings.themeDark) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.novaLiteLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = novaLiteMode,
                        onCheckedChange = { novaLiteMode = it },
                        modifier = Modifier.testTag("profile_nova_lite_switch")
                    )
                }
            }
        }

        Button(
            onClick = {
                onSaveProfile(
                    displayName,
                    avatarBase64,
                    bio,
                    birthDate,
                    country,
                    city,
                    educationLevel,
                    institution,
                    department,
                    interests,
                    learningGoals,
                    preferredSubjects,
                    preferredWorld,
                    preferredLanguage,
                    themeMode,
                    novaLiteMode
                )
            },
            enabled = !isSaving && displayName.isNotBlank(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("profile_save_button")
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.saveProfile)
            }
        }

        // Backend Identity, OTP Password Reset, Active Sessions & Security Activity
        var revealResetPasswords by remember { mutableStateOf(false) }
        val activeEmail = sessionUser?.email ?: profile?.accountEmail.orEmpty()

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = strings.securitySectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onRefreshSecurityOverview,
                        enabled = !securityState.isLoadingSessions && !securityState.isLoadingActivity,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("profile_refresh_security_button")
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = if (strings.isArabic) "تحديث بيانات الأمان" else "Refresh security overview"
                        )
                    }
                }

                Text(
                    text = strings.setPasswordSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (activeEmail.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = activeEmail,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (sessionUser != null) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(
                                                if (strings.isArabic) "الحالة: ${sessionUser.status}" else "Status: ${sessionUser.status}"
                                            )
                                        }
                                    )
                                    AssistChip(
                                        onClick = {},
                                        label = {
                                            Text(
                                                if (sessionUser.emailVerified) {
                                                    if (strings.isArabic) "بريد موثق" else "Email Verified"
                                                } else {
                                                    if (strings.isArabic) "بانتظار التوثيق" else "Unverified"
                                                }
                                            )
                                        }
                                    )
                                    sessionUser.roles.forEach { role ->
                                        AssistChip(onClick = {}, label = { Text(role) })
                                    }
                                }
                                if (!sessionExpiresAt.isNullOrBlank()) {
                                    Text(
                                        text = if (strings.isArabic) {
                                            "تنتهي الجلسة: ${sessionExpiresAt.take(19).replace('T', ' ')}"
                                        } else {
                                            "Session expires: ${sessionExpiresAt.take(19).replace('T', ' ')}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                // OTP Password Reset on Backend
                Text(
                    text = strings.updatePasswordButton,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )

                if (securityState.resetError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = securityState.resetError,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
                if (securityState.resetInfo != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = securityState.resetInfo,
                            modifier = Modifier.padding(10.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                if (securityState.resetStep == AuthOtpStep.FORM_INPUT) {
                    OutlinedButton(
                        onClick = onRequestPasswordReset,
                        enabled = !securityState.isResettingPassword && activeEmail.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_request_reset_otp_button")
                    ) {
                        if (securityState.isResettingPassword) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(strings.sendRecoveryOtpButton)
                    }
                } else {
                    OutlinedTextField(
                        value = securityState.resetOtpCode,
                        onValueChange = onResetOtpChange,
                        label = { Text(strings.otpCodeLabel) },
                        placeholder = { Text(strings.otpCodeHint) },
                        leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null) },
                        singleLine = true,
                        enabled = !securityState.isResettingPassword,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_reset_otp_input")
                    )

                    OutlinedTextField(
                        value = securityState.resetNewPassword,
                        onValueChange = onResetNewPasswordChange,
                        label = { Text(strings.newPasswordLabel) },
                        singleLine = true,
                        enabled = !securityState.isResettingPassword,
                        visualTransformation = if (revealResetPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { revealResetPasswords = !revealResetPasswords },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (revealResetPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = strings.newPasswordLabel
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_new_password_input")
                    )

                    PasswordPolicyChecklist(
                        validation = securityState.newPasswordValidation,
                        isArabic = strings.isArabic
                    )

                    OutlinedTextField(
                        value = securityState.resetConfirmPassword,
                        onValueChange = onResetConfirmPasswordChange,
                        label = { Text(strings.confirmNewPasswordLabel) },
                        singleLine = true,
                        enabled = !securityState.isResettingPassword,
                        visualTransformation = if (revealResetPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_confirm_password_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCancelPasswordReset,
                            enabled = !securityState.isResettingPassword,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Text(strings.cancel)
                        }
                        Button(
                            onClick = onConfirmPasswordReset,
                            enabled = !securityState.isResettingPassword,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("profile_update_password_button")
                        ) {
                            if (securityState.isResettingPassword) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(strings.resetPasswordWithOtpButton)
                        }
                    }
                }

                HorizontalDivider()

                // Active Device Sessions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (strings.isArabic) "الجلسات والأجهزة النشطة" else "Active Device Sessions",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                when {
                    securityState.isLoadingSessions -> {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    securityState.sessionsError != null -> {
                        Text(
                            text = securityState.sessionsError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    securityState.sessions.isEmpty() -> {
                        Text(
                            text = if (strings.isArabic) "لا توجد جلسات متاحة للعرض حالياً." else "No active sessions reported.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        securityState.sessions.forEach { sess ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val deviceLabel = listOfNotNull(
                                            sess.deviceCategory?.takeIf { it.isNotBlank() },
                                            sess.operatingSystem?.takeIf { it.isNotBlank() },
                                            sess.browser?.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ").ifBlank { sess.id.take(8) }
                                        Text(
                                            text = if (sess.isCurrent) {
                                                if (strings.isArabic) "$deviceLabel (الجلسة الحالية)" else "$deviceLabel (Current)"
                                            } else {
                                                deviceLabel
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${sess.status.ifBlank { "active" }} • ${sess.lastActivityAt.take(19).replace('T', ' ')}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (!sess.isCurrent) {
                                        TextButton(
                                            onClick = { onRevokeSession(sess.id) },
                                            enabled = !securityState.isMutatingSession,
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (strings.isArabic) "إنهاء" else "Revoke")
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onRevokeOtherSessions,
                                enabled = !securityState.isMutatingSession && securityState.sessions.count { !it.isCurrent } > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_revoke_other_sessions_button")
                            ) {
                                Text(if (strings.isArabic) "إنهاء الأخرى" else "Revoke Others")
                            }
                            OutlinedButton(
                                onClick = onRevokeAllSessions,
                                enabled = !securityState.isMutatingSession,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_revoke_all_sessions_button")
                            ) {
                                Text(if (strings.isArabic) "إنهاء الكل" else "Revoke All")
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Recent Security Activity
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (strings.isArabic) "سجل النشاط الأمني" else "Recent Security Activity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                when {
                    securityState.isLoadingActivity -> {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                    securityState.activityError != null -> {
                        Text(
                            text = securityState.activityError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    securityState.securityEvents.isEmpty() -> {
                        Text(
                            text = if (strings.isArabic) "لا توجد أحداث أمنية مسجلة بعد." else "No security events recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        securityState.securityEvents.take(5).forEach { evt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${evt.eventType} (${evt.outcome})",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = evt.createdAt.take(16).replace('T', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("profile_sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.signOut)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagEditorSection(
    title: String,
    hint: String,
    tags: List<String>,
    onTagsChange: (List<String>) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$title (${tags.size}/10)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(hint) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty() && tags.size < 10 && clean !in tags) {
                        onTagsChange(tags + clean)
                        draft = ""
                    }
                },
                enabled = draft.isNotBlank() && tags.size < 10
            ) {
                Icon(Icons.Rounded.Add, contentDescription = title)
            }
        }
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = { onTagsChange(tags - tag) },
                        label = { Text(tag) },
                        trailingIcon = {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }
        }
    }
}
