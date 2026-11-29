package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppStrings
import com.example.core.localizedTitle
import com.example.model.AppAnnouncement
import com.example.model.CurriculumExamPrep
import com.example.model.CurriculumModule
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.MentorCheckIn
import com.example.model.NovaCatalog
import com.example.model.NovaNote
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverHomeScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    progressState: UiState<List<LessonProgress>>,
    recordsState: UiState<List<PracticeRecord>>,
    notesState: UiState<List<NovaNote>>,
    curriculaState: UiState<List<CurriculumModule>>,
    selectedWorld: NovaWorld,
    selectedAcademicYear: String? = null,
    selectedGradeOrLevel: String? = null,
    selectedSubject: String? = null,
    examPrepState: UiState<CurriculumExamPrep> = UiState.Idle,
    mentorCheckIn: MentorCheckIn? = null,
    isRefreshingCheckIn: Boolean = false,
    isSpeaking: Boolean = false,
    announcement: AppAnnouncement? = null,
    onOpenDrawer: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenLesson: (LessonCatalogItem) -> Unit,
    onChatWithNovaFollowUp: (String?) -> Unit,
    onSpeakCheckIn: (MentorCheckIn) -> Unit,
    onRefreshCheckIn: () -> Unit,
    onDeleteNote: (String) -> Unit,
    onSelectAcademicScope: (year: String?, grade: String?, subject: String?) -> Unit = { _, _, _ -> },
    onStudyCurriculumUnitWithNova: (CurriculumModule) -> Unit = {},
    onStartCurriculumQuiz: (NovaWorld, String, String) -> Unit = { _, _, _ -> },
    onSpeakText: (String, String) -> Unit = { _, _ -> },
    onGenerateExamPrep: (year: String, grade: String, subject: String, book: String, syllabus: String) -> Unit = { _, _, _, _, _ -> },
    onDismissExamPrep: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val allProgress = (progressState as? UiState.Success)?.data.orEmpty()
    val allRecords = (recordsState as? UiState.Success)?.data.orEmpty()
    val allNotes = (notesState as? UiState.Success)?.data.orEmpty()
    val allCurricula = (curriculaState as? UiState.Success)?.data.orEmpty()

    // Strictly scope ALL data shown on Home to the learner's active educational stage
    val stageProgress = remember(allProgress, selectedWorld) {
        allProgress.filter { it.world == selectedWorld.name }
    }
    val stageRecords = remember(allRecords, selectedWorld) {
        allRecords.filter { it.world == selectedWorld.name }
    }
    val stageNotes = remember(allNotes, selectedWorld) {
        allNotes.filter { it.world == selectedWorld.name }
    }
    val stageCurricula = remember(allCurricula, selectedWorld) {
        if (selectedWorld == NovaWorld.SCHOOL || selectedWorld == NovaWorld.UNIVERSITY) {
            allCurricula.filter { it.world == selectedWorld.name }
        } else {
            emptyList()
        }
    }

    val isLoadingAny = (profileState is UiState.Loading && profile == null) ||
        (progressState is UiState.Loading && allProgress.isEmpty())

    val isStageEmpty = stageProgress.isEmpty() &&
        stageRecords.isEmpty() &&
        stageNotes.isEmpty() &&
        selectedSubject.isNullOrBlank()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Optional Admin Broadcast
        if (announcement != null && announcement.active) {
            val annText = if (strings.isArabic) {
                announcement.messageAr.ifBlank { announcement.messageEn }
            } else {
                announcement.messageEn.ifBlank { announcement.messageAr }
            }
            if (annText.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = annText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Clean Learner & Stage Identity Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenProfile)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        UserAvatarView(
                            displayName = profile?.displayName ?: "N",
                            avatarBase64 = profile?.avatarBase64,
                            size = 48.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = profile?.displayName?.ifBlank {
                                    if (strings.isArabic) "متعلم نوفا" else "Nova Learner"
                                } ?: if (strings.isArabic) "متعلم نوفا" else "Nova Learner",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = selectedWorld.localizedTitle(strings.isArabic),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatPill(
                            icon = Icons.Rounded.Star,
                            tint = AmberGold,
                            value = "${profile?.xpPoints ?: 0}"
                        )
                        StatPill(
                            icon = Icons.Rounded.LocalFireDepartment,
                            tint = MaterialTheme.colorScheme.tertiary,
                            value = "${profile?.streakDays ?: 1}d"
                        )
                    }
                }
            }
        }

        // School / University Curricula Picker (shown only when admin stored curricula for this stage)
        if ((selectedWorld == NovaWorld.SCHOOL || selectedWorld == NovaWorld.UNIVERSITY) && stageCurricula.isNotEmpty()) {
            item {
                AcademicCurriculumExplorerSection(
                    isArabic = strings.isArabic,
                    selectedWorld = selectedWorld,
                    worldCurricula = stageCurricula,
                    practiceRecords = stageRecords,
                    selectedAcademicYear = selectedAcademicYear,
                    selectedGradeOrLevel = selectedGradeOrLevel,
                    selectedSubject = selectedSubject,
                    examPrepState = examPrepState,
                    onSelectAcademicScope = onSelectAcademicScope,
                    onStudyUnitWithNova = onStudyCurriculumUnitWithNova,
                    onStartCurriculumQuiz = onStartCurriculumQuiz,
                    onSpeakText = onSpeakText,
                    onGenerateExamPrep = onGenerateExamPrep,
                    onDismissExamPrep = onDismissExamPrep
                )
            }
        }

        if (isLoadingAny) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (isStageEmpty) {
            // Truly Empty, Serene, Uncluttered Workspace for New / Stage-Fresh Learners
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_stage_workspace_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.emptyStageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.emptyStageSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onOpenDrawer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("empty_open_drawer_button")
                        ) {
                            Icon(Icons.Rounded.Menu, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.openSideMenuBtn, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            // Active Stage Workspace: ONLY this learner's personal data for this stage
            if (mentorCheckIn != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_nova_avatar),
                                        contentDescription = "Nova",
                                        modifier = Modifier.size(34.dp).clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    Text(
                                        text = strings.novaFollowUpHeader,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onSpeakCheckIn(mentorCheckIn) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                            contentDescription = strings.listenToNova,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = onRefreshCheckIn,
                                        enabled = !isRefreshingCheckIn,
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        if (isRefreshingCheckIn) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        } else {
                                            Icon(Icons.Rounded.Refresh, contentDescription = strings.retry)
                                        }
                                    }
                                }
                            }
                            Text(mentorCheckIn.greetingMessage, style = MaterialTheme.typography.bodyMedium)
                            if (mentorCheckIn.lessonFollowUpTip.isNotBlank()) {
                                Text(
                                    text = mentorCheckIn.lessonFollowUpTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onChatWithNovaFollowUp(mentorCheckIn.suggestedStarter) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.novaFollowUpChat)
                            }
                        }
                    }
                }
            }

            if (stageProgress.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.myStageLessonsTitle} (${stageProgress.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(stageProgress, key = { "prog_${it.lessonId}" }) { prog ->
                    val catalogItem = NovaCatalog.lessons.firstOrNull { it.id == prog.lessonId }
                    Card(
                        onClick = {
                            if (catalogItem != null) {
                                onOpenLesson(catalogItem)
                            } else {
                                onChatWithNovaFollowUp(prog.title)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = prog.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (prog.completed) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = strings.completedBadge, tint = ForestGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                            LinearProgressIndicator(
                                progress = { (prog.masteryScore.toFloat() / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
                            )
                            Text(
                                text = "${prog.masteryScore}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (stageRecords.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.myStagePracticeTitle} (${stageRecords.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(stageRecords.take(6), key = { "rec_${it.id}" }) { rec ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text(rec.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = rec.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "${rec.score}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (stageNotes.isNotEmpty()) {
                item {
                    Text(
                        text = "${strings.myStageNotesTitle} (${stageNotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(stageNotes.take(5), key = { "note_${it.id}" }) { note ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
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
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(note.topic, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                Row {
                                    IconButton(onClick = { onSpeakText("home_note_${note.id}", note.content) }) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = strings.listenToNova)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenDrawer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.openSideMenuBtn)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatPill(
    icon: ImageVector,
    tint: Color,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicCurriculumExplorerSection(
    isArabic: Boolean,
    selectedWorld: NovaWorld,
    worldCurricula: List<CurriculumModule>,
    practiceRecords: List<PracticeRecord>,
    selectedAcademicYear: String?,
    selectedGradeOrLevel: String?,
    selectedSubject: String?,
    examPrepState: UiState<CurriculumExamPrep>,
    onSelectAcademicScope: (year: String?, grade: String?, subject: String?) -> Unit,
    onStudyUnitWithNova: (CurriculumModule) -> Unit,
    onStartCurriculumQuiz: (NovaWorld, String, String) -> Unit,
    onSpeakText: (String, String) -> Unit,
    onGenerateExamPrep: (year: String, grade: String, subject: String, book: String, syllabus: String) -> Unit,
    onDismissExamPrep: () -> Unit
) {
    val isSchool = selectedWorld == NovaWorld.SCHOOL
    val years = remember(worldCurricula) { worldCurricula.map { it.academicYear }.distinct() }
    val activeYear = selectedAcademicYear?.takeIf { it in years } ?: years.firstOrNull()

    val grades = remember(worldCurricula, activeYear) {
        worldCurricula.filter { activeYear == null || it.academicYear == activeYear }
            .map { it.gradeOrLevel }.distinct()
    }
    val activeGrade = selectedGradeOrLevel?.takeIf { it in grades } ?: grades.firstOrNull()

    val subjects = remember(worldCurricula, activeYear, activeGrade) {
        worldCurricula.filter {
            (activeYear == null || it.academicYear == activeYear) &&
                (activeGrade == null || it.gradeOrLevel == activeGrade)
        }.map { it.subjectName }.distinct()
    }
    val activeSubject = selectedSubject?.takeIf { it in subjects } ?: subjects.firstOrNull()

    val matchingUnits = remember(worldCurricula, activeYear, activeGrade, activeSubject) {
        worldCurricula.filter {
            (activeYear == null || it.academicYear == activeYear) &&
                (activeGrade == null || it.gradeOrLevel == activeGrade) &&
                (activeSubject == null || it.subjectName == activeSubject)
        }.sortedBy { it.orderIndex }
    }

    val isStrictlyLocked = !selectedSubject.isNullOrBlank() && selectedSubject == activeSubject

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth().testTag("curriculum_explorer_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = if (isSchool) {
                            if (isArabic) "بوابة المناهج والكتب المدرسية" else "School Curriculum & Textbooks"
                        } else {
                            if (isArabic) "بوابة المناهج والمقررات الجامعية" else "University Syllabi & Textbooks"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) "اختر السنة والفصل والمادة ليقيد المرشد شرحه واختباراته بالمنهج فقط"
                        else "Pick your year, grade/semester & subject — Nova stays 100% locked inside it",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = if (isArabic) "1. السنة الدراسية" else "1. Academic Year",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                years.forEach { yr ->
                    FilterChip(
                        selected = yr == activeYear,
                        onClick = {
                            val nextGrades = worldCurricula.filter { it.academicYear == yr }.map { it.gradeOrLevel }.distinct()
                            val firstG = nextGrades.firstOrNull()
                            val firstS = worldCurricula.firstOrNull { it.academicYear == yr && it.gradeOrLevel == firstG }?.subjectName
                            onSelectAcademicScope(yr, firstG, firstS)
                        },
                        label = { Text(yr) }
                    )
                }
            }

            if (grades.isNotEmpty()) {
                Text(
                    text = if (isSchool) {
                        if (isArabic) "2. الصف / الفصل الدراسي" else "2. Grade / Class"
                    } else {
                        if (isArabic) "2. المستوى / الفصل الجامعي" else "2. Academic Level / Semester"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    grades.forEach { gr ->
                        FilterChip(
                            selected = gr == activeGrade,
                            onClick = {
                                val firstS = worldCurricula.firstOrNull {
                                    (activeYear == null || it.academicYear == activeYear) && it.gradeOrLevel == gr
                                }?.subjectName
                                onSelectAcademicScope(activeYear, gr, firstS)
                            },
                            label = { Text(gr) }
                        )
                    }
                }
            }

            if (subjects.isNotEmpty()) {
                Text(
                    text = if (isArabic) "3. المادة والكتاب المعتمد" else "3. Subject & Textbook",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    subjects.forEach { sub ->
                        FilterChip(
                            selected = sub == activeSubject && isStrictlyLocked,
                            onClick = { onSelectAcademicScope(activeYear, activeGrade, sub) },
                            label = { Text(sub) },
                            modifier = Modifier.testTag("curriculum_subject_chip_$sub")
                        )
                    }
                }
            }

            if (activeYear != null && activeGrade != null && activeSubject != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isStrictlyLocked) ForestGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (isStrictlyLocked) ForestGreen else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isStrictlyLocked) {
                                    if (isArabic) "نوفا مقيد الآن بهذا المنهج فقط: $activeGrade • $activeSubject"
                                    else "Nova locked strictly to: $activeGrade • $activeSubject"
                                } else {
                                    if (isArabic) "اضغط المادة أو الزر لتقييد نوفا بهذا المنهج فقط"
                                    else "Tap to lock Nova strictly to $activeGrade • $activeSubject"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (!isStrictlyLocked) {
                            FilledTonalButton(
                                onClick = { onSelectAcademicScope(activeYear, activeGrade, activeSubject) },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("lock_curriculum_scope_button")
                            ) {
                                Text(if (isArabic) "قفل المنهج" else "Lock Scope")
                            }
                        }
                    }
                }
            }

            if (isStrictlyLocked && matchingUnits.isNotEmpty() && activeYear != null && activeGrade != null && activeSubject != null) {
                val studiedCount = matchingUnits.count { unit ->
                    practiceRecords.any { rec ->
                        rec.title.contains(unit.unitOrChapter, ignoreCase = true) ||
                            rec.title.contains(unit.subjectName, ignoreCase = true)
                    }
                }
                val readinessRatio = (studiedCount.toFloat() / matchingUnits.size.toFloat()).coerceIn(0f, 1f)
                val readinessPct = (readinessRatio * 100).toInt()
                val booksCombined = matchingUnits.map { it.textbookTitle }.distinct().joinToString(" / ")
                val syllabusCombined = matchingUnits.joinToString("\n") { "[${it.unitOrChapter}] ${it.syllabusContent}" }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = if (isArabic) "جاهزية وإنجاز المنهج ($studiedCount/${matchingUnits.size} وحدات)"
                            else "Curriculum Readiness ($studiedCount/${matchingUnits.size} units)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$readinessPct%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { readinessRatio },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                    )
                }

                FilledTonalButton(
                    onClick = { onGenerateExamPrep(activeYear, activeGrade, activeSubject, booksCombined, syllabusCombined) },
                    enabled = examPrepState !is UiState.Loading,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_exam_prep_button")
                ) {
                    if (examPrepState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "جاري إعداد ملخص الامتحان..." else "Building syllabus-locked Exam Pack...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "توليد ملخص الامتحان الذكي" else "Generate AI Exam Revision Pack")
                    }
                }

                when (examPrepState) {
                    is UiState.Success -> {
                        val prep = examPrepState.data
                        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(prep.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Row {
                                        IconButton(
                                            onClick = { onSpeakText("exam_prep_read", "${prep.title}. ${prep.keyFormulasOrConcepts.joinToString(". ")}. ${prep.examTip}") },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) { Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen") }
                                        IconButton(onClick = onDismissExamPrep, modifier = Modifier.minimumInteractiveComponentSize()) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                                        }
                                    }
                                }
                                prep.keyFormulasOrConcepts.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                                if (prep.rapidQaPairs.isNotEmpty()) {
                                    HorizontalDivider()
                                    prep.rapidQaPairs.forEachIndexed { idx, (q, a) ->
                                        Text("${idx + 1}) $q", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        Text(a, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                if (prep.examTip.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                        Text("💡 ${prep.examTip}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(10.dp))
                                    }
                                }
                            }
                        }
                    }
                    is UiState.Error -> {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.errorContainer) {
                            Text(examPrepState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                        }
                    }
                    else -> {}
                }

                matchingUnits.forEach { unit ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("📖 ${unit.textbookTitle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                            Text(unit.unitOrChapter, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(unit.syllabusContent, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onStudyUnitWithNova(unit) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isArabic) "ادرس مع نوفا صوتياً" else "Study with Nova Voice")
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val scopeText = "Year: ${unit.academicYear} | Grade/Level: ${unit.gradeOrLevel} | Subject: ${unit.subjectName} | Book: ${unit.textbookTitle} | Unit: ${unit.unitOrChapter}\nSyllabus: ${unit.syllabusContent}"
                                        onStartCurriculumQuiz(selectedWorld, "${unit.subjectName} - ${unit.unitOrChapter}", scopeText)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isArabic) "اختبار المنهج" else "Curriculum Quiz")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
