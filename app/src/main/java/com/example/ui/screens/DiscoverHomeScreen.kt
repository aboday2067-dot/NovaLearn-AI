package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.core.AppStrings
import com.example.core.localizedSubtitle
import com.example.core.localizedTitle
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue

@Composable
fun DiscoverHomeScreen(
    strings: AppStrings,
    profileState: UiState<UserProfile?>,
    progressState: UiState<List<LessonProgress>>,
    selectedWorld: NovaWorld,
    novaLiteEnabled: Boolean,
    onSelectWorld: (NovaWorld) -> Unit,
    onOpenLesson: (LessonCatalogItem) -> Unit,
    onToggleBookmark: (LessonCatalogItem, LessonProgress?) -> Unit,
    onStartChallenge: (NovaWorld, String) -> Unit,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }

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
