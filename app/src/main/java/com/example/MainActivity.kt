package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.material3.CircularProgressIndicator
import com.example.core.BackendSessionUser
import com.example.core.LocalAppPreferences
import com.example.core.NovaVoiceAssistant
import com.example.core.PreferencesManager
import com.example.core.advancedStringsFor
import com.example.core.configureAppCheck
import com.example.core.localizedTitle
import com.example.core.stringsFor
import com.example.data.BackendSessionState
import com.example.data.NovaAdvancedAiService
import com.example.data.NovaAiService
import com.example.data.NovaAuthRepository
import com.example.data.NovaCommunityRepository
import com.example.data.NovaFirestoreRepository
import com.example.data.NovaStudyAiService
import com.example.data.signOutFirebaseUser
import com.example.model.LessonCatalogItem
import com.example.model.NovaCatalog
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.ui.components.AdaptiveChallengeDialog
import com.example.ui.components.ConfusionHelpSheet
import com.example.ui.components.ExplainItBackSheet
import com.example.ui.components.GlobalNovaHeader
import com.example.ui.components.MindMapSheet
import com.example.ui.components.NovaWelcomeDialog
import com.example.ui.components.UserAvatarView
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverHomeScreen
import com.example.ui.screens.FlashcardsAndExamScreen
import com.example.ui.screens.LeaderboardAndBadgesScreen
import com.example.ui.screens.LessonCatalogScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.LiveCallScreen
import com.example.ui.screens.LiveChallengeArenaScreen
import com.example.ui.screens.NovaCompanionScreen
import com.example.ui.screens.NovaLabScreen
import com.example.ui.screens.NovaVisualLensScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SocraticDebateScreen
import com.example.ui.screens.SpacedMasteryScreen
import com.example.ui.screens.StudyPlannerScreen
import com.example.ui.screens.TeachNovaScreen
import com.example.ui.screens.WhatsAppChatRoomScreen
import com.example.ui.theme.NovaLearnTheme
import com.example.viewmodel.NovaAdvancedViewModel
import com.example.viewmodel.NovaCommunityViewModel
import com.example.viewmodel.NovaStudyToolsViewModel
import com.example.viewmodel.NovaViewModel
import com.example.viewmodel.ProfileSecurityViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_LEARN = "learn"
private const val ROUTE_CATALOG = "catalog"
private const val ROUTE_LESSON_DETAIL = "lesson_detail/{lessonId}"
private const val ROUTE_VISUAL_LENS = "visual_lens"
private const val ROUTE_TEACH_NOVA = "teach_nova"
private const val ROUTE_SPACED_RADAR = "spaced_radar"
private const val ROUTE_DEBATE_ARENA = "debate_arena"
private const val ROUTE_FLASHCARDS_EXAM = "flashcards_exam"
private const val ROUTE_STUDY_PLANNER = "study_planner"
private const val ROUTE_LEADERBOARD_BADGES = "leaderboard_badges"
private const val ROUTE_NOVA = "nova"
private const val ROUTE_LAB = "lab"
private const val ROUTE_COMMUNITY = "community"
private const val ROUTE_CHAT_ROOM = "chat_room/{isGroup}/{targetId}/{title}"
private const val ROUTE_LIVE_CALL = "live_call/{roomId}"
private const val ROUTE_LIVE_CHALLENGE = "live_challenge/{challengeId}"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_ADMIN_DASHBOARD = "admin_dashboard"

private enum class TopLevelTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LEARN(ROUTE_LEARN, Icons.Filled.School, Icons.Outlined.School),
    NOVA(ROUTE_NOVA, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    LAB(ROUTE_LAB, Icons.Filled.Science, Icons.Outlined.Science),
    COMMUNITY(ROUTE_COMMUNITY, Icons.Filled.Forum, Icons.Outlined.Forum),
    PROFILE(ROUTE_PROFILE, Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            NovaLearnRootApp()
        }
    }
}

