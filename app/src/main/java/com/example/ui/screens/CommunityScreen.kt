package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.localizedTitle
import com.example.model.CommunityPost
import com.example.model.DirectChatThread
import com.example.model.LearnerDirectoryItem
import com.example.model.LiveCallRoom
import com.example.model.LiveChallengeRoom
import com.example.model.NovaWorld
import com.example.model.StudyGroup
import com.example.model.UiState
import com.example.ui.components.UserAvatarView
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ForestGreen

@Composable
fun CommunityScreen(
    strings: AppStrings,
    currentUserId: String,
    postsState: UiState<List<CommunityPost>>,
    selectedWorld: NovaWorld,
    peersState: UiState<List<LearnerDirectoryItem>>,
    groupsState: UiState<List<StudyGroup>>,
    directChatsState: UiState<List<DirectChatThread>>,
    liveChallengesState: UiState<List<LiveChallengeRoom>>,
    callRoomsState: UiState<List<LiveCallRoom>>,
    isCreatingChallenge: Boolean,
    onCreatePost: (NovaWorld, String, String) -> Unit,
    onLikePost: (CommunityPost) -> Unit,
    onDeletePost: (String) -> Unit,
    onCreateGroup: (name: String, desc: String, world: NovaWorld, isPublic: Boolean, memberIds: List<String>) -> Unit,
    onJoinAndOpenGroup: (StudyGroup) -> Unit,
    onOpenDirectChatWithPeer: (LearnerDirectoryItem) -> Unit,
    onOpenExistingDirectChat: (DirectChatThread, String) -> Unit,
    onCreateLiveChallenge: (title: String, topic: String, world: NovaWorld) -> Unit,
    onOpenLiveChallenge: (LiveChallengeRoom) -> Unit,
    onJoinCallRoom: (LiveCallRoom) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0=Chats & Groups, 1=Live Challenges, 2=Posts
    var worldFilter by remember { mutableStateOf<NovaWorld?>(null) }

    var showCreatePostDialog by remember { mutableStateOf(false) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var showStartDirectChatDialog by remember { mutableStateOf(false) }
    var showCreateChallengeDialog by remember { mutableStateOf(false) }

    val peers = (peersState as? UiState.Success)?.data.orEmpty().filter { it.userId != currentUserId }
    val groups = (groupsState as? UiState.Success)?.data.orEmpty()
    val directChats = (directChatsState as? UiState.Success)?.data.orEmpty()
    val challenges = (liveChallengesState as? UiState.Success)?.data.orEmpty()
    val activeCalls = (callRoomsState as? UiState.Success)?.data.orEmpty().filter { it.status != "ENDED" }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Top Community Navigation Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.communityHeader,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                leadingIcon = { Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(if (strings.isArabic) "الدردشات والمجموعات" else "Chats & Groups")
                                },
                                modifier = Modifier.testTag("community_tab_chats")
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(if (strings.isArabic) "التحديات المباشرة" else "Live Challenges")
                                },
                                modifier = Modifier.testTag("community_tab_challenges")
                            )
                        }
                        item {
                            FilterChip(
                                selected = activeTab == 2,
                                onClick = { activeTab = 2 },
                                leadingIcon = { Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = {
                                    Text(if (strings.isArabic) "المنشورات" else "Posts")
                                },
                                modifier = Modifier.testTag("community_tab_posts")
                            )
                        }
                    }
                }
            }

            // Active Incoming/Ongoing Call Banner
            if (activeCalls.isNotEmpty()) {
                val liveCall = activeCalls.first()
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = ForestGreen.copy(alpha = 0.16f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.Call, contentDescription = null, tint = ForestGreen)
                                Column {
                                    Text(
                                        text = liveCall.targetName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (strings.isArabic) {
                                            "${liveCall.hostName} • مكالمة ${if (liveCall.callType == "VIDEO") "مرئية" else "صوتية"} جارية"
                                        } else {
                                            "${liveCall.hostName} • Live ${liveCall.callType.lowercase()} call"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Button(
                                onClick = { onJoinCallRoom(liveCall) },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreen),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (strings.isArabic) "انضمام" else "Join")
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                0 -> {
                    // Quick Actions Row: New Direct Chat & New Group
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showStartDirectChatDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("community_new_direct_chat_btn")
                            ) {
                                Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (strings.isArabic) "دردشة فردية" else "Direct Chat", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { showCreateGroupDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("community_new_group_btn")
                            ) {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (strings.isArabic) "إنشاء مجموعة" else "New Group", maxLines = 1)
                            }
                        }
                    }

                    // Direct Chats Section
                    item {
                        Text(
                            text = if (strings.isArabic) "المحادثات الفردية" else "Direct Messages",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (directChatsState is UiState.Loading) {
                        item { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                    } else if (directChats.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (strings.isArabic) {
                                        "لا توجد محادثات فردية بعد. اضغط على «دردشة فردية» للتواصل مع أي متعلم بالصوت أو النص أو الفيديو."
                                    } else {
                                        "No direct chats yet. Tap Direct Chat to message or call any learner."
                                    },
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    } else {
                        items(directChats, key = { it.id }) { thread ->
                            val otherId = thread.participantIds.firstOrNull { it != currentUserId }.orEmpty()
                            val peerTitle = thread.participantNames[otherId]?.ifBlank { null }
                                ?: if (strings.isArabic) "زميل نوفا" else "Nova Peer"
                            Card(
                                onClick = { onOpenExistingDirectChat(thread, peerTitle) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    UserAvatarView(displayName = peerTitle, avatarBase64 = null, size = 46.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peerTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = thread.lastMessageText?.ifBlank { null }
                                                ?: if (strings.isArabic) "ابدأ المحادثة الآن..." else "Tap to start chatting...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // Study Groups Section
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (strings.isArabic) "المجموعات الدراسية" else "Study Groups",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (groupsState is UiState.Loading) {
                        item { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                    } else if (groups.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (strings.isArabic) {
                                        "لا توجد مجموعات بعد. أنشئ أول مجموعة دراسية مع دعم المكالمات الصوتية والمرئية!"
                                    } else {
                                        "No study groups yet. Create one to host group chats and live voice/video calls!"
                                    },
                                    modifier = Modifier.padding(14.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    } else {
                        items(groups, key = { it.id }) { grp ->
                            val isMember = currentUserId in grp.memberIds
                            Card(
                                onClick = { onJoinAndOpenGroup(grp) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(grp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "${grp.memberIds.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = grp.lastMessageText ?: grp.description ?: NovaWorld.fromRaw(grp.world).localizedTitle(strings.isArabic),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (isMember) {
                                            if (strings.isArabic) "فتح" else "Open"
                                        } else {
                                            if (strings.isArabic) "انضمام" else "Join"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Live Multiplayer Challenges
                    item {
                        Button(
                            onClick = { showCreateChallengeDialog = true },
                            enabled = !isCreatingChallenge,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("community_create_challenge_btn")
                        ) {
                            if (isCreatingChallenge) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(if (strings.isArabic) "جاري توليد أسئلة التحدي بالذكاء الاصطناعي..." else "Generating AI questions...")
                            } else {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (strings.isArabic) "إطلاق تحدي مباشر جديد" else "Launch New Live Challenge")
                            }
                        }
                    }

                    if (liveChallengesState is UiState.Loading) {
                        item { CircularProgressIndicator(modifier = Modifier.size(24.dp)) }
                    } else if (challenges.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (strings.isArabic) {
                                        "لا توجد تحديات حية حالياً. أطلق أول تحدٍ مباشر لينافسك باقي المتعلمين!"
                                    } else {
                                        "No live challenges yet. Launch one and compete in real time!"
                                    },
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    } else {
                        items(challenges, key = { it.id }) { room ->
                            Card(
                                onClick = { onOpenLiveChallenge(room) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                                            Text(room.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            text = "${room.topic} • ${room.hostName} • ${room.participantCount} ${if (strings.isArabic) "متنافس" else "players"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenLiveChallenge(room) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(if (strings.isArabic) "نافس الآن" else "Compete")
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Original Community Posts Feed (with world filter)
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = worldFilter == null,
                                    onClick = { worldFilter = null },
                                    label = { Text(strings.allLessons) }
                                )
                            }
                            items(NovaWorld.entries) { world ->
                                FilterChip(
                                    selected = worldFilter == world,
                                    onClick = { worldFilter = world },
                                    label = { Text(world.localizedTitle(strings.isArabic)) }
                                )
                            }
                        }
                    }

                    when (postsState) {
                        is UiState.Loading -> {
                            item {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                        }
                        is UiState.Error -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = postsState.message,
                                        modifier = Modifier.padding(16.dp),
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            val filtered = postsState.data.filter { post ->
                                worldFilter == null || post.world == worldFilter?.name
                            }
                            if (filtered.isEmpty()) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.noPostsYet,
                                            modifier = Modifier.padding(20.dp),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            } else {
                                items(filtered, key = { it.id }) { post ->
                                    val postWorld = NovaWorld.fromRaw(post.world)
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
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
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = postWorld.localizedTitle(strings.isArabic),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                Text(
                                                    text = post.authorName,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(post.body, style = MaterialTheme.typography.bodyMedium)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = { onLikePost(post) },
                                                    modifier = Modifier.testTag("like_post_${post.id}")
                                                ) {
                                                    Icon(Icons.Rounded.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("${post.likesCount}")
                                                }
                                                if (post.authorId == currentUserId) {
                                                    IconButton(
                                                        onClick = { onDeletePost(post.id) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("delete_post_${post.id}")
                                                    ) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.delete)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        // FAB triggers contextual creation per tab
        FloatingActionButton(
            onClick = {
                when (activeTab) {
                    0 -> showCreateGroupDialog = true
                    1 -> showCreateChallengeDialog = true
                    else -> showCreatePostDialog = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("community_new_post_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.newPostBtn)
        }
    }

    // Dialog 1: Create Post
    if (showCreatePostDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var postWorld by remember { mutableStateOf(selectedWorld) }

        AlertDialog(
            onDismissRequest = { showCreatePostDialog = false },
            title = { Text(strings.newPostBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NovaWorld.entries) { w ->
                            FilterChip(
                                selected = w == postWorld,
                                onClick = { postWorld = w },
                                label = { Text(w.localizedTitle(strings.isArabic)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(strings.postTitleHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("community_post_title_input")
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text(strings.postBodyHint) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp).testTag("community_post_body_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePost(postWorld, title, body)
                        showCreatePostDialog = false
                    },
                    enabled = title.isNotBlank() && body.isNotBlank(),
                    modifier = Modifier.testTag("community_publish_button")
                ) {
                    Text(strings.publishPost)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePostDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Dialog 2: Create Study Group
    if (showCreateGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        var groupWorld by remember { mutableStateOf(selectedWorld) }
        var isPublic by remember { mutableStateOf(true) }
        val chosenPeers = remember { mutableStateListOf<String>() }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(if (strings.isArabic) "إنشاء مجموعة دراسة واتساب" else "Create Study Group") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text(if (strings.isArabic) "اسم المجموعة" else "Group Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text(if (strings.isArabic) "هدف المجموعة (اختياري)" else "Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NovaWorld.entries) { w ->
                            FilterChip(
                                selected = w == groupWorld,
                                onClick = { groupWorld = w },
                                label = { Text(w.localizedTitle(strings.isArabic)) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (strings.isArabic) "مجموعة عامة للجميع" else "Public group", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                    }
                    if (peers.isNotEmpty()) {
                        Text(
                            text = if (strings.isArabic) "أضف زملاء للمجموعة:" else "Invite peers:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Column {
                            peers.take(6).forEach { p ->
                                val selected = p.userId in chosenPeers
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (selected) chosenPeers.remove(p.userId) else chosenPeers.add(p.userId)
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = selected,
                                        onCheckedChange = {
                                            if (selected) chosenPeers.remove(p.userId) else chosenPeers.add(p.userId)
                                        }
                                    )
                                    Text(p.displayName, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGroup(groupName, groupDesc, groupWorld, isPublic, chosenPeers.toList())
                        showCreateGroupDialog = false
                    },
                    enabled = groupName.isNotBlank()
                ) {
                    Text(if (strings.isArabic) "إنشاء" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Dialog 3: Start 1:1 Direct Chat with Peer Picker
    if (showStartDirectChatDialog) {
        var peerQuery by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStartDirectChatDialog = false },
            title = { Text(if (strings.isArabic) "اختر متعلماً للدردشة" else "Choose Learner to Chat") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = peerQuery,
                        onValueChange = { peerQuery = it },
                        placeholder = { Text(if (strings.isArabic) "ابحث بالاسم..." else "Search by name...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val matched = peers.filter {
                        peerQuery.isBlank() || it.displayName.contains(peerQuery, ignoreCase = true)
                    }
                    if (matched.isEmpty()) {
                        Text(
                            text = if (strings.isArabic) "لا يوجد متعلمون آخرون مسجلون في الدليل حالياً." else "No other learners in directory yet.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        matched.take(8).forEach { peer ->
                            Surface(
                                onClick = {
                                    showStartDirectChatDialog = false
                                    onOpenDirectChatWithPeer(peer)
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UserAvatarView(peer.displayName, peer.avatarBase64, size = 36.dp)
                                    Column {
                                        Text(peer.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text("${peer.xpPoints} XP", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStartDirectChatDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Dialog 4: Launch Live Challenge
    if (showCreateChallengeDialog) {
        var title by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var challengeWorld by remember { mutableStateOf(selectedWorld) }

        AlertDialog(
            onDismissRequest = { showCreateChallengeDialog = false },
            title = { Text(if (strings.isArabic) "إطلاق تحدي مباشر" else "Launch Live Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(NovaWorld.entries) { w ->
                            FilterChip(
                                selected = w == challengeWorld,
                                onClick = { challengeWorld = w },
                                label = { Text(w.localizedTitle(strings.isArabic)) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (strings.isArabic) "عنوان التحدي (مثلاً: سباق الفيزياء)" else "Challenge Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text(if (strings.isArabic) "الموضوع العلمي أو البرمجي" else "Topic (e.g. Quantum Mechanics, SQL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateLiveChallenge(title, topic, challengeWorld)
                        showCreateChallengeDialog = false
                    },
                    enabled = title.isNotBlank() && topic.isNotBlank()
                ) {
                    Text(if (strings.isArabic) "إطلاق بالذكاء الاصطناعي" else "Generate & Launch")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateChallengeDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
