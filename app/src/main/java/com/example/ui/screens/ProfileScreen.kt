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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import com.example.core.localizedTitle
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView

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
    onChangePassword: (current: String, next: String, confirm: String, onSuccessClear: () -> Unit) -> Unit = { _, _, _, _ -> },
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

        // Security & Change Password Card
        val hasExistingPassword = !profile?.passwordHash.isNullOrBlank() && !profile?.passwordSalt.isNullOrBlank()
        var currentPassword by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var confirmPassword by remember { mutableStateOf("") }
        var revealPasswords by remember { mutableStateOf(false) }

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.securitySectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!profile?.accountEmail.isNullOrBlank()) {
                    Text(
                        text = profile?.accountEmail.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = strings.setPasswordSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (hasExistingPassword) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it },
                        label = { Text(strings.currentPasswordLabel) },
                        singleLine = true,
                        visualTransformation = if (revealPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(
                                onClick = { revealPasswords = !revealPasswords },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (revealPasswords) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = strings.currentPasswordLabel
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_current_password_input")
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(strings.newPasswordLabel) },
                    singleLine = true,
                    visualTransformation = if (revealPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_new_password_input")
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(strings.confirmNewPasswordLabel) },
                    singleLine = true,
                    visualTransformation = if (revealPasswords) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_confirm_password_input")
                )

                OutlinedButton(
                    onClick = {
                        onChangePassword(currentPassword, newPassword, confirmPassword) {
                            currentPassword = ""
                            newPassword = ""
                            confirmPassword = ""
                        }
                    },
                    enabled = !isSaving && newPassword.isNotBlank() && confirmPassword.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profile_update_password_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.updatePasswordButton)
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
