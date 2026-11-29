package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AdvancedStrings
import com.example.core.AppStrings
import com.example.core.advancedStringsFor
import com.example.core.localizedSubtitle
import com.example.core.localizedTitle
import com.example.model.AppAnnouncement
import com.example.model.CurriculumExamPrep
import com.example.model.CurriculumModule
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.MentorCheckIn
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.PracticeRecord
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscoverHomeScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    progressState: UiState<List<LessonProgress>>,
    selectedWorld: NovaWorld,
    novaLiteEnabled: Boolean,
    mentorCheckIn: MentorCheckIn?,
    isRefreshingCheckIn: Boolean,
    isSpeaking: Boolean,
    onSpeakCheckIn: (MentorCheckIn) -> Unit,
    onRefreshCheckIn: () -> Unit,
    onChatWithNovaFollowUp: (String?) -> Unit,
    onSelectWorld: (NovaWorld) -> Unit,
    onOpenLesson: (LessonCatalogItem) -> Unit,
    onToggleBookmark: (LessonCatalogItem, LessonProgress?) -> Unit,
    onStartChallenge: (NovaWorld, String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenVisualLens: () -> Unit,
    onOpenTeachNova: () -> Unit,
    onOpenSpacedRadar: () -> Unit,
    onOpenDebateArena: () -> Unit,
    curriculaState: UiState<List<CurriculumModule>> = UiState.Idle,
    recordsState: UiState<List<PracticeRecord>> = UiState.Idle,
    selectedAcademicYear: String? = null,
    selectedGradeOrLevel: String? = null,
    selectedSubject: String? = null,
    examPrepState: UiState<CurriculumExamPrep> = UiState.Idle,
    onSelectAcademicScope: (year: String?, grade: String?, subject: String?) -> Unit = { _, _, _ -> },
    onStudyCurriculumUnitWithNova: (CurriculumModule) -> Unit = {},
    onStartCurriculumQuiz: (NovaWorld, String, String) -> Unit = { _, _, _ -> },
    onSpeakText: (String, String) -> Unit = { _, _ -> },
    onGenerateExamPrep: (year: String, grade: String, subject: String, book: String, syllabus: String) -> Unit = { _, _, _, _, _ -> },
    onDismissExamPrep: () -> Unit = {},
    announcement: AppAnnouncement? = null,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    val advStrings = remember(strings.isArabic) { advancedStringsFor(strings.isArabic) }

    val profile = (profileState as? UiState.Success)?.data
    val progressList = (progressState as? UiState.Success)?.data.orEmpty()
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }

    val filteredLessons = remember(selectedWorld, searchQuery, bookmarkedOnly, progressMap, strings.isArabic) {
        NovaCatalog.lessons.filter { lesson ->
            val matchesWorld = if (searchQuery.isNotBlank() || bookmarkedOnly) true else lesson.world == selectedWorld
            val matchesBookmark = !bookmarkedOnly || (progressMap[lesson.id]?.bookmarked == true)
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                lesson.titleEn.lowercase().contains(q) ||
                lesson.titleAr.lowercase().contains(q) ||
                lesson.subjectEn.lowercase().contains(q) ||
                lesson.subjectAr.lowercase().contains(q) ||
                lesson.summaryEn.lowercase().contains(q)
            matchesWorld && matchesBookmark && matchesSearch
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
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

        // Learner Summary + Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (!novaLiteEnabled) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_nova_hero),
                                contentDescription = strings.slogan,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                        )
                                    )
                            )
                            Text(
                                text = strings.slogan,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp)
                            )
                        }
                    }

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
                            Column {
                                Text(
                                    text = if (strings.isArabic) {
                                        "أهلاً، ${profile?.displayName?.ifBlank { "متعلم نوفا" } ?: "متعلم نوفا"}"
                                    } else {
                                        "Welcome back, ${profile?.displayName?.ifBlank { "Learner" } ?: "Learner"}"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${progressList.count { it.completed }}/${NovaCatalog.lessons.size} ${strings.completedBadge}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill(
                                icon = Icons.Rounded.Star,
                                tint = AmberGold,
                                value = "${profile?.xpPoints ?: 0} ${strings.xpLabel}"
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
        }

        // Nova Teacher & Friend Follow-up Card
        if (mentorCheckIn != null) {
            item {
                val nextLesson = remember(selectedWorld, progressMap) {
                    NovaCatalog.lessons.firstOrNull {
                        it.world == selectedWorld && progressMap[it.id]?.completed != true
                    } ?: NovaCatalog.lessons.firstOrNull { progressMap[it.id]?.completed != true }
                        ?: NovaCatalog.lessons.first()
                }
                val nextLessonTopic = if (strings.isArabic) nextLesson.titleAr else nextLesson.titleEn

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    contentDescription = "Nova Mentor",
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = strings.novaFollowUpHeader,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSpeakCheckIn(mentorCheckIn) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("followup_speak_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.Rounded.VolumeUp,
                                        contentDescription = if (isSpeaking) strings.stopVoice else strings.listenToNova,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshCheckIn,
                                    enabled = !isRefreshingCheckIn,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("followup_refresh_button")
                                ) {
                                    if (isRefreshingCheckIn) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = strings.retry,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = mentorCheckIn.greetingMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        if (mentorCheckIn.lessonFollowUpTip.isNotBlank()) {
                            Text(
                                text = mentorCheckIn.lessonFollowUpTip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (mentorCheckIn.friendlyPrompt.isNotBlank()) {
                            Text(
                                text = mentorCheckIn.friendlyPrompt,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilledTonalButton(
                                onClick = { onOpenLesson(nextLesson) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("followup_continue_lesson_button")
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.novaFollowUpContinue)
                            }

                            FilledTonalButton(
                                onClick = { onStartChallenge(nextLesson.world, nextLessonTopic) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("followup_quiz_button")
                            ) {
                                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.novaFollowUpQuiz)
                            }

                            OutlinedButton(
                                onClick = { onChatWithNovaFollowUp(mentorCheckIn.suggestedStarter) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("followup_chat_nova_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.novaFollowUpChat)
                            }
                        }
                    }
                }
            }
        }

        // Nova Smart Arenas (4 Pro AI Features)
        item {
            NovaSmartArenasSection(
                advStrings = advStrings,
                onOpenVisualLens = onOpenVisualLens,
                onOpenTeachNova = onOpenTeachNova,
                onOpenSpacedRadar = onOpenSpacedRadar,
                onOpenDebateArena = onOpenDebateArena
            )
        }

        // Four Educational Worlds
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.worldsHeader,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(NovaWorld.entries) { world ->
                        val isSelected = world == selectedWorld
                        val accentColor = when (world) {
                            NovaWorld.SCHOOL -> ForestGreen
                            NovaWorld.UNIVERSITY -> SkyBlue
                            NovaWorld.PROFESSIONAL -> NovaPurple
                            NovaWorld.RESEARCH -> MaterialTheme.colorScheme.primary
                        }
                        Surface(
                            onClick = { onSelectWorld(world) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                            tonalElevation = if (isSelected) 4.dp else 0.dp,
                            modifier = Modifier
                                .width(178.dp)
                                .testTag("world_card_${world.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = world.localizedTitle(strings.isArabic),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = world.localizedSubtitle(strings.isArabic),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.88f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // School & University Cascading Academic Curriculum Selector + Stored Books
        if (selectedWorld == NovaWorld.SCHOOL || selectedWorld == NovaWorld.UNIVERSITY) {
            item {
                val allCurricula = (curriculaState as? UiState.Success)?.data.orEmpty()
                val practiceRecords = (recordsState as? UiState.Success)?.data.orEmpty()
                AcademicCurriculumExplorerSection(
                    isArabic = strings.isArabic,
                    selectedWorld = selectedWorld,
                    curriculaLoading = curriculaState is UiState.Loading,
                    worldCurricula = allCurricula.filter { it.world == selectedWorld.name },
                    practiceRecords = practiceRecords,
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

        // Adaptive Challenge Launcher Card
        item {
            val worldTopic = NovaCatalog.lessons.firstOrNull { it.world == selectedWorld }?.let {
                if (strings.isArabic) it.titleAr else it.titleEn
            } ?: selectedWorld.localizedTitle(strings.isArabic)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = strings.adaptiveChallengeBtn,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (strings.isArabic) {
                                "4 أسئلة ذكية مولدة فورياً لعالم ${selectedWorld.titleAr}"
                            } else {
                                "4 live AI-generated questions tailored to ${selectedWorld.titleEn}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onStartChallenge(selectedWorld, worldTopic) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("start_adaptive_challenge_button")
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isArabic) "ابدأ" else "Start")
                    }
                }
            }
        }

        // Nova Library & Search
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.libraryHeader,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchLessonsHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !bookmarkedOnly,
                        onClick = { bookmarkedOnly = false },
                        label = { Text(strings.allLessons) },
                        modifier = Modifier.testTag("filter_all_lessons")
                    )
                    FilterChip(
                        selected = bookmarkedOnly,
                        onClick = { bookmarkedOnly = true },
                        label = { Text(strings.bookmarkedOnly) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("filter_bookmarked_lessons")
                    )
                }
            }
        }

        if (progressState is UiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp))
                }
            }
        }

        items(filteredLessons, key = { it.id }) { lesson ->
            val progress = progressMap[lesson.id]
            val title = if (strings.isArabic) lesson.titleAr else lesson.titleEn
            val subject = if (strings.isArabic) lesson.subjectAr else lesson.subjectEn
            val summary = if (strings.isArabic) lesson.summaryAr else lesson.summaryEn

            Card(
                onClick = { onOpenLesson(lesson) },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_card_${lesson.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "$subject • ${lesson.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (progress?.completed == true) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = strings.completedBadge,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onToggleBookmark(lesson, progress) },
                            modifier = Modifier.testTag("bookmark_lesson_${lesson.id}")
                        ) {
                            Icon(
                                imageVector = if (progress?.bookmarked == true) Icons.Rounded.Bookmark
                                else Icons.Rounded.BookmarkBorder,
                                contentDescription = strings.bookmarkOffline,
                                tint = if (progress?.bookmarked == true) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = lesson.formulaOrKey,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun StatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
private fun NovaSmartArenasSection(
    advStrings: AdvancedStrings,
    onOpenVisualLens: () -> Unit,
    onOpenTeachNova: () -> Unit,
    onOpenSpacedRadar: () -> Unit,
    onOpenDebateArena: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = advStrings.arenasSectionTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = advStrings.arenasSectionSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ArenaLaunchCard(
                title = advStrings.lensShortTitle,
                subtitle = advStrings.lensShortDesc,
                icon = Icons.Rounded.CameraAlt,
                tint = SkyBlue,
                tag = "arena_visual_lens_card",
                onClick = onOpenVisualLens,
                modifier = Modifier.weight(1f)
            )
            ArenaLaunchCard(
                title = advStrings.teachShortTitle,
                subtitle = advStrings.teachShortDesc,
                icon = Icons.Rounded.Psychology,
                tint = ForestGreen,
                tag = "arena_teach_nova_card",
                onClick = onOpenTeachNova,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ArenaLaunchCard(
                title = advStrings.radarShortTitle,
                subtitle = advStrings.radarShortDesc,
                icon = Icons.Rounded.Radar,
                tint = NovaPurple,
                tag = "arena_spaced_radar_card",
                onClick = onOpenSpacedRadar,
                modifier = Modifier.weight(1f)
            )
            ArenaLaunchCard(
                title = advStrings.debateShortTitle,
                subtitle = advStrings.debateShortDesc,
                icon = Icons.Rounded.Balance,
                tint = AmberGold,
                tag = "arena_debate_card",
                onClick = onOpenDebateArena,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ArenaLaunchCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier
            .heightIn(min = 112.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tint.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicCurriculumExplorerSection(
    isArabic: Boolean,
    selectedWorld: NovaWorld,
    curriculaLoading: Boolean,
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
    val years = remember(worldCurricula) {
        worldCurricula.map { it.academicYear }.distinct()
    }
    val activeYear = selectedAcademicYear?.takeIf { it in years } ?: years.firstOrNull()

    val grades = remember(worldCurricula, activeYear) {
        worldCurricula
            .filter { activeYear == null || it.academicYear == activeYear }
            .map { it.gradeOrLevel }
            .distinct()
    }
    val activeGrade = selectedGradeOrLevel?.takeIf { it in grades } ?: grades.firstOrNull()

    val subjects = remember(worldCurricula, activeYear, activeGrade) {
        worldCurricula
            .filter {
                (activeYear == null || it.academicYear == activeYear) &&
                    (activeGrade == null || it.gradeOrLevel == activeGrade)
            }
            .map { it.subjectName }
            .distinct()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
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
                            text = if (isArabic) {
                                "اختر السنة والفصل والمادة ليقيد المرشد شرحه واختباراته بالمنهج فقط"
                            } else {
                                "Pick your year, grade/semester & subject — Nova stays 100% locked inside it"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (curriculaLoading && worldCurricula.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            } else if (worldCurricula.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = if (isArabic) {
                            "لم يقم مدير المنصة بتخزين مناهج أو كتب لهذه المرحلة بعد. يمكن للمدير إضافتها من الملف الشخصي ← لوحة تحكم مدير المنصة ← المناهج."
                        } else {
                            "No textbooks stored yet for ${selectedWorld.titleEn}. Admin can add years, grades, and books from Profile -> Admin Console -> Curricula."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                // Step 1: Academic Year
                Text(
                    text = if (isArabic) "1. السنة الدراسية" else "1. Academic Year",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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

                // Step 2: Grade or University Level/Semester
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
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

                // Step 3: Subject
                if (subjects.isNotEmpty()) {
                    Text(
                        text = if (isArabic) "3. المادة والكتاب المعتمد" else "3. Subject & Textbook",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        subjects.forEach { sub ->
                            FilterChip(
                                selected = sub == activeSubject && isStrictlyLocked,
                                onClick = {
                                    onSelectAcademicScope(activeYear, activeGrade, sub)
                                },
                                label = { Text(sub) },
                                modifier = Modifier.testTag("curriculum_subject_chip_$sub")
                            )
                        }
                    }
                }

                // Lock Banner or Lock CTA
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

                // Readiness Progress + AI Exam Prep Pack
                if (matchingUnits.isNotEmpty() && activeYear != null && activeGrade != null && activeSubject != null) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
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
                        onClick = {
                            onGenerateExamPrep(activeYear, activeGrade, activeSubject, booksCombined, syllabusCombined)
                        },
                        enabled = examPrepState !is UiState.Loading,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("generate_exam_prep_button")
                    ) {
                        if (examPrepState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "جاري إعداد ملخص الامتحان من كتابك..." else "Building syllabus-locked Exam Pack...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "توليد ملخص الامتحان الذكي من هذا المنهج" else "Generate AI Exam Revision Pack (Syllabus-Locked)")
                        }
                    }

                    when (examPrepState) {
                        is UiState.Success -> {
                            val prep = examPrepState.data
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = prep.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    val spoken = "${prep.title}. ${prep.keyFormulasOrConcepts.joinToString(". ")}. ${prep.examTip}"
                                                    onSpeakText("exam_prep_read", spoken)
                                                },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen")
                                            }
                                            IconButton(
                                                onClick = onDismissExamPrep,
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                                            }
                                        }
                                    }
                                    prep.keyFormulasOrConcepts.forEach { concept ->
                                        Text("• $concept", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (prep.rapidQaPairs.isNotEmpty()) {
                                        HorizontalDivider()
                                        prep.rapidQaPairs.forEachIndexed { idx, (q, a) ->
                                            Text(
                                                text = "${idx + 1}) $q",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(text = a, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (prep.examTip.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer
                                        ) {
                                            Text(
                                                text = "💡 ${prep.examTip}",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        is UiState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = examPrepState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        else -> {}
                    }

                    // Stored Textbook Units
                    matchingUnits.forEach { unit ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth().testTag("curriculum_unit_card_${unit.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "📖 ${unit.textbookTitle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = unit.unitOrChapter,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = unit.syllabusContent,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Button(
                                        onClick = { onStudyUnitWithNova(unit) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("study_unit_nova_${unit.id}")
                                    ) {
                                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isArabic) "ادرس مع نوفا صوتياً" else "Study with Nova Voice")
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            val scopeText = "Year: ${unit.academicYear} | Grade/Level: ${unit.gradeOrLevel} | Subject: ${unit.subjectName} | Book: ${unit.textbookTitle} | Unit: ${unit.unitOrChapter}\nSyllabus: ${unit.syllabusContent}"
                                            onStartCurriculumQuiz(
                                                selectedWorld,
                                                "${unit.subjectName} - ${unit.unitOrChapter}",
                                                scopeText
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("quiz_unit_nova_${unit.id}")
                                    ) {
                                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isArabic) "اختبار المنهج" else "Curriculum Quiz")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onSpeakText("unit_${unit.id}", "${unit.unitOrChapter}. ${unit.syllabusContent}")
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isArabic) "استمع" else "Listen")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

