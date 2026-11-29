package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.advancedStringsFor
import com.example.core.localizedSubtitle
import com.example.core.localizedTitle
import com.example.model.LessonCatalogItem
import com.example.model.LessonProgress
import com.example.model.NovaCatalog
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NovaPurple
import com.example.ui.theme.SkyBlue

@Composable
fun LessonCatalogScreen(
    strings: AppStrings,
    progressState: UiState<List<LessonProgress>>,
    selectedWorld: NovaWorld,
    onSelectWorld: (NovaWorld) -> Unit,
    onOpenLesson: (LessonCatalogItem) -> Unit,
    onToggleBookmark: (LessonCatalogItem, LessonProgress?) -> Unit,
    onStartChallenge: (NovaWorld, String) -> Unit,
    onOpenVisualLens: () -> Unit,
    onOpenTeachNova: () -> Unit,
    onOpenSpacedRadar: () -> Unit,
    onOpenDebateArena: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var bookmarkedOnly by remember { mutableStateOf(false) }
    val advStrings = remember(strings.isArabic) { advancedStringsFor(strings.isArabic) }
    val progressList = (progressState as? UiState.Success)?.data.orEmpty()
    val progressMap = remember(progressList) { progressList.associateBy { it.lessonId } }

    val filteredLessons = remember(selectedWorld, searchQuery, bookmarkedOnly, progressMap) {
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
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("catalog_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
                Text(
                    text = strings.drawerFullLibrary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 4 Smart AI Arenas
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = advStrings.arenasSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatalogArenaCard(
                        title = advStrings.lensShortTitle,
                        subtitle = advStrings.lensShortDesc,
                        icon = Icons.Rounded.CameraAlt,
                        tint = SkyBlue,
                        tag = "catalog_arena_lens",
                        onClick = onOpenVisualLens,
                        modifier = Modifier.weight(1f)
                    )
                    CatalogArenaCard(
                        title = advStrings.teachShortTitle,
                        subtitle = advStrings.teachShortDesc,
                        icon = Icons.Rounded.Psychology,
                        tint = ForestGreen,
                        tag = "catalog_arena_teach",
                        onClick = onOpenTeachNova,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatalogArenaCard(
                        title = advStrings.radarShortTitle,
                        subtitle = advStrings.radarShortDesc,
                        icon = Icons.Rounded.Radar,
                        tint = NovaPurple,
                        tag = "catalog_arena_radar",
                        onClick = onOpenSpacedRadar,
                        modifier = Modifier.weight(1f)
                    )
                    CatalogArenaCard(
                        title = advStrings.debateShortTitle,
                        subtitle = advStrings.debateShortDesc,
                        icon = Icons.Rounded.Balance,
                        tint = AmberGold,
                        tag = "catalog_arena_debate",
                        onClick = onOpenDebateArena,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Educational Worlds Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.worldsHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            modifier = Modifier
                                .width(172.dp)
                                .testTag("catalog_world_card_${world.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(20.dp))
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

        // Adaptive Challenge Launcher
        item {
            val worldTopic = NovaCatalog.lessons.firstOrNull { it.world == selectedWorld }?.let {
                if (strings.isArabic) it.titleAr else it.titleEn
            } ?: selectedWorld.localizedTitle(strings.isArabic)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.tertiary)
                            Text(strings.adaptiveChallengeBtn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (strings.isArabic) "4 أسئلة ذكية مولدة فورياً لعالم ${selectedWorld.titleAr}"
                            else "4 live AI-generated questions tailored to ${selectedWorld.titleEn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onStartChallenge(selectedWorld, worldTopic) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("catalog_start_challenge_button")
                    ) {
                        Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isArabic) "ابدأ" else "Start")
                    }
                }
            }
        }

        // Search & Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.libraryHeader,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(strings.searchLessonsHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !bookmarkedOnly,
                        onClick = { bookmarkedOnly = false },
                        label = { Text(strings.allLessons) }
                    )
                    FilterChip(
                        selected = bookmarkedOnly,
                        onClick = { bookmarkedOnly = true },
                        label = { Text(strings.bookmarkedOnly) },
                        leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }

        if (progressState is UiState.Loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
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
                modifier = Modifier.fillMaxWidth().testTag("catalog_lesson_card_${lesson.id}")
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                Text(
                                    text = "$subject • ${lesson.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            if (progress?.completed == true) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = strings.completedBadge, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = { onToggleBookmark(lesson, progress) }) {
                            Icon(
                                imageVector = if (progress?.bookmarked == true) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = strings.bookmarkOffline,
                                tint = if (progress?.bookmarked == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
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
private fun CatalogArenaCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.heightIn(min = 108.dp).testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = tint.copy(alpha = 0.16f), modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(18.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