@Composable
fun NovaLearnRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsManager = remember(context) { PreferencesManager(context.applicationContext) }
    val localPrefs by prefsManager.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = LocalAppPreferences()
    )
    val isArabic = localPrefs.language == "ar"
    val strings = remember(localPrefs.language) { stringsFor(localPrefs.language) }

    val authRepository = remember(context) { NovaAuthRepository.getInstance(context.applicationContext) }
    val sessionState by authRepository.sessionStateFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        prefsManager.clearLegacyCredentialCaches()
        authRepository.restoreSessionOnLaunch()
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        NovaLearnTheme(themeMode = localPrefs.themeMode, isArabic = isArabic) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                when (val state = sessionState) {
                    is BackendSessionState.Restoring -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    is BackendSessionState.Unauthenticated -> {
                        AuthScreen(
                            strings = strings,
                            onToggleLanguage = {
                                scope.launch {
                                    prefsManager.setLanguage(if (isArabic) "en" else "ar")
                                }
                            },
                            onAuthSuccess = {}
                        )
                    }
                    is BackendSessionState.Authenticated -> {
                        key(state.user.id) {
                            AuthenticatedNovaShell(
                                uid = state.user.id,
                                accountEmail = state.user.email,
                                isAdmin = state.user.isAdmin,
                                defaultDisplayName = state.user.fullName.takeIf { it.isNotBlank() }
                                    ?: state.user.email.substringBefore("@").takeIf { it.isNotBlank() }
                                    ?: "Nova Learner",
                                sessionUser = state.user,
                                sessionExpiresAt = state.expiresAt,
                                authRepository = authRepository,
                                localPrefs = localPrefs,
                                onSignOut = {
                                    scope.launch {
                                        authRepository.logout()
                                        signOutFirebaseUser(scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNovaShell(
    uid: String,
    accountEmail: String,
    isAdmin: Boolean,
    defaultDisplayName: String,
    sessionUser: BackendSessionUser,
    sessionExpiresAt: String,
    authRepository: NovaAuthRepository,
    localPrefs: LocalAppPreferences,
    onSignOut: () -> Unit
) {
    val viewModel: NovaViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaViewModel(
                    repository = NovaFirestoreRepository(db),
                    aiService = NovaAiService(),
                    prefsManager = PreferencesManager(app),
                    currentUserId = uid,
                    defaultDisplayName = defaultDisplayName,
                    accountEmail = accountEmail,
                    authRepository = authRepository
                )
            }
        }
    )

    val securityViewModel: ProfileSecurityViewModel = viewModel(
        key = "${uid}_sec",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                ProfileSecurityViewModel(app, authRepository)
            }
        }
    )
    val securityState by securityViewModel.uiState.collectAsStateWithLifecycle()

    val advancedViewModel: NovaAdvancedViewModel = viewModel(
        key = "${uid}_adv",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaAdvancedViewModel(
                    repository = NovaFirestoreRepository(db),
                    advancedAi = NovaAdvancedAiService()
                )
            }
        }
    )

    val communityViewModel: NovaCommunityViewModel = viewModel(
        key = "${uid}_comm_$isAdmin",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaCommunityViewModel(
                    communityRepo = NovaCommunityRepository(db),
                    firestoreRepo = NovaFirestoreRepository(db),
                    aiService = NovaAiService(),
                    studyAiService = NovaStudyAiService(),
                    currentUserId = uid,
                    isAdmin = isAdmin
                )
            }
        }
    )

    val studyToolsViewModel: NovaStudyToolsViewModel = viewModel(
        key = "${uid}_study",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NovaStudyToolsViewModel(
                    firestoreRepo = NovaFirestoreRepository(db),
                    studyAiService = NovaStudyAiService(),
                    prefsManager = PreferencesManager(app)
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val progressState by viewModel.lessonProgressState.collectAsStateWithLifecycle()
    val recordsState by viewModel.practiceRecordsState.collectAsStateWithLifecycle()
    val notesState by viewModel.novaNotesState.collectAsStateWithLifecycle()
    val postsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val curriculaState by viewModel.curriculaState.collectAsStateWithLifecycle()

    val selectedWorld by viewModel.selectedWorld.collectAsStateWithLifecycle()
    val selectedAcademicYear by viewModel.selectedAcademicYear.collectAsStateWithLifecycle()
    val selectedGradeOrLevel by viewModel.selectedGradeOrLevel.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val activeTopic by viewModel.activeTopic.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val selectedLab by viewModel.selectedLab.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val explainState by viewModel.explainState.collectAsStateWithLifecycle()
    val confusionState by viewModel.confusionState.collectAsStateWithLifecycle()
    val challengeState by viewModel.challengeState.collectAsStateWithLifecycle()
    val examPrepState by viewModel.examPrepState.collectAsStateWithLifecycle()
    val isSavingProfile by viewModel.isSavingProfile.collectAsStateWithLifecycle()
    val showWelcomeDialog by viewModel.showWelcomeDialog.collectAsStateWithLifecycle()
    val mentorCheckIn by viewModel.mentorCheckIn.collectAsStateWithLifecycle()
    val isRefreshingCheckIn by viewModel.isRefreshingCheckIn.collectAsStateWithLifecycle()

    val lensBitmap by advancedViewModel.lensBitmap.collectAsStateWithLifecycle()
    val lensState by advancedViewModel.lensState.collectAsStateWithLifecycle()
    val teachMessages by advancedViewModel.teachMessages.collectAsStateWithLifecycle()
    val teachClarityScore by advancedViewModel.teachClarityScore.collectAsStateWithLifecycle()
    val teachConcepts by advancedViewModel.teachConcepts.collectAsStateWithLifecycle()
    val teachLoading by advancedViewModel.teachLoading.collectAsStateWithLifecycle()
    val teachError by advancedViewModel.teachError.collectAsStateWithLifecycle()
    val debateMessages by advancedViewModel.debateMessages.collectAsStateWithLifecycle()
    val debateLogicScore by advancedViewModel.debateLogicScore.collectAsStateWithLifecycle()
    val debateLoading by advancedViewModel.debateLoading.collectAsStateWithLifecycle()
    val debateError by advancedViewModel.debateError.collectAsStateWithLifecycle()
    val codeSandboxState by advancedViewModel.codeSandboxState.collectAsStateWithLifecycle()
    val scienceSimState by advancedViewModel.scienceSimState.collectAsStateWithLifecycle()

    val peersState by communityViewModel.userDirectoryState.collectAsStateWithLifecycle()
    val groupsState by communityViewModel.studyGroupsState.collectAsStateWithLifecycle()
    val directChatsState by communityViewModel.directChatsState.collectAsStateWithLifecycle()
    val liveChallengesState by communityViewModel.liveChallengesState.collectAsStateWithLifecycle()
    val callRoomsState by communityViewModel.callRoomsState.collectAsStateWithLifecycle()
    val announcementState by communityViewModel.announcementState.collectAsStateWithLifecycle()
    val adminUsersState by communityViewModel.adminUsersState.collectAsStateWithLifecycle()
    val activeMessagesState by communityViewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeChallengeParticipants by communityViewModel.activeChallengeParticipants.collectAsStateWithLifecycle()
    val isCreatingChallenge by communityViewModel.isCreatingChallenge.collectAsStateWithLifecycle()
    val isNovaReplyingInChat by communityViewModel.isNovaReplyingInChat.collectAsStateWithLifecycle()
    val aiHealthState by communityViewModel.aiHealthState.collectAsStateWithLifecycle()
    val isImportingBook by communityViewModel.isImportingBook.collectAsStateWithLifecycle()

    val examPackState by studyToolsViewModel.examPackState.collectAsStateWithLifecycle()
    val lastExamSummary by studyToolsViewModel.lastExamSummary.collectAsStateWithLifecycle()
    val mindMapState by studyToolsViewModel.mindMapState.collectAsStateWithLifecycle()
    val studyPlanTasks by studyToolsViewModel.studyPlanTasks.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val voiceAssistant = remember(context) { NovaVoiceAssistant(context.applicationContext) }
    DisposableEffect(voiceAssistant) {
        onDispose { voiceAssistant.shutdown() }
    }
    val isSpeaking by voiceAssistant.isSpeaking.collectAsStateWithLifecycle()
    val speakingId by voiceAssistant.speakingId.collectAsStateWithLifecycle()

    val strings = remember(localPrefs.language) { stringsFor(localPrefs.language) }
    val advStrings = remember(strings.isArabic) { advancedStringsFor(strings.isArabic) }
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(advancedViewModel) {
        advancedViewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(communityViewModel) {
        communityViewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(viewModel, voiceAssistant) {
        viewModel.speakRequests.collect { req ->
            voiceAssistant.speak(req.text, req.isArabic, req.utteranceId)
        }
    }
    LaunchedEffect(advancedViewModel, voiceAssistant) {
        advancedViewModel.speakRequests.collect { req ->
            voiceAssistant.speak(req.text, req.isArabic, req.utteranceId)
        }
    }
    LaunchedEffect(communityViewModel, voiceAssistant) {
        communityViewModel.speakRequests.collect { req ->
            voiceAssistant.speak(req.text, req.isArabic, req.utteranceId)
        }
    }
    LaunchedEffect(studyToolsViewModel) {
        studyToolsViewModel.feedbackMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(studyToolsViewModel, voiceAssistant) {
        studyToolsViewModel.speakRequests.collect { req ->
            voiceAssistant.speak(req.text, req.isArabic, req.utteranceId)
        }
    }

    var showExplainSheet by remember { mutableStateOf(false) }
    var showConfusionSheet by remember { mutableStateOf(false) }
    var showMindMapSheet by remember { mutableStateOf(false) }
    var mindMapTopic by remember { mutableStateOf("") }
    var challengeTarget by remember { mutableStateOf<Pair<NovaWorld, String>?>(null) }
    var challengeScopeContext by remember { mutableStateOf<String?>(null) }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ROUTE_LEARN) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun tabLabel(tab: TopLevelTab): String = when (tab) {
        TopLevelTab.LEARN -> strings.navLearn
        TopLevelTab.NOVA -> strings.navNova
        TopLevelTab.LAB -> strings.navLab
        TopLevelTab.COMMUNITY -> strings.navCommunity
        TopLevelTab.PROFILE -> strings.navProfile
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()

    val closeDrawerAndRun: (() -> Unit) -> Unit = { action ->
        drawerScope.launch {
            drawerState.close()
            action()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        drawerScope.launch { drawerState.close() }
    }

    val isImmersiveSubRoute = currentRoute?.startsWith("live_call") == true ||
        currentRoute?.startsWith("chat_room") == true
    val currentProfile = (profileState as? UiState.Success)?.data
    val drawerDisplayName = currentProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isImmersiveSubRoute,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.widthIn(max = 316.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Drawer User & Stage Banner
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            UserAvatarView(
                                displayName = drawerDisplayName,
                                avatarBase64 = currentProfile?.avatarBase64,
                                size = 46.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = drawerDisplayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selectedWorld.localizedTitle(strings.isArabic)} • ${currentProfile?.xpPoints ?: 0} ${strings.xpLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    DrawerSectionHeader(strings.drawerWorkspaceSection)
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_LEARN,
                        onClick = { closeDrawerAndRun { navigateToTopLevel(ROUTE_LEARN) } },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        label = { Text(strings.drawerMyStageHome) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_home_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_CATALOG,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_CATALOG) } },
                        icon = { Icon(Icons.Rounded.LocalLibrary, contentDescription = null) },
                        label = { Text(strings.drawerFullLibrary) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_catalog_item")
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    DrawerSectionHeader(strings.drawerMentorSection)
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_NOVA,
                        onClick = { closeDrawerAndRun { navigateToTopLevel(ROUTE_NOVA) } },
                        icon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                        label = { Text(strings.navNova) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_nova_item")
                    )
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            closeDrawerAndRun {
                                viewModel.resetExplainState()
                                showExplainSheet = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                        label = { Text(strings.explainItBack) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_explain_item")
                    )
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            closeDrawerAndRun {
                                viewModel.resetConfusionState()
                                showConfusionSheet = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.HelpOutline, contentDescription = null) },
                        label = { Text(strings.confusionButton) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_confusion_item")
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    DrawerSectionHeader(strings.drawerLabsSection)
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_LAB,
                        onClick = { closeDrawerAndRun { navigateToTopLevel(ROUTE_LAB) } },
                        icon = { Icon(Icons.Rounded.Science, contentDescription = null) },
                        label = { Text(strings.navLab) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_lab_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_VISUAL_LENS,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_VISUAL_LENS) } },
                        icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
                        label = { Text(advStrings.lensShortTitle) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_lens_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_TEACH_NOVA,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_TEACH_NOVA) } },
                        icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                        label = { Text(advStrings.teachShortTitle) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_teach_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_SPACED_RADAR,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_SPACED_RADAR) } },
                        icon = { Icon(Icons.Rounded.Radar, contentDescription = null) },
                        label = { Text(advStrings.radarShortTitle) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_radar_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_DEBATE_ARENA,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_DEBATE_ARENA) } },
                        icon = { Icon(Icons.Rounded.Balance, contentDescription = null) },
                        label = { Text(advStrings.debateShortTitle) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_debate_item")
                    )
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            closeDrawerAndRun {
                                val worldTopic = NovaCatalog.lessons.firstOrNull { it.world == selectedWorld }?.let {
                                    if (strings.isArabic) it.titleAr else it.titleEn
                                } ?: selectedWorld.localizedTitle(strings.isArabic)
                                challengeScopeContext = null
                                challengeTarget = selectedWorld to worldTopic
                                viewModel.startAdaptiveChallenge(selectedWorld, worldTopic, strings.isArabic)
                            }
                        },
                        icon = { Icon(Icons.Rounded.Quiz, contentDescription = null) },
                        label = { Text(strings.adaptiveChallengeBtn) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_challenge_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_FLASHCARDS_EXAM,
                        onClick = {
                            closeDrawerAndRun {
                                studyToolsViewModel.loadFlashcardsAndExam(selectedWorld, activeTopic, strings.isArabic)
                                navController.navigate(ROUTE_FLASHCARDS_EXAM)
                            }
                        },
                        icon = { Icon(Icons.Rounded.Style, contentDescription = null) },
                        label = { Text(if (strings.isArabic) "البطاقات والامتحان المؤقت" else "Flashcards & Timed Exam") },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_flashcards_exam_item")
                    )
                    NavigationDrawerItem(
                        selected = false,
                        onClick = {
                            closeDrawerAndRun {
                                mindMapTopic = activeTopic
                                showMindMapSheet = true
                                studyToolsViewModel.generateMindMap(selectedWorld, activeTopic, strings.isArabic)
                            }
                        },
                        icon = { Icon(Icons.Rounded.AccountTree, contentDescription = null) },
                        label = { Text(if (strings.isArabic) "الخريطة الذهنية التفاعلية" else "Visual Mind Map") },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_mindmap_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_STUDY_PLANNER,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_STUDY_PLANNER) } },
                        icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text(if (strings.isArabic) "مخطط الدراسة والتذكير" else "Study Planner & Reminders") },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_study_planner_item")
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    DrawerSectionHeader(strings.drawerCommunitySection)
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_COMMUNITY,
                        onClick = { closeDrawerAndRun { navigateToTopLevel(ROUTE_COMMUNITY) } },
                        icon = { Icon(Icons.Rounded.Forum, contentDescription = null) },
                        label = { Text(strings.navCommunity) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_community_item")
                    )
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_LEADERBOARD_BADGES,
                        onClick = { closeDrawerAndRun { navController.navigate(ROUTE_LEADERBOARD_BADGES) } },
                        icon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null) },
                        label = { Text(if (strings.isArabic) "لوحة الشرف والأوسمة" else "Leaderboard & Badges") },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_leaderboard_item")
                    )

                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    DrawerSectionHeader(strings.drawerAccountSection)
                    NavigationDrawerItem(
                        selected = currentRoute == ROUTE_PROFILE,
                        onClick = { closeDrawerAndRun { navigateToTopLevel(ROUTE_PROFILE) } },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                        label = { Text(strings.navProfile) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_profile_item")
                    )
                    if (isAdmin) {
                        NavigationDrawerItem(
                            selected = currentRoute == ROUTE_ADMIN_DASHBOARD,
                            onClick = { closeDrawerAndRun { navController.navigate(ROUTE_ADMIN_DASHBOARD) } },
                            icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                            label = { Text(strings.drawerAdminConsole) },
                            modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_admin_item")
                        )
                    }
                    NavigationDrawerItem(
                        selected = false,
                        onClick = { closeDrawerAndRun(onSignOut) },
                        icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        label = { Text(strings.signOut, color = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.padding(horizontal = 12.dp).testTag("drawer_signout_item")
                    )
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    if (!isImmersiveSubRoute) {
                        GlobalNovaHeader(
                            strings = strings,
                            activeWorld = selectedWorld,
                            novaLiteEnabled = localPrefs.novaLiteMode,
                            autoVoiceEnabled = localPrefs.novaAutoVoice,
                            isSpeaking = isSpeaking,
                            onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                            onToggleAutoVoiceOrStop = {
                                if (isSpeaking) {
                                    voiceAssistant.stop()
                                } else {
                                    viewModel.toggleAutoVoice(!localPrefs.novaAutoVoice)
                                }
                            },
                            onToggleLanguage = { viewModel.toggleLanguage(localPrefs.language) },
                            onToggleNovaLite = { viewModel.toggleNovaLite(!localPrefs.novaLiteMode) }
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !isImmersiveSubRoute) {
                        NavigationBar {
                            TopLevelTab.entries.forEach { tab ->
                                val isLearnSubRoute = currentRoute?.startsWith("lesson_detail") == true ||
                                    currentRoute in listOf(
                                        ROUTE_CATALOG,
                                        ROUTE_VISUAL_LENS,
                                        ROUTE_TEACH_NOVA,
                                        ROUTE_SPACED_RADAR,
                                        ROUTE_DEBATE_ARENA,
                                        ROUTE_FLASHCARDS_EXAM,
                                        ROUTE_STUDY_PLANNER
                                    )
                                val isCommunitySubRoute = currentRoute?.startsWith("live_challenge") == true ||
                                    currentRoute == ROUTE_LEADERBOARD_BADGES
                                val selected = currentRoute == tab.route ||
                                    (tab == TopLevelTab.LEARN && isLearnSubRoute) ||
                                    (tab == TopLevelTab.COMMUNITY && isCommunitySubRoute) ||
                                    (tab == TopLevelTab.PROFILE && currentRoute == ROUTE_ADMIN_DASHBOARD)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && !isImmersiveSubRoute) {
                        NavigationRail(modifier = Modifier.fillMaxHeight()) {
                            TopLevelTab.entries.forEach { tab ->
                                val isLearnSubRoute = currentRoute?.startsWith("lesson_detail") == true ||
                                    currentRoute in listOf(
                                        ROUTE_CATALOG,
                                        ROUTE_VISUAL_LENS,
                                        ROUTE_TEACH_NOVA,
                                        ROUTE_SPACED_RADAR,
                                        ROUTE_DEBATE_ARENA,
                                        ROUTE_FLASHCARDS_EXAM,
                                        ROUTE_STUDY_PLANNER
                                    )
                                val isCommunitySubRoute = currentRoute?.startsWith("live_challenge") == true ||
                                    currentRoute == ROUTE_LEADERBOARD_BADGES
                                val selected = currentRoute == tab.route ||
                                    (tab == TopLevelTab.LEARN && isLearnSubRoute) ||
                                    (tab == TopLevelTab.COMMUNITY && isCommunitySubRoute) ||
                                    (tab == TopLevelTab.PROFILE && currentRoute == ROUTE_ADMIN_DASHBOARD)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tabLabel(tab)
                                        )
                                    },
                                    label = { Text(tabLabel(tab)) },
                                    modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_LEARN,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            composable(ROUTE_LEARN) {
                                DiscoverHomeScreen(
                                    strings = strings,
                                    profileState = profileState,
                                    progressState = progressState,
                                    recordsState = recordsState,
                                    notesState = notesState,
                                    curriculaState = curriculaState,
                                    selectedWorld = selectedWorld,
                                    selectedAcademicYear = selectedAcademicYear,
                                    selectedGradeOrLevel = selectedGradeOrLevel,
                                    selectedSubject = selectedSubject,
                                    examPrepState = examPrepState,
                                    mentorCheckIn = mentorCheckIn,
                                    isRefreshingCheckIn = isRefreshingCheckIn,
                                    isSpeaking = isSpeaking,
                                    announcement = announcementState,
                                    onOpenDrawer = { drawerScope.launch { drawerState.open() } },
                                    onOpenProfile = { navigateToTopLevel(ROUTE_PROFILE) },
                                    onOpenLesson = { lesson: LessonCatalogItem ->
                                        viewModel.setActiveContext(
                                            world = lesson.world,
                                            topic = if (strings.isArabic) lesson.titleAr else lesson.titleEn,
                                            labType = lesson.recommendedLab
                                        )
                                        navController.navigate("lesson_detail/${lesson.id}")
                                    },
                                    onChatWithNovaFollowUp = { starterPrompt ->
                                        viewModel.selectRole(NovaRole.PARTNER)
                                        navigateToTopLevel(ROUTE_NOVA)
                                        if (!starterPrompt.isNullOrBlank()) {
                                            viewModel.sendNovaMessage(
                                                prompt = starterPrompt,
                                                isArabic = strings.isArabic,
                                                novaLite = localPrefs.novaLiteMode
                                            )
                                        }
                                    },
                                    onSpeakCheckIn = { checkIn ->
                                        if (isSpeaking) {
                                            voiceAssistant.stop()
                                        } else {
                                            voiceAssistant.speak(
                                                "${checkIn.greetingMessage} ${checkIn.lessonFollowUpTip} ${checkIn.friendlyPrompt}",
                                                strings.isArabic,
                                                "followup_checkin"
                                            )
                                        }
                                    },
                                    onRefreshCheckIn = { viewModel.refreshMentorCheckIn(strings.isArabic) },
                                    onDeleteNote = { noteId -> viewModel.deleteNovaNote(noteId) },
                                    onSelectAcademicScope = { yr, gr, sub ->
                                        viewModel.selectAcademicScope(yr, gr, sub, strings.isArabic)
                                    },
                                    onStudyCurriculumUnitWithNova = { mod ->
                                        viewModel.selectCurriculumUnitForStudy(mod, strings.isArabic)
                                        navigateToTopLevel(ROUTE_NOVA)
                                    },
                                    onStartCurriculumQuiz = { world, topic, scopeTxt ->
                                        challengeScopeContext = scopeTxt
                                        challengeTarget = world to topic
                                        viewModel.startAdaptiveChallenge(world, topic, strings.isArabic, scopeTxt)
                                    },
                                    onSpeakText = { uttId, text ->
                                        if (isSpeaking && speakingId == uttId) {
                                            voiceAssistant.stop()
                                        } else {
                                            voiceAssistant.speak(text, strings.isArabic, uttId)
                                        }
                                    },
                                    onGenerateExamPrep = { yr, gr, sub, book, syl ->
                                        viewModel.generateCurriculumExamPrep(
                                            world = selectedWorld,
                                            academicYear = yr,
                                            gradeOrLevel = gr,
                                            subjectName = sub,
                                            textbookTitle = book,
                                            syllabusContent = syl,
                                            isArabic = strings.isArabic
                                        )
                                    },
                                    onDismissExamPrep = { viewModel.resetExamPrepState() }
                                )
                            }

                            composable(ROUTE_CATALOG) {
                                LessonCatalogScreen(
                                    strings = strings,
                                    progressState = progressState,
                                    selectedWorld = selectedWorld,
                                    onSelectWorld = { viewModel.selectWorld(it, strings.isArabic) },
                                    onOpenLesson = { lesson: LessonCatalogItem ->
                                        viewModel.setActiveContext(
                                            world = lesson.world,
                                            topic = if (strings.isArabic) lesson.titleAr else lesson.titleEn,
                                            labType = lesson.recommendedLab
                                        )
                                        navController.navigate("lesson_detail/${lesson.id}")
                                    },
                                    onToggleBookmark = { lesson, existing ->
                                        viewModel.toggleLessonBookmark(lesson, existing, strings.isArabic)
                                    },
                                    onStartChallenge = { world, topic ->
                                        challengeScopeContext = null
                                        challengeTarget = world to topic
                                        viewModel.startAdaptiveChallenge(world, topic, strings.isArabic)
                                    },
                                    onOpenVisualLens = { navController.navigate(ROUTE_VISUAL_LENS) },
                                    onOpenTeachNova = { navController.navigate(ROUTE_TEACH_NOVA) },
                                    onOpenSpacedRadar = { navController.navigate(ROUTE_SPACED_RADAR) },
                                    onOpenDebateArena = { navController.navigate(ROUTE_DEBATE_ARENA) },
                                    onBack = { navController.popBackStack() }
                                )
                            }

                        composable(ROUTE_VISUAL_LENS) {
                            NovaVisualLensScreen(
                                strings = strings,
                                advStrings = advStrings,
                                selectedWorld = selectedWorld,
                                capturedBitmap = lensBitmap,
                                lensState = lensState,
                                isSpeaking = isSpeaking,
                                speakingId = speakingId,
                                onEnterScreen = {
                                    advancedViewModel.announceVisualLensEntry(
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onSelectWorld = { viewModel.selectWorld(it, strings.isArabic) },
                                onSetBitmap = { advancedViewModel.setLensBitmap(it) },
                                onPickImageUri = { uri ->
                                    advancedViewModel.loadLensImageFromUri(context, uri, strings.isArabic)
                                },
                                onAnalyze = { hint ->
                                    advancedViewModel.analyzeLensProblem(
                                        questionHint = hint,
                                        world = selectedWorld,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSpeakOrStop = { id, text ->
                                    if (isSpeaking && speakingId == id) voiceAssistant.stop()
                                    else voiceAssistant.speak(text, strings.isArabic, id)
                                },
                                onSaveDiagnosis = { analysis ->
                                    advancedViewModel.saveLensDiagnosis(
                                        world = selectedWorld,
                                        analysis = analysis,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                }
                            )
                        }

                        composable(ROUTE_TEACH_NOVA) {
                            TeachNovaScreen(
                                strings = strings,
                                advStrings = advStrings,
                                selectedWorld = selectedWorld,
                                initialTopic = activeTopic,
                                messages = teachMessages,
                                clarityScore = teachClarityScore,
                                conceptsCovered = teachConcepts,
                                isLoading = teachLoading,
                                errorText = teachError,
                                isSpeaking = isSpeaking,
                                speakingId = speakingId,
                                onEnterScreen = { topic ->
                                    advancedViewModel.announceTeachNovaEntry(
                                        topic = topic,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onResetSession = { advancedViewModel.resetTeachSession() },
                                onSubmitExplanation = { topic, explanation ->
                                    advancedViewModel.submitTeachExplanation(
                                        topic = topic,
                                        world = selectedWorld,
                                        explanation = explanation,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSaveSession = { topic ->
                                    advancedViewModel.saveTeachSession(
                                        world = selectedWorld,
                                        topic = topic,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSpeakOrStop = { id, text ->
                                    if (isSpeaking && speakingId == id) voiceAssistant.stop()
                                    else voiceAssistant.speak(text, strings.isArabic, id)
                                },
                                voiceAutoSend = localPrefs.voiceAutoSend
                            )
                        }

                        composable(ROUTE_SPACED_RADAR) {
                            SpacedMasteryScreen(
                                strings = strings,
                                advStrings = advStrings,
                                progressState = progressState,
                                recordsState = recordsState,
                                isSpeaking = isSpeaking,
                                speakingId = speakingId,
                                onAutoBriefPlan = { mastery, topTitle, topReason, minutes ->
                                    advancedViewModel.announceSpacedRadarBriefing(
                                        overallMastery = mastery,
                                        topLessonTitle = topTitle,
                                        topReason = topReason,
                                        dailyMinutes = minutes,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onOpenLesson = { lesson ->
                                    viewModel.setActiveContext(
                                        world = lesson.world,
                                        topic = if (strings.isArabic) lesson.titleAr else lesson.titleEn,
                                        labType = lesson.recommendedLab
                                    )
                                    navController.navigate("lesson_detail/${lesson.id}")
                                },
                                onStartQuickDrill = { world, topic ->
                                    challengeTarget = world to topic
                                    viewModel.startAdaptiveChallenge(world, topic, strings.isArabic)
                                },
                                onSpeakOrStop = { id, text ->
                                    if (isSpeaking && speakingId == id) voiceAssistant.stop()
                                    else voiceAssistant.speak(text, strings.isArabic, id)
                                }
                            )
                        }

                        composable(ROUTE_DEBATE_ARENA) {
                            SocraticDebateScreen(
                                strings = strings,
                                advStrings = advStrings,
                                selectedWorld = selectedWorld,
                                messages = debateMessages,
                                logicScore = debateLogicScore,
                                isLoading = debateLoading,
                                errorText = debateError,
                                isSpeaking = isSpeaking,
                                speakingId = speakingId,
                                onEnterScreen = { thesis ->
                                    advancedViewModel.announceDebateEntry(
                                        thesis = thesis,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() },
                                onSelectWorld = { viewModel.selectWorld(it, strings.isArabic) },
                                onResetDebate = { advancedViewModel.resetDebateSession() },
                                onSubmitArgument = { thesis, arg ->
                                    advancedViewModel.submitDebateArgument(
                                        thesis = thesis,
                                        world = selectedWorld,
                                        argument = arg,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSaveSynthesis = { thesis ->
                                    advancedViewModel.saveDebateSynthesis(
                                        world = selectedWorld,
                                        thesis = thesis,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSpeakOrStop = { id, text ->
                                    if (isSpeaking && speakingId == id) voiceAssistant.stop()
                                    else voiceAssistant.speak(text, strings.isArabic, id)
                                },
                                voiceAutoSend = localPrefs.voiceAutoSend
                            )
                        }

                        composable(ROUTE_FLASHCARDS_EXAM) {
                            FlashcardsAndExamScreen(
                                isArabic = strings.isArabic,
                                selectedWorld = selectedWorld,
                                initialTopic = activeTopic,
                                packState = examPackState,
                                lastExamSummary = lastExamSummary,
                                onLoadPack = { world, topic ->
                                    studyToolsViewModel.loadFlashcardsAndExam(world, topic, strings.isArabic)
                                },
                                onSubmitTimedExam = { world, title, correct, total, elapsedSec, weak ->
                                    studyToolsViewModel.submitTimedExamResult(
                                        world = world,
                                        title = title,
                                        correctCount = correct,
                                        totalCount = total,
                                        elapsedSeconds = elapsedSec,
                                        weakTopics = weak,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_STUDY_PLANNER) {
                            val progressList = (progressState as? UiState.Success)?.data.orEmpty()
                            val recordsList = (recordsState as? UiState.Success)?.data.orEmpty()
                            StudyPlannerScreen(
                                isArabic = strings.isArabic,
                                selectedWorld = selectedWorld,
                                tasks = studyPlanTasks,
                                remindersEnabled = localPrefs.studyReminderEnabled,
                                onGenerateSmartPlan = {
                                    studyToolsViewModel.buildSmartWeeklyPlan(
                                        world = selectedWorld,
                                        progressList = progressList,
                                        records = recordsList,
                                        isArabic = strings.isArabic
                                    )
                                },
                                onAddTask = { title, sub, mins, dayIdx ->
                                    studyToolsViewModel.addCustomPlanTask(title, sub, mins, dayIdx)
                                },
                                onToggleTask = { id ->
                                    studyToolsViewModel.togglePlanTaskCompleted(id, strings.isArabic)
                                },
                                onDeleteTask = { id ->
                                    studyToolsViewModel.deletePlanTask(id)
                                },
                                onToggleReminders = { enabled ->
                                    studyToolsViewModel.setStudyRemindersEnabled(context, enabled, strings.isArabic)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_LEADERBOARD_BADGES) {
                            val progressList = (progressState as? UiState.Success)?.data.orEmpty()
                            val recordsList = (recordsState as? UiState.Success)?.data.orEmpty()
                            val postsCount = (postsState as? UiState.Success)?.data?.count { it.authorId == uid } ?: 0
                            val badges = remember(currentProfile, progressList, recordsList, postsCount) {
                                NovaStudyToolsViewModel.computeBadges(currentProfile, progressList, recordsList, postsCount)
                            }
                            LeaderboardAndBadgesScreen(
                                isArabic = strings.isArabic,
                                currentUserId = uid,
                                selectedWorld = selectedWorld,
                                peersState = peersState,
                                badges = badges,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_LESSON_DETAIL) { backStackEntry ->
                            val lessonId = backStackEntry.arguments?.getString("lessonId")
                            val lesson = NovaCatalog.lessons.firstOrNull { it.id == lessonId }

                            if (lesson == null) {
                                LaunchedEffect(lessonId) {
                                    navController.navigate(ROUTE_CATALOG) {
                                        popUpTo(ROUTE_LEARN) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                val progressList = (progressState as? UiState.Success)?.data.orEmpty()
                                val progress = progressList.firstOrNull { it.lessonId == lesson.id }

                                LessonDetailScreen(
                                strings = strings,
                                lesson = lesson,
                                progress = progress,
                                isSpeaking = isSpeaking,
                                speakingId = speakingId,
                                onEnterLesson = {
                                    viewModel.announceLessonEntry(
                                        lesson = lesson,
                                        isCompleted = progress?.completed == true,
                                        isArabic = strings.isArabic
                                    )
                                },
                                onSpeakOrStopLesson = { id, text ->
                                    if (isSpeaking && speakingId == id) voiceAssistant.stop()
                                    else voiceAssistant.speak(text, strings.isArabic, id)
                                },
                                onBack = { navController.popBackStack() },
                                onToggleCompleted = {
                                    viewModel.toggleLessonCompleted(lesson, progress, strings.isArabic)
                                },
                                onToggleBookmark = {
                                    viewModel.toggleLessonBookmark(lesson, progress, strings.isArabic)
                                },
                                onSaveNotes = { notes ->
                                    viewModel.saveLessonNotes(lesson, progress, notes, strings.isArabic)
                                },
                                onAskNova = { topic ->
                                    viewModel.setActiveContext(lesson.world, topic, lesson.recommendedLab)
                                    navigateToTopLevel(ROUTE_NOVA)
                                },
                                onExplainItBack = { topic ->
                                    viewModel.setActiveContext(lesson.world, topic, lesson.recommendedLab)
                                    viewModel.resetExplainState()
                                    showExplainSheet = true
                                },
                                onOpenLab = { labType ->
                                    viewModel.selectLab(labType)
                                    navigateToTopLevel(ROUTE_LAB)
                                },
                                onOpenFlashcardsAndExam = { topic ->
                                    viewModel.setActiveContext(lesson.world, topic, lesson.recommendedLab)
                                    studyToolsViewModel.loadFlashcardsAndExam(lesson.world, topic, strings.isArabic)
                                    navController.navigate(ROUTE_FLASHCARDS_EXAM)
                                },
                                onOpenMindMap = { topic ->
                                    viewModel.setActiveContext(lesson.world, topic, lesson.recommendedLab)
                                    mindMapTopic = topic
                                    showMindMapSheet = true
                                    studyToolsViewModel.generateMindMap(lesson.world, topic, strings.isArabic)
                                }
                                )
                            }
                        }

                        composable(ROUTE_NOVA) {
                            val lockedScopeBanner = if ((selectedWorld == NovaWorld.SCHOOL || selectedWorld == NovaWorld.UNIVERSITY) &&
                                !selectedSubject.isNullOrBlank()
                            ) {
                                listOfNotNull(selectedAcademicYear, selectedGradeOrLevel, selectedSubject)
                                    .joinToString(" • ")
                            } else {
                                null
                            }
                            NovaCompanionScreen(
                                strings = strings,
                                selectedRole = selectedRole,
                                selectedWorld = selectedWorld,
                                activeTopic = activeTopic,
                                messages = chatMessages,
                                isStreaming = isChatStreaming,
                                chatError = chatError,
                                notesState = notesState,
                                autoVoiceEnabled = localPrefs.novaAutoVoice,
                                isSpeaking = isSpeaking,
                                speakingMessageId = speakingId,
                                lockedScopeLabel = lockedScopeBanner,
                                onToggleAutoVoice = { viewModel.toggleAutoVoice(it) },
                                onSpeakOrStopMessage = { msgId, text ->
                                    if (isSpeaking && speakingId == msgId) {
                                        voiceAssistant.stop()
                                    } else {
                                        voiceAssistant.speak(text, strings.isArabic, msgId)
                                    }
                                },
                                onSelectRole = { viewModel.selectRole(it) },
                                onSendMessage = { prompt ->
                                    viewModel.sendNovaMessage(
                                        prompt = prompt,
                                        isArabic = strings.isArabic,
                                        novaLite = localPrefs.novaLiteMode
                                    )
                                },
                                onSaveNote = { topic, content ->
                                    viewModel.saveNovaNote(topic, content, strings.isArabic)
                                },
                                onDeleteNote = { noteId ->
                                    viewModel.deleteNovaNote(noteId)
                                },
                                voiceAutoSend = localPrefs.voiceAutoSend,
                                onToggleVoiceAutoSend = { viewModel.toggleVoiceAutoSend(it) },
                                onOpenMindMap = {
                                    mindMapTopic = activeTopic
                                    showMindMapSheet = true
                                    studyToolsViewModel.generateMindMap(selectedWorld, activeTopic, strings.isArabic, lockedScopeBanner)
                                }
                            )
                        }

                        composable(ROUTE_LAB) {
                            NovaLabScreen(
                                strings = strings,
                                selectedLab = selectedLab,
                                recordsState = recordsState,
                                codeSandboxState = codeSandboxState,
                                scienceSimState = scienceSimState,
                                onSelectLab = { viewModel.selectLab(it) },
                                onRunCodeSandbox = { lang, code, input ->
                                    advancedViewModel.runCodeSandbox(
                                        language = lang,
                                        sourceCode = code,
                                        customInput = input,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onRunUniversalScience = { discipline, idea, params ->
                                    advancedViewModel.runUniversalScience(
                                        discipline = discipline,
                                        experimentIdea = idea,
                                        parameters = params,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onSpeakLabText = { uttId, text ->
                                    if (isSpeaking && speakingId == uttId) {
                                        voiceAssistant.stop()
                                    } else {
                                        voiceAssistant.speak(text, strings.isArabic, uttId)
                                    }
                                },
                                onSaveExperiment = { world, labType, title, summary, score ->
                                    viewModel.saveLabExperiment(world, labType, title, summary, score, strings.isArabic)
                                }
                            )
                        }

                        composable(ROUTE_COMMUNITY) {
                            val myProfile = (profileState as? UiState.Success)?.data
                            val myName = myProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName

                            CommunityScreen(
                                strings = strings,
                                currentUserId = uid,
                                postsState = postsState,
                                selectedWorld = selectedWorld,
                                peersState = peersState,
                                groupsState = groupsState,
                                directChatsState = directChatsState,
                                liveChallengesState = liveChallengesState,
                                callRoomsState = callRoomsState,
                                isCreatingChallenge = isCreatingChallenge,
                                onCreatePost = { world, title, body ->
                                    viewModel.publishCommunityPost(world, title, body, strings.isArabic)
                                },
                                onLikePost = { post ->
                                    viewModel.likeCommunityPost(post)
                                },
                                onDeletePost = { postId ->
                                    viewModel.deleteCommunityPost(postId)
                                },
                                onCreateGroup = { name, desc, world, isPublic, memberIds ->
                                    communityViewModel.createGroup(
                                        name = name,
                                        description = desc,
                                        world = world,
                                        isPublic = isPublic,
                                        creatorName = myName,
                                        initialMembers = memberIds,
                                        isArabic = strings.isArabic
                                    ) { groupId, grpTitle ->
                                        navController.navigate("chat_room/true/$groupId/${Uri.encode(grpTitle)}")
                                    }
                                },
                                onJoinAndOpenGroup = { grp ->
                                    communityViewModel.joinGroup(grp, strings.isArabic) {
                                        navController.navigate("chat_room/true/${grp.id}/${Uri.encode(grp.name)}")
                                    }
                                },
                                onOpenDirectChatWithPeer = { peer ->
                                    communityViewModel.openDirectChat(myName, peer, strings.isArabic) { chatId, peerTitle ->
                                        navController.navigate("chat_room/false/$chatId/${Uri.encode(peerTitle)}")
                                    }
                                },
                                onOpenExistingDirectChat = { thread, peerTitle ->
                                    navController.navigate("chat_room/false/${thread.id}/${Uri.encode(peerTitle)}")
                                },
                                onCreateLiveChallenge = { title, topic, world ->
                                    communityViewModel.createLiveChallenge(
                                        title = title,
                                        topic = topic,
                                        world = world,
                                        hostName = myName,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    ) { cid ->
                                        navController.navigate("live_challenge/$cid")
                                    }
                                },
                                onOpenLiveChallenge = { room ->
                                    navController.navigate("live_challenge/${room.id}")
                                },
                                onJoinCallRoom = { callRoom ->
                                    navController.navigate("live_call/${callRoom.id}")
                                }
                            )
                        }

                        composable(
                            route = ROUTE_CHAT_ROOM,
                            arguments = listOf(
                                navArgument("isGroup") { type = NavType.BoolType },
                                navArgument("targetId") { type = NavType.StringType },
                                navArgument("title") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val isGroup = backStackEntry.arguments?.getBoolean("isGroup") ?: true
                            val targetId = backStackEntry.arguments?.getString("targetId").orEmpty()
                            val roomTitle = Uri.decode(backStackEntry.arguments?.getString("title").orEmpty())
                            val myProfile = (profileState as? UiState.Success)?.data
                            val myName = myProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
                            val myAvatar = myProfile?.avatarBase64

                            LaunchedEffect(isGroup, targetId) {
                                if (targetId.isNotBlank()) {
                                    communityViewModel.observeChatMessages(isGroup, targetId)
                                }
                            }

                            val memberIds = if (isGroup) {
                                (groupsState as? UiState.Success)?.data?.firstOrNull { it.id == targetId }?.memberIds.orEmpty()
                            } else {
                                (directChatsState as? UiState.Success)?.data?.firstOrNull { it.id == targetId }?.participantIds.orEmpty()
                            }
                            val activeCallForRoom = (callRoomsState as? UiState.Success)?.data
                                ?.firstOrNull { it.targetId == targetId && it.status != "ENDED" }

                            WhatsAppChatRoomScreen(
                                isArabic = strings.isArabic,
                                isGroup = isGroup,
                                targetId = targetId,
                                roomTitle = roomTitle,
                                currentUserId = uid,
                                messagesState = activeMessagesState,
                                activeCallForRoom = activeCallForRoom,
                                isNovaReplying = isNovaReplyingInChat,
                                onBack = { navController.popBackStack() },
                                onSendText = { txt, replyTo ->
                                    communityViewModel.sendTextMessage(
                                        isGroup = isGroup,
                                        targetId = targetId,
                                        roomTitle = roomTitle,
                                        world = selectedWorld,
                                        senderName = myName,
                                        senderAvatar = myAvatar,
                                        text = txt,
                                        replyTo = replyTo,
                                        isArabic = strings.isArabic
                                    )
                                },
                                onSendVoiceNote = { dur, b64 ->
                                    communityViewModel.sendVoiceNoteMessage(isGroup, targetId, myName, myAvatar, dur, b64, strings.isArabic)
                                },
                                onSendImage = { uri, caption, replyTo ->
                                    communityViewModel.sendImageMessage(
                                        context = context,
                                        uri = uri,
                                        isGroup = isGroup,
                                        targetId = targetId,
                                        senderName = myName,
                                        senderAvatar = myAvatar,
                                        caption = caption,
                                        replyTo = replyTo,
                                        isArabic = strings.isArabic
                                    )
                                },
                                onAskNovaInChat = { q ->
                                    communityViewModel.askNovaInChat(
                                        isGroup = isGroup,
                                        targetId = targetId,
                                        roomTitle = roomTitle,
                                        world = selectedWorld,
                                        senderName = myName,
                                        senderAvatar = myAvatar,
                                        question = q,
                                        isArabic = strings.isArabic
                                    )
                                },
                                onStartAudioCall = {
                                    communityViewModel.startCall(
                                        hostName = myName,
                                        senderAvatar = myAvatar,
                                        isGroup = isGroup,
                                        targetId = targetId,
                                        targetName = roomTitle,
                                        callType = "AUDIO",
                                        memberIds = memberIds,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    ) { roomId ->
                                        navController.navigate("live_call/$roomId")
                                    }
                                },
                                onStartVideoCall = {
                                    communityViewModel.startCall(
                                        hostName = myName,
                                        senderAvatar = myAvatar,
                                        isGroup = isGroup,
                                        targetId = targetId,
                                        targetName = roomTitle,
                                        callType = "VIDEO",
                                        memberIds = memberIds,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    ) { roomId ->
                                        navController.navigate("live_call/$roomId")
                                    }
                                },
                                onJoinActiveCall = { callRoom ->
                                    navController.navigate("live_call/${callRoom.id}")
                                },
                                onOpenChallenge = { cid ->
                                    navController.navigate("live_challenge/$cid")
                                }
                            )
                        }

                        composable(
                            route = ROUTE_LIVE_CALL,
                            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val roomId = backStackEntry.arguments?.getString("roomId").orEmpty()
                            val room = (callRoomsState as? UiState.Success)?.data?.firstOrNull { it.id == roomId }
                            val peers = (peersState as? UiState.Success)?.data.orEmpty()
                            LiveCallScreen(
                                isArabic = strings.isArabic,
                                room = room,
                                currentUserId = uid,
                                peers = peers,
                                onJoinCall = { communityViewModel.joinCall(it) },
                                onLeaveOrEndCall = { communityViewModel.leaveOrEndCall(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_LIVE_CHALLENGE,
                            arguments = listOf(navArgument("challengeId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val challengeId = backStackEntry.arguments?.getString("challengeId").orEmpty()
                            val challenge = (liveChallengesState as? UiState.Success)?.data?.firstOrNull { it.id == challengeId }
                            val myProfile = (profileState as? UiState.Success)?.data
                            val myName = myProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName

                            LaunchedEffect(challengeId) {
                                if (challengeId.isNotBlank()) {
                                    communityViewModel.observeChallengeParticipants(challengeId)
                                }
                            }

                            LiveChallengeArenaScreen(
                                isArabic = strings.isArabic,
                                challenge = challenge,
                                participantsState = activeChallengeParticipants,
                                currentUserId = uid,
                                onSubmitProgress = { scorePct, answeredCount, finished ->
                                    communityViewModel.submitChallengeScore(
                                        challengeId = challengeId,
                                        displayName = myName,
                                        scorePercent = scorePct,
                                        answeredCount = answeredCount,
                                        finished = finished,
                                        isArabic = strings.isArabic,
                                        autoVoice = localPrefs.novaAutoVoice
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            val profileScope = rememberCoroutineScope()
                            LaunchedEffect(Unit) {
                                securityViewModel.loadSecurityOverview(strings.isArabic)
                            }
                            LaunchedEffect(securityState.feedbackMessage) {
                                val msg = securityState.feedbackMessage
                                if (msg != null) {
                                    snackbarHostState.showSnackbar(msg)
                                    securityViewModel.consumeFeedback()
                                }
                            }
                            ProfileScreen(
                                strings = strings,
                                profileState = profileState,
                                isSaving = isSavingProfile,
                                isAdmin = isAdmin,
                                onOpenAdminDashboard = {
                                    if (isAdmin) {
                                        navController.navigate(ROUTE_ADMIN_DASHBOARD)
                                    }
                                },
                                onUpdateAvatarOnly = { base64 ->
                                    viewModel.updateAvatarPhoto(base64, strings.isArabic)
                                },
                                onSaveProfile = { displayName, avatarBase64, bio, birthDate, country, city, edu, inst, dept, interests, goals, subjects, prefWorld, prefLang, themeMode, novaLite ->
                                    viewModel.saveFullProfile(
                                        displayName = displayName,
                                        avatarBase64 = avatarBase64,
                                        bio = bio,
                                        birthDate = birthDate,
                                        country = country,
                                        city = city,
                                        educationLevel = edu,
                                        institution = inst,
                                        department = dept,
                                        interests = interests,
                                        learningGoals = goals,
                                        preferredSubjects = subjects,
                                        preferredWorld = prefWorld,
                                        preferredLanguage = prefLang,
                                        themeMode = themeMode,
                                        novaLiteMode = novaLite,
                                        isArabic = strings.isArabic
                                    )
                                },
                                sessionUser = sessionUser,
                                sessionExpiresAt = sessionExpiresAt,
                                securityState = securityState,
                                onRefreshSecurityOverview = {
                                    securityViewModel.loadSecurityOverview(strings.isArabic)
                                },
                                onResetOtpChange = securityViewModel::updateResetOtpCode,
                                onResetNewPasswordChange = securityViewModel::updateResetNewPassword,
                                onResetConfirmPasswordChange = securityViewModel::updateResetConfirmPassword,
                                onRequestPasswordReset = {
                                    securityViewModel.requestPasswordReset(accountEmail, strings.isArabic)
                                },
                                onConfirmPasswordReset = {
                                    securityViewModel.confirmPasswordReset(accountEmail, strings.isArabic)
                                },
                                onCancelPasswordReset = securityViewModel::cancelPasswordReset,
                                onRevokeSession = { sessionId ->
                                    securityViewModel.revokeSession(sessionId, strings.isArabic)
                                },
                                onRevokeOtherSessions = {
                                    securityViewModel.revokeOtherSessions(strings.isArabic)
                                },
                                onRevokeAllSessions = {
                                    securityViewModel.revokeAllSessions(strings.isArabic) {
                                        signOutFirebaseUser(profileScope)
                                    }
                                },
                                onSignOut = onSignOut
                            )
                        }

                        composable(ROUTE_ADMIN_DASHBOARD) {
                            AdminDashboardScreen(
                                isArabic = strings.isArabic,
                                isAdmin = isAdmin,
                                adminUsersState = adminUsersState,
                                groupsState = groupsState,
                                challengesState = liveChallengesState,
                                postsState = postsState,
                                curriculaState = curriculaState,
                                announcement = announcementState,
                                aiHealthState = aiHealthState,
                                isImportingBook = isImportingBook,
                                onRunAiHealthCheck = {
                                    communityViewModel.adminRunAiHealthCheck(context, strings.isArabic)
                                },
                                onImportBookUri = { uri, world, hint, onExtracted ->
                                    communityViewModel.adminImportCurriculumDocument(
                                        context = context,
                                        uri = uri,
                                        world = world,
                                        subjectHint = hint,
                                        isArabic = strings.isArabic,
                                        onExtracted = onExtracted
                                    )
                                },
                                onAwardXp = { targetUid, bonus ->
                                    communityViewModel.adminAwardXp(targetUid, bonus, strings.isArabic)
                                },
                                onSaveAnnouncement = { msgAr, msgEn, active ->
                                    communityViewModel.adminSaveAnnouncement(msgAr, msgEn, active, strings.isArabic)
                                },
                                onDeletePost = { postId ->
                                    communityViewModel.adminDeletePost(postId, strings.isArabic)
                                },
                                onDeleteGroup = { grpId ->
                                    communityViewModel.adminDeleteGroup(grpId, strings.isArabic)
                                },
                                onDeleteChallenge = { chalId ->
                                    communityViewModel.adminDeleteChallenge(chalId, strings.isArabic)
                                },
                                onSaveCurriculum = { mod ->
                                    communityViewModel.adminUpsertCurriculum(mod, strings.isArabic)
                                },
                                onDeleteCurriculum = { curId ->
                                    communityViewModel.adminDeleteCurriculum(curId, strings.isArabic)
                                },
                                onSeedStarterCurricula = {
                                    communityViewModel.adminSeedStarterCurricula(strings.isArabic)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showMindMapSheet) {
        MindMapSheet(
            isArabic = strings.isArabic,
            topic = mindMapTopic.ifBlank { activeTopic },
            state = mindMapState,
            isSpeaking = isSpeaking,
            speakingId = speakingId,
            onSpeakOrStop = { id, text ->
                if (isSpeaking && speakingId == id) voiceAssistant.stop()
                else voiceAssistant.speak(text, strings.isArabic, id)
            },
            onRetry = {
                studyToolsViewModel.generateMindMap(selectedWorld, mindMapTopic.ifBlank { activeTopic }, strings.isArabic)
            },
            onDismiss = {
                showMindMapSheet = false
                studyToolsViewModel.resetMindMap()
            }
        )
    }

    if (showExplainSheet) {
        ExplainItBackSheet(
            strings = strings,
            topic = activeTopic,
            state = explainState,
            onDismiss = { showExplainSheet = false },
            onSubmit = { topic, explanation, reexplain ->
                viewModel.runExplainItBack(topic, explanation, reexplain, strings.isArabic)
            }
        )
    }

    if (showConfusionSheet) {
        ConfusionHelpSheet(
            strings = strings,
            topic = activeTopic,
            state = confusionState,
            onDismiss = { showConfusionSheet = false },
            onAskConfusion = { topic, note ->
                viewModel.runConfusionButton(topic, note, strings.isArabic)
            },
            onOpenLab = { labType ->
                showConfusionSheet = false
                viewModel.selectLab(labType)
                navigateToTopLevel(ROUTE_LAB)
            }
        )
    }

    challengeTarget?.let { (world, topic) ->
        AdaptiveChallengeDialog(
            strings = strings,
            world = world,
            topic = topic,
            state = challengeState,
            onDismiss = {
                challengeTarget = null
                challengeScopeContext = null
                viewModel.resetChallengeState()
            },
            onRetry = {
                viewModel.startAdaptiveChallenge(world, topic, strings.isArabic, challengeScopeContext)
            },
            onCompleteChallenge = { scorePct ->
                viewModel.recordChallengeResult(world, topic, scorePct, strings.isArabic)
            }
        )
    }

    if (showWelcomeDialog && mentorCheckIn != null) {
        val currentProfile = (profileState as? UiState.Success)?.data
        val learnerName = currentProfile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
        val progressList = (progressState as? UiState.Success)?.data.orEmpty()
        val progressMap = progressList.associateBy { it.lessonId }
        val nextLesson = NovaCatalog.lessons.firstOrNull {
            it.world == selectedWorld && progressMap[it.id]?.completed != true
        } ?: NovaCatalog.lessons.firstOrNull { progressMap[it.id]?.completed != true }

        NovaWelcomeDialog(
            strings = strings,
            learnerName = learnerName,
            checkIn = mentorCheckIn!!,
            isSpeaking = isSpeaking,
            autoVoiceEnabled = localPrefs.novaAutoVoice,
            onToggleAutoVoice = { viewModel.toggleAutoVoice(it) },
            onSpeakOrStop = {
                if (isSpeaking) {
                    voiceAssistant.stop()
                } else {
                    val msg = mentorCheckIn!!
                    voiceAssistant.speak(
                        "${msg.greetingMessage} ${msg.lessonFollowUpTip} ${msg.friendlyPrompt}",
                        strings.isArabic,
                        "nova_welcome_manual"
                    )
                }
            },
            onTalkWithNova = {
                viewModel.dismissWelcomeDialog()
                viewModel.selectRole(NovaRole.PARTNER)
                navigateToTopLevel(ROUTE_NOVA)
            },
            onStartNextLesson = nextLesson?.let { lesson ->
                {
                    viewModel.dismissWelcomeDialog()
                    viewModel.setActiveContext(
                        world = lesson.world,
                        topic = if (strings.isArabic) lesson.titleAr else lesson.titleEn,
                        labType = lesson.recommendedLab
                    )
                    navController.navigate("lesson_detail/${lesson.id}")
                }
            },
            onDismiss = {
                voiceAssistant.stop()
                viewModel.dismissWelcomeDialog()
            }
        )
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
    )
}

