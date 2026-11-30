package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localizedTitle
import com.example.core.readAppCheckDebugSecret
import com.example.core.triggerAppCheckDebugTokenLookup
import com.example.model.AdminConstants
import com.example.model.AiHealthReport
import com.example.model.AppAnnouncement
import com.example.model.CommunityPost
import com.example.model.CurriculumModule
import com.example.model.LiveChallengeRoom
import com.example.model.NovaWorld
import com.example.model.StudyGroup
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isArabic: Boolean,
    isAdmin: Boolean,
    adminUsersState: UiState<List<UserProfile>>,
    groupsState: UiState<List<StudyGroup>>,
    challengesState: UiState<List<LiveChallengeRoom>>,
    postsState: UiState<List<CommunityPost>>,
    curriculaState: UiState<List<CurriculumModule>>,
    announcement: AppAnnouncement?,
    aiHealthState: UiState<AiHealthReport> = UiState.Idle,
    isImportingBook: Boolean = false,
    onRunAiHealthCheck: () -> Unit = {},
    onImportBookUri: (
        uri: Uri,
        world: NovaWorld,
        subjectHint: String,
        onExtracted: (suggestedUnit: String, syllabusText: String) -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onAwardXp: (userId: String, bonus: Long) -> Unit,
    onSaveAnnouncement: (messageAr: String, messageEn: String, active: Boolean) -> Unit,
    onDeletePost: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onDeleteChallenge: (String) -> Unit,
    onSaveCurriculum: (CurriculumModule) -> Unit,
    onDeleteCurriculum: (String) -> Unit,
    onSeedStarterCurricula: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Card(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) "الوصول مقيد للمدير فقط" else "Admin Access Restricted",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = if (isArabic) "هذه الصفحة مخصصة لحساب مدير المنصة (${AdminConstants.ADMIN_EMAIL}) فقط."
                        else "This dashboard is restricted strictly to ${AdminConstants.ADMIN_EMAIL}.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(if (isArabic) "عودة" else "Go Back")
                    }
                }
            }
        }
        return
    }

    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current

    var debugTokenUuid by remember { mutableStateOf(readAppCheckDebugSecret(context)) }
    var debugStatusMsg by remember { mutableStateOf<String?>(null) }
    var copiedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        triggerAppCheckDebugTokenLookup(context) { secret, err ->
            if (!secret.isNullOrBlank()) debugTokenUuid = secret
            if (!err.isNullOrBlank()) debugStatusMsg = err
        }
    }

    var annAr by remember(announcement?.messageAr) { mutableStateOf(announcement?.messageAr.orEmpty()) }
    var annEn by remember(announcement?.messageEn) { mutableStateOf(announcement?.messageEn.orEmpty()) }
    var annActive by remember(announcement?.active) { mutableStateOf(announcement?.active ?: false) }

    var userSearch by remember { mutableStateOf("") }
    var moderationTab by remember { mutableIntStateOf(4) } // 0=Users, 1=Posts, 2=Groups, 3=Challenges, 4=Curricula

    // Curriculum Editor State
    var editingCurriculumId by remember { mutableStateOf("") }
    var curWorld by remember { mutableStateOf(NovaWorld.SCHOOL) }
    var curYear by remember { mutableStateOf("2025-2026") }
    var curGrade by remember { mutableStateOf("") }
    var curSubject by remember { mutableStateOf("") }
    var curBook by remember { mutableStateOf("") }
    var curUnit by remember { mutableStateOf("") }
    var curOrder by remember { mutableStateOf("1") }
    var curStrict by remember { mutableStateOf(true) }
    var curSyllabus by remember { mutableStateOf("") }
    var curriculumListFilterWorld by remember { mutableStateOf<NovaWorld?>(null) }

    val bookDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val hint = listOf(curSubject, curBook).filter { it.isNotBlank() }.joinToString(" - ")
            onImportBookUri(uri, curWorld, hint) { suggestedUnit, extractedSyllabus ->
                if (curUnit.isBlank() && suggestedUnit.isNotBlank()) {
                    curUnit = suggestedUnit
                }
                if (extractedSyllabus.isNotBlank()) {
                    curSyllabus = extractedSyllabus
                }
            }
        }
    }

    val users = (adminUsersState as? UiState.Success)?.data.orEmpty()
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val challenges = (challengesState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val curricula = (curriculaState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = if (isArabic) "رجوع" else "Back")
                }
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = if (isArabic) "لوحة تحكم مدير المنصة" else "Platform Admin Console",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AdminConstants.ADMIN_EMAIL,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // KPI Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminStatCard(if (isArabic) "المتعلمون" else "Learners", "${users.size}", Modifier.weight(1f))
                AdminStatCard(if (isArabic) "المناهج" else "Books", "${curricula.size}", Modifier.weight(1f))
                AdminStatCard(if (isArabic) "المجموعات" else "Groups", "${groups.size}", Modifier.weight(1f))
                AdminStatCard(if (isArabic) "التحديات" else "Live", "${challenges.size}", Modifier.weight(1f))
            }
        }

        // Production AI & App Check Health Monitor
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = if (isArabic) "مراقب صحة الذكاء الاصطناعي و App Check" else "Production AI & App Check Monitor",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                triggerAppCheckDebugTokenLookup(context) { secret, err ->
                                    if (!secret.isNullOrBlank()) debugTokenUuid = secret
                                    debugStatusMsg = err
                                }
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh token")
                        }
                    }

                    Text(
                        text = if (isArabic) {
                            "نسخة الإنتاج (Release APK) تستخدم reCAPTCHA تلقائياً بدون أخطاء لجميع المستخدمين. نسخة المطور (Debug APK) تحتاج إضافة هذا الرمز لمرة واحدة في Firebase Console ← App Check."
                        } else {
                            "Release builds automatically use reCAPTCHA App Check for all end users. Debug APKs require adding the UUID below once in Firebase Console -> App Check -> Manage debug tokens."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Text(
                            text = debugTokenUuid ?: if (isArabic) "اضغط تحديث لتوليد الرمز..." else "Tap refresh to generate UUID...",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth().padding(12.dp)
                        )
                    }

                    if (!debugStatusMsg.isNullOrBlank()) {
                        Text(
                            text = debugStatusMsg!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                debugTokenUuid?.let {
                                    clipboard.setText(AnnotatedString(it))
                                    copiedFeedback = true
                                }
                            },
                            enabled = !debugTokenUuid.isNullOrBlank(),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_copy_appcheck_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (copiedFeedback) {
                                    if (isArabic) "تم النسخ!" else "Copied!"
                                } else {
                                    if (isArabic) "نسخ الرمز" else "Copy UUID"
                                },
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = onRunAiHealthCheck,
                            enabled = aiHealthState !is UiState.Loading,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_run_ai_health_button")
                        ) {
                            if (aiHealthState is UiState.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = if (isArabic) "فحص AI المباشر" else "Test Live AI",
                                maxLines = 1
                            )
                        }
                    }

                    when (aiHealthState) {
                        is UiState.Success -> {
                            val rpt = aiHealthState.data
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (rpt.aiPingOk) ForestGreen.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.errorContainer
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = buildString {
                                            append(if (rpt.aiPingOk) "✅ Gemini AI: OK (${rpt.latencyMs}ms)" else "❌ Gemini AI: Failed")
                                            append(" • ")
                                            append(if (rpt.isDebugBuild) "Debug" else "Release")
                                            append(" • ")
                                            append(if (rpt.hasRecaptchaKey) "reCAPTCHA Ready" else "No reCAPTCHA")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rpt.aiPingOk) ForestGreen else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = rpt.detailMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (rpt.aiPingOk) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        is UiState.Error -> {
                            Text(aiHealthState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        else -> Unit
                    }
                }
            }
        }

        // Global Platform Announcement Editor
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isArabic) "إعلان عام مثبت بالرئيسية" else "Pinned Platform Announcement",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Switch(checked = annActive, onCheckedChange = { annActive = it })
                    }

                    OutlinedTextField(
                        value = annAr,
                        onValueChange = { annAr = it },
                        label = { Text(if (isArabic) "نص الإعلان بالعربية" else "Arabic Announcement") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = annEn,
                        onValueChange = { annEn = it },
                        label = { Text(if (isArabic) "نص الإعلان بالإنجليزية" else "English Announcement") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveAnnouncement(annAr, annEn, annActive) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_publish_announcement")
                    ) {
                        Text(if (isArabic) "حفظ ونشر الإعلان" else "Save & Publish Announcement")
                    }
                }
            }
        }

        // Management Tabs
        item {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = moderationTab == 4,
                        onClick = { moderationTab = 4 },
                        leadingIcon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isArabic) "المناهج (${curricula.size})" else "Curricula (${curricula.size})") },
                        modifier = Modifier.testTag("admin_tab_curricula")
                    )
                }
                item {
                    FilterChip(
                        selected = moderationTab == 0,
                        onClick = { moderationTab = 0 },
                        label = { Text(if (isArabic) "المتعلمون" else "Users") },
                        modifier = Modifier.testTag("admin_tab_users")
                    )
                }
                item {
                    FilterChip(
                        selected = moderationTab == 1,
                        onClick = { moderationTab = 1 },
                        label = { Text(if (isArabic) "المنشورات" else "Posts") },
                        modifier = Modifier.testTag("admin_tab_posts")
                    )
                }
                item {
                    FilterChip(
                        selected = moderationTab == 2,
                        onClick = { moderationTab = 2 },
                        label = { Text(if (isArabic) "المجموعات" else "Groups") },
                        modifier = Modifier.testTag("admin_tab_groups")
                    )
                }
                item {
                    FilterChip(
                        selected = moderationTab == 3,
                        onClick = { moderationTab = 3 },
                        label = { Text(if (isArabic) "التحديات" else "Live") },
                        modifier = Modifier.testTag("admin_tab_challenges")
                    )
                }
            }
        }

        when (moderationTab) {
            4 -> {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (editingCurriculumId.isNotBlank()) {
                                            if (isArabic) "تعديل وحدة المنهج" else "Edit Curriculum Unit"
                                        } else {
                                            if (isArabic) "إضافة منهج وكتاب (المدارس والجامعات)" else "Add School / University Curriculum"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (editingCurriculumId.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            editingCurriculumId = ""
                                            curGrade = ""
                                            curSubject = ""
                                            curBook = ""
                                            curUnit = ""
                                            curOrder = "1"
                                            curSyllabus = ""
                                        }
                                    ) {
                                        Text(if (isArabic) "جديد" else "Reset")
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = curWorld == NovaWorld.SCHOOL,
                                    onClick = { curWorld = NovaWorld.SCHOOL },
                                    label = { Text(if (isArabic) "المدارس (School)" else "School") },
                                    modifier = Modifier.testTag("admin_cur_world_school")
                                )
                                FilterChip(
                                    selected = curWorld == NovaWorld.UNIVERSITY,
                                    onClick = { curWorld = NovaWorld.UNIVERSITY },
                                    label = { Text(if (isArabic) "الجامعات (University)" else "University") },
                                    modifier = Modifier.testTag("admin_cur_world_university")
                                )
                            }

                            OutlinedTextField(
                                value = curYear,
                                onValueChange = { curYear = it },
                                label = { Text(if (isArabic) "السنة الدراسية (مثال: 2025-2026)" else "Academic Year (e.g. 2025-2026)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_cur_year_input")
                            )

                            OutlinedTextField(
                                value = curGrade,
                                onValueChange = { curGrade = it },
                                label = {
                                    Text(
                                        if (curWorld == NovaWorld.SCHOOL) {
                                            if (isArabic) "الصف / الفصل الدراسي (مثال: الصف الأول الثانوي)" else "Grade / Class (e.g. Grade 10)"
                                        } else {
                                            if (isArabic) "المستوى / الفصل الجامعي (مثال: المستوى الأول - الفصل الأول)" else "Level / Semester (e.g. Year 1 Sem 1)"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_cur_grade_input")
                            )

                            val quickGrades = if (curWorld == NovaWorld.SCHOOL) {
                                listOf(
                                    if (isArabic) "الصف الأول الثانوي (Grade 10)" else "Grade 10",
                                    if (isArabic) "الصف الثاني الثانوي (Grade 11)" else "Grade 11",
                                    if (isArabic) "الصف الثالث الثانوي (Grade 12)" else "Grade 12",
                                    if (isArabic) "الصف الثامن أساس (Grade 8)" else "Grade 8"
                                )
                            } else {
                                listOf(
                                    if (isArabic) "المستوى الأول - الفصل الأول (Year 1 Sem 1)" else "Year 1 Sem 1",
                                    if (isArabic) "المستوى الأول - الفصل الثاني (Year 1 Sem 2)" else "Year 1 Sem 2",
                                    if (isArabic) "المستوى الثاني - الفصل الأول (Year 2 Sem 1)" else "Year 2 Sem 1"
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                quickGrades.forEach { preset ->
                                    AssistChip(
                                        onClick = { curGrade = preset },
                                        label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = curSubject,
                                onValueChange = { curSubject = it },
                                label = { Text(if (isArabic) "اسم المادة (مثال: الفيزياء / البرمجة)" else "Subject Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_cur_subject_input")
                            )

                            OutlinedTextField(
                                value = curBook,
                                onValueChange = { curBook = it },
                                label = { Text(if (isArabic) "اسم الكتاب أو المرجع المعتمد" else "Official Textbook Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("admin_cur_book_input")
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = curUnit,
                                    onValueChange = { curUnit = it },
                                    label = { Text(if (isArabic) "الوحدة / الفصل" else "Unit / Chapter") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("admin_cur_unit_input")
                                )
                                OutlinedTextField(
                                    value = curOrder,
                                    onValueChange = { ch -> curOrder = ch.filter { it.isDigit() }.take(3) },
                                    label = { Text(if (isArabic) "الترتيب" else "Order") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(88.dp).testTag("admin_cur_order_input")
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    bookDocumentLauncher.launch(arrayOf("application/pdf", "text/plain"))
                                },
                                enabled = !isImportingBook,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_import_book_button")
                            ) {
                                if (isImportingBook) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isImportingBook) {
                                        if (isArabic) "جارٍ استخراج المنهج بالذكاء الاصطناعي..." else "Extracting textbook via AI..."
                                    } else {
                                        if (isArabic) "استيراد كتاب PDF أو ملف نصي (استخراج تلقائي)" else "Import PDF / Text Book (Auto-Extract)"
                                    }
                                )
                            }

                            OutlinedTextField(
                                value = curSyllabus,
                                onValueChange = { curSyllabus = it },
                                label = { Text(if (isArabic) "محتوى الكتاب والمنهج المخزن (مقيد للمرشد)" else "Stored Syllabus & Textbook Content") },
                                minLines = 3,
                                maxLines = 6,
                                modifier = Modifier.fillMaxWidth().testTag("admin_cur_syllabus_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = if (isArabic) "تقييد نوفا الصارم (لا يتجاوز محتوى الكتاب)" else "Strict Nova Curriculum Lock",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Switch(checked = curStrict, onCheckedChange = { curStrict = it })
                            }

                            val formReady = curGrade.isNotBlank() && curSubject.isNotBlank() &&
                                curBook.isNotBlank() && curUnit.isNotBlank() && curSyllabus.isNotBlank()

                            Button(
                                onClick = {
                                    onSaveCurriculum(
                                        CurriculumModule(
                                            id = editingCurriculumId,
                                            world = curWorld.name,
                                            academicYear = curYear.ifBlank { "2025-2026" },
                                            gradeOrLevel = curGrade,
                                            subjectName = curSubject,
                                            textbookTitle = curBook,
                                            unitOrChapter = curUnit,
                                            syllabusContent = curSyllabus,
                                            orderIndex = curOrder.toLongOrNull() ?: 1L,
                                            strictScope = curStrict
                                        )
                                    )
                                    editingCurriculumId = ""
                                    curUnit = ""
                                    curSyllabus = ""
                                    curOrder = ((curOrder.toIntOrNull() ?: 1) + 1).toString()
                                },
                                enabled = formReady,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_save_curriculum_button")
                            ) {
                                Text(
                                    if (editingCurriculumId.isNotBlank()) {
                                        if (isArabic) "حفظ التعديلات على الوحدة" else "Update Curriculum Unit"
                                    } else {
                                        if (isArabic) "تخزين الكتاب والمنهج في المنصة" else "Save Textbook & Curriculum"
                                    }
                                )
                            }

                            OutlinedButton(
                                onClick = onSeedStarterCurricula,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_seed_curricula_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isArabic) "تعبئة مناهج وكتب نموذجية (مدارس + جامعات)"
                                    else "Seed Starter School & University Books"
                                )
                            }
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = curriculumListFilterWorld == null,
                            onClick = { curriculumListFilterWorld = null },
                            label = { Text(if (isArabic) "الكل (${curricula.size})" else "All (${curricula.size})") }
                        )
                        FilterChip(
                            selected = curriculumListFilterWorld == NovaWorld.SCHOOL,
                            onClick = { curriculumListFilterWorld = NovaWorld.SCHOOL },
                            label = { Text(if (isArabic) "المدارس" else "School") }
                        )
                        FilterChip(
                            selected = curriculumListFilterWorld == NovaWorld.UNIVERSITY,
                            onClick = { curriculumListFilterWorld = NovaWorld.UNIVERSITY },
                            label = { Text(if (isArabic) "الجامعات" else "University") }
                        )
                    }
                }

                val filteredCurricula = curricula.filter { mod ->
                    curriculumListFilterWorld == null || mod.world == curriculumListFilterWorld?.name
                }
                if (filteredCurricula.isEmpty()) {
                    item {
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Text(
                                text = if (isArabic) "لا توجد مناهج مخزنة بعد. أضف منهجاً أو اضغط زر تعبئة المناهج النموذجية."
                                else "No curricula saved yet. Add one above or tap Seed Starter Books.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredCurricula, key = { it.id }) { mod ->
                        val modWorld = NovaWorld.fromRaw(mod.world)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth().testTag("admin_cur_item_${mod.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "${modWorld.localizedTitle(isArabic)} • ${mod.academicYear}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingCurriculumId = mod.id
                                                curWorld = modWorld
                                                curYear = mod.academicYear
                                                curGrade = mod.gradeOrLevel
                                                curSubject = mod.subjectName
                                                curBook = mod.textbookTitle
                                                curUnit = mod.unitOrChapter
                                                curOrder = mod.orderIndex.toString()
                                                curStrict = mod.strictScope
                                                curSyllabus = mod.syllabusContent
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                        }
                                        IconButton(
                                            onClick = { onDeleteCurriculum(mod.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                Text(
                                    text = "${mod.gradeOrLevel} — ${mod.subjectName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "📖 ${mod.textbookTitle} | #${mod.orderIndex}: ${mod.unitOrChapter}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = mod.syllabusContent,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            0 -> {
                item {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text(if (isArabic) "ابحث عن متعلم..." else "Search learner...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val filtered = users.filter {
                    userSearch.isBlank() || it.displayName.contains(userSearch, ignoreCase = true)
                }
                items(filtered, key = { it.userId.ifBlank { it.id } }) { learner ->
                    val targetId = learner.userId.ifBlank { learner.id }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                UserAvatarView(learner.displayName, learner.avatarBase64, size = 40.dp)
                                Column {
                                    Text(learner.displayName, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${NovaWorld.fromRaw(learner.preferredWorld).localizedTitle(isArabic)} • ${learner.xpPoints} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { onAwardXp(targetId, 50L) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("+50 XP")
                            }
                        }
                    }
                }
            }
            1 -> {
                items(posts, key = { it.id }) { post ->
                    ModerationItemRow(
                        title = post.title,
                        subtitle = "${post.authorName} • ${NovaWorld.fromRaw(post.world).localizedTitle(isArabic)}",
                        onDelete = { onDeletePost(post.id) }
                    )
                }
            }
            2 -> {
                items(groups, key = { it.id }) { grp ->
                    ModerationItemRow(
                        title = grp.name,
                        subtitle = "${grp.memberIds.size} members • ${grp.visibility}",
                        onDelete = { onDeleteGroup(grp.id) }
                    )
                }
            }
            else -> {
                items(challenges, key = { it.id }) { ch ->
                    ModerationItemRow(
                        title = ch.title,
                        subtitle = "${ch.topic} • ${ch.hostName}",
                        onDelete = { onDeleteChallenge(ch.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModerationItemRow(title: String, subtitle: String, onDelete: () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}
