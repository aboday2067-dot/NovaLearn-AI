package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.LocalAppPreferences
import com.example.core.NovaVoiceAssistant
import com.example.core.PreferencesManager
import com.example.core.advancedStringsFor
import com.example.core.configureAppCheck
import com.example.core.stringsFor
import com.example.data.NovaAdvancedAiService
import com.example.data.NovaAiService
import com.example.data.NovaFirestoreRepository
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.signOutUser
import com.example.model.LessonCatalogItem
import com.example.model.NovaCatalog
import com.example.model.NovaRole
import com.example.model.NovaWorld
import com.example.model.UiState
import com.example.ui.components.AdaptiveChallengeDialog
import com.example.ui.components.ConfusionHelpSheet
import com.example.ui.components.ExplainItBackSheet
import com.example.ui.components.GlobalNovaHeader
import com.example.ui.components.NovaWelcomeDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DiscoverHomeScreen
import com.example.ui.screens.LessonDetailScreen
import com.example.ui.screens.NovaCompanionScreen
import com.example.ui.screens.NovaLabScreen
import com.example.ui.screens.NovaVisualLensScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SocraticDebateScreen
import com.example.ui.screens.SpacedMasteryScreen
import com.example.ui.screens.TeachNovaScreen
import com.example.ui.theme.NovaLearnTheme
import com.example.viewmodel.NovaAdvancedViewModel
import com.example.viewmodel.NovaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_LEARN = "learn"
private const val ROUTE_LESSON_DETAIL = "lesson_detail/{lessonId}"
private const val ROUTE_VISUAL_LENS = "visual_lens"
private const val ROUTE_TEACH_NOVA = "teach_nova"
private const val ROUTE_SPACED_RADAR = "spaced_radar"
private const val ROUTE_DEBATE_ARENA = "debate_arena"
private const val ROUTE_NOVA = "nova"
private const val ROUTE_LAB = "lab"
private const val ROUTE_COMMUNITY = "community"
private const val ROUTE_PROFILE = "profile"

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

    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        NovaLearnTheme(themeMode = localPrefs.themeMode, isArabic = isArabic) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        strings = strings,
                        onToggleLanguage = {
                            scope.launch {
                                prefsManager.setLanguage(if (isArabic) "en" else "ar")
                            }
                        },
                        onAuthSuccess = {}
                    )
                } else {
                    key(user.uid) {
                        AuthenticatedNovaShell(
                            uid = user.uid,
                            defaultDisplayName = user.displayName?.takeIf { it.isNotBlank() }
                                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                                ?: "Nova Learner",
                            localPrefs = localPrefs,
                            onSignOut = {
                                signOutUser(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNovaShell(
    uid: String,
    defaultDisplayName: String,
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
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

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

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val progressState by viewModel.lessonProgressState.collectAsStateWithLifecycle()
    val recordsState by viewModel.practiceRecordsState.collectAsStateWithLifecycle()
    val notesState by viewModel.novaNotesState.collectAsStateWithLifecycle()
    val postsState by viewModel.communityPostsState.collectAsStateWithLifecycle()

    val selectedWorld by viewModel.selectedWorld.collectAsStateWithLifecycle()
    val activeTopic by viewModel.activeTopic.collectAsStateWithLifecycle()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val selectedLab by viewModel.selectedLab.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val isChatStreaming by viewModel.isChatStreaming.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val explainState by viewModel.explainState.collectAsStateWithLifecycle()
    val confusionState by viewModel.confusionState.collectAsStateWithLifecycle()
    val challengeState by viewModel.challengeState.collectAsStateWithLifecycle()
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

    var showExplainSheet by remember { mutableStateOf(false) }
    var showConfusionSheet by remember { mutableStateOf(false) }
    var challengeTarget by remember { mutableStateOf<Pair<NovaWorld, String>?>(null) }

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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                GlobalNovaHeader(
                    strings = strings,
                    activeWorld = selectedWorld,
                    activeTopic = activeTopic,
                    novaLiteEnabled = localPrefs.novaLiteMode,
                    autoVoiceEnabled = localPrefs.novaAutoVoice,
                    isSpeaking = isSpeaking,
                    onToggleAutoVoiceOrStop = {
                        if (isSpeaking) {
                            voiceAssistant.stop()
                        } else {
                            viewModel.toggleAutoVoice(!localPrefs.novaAutoVoice)
                        }
                    },
                    onToggleLanguage = { viewModel.toggleLanguage(localPrefs.language) },
                    onToggleNovaLite = { viewModel.toggleNovaLite(!localPrefs.novaLiteMode) },
                    onOpenExplainItBack = {
                        viewModel.resetExplainState()
                        showExplainSheet = true
                    },
                    onOpenConfusionButton = {
                        viewModel.resetConfusionState()
                        showConfusionSheet = true
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        TopLevelTab.entries.forEach { tab ->
                            val isLearnSubRoute = currentRoute?.startsWith("lesson_detail") == true ||
                                currentRoute in listOf(ROUTE_VISUAL_LENS, ROUTE_TEACH_NOVA, ROUTE_SPACED_RADAR, ROUTE_DEBATE_ARENA)
                            val selected = currentRoute == tab.route ||
                                (tab == TopLevelTab.LEARN && isLearnSubRoute)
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
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        TopLevelTab.entries.forEach { tab ->
                            val isLearnSubRoute = currentRoute?.startsWith("lesson_detail") == true ||
                                currentRoute in listOf(ROUTE_VISUAL_LENS, ROUTE_TEACH_NOVA, ROUTE_SPACED_RADAR, ROUTE_DEBATE_ARENA)
                            val selected = currentRoute == tab.route ||
                                (tab == TopLevelTab.LEARN && isLearnSubRoute)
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
                                selectedWorld = selectedWorld,
                                novaLiteEnabled = localPrefs.novaLiteMode,
                                mentorCheckIn = mentorCheckIn,
                                isRefreshingCheckIn = isRefreshingCheckIn,
                                isSpeaking = isSpeaking,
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
                                onSelectWorld = { viewModel.selectWorld(it) },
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
                                    challengeTarget = world to topic
                                    viewModel.startAdaptiveChallenge(world, topic, strings.isArabic)
                                },
                                onOpenProfile = { navigateToTopLevel(ROUTE_PROFILE) },
                                onOpenVisualLens = { navController.navigate(ROUTE_VISUAL_LENS) },
                                onOpenTeachNova = { navController.navigate(ROUTE_TEACH_NOVA) },
                                onOpenSpacedRadar = { navController.navigate(ROUTE_SPACED_RADAR) },
                                onOpenDebateArena = { navController.navigate(ROUTE_DEBATE_ARENA) }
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
                                onSelectWorld = { viewModel.selectWorld(it) },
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
                                }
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
                                onSelectWorld = { viewModel.selectWorld(it) },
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
                                }
                            )
                        }

                        composable(ROUTE_LESSON_DETAIL) { backStackEntry ->
                            val lessonId = backStackEntry.arguments?.getString("lessonId")
                            val lesson = NovaCatalog.lessons.firstOrNull { it.id == lessonId }
                                ?: NovaCatalog.lessons.first()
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
                                }
                            )
                        }

                        composable(ROUTE_NOVA) {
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
                                }
                            )
                        }

                        composable(ROUTE_LAB) {
                            NovaLabScreen(
                                strings = strings,
                                selectedLab = selectedLab,
                                recordsState = recordsState,
                                onSelectLab = { viewModel.selectLab(it) },
                                onSaveExperiment = { world, labType, title, summary, score ->
                                    viewModel.saveLabExperiment(world, labType, title, summary, score, strings.isArabic)
                                }
                            )
                        }

                        composable(ROUTE_COMMUNITY) {
                            CommunityScreen(
                                strings = strings,
                                currentUserId = uid,
                                postsState = postsState,
                                selectedWorld = selectedWorld,
                                onCreatePost = { world, title, body ->
                                    viewModel.publishCommunityPost(world, title, body, strings.isArabic)
                                },
                                onLikePost = { post ->
                                    viewModel.likeCommunityPost(post)
                                },
                                onDeletePost = { postId ->
                                    viewModel.deleteCommunityPost(postId)
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                strings = strings,
                                profileState = profileState,
                                isSaving = isSavingProfile,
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
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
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
                viewModel.resetChallengeState()
            },
            onRetry = {
                viewModel.startAdaptiveChallenge(world, topic, strings.isArabic)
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
            ?: NovaCatalog.lessons.first()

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
            onStartNextLesson = {
                viewModel.dismissWelcomeDialog()
                viewModel.setActiveContext(
                    world = nextLesson.world,
                    topic = if (strings.isArabic) nextLesson.titleAr else nextLesson.titleEn,
                    labType = nextLesson.recommendedLab
                )
                navController.navigate("lesson_detail/${nextLesson.id}")
            },
            onDismiss = {
                voiceAssistant.stop()
                viewModel.dismissWelcomeDialog()
            }
        )
    }
}
