package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.HearthColorToken
import com.example.data.HearthRepository
import com.example.ui.AuthScreen
import com.example.ui.FamilyOnboardingScreen
import com.example.ui.HearthDashboardData
import com.example.ui.HearthTab
import com.example.ui.HearthViewModel
import com.example.ui.MemoryJarScreen
import com.example.ui.QuestsScreen
import com.example.ui.SpinWheelsScreen
import com.example.ui.UiState
import com.example.ui.components.FamilyProfileSheet
import com.example.ui.components.HearthTopHeader
import com.example.ui.theme.HearthTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HearthTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val defaultName = user.displayName?.takeIf { it.isNotBlank() } ?: "Family Member"
        key(uid) {
            HearthSignedInRoot(
                currentUserId = uid,
                defaultDisplayName = defaultName
            )
        }
    }
}

@Composable
private fun HearthSignedInRoot(
    currentUserId: String,
    defaultDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: HearthViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                HearthViewModel(
                    repository = HearthRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val spotlightMemory by viewModel.spotlightMemory.collectAsStateWithLifecycle()

    var showOnboardingOverlay by remember { mutableStateOf(false) }

    val performSignOut: () -> Unit = {
        signOut(
            credentialManager = credentialManager,
            scope = scope
        )
    }

    when (val state = dashboardState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Warming up your Hearth...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Could not connect to Hearth",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = performSignOut) {
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }
        }

        is UiState.Success -> {
            val data = state.data
            val activeFamily = data.activeFamily

            if (activeFamily == null || showOnboardingOverlay) {
                if (showOnboardingOverlay && activeFamily != null) {
                    BackHandler { showOnboardingOverlay = false }
                }
                FamilyOnboardingScreen(
                    defaultMemberName = data.userProfile?.displayName?.ifBlank { defaultDisplayName }
                        ?: defaultDisplayName,
                    isBusy = isBusy,
                    statusBanner = statusBanner,
                    canCancel = activeFamily != null,
                    onCancel = { showOnboardingOverlay = false },
                    onCreateFamily = { familyName, memberName, role, color ->
                        showOnboardingOverlay = false
                        viewModel.createFamily(familyName, memberName, role, color)
                    },
                    onJoinFamily = { inviteCode, memberName, role, color ->
                        showOnboardingOverlay = false
                        viewModel.joinFamily(inviteCode, memberName, role, color)
                    },
                    onSignOut = performSignOut
                )
            } else {
                HearthMainShell(
                    data = data,
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName,
                    activeTab = activeTab,
                    statusBanner = statusBanner,
                    spotlightMemory = spotlightMemory,
                    viewModel = viewModel,
                    onOpenAddOrJoinFamily = { showOnboardingOverlay = true },
                    onSignOut = performSignOut
                )
            }
        }
    }
}

@Composable
private fun HearthMainShell(
    data: HearthDashboardData,
    currentUserId: String,
    defaultDisplayName: String,
    activeTab: HearthTab,
    statusBanner: String?,
    spotlightMemory: com.example.data.MemoryNote?,
    viewModel: HearthViewModel,
    onOpenAddOrJoinFamily: () -> Unit,
    onSignOut: () -> Unit
) {
    val activeFamily = data.activeFamily ?: return
    val currentMember = remember(data.members, currentUserId) {
        data.members.firstOrNull { it.uid == currentUserId }
    }
    val memberName = currentMember?.displayName
        ?: data.userProfile?.displayName?.ifBlank { defaultDisplayName }
        ?: defaultDisplayName
    val memberColor = HearthColorToken.fromRaw(currentMember?.avatarColor ?: data.userProfile?.avatarColor)

    var showFamilySheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            viewModel.dismissBanner()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        HearthTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        HearthTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tabLabel(tab)) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxSize()
                    ) {
                        HearthTopHeader(
                            family = activeFamily,
                            currentMember = currentMember,
                            onCopyCode = { msg -> viewModel.showBanner(msg) },
                            onOpenFamilySheet = { showFamilySheet = true }
                        )

                        when (activeTab) {
                            HearthTab.QUESTS -> {
                                QuestsScreen(
                                    family = activeFamily,
                                    members = data.members,
                                    quests = data.quests,
                                    currentMemberName = memberName,
                                    onAddQuest = { title, cat, reward, assigneeName, assigneeUid ->
                                        viewModel.addQuest(
                                            family = activeFamily,
                                            title = title,
                                            category = cat,
                                            rewardEmbers = reward,
                                            assignedToName = assigneeName,
                                            assignedToUid = assigneeUid
                                        )
                                    },
                                    onCompleteQuest = { quest ->
                                        viewModel.completeQuest(activeFamily.id, quest, memberName)
                                    },
                                    onRepeatQuest = { quest ->
                                        viewModel.repeatQuest(activeFamily, quest)
                                    },
                                    onDeleteQuest = { questId ->
                                        viewModel.deleteQuest(activeFamily.id, questId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HearthTab.MEMORY_JAR -> {
                                MemoryJarScreen(
                                    family = activeFamily,
                                    memories = data.memories,
                                    currentUserId = currentUserId,
                                    spotlightMemory = spotlightMemory,
                                    onPullRandomMemory = { viewModel.pullRandomMemory(data.memories) },
                                    onDismissSpotlight = { viewModel.dismissSpotlightMemory() },
                                    onAddMemory = { message, tag ->
                                        viewModel.addMemory(
                                            family = activeFamily,
                                            message = message,
                                            tag = tag,
                                            authorName = memberName,
                                            authorColor = memberColor
                                        )
                                    },
                                    onToggleHeart = { note ->
                                        viewModel.toggleMemoryHeart(activeFamily.id, note)
                                    },
                                    onDeleteMemory = { memoryId ->
                                        viewModel.deleteMemory(activeFamily.id, memoryId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HearthTab.SPIN_WHEELS -> {
                                SpinWheelsScreen(
                                    allOptions = data.wheelOptions,
                                    onAddOption = { type, title, subtitle, color ->
                                        viewModel.addWheelOption(
                                            family = activeFamily,
                                            wheelType = type,
                                            title = title,
                                            subtitle = subtitle,
                                            colorToken = color
                                        )
                                    },
                                    onRecordWin = { optionId ->
                                        viewModel.recordWheelWin(activeFamily.id, optionId)
                                    },
                                    onDeleteOption = { optionId ->
                                        viewModel.deleteWheelOption(activeFamily.id, optionId)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFamilySheet) {
        FamilyProfileSheet(
            activeFamily = activeFamily,
            myFamilies = data.myFamilies,
            members = data.members,
            onDismiss = { showFamilySheet = false },
            onCopyCode = { msg -> viewModel.showBanner(msg) },
            onSwitchFamily = { id -> viewModel.switchFamily(id) },
            onAddOrJoinFamily = onOpenAddOrJoinFamily,
            onSignOut = onSignOut
        )
    }
}

@Composable
private fun TabIcon(tab: HearthTab, selected: Boolean) {
    val icon = when (tab) {
        HearthTab.QUESTS -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
        HearthTab.MEMORY_JAR -> if (selected) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder
        HearthTab.SPIN_WHEELS -> if (selected) Icons.Rounded.Casino else Icons.Outlined.Casino
    }
    Icon(imageVector = icon, contentDescription = null)
}

@Composable
private fun tabLabel(tab: HearthTab): String = when (tab) {
    HearthTab.QUESTS -> stringResource(R.string.tab_quests)
    HearthTab.MEMORY_JAR -> stringResource(R.string.tab_jar)
    HearthTab.SPIN_WHEELS -> stringResource(R.string.tab_wheels)
}
