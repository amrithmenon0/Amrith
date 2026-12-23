package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOut
import com.example.data.model.DataUiState
import com.example.data.repository.WardrobeRepository
import com.example.data.voice.VoiceEngine
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BottleDetailBottomSheet
import com.example.ui.screens.CollectionScreen
import com.example.ui.screens.ConciergeScreen
import com.example.ui.screens.ScenariosHistoryScreen
import com.example.ui.screens.SelectorScreen
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.BurnishedGoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SillageTheme
import com.example.ui.viewmodel.SillageViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

enum class SillageTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PICK("Pick", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_pick"),
    CONCIERGE("Speak", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_concierge"),
    VAULT("Vault", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, "nav_vault"),
    RULES("Rules", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_rules")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            SillageTheme {
                Surface(color = ObsidianVoid, modifier = Modifier.fillMaxSize()) {
                    SillageRoot()
                }
            }
        }
    }
}

@Composable
private fun SillageRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            SillageMainShell(currentUserId = uid)
        }
    }
}

@Composable
private fun SillageMainShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: SillageViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                SillageViewModel(
                    repository = WardrobeRepository(context.applicationContext),
                    voiceEngine = VoiceEngine(context.applicationContext)
                )
            }
        }
    )

    var activeTab by remember { mutableStateOf(SillageTab.PICK) }
    val detailBottleId by viewModel.selectedDetailBottleId.collectAsStateWithLifecycle()
    val perfumesState by viewModel.perfumesState.collectAsStateWithLifecycle()
    val criteria by viewModel.criteria.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (activeTab != SillageTab.PICK) {
        BackHandler { activeTab = SillageTab.PICK }
    }

    val handleSignOut: () -> Unit = {
        viewModel.voiceEngine.stopSpeaking()
        viewModel.voiceEngine.stopListening()
        signOut(credentialManager, scope)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    SillageTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { activeTab = tab },
                            icon = {
                                Icon(
                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = BurnishedGoldBright,
                                selectedTextColor = BurnishedGoldBright,
                                indicatorColor = GoldContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
                Scaffold(
                    containerColor = ObsidianVoid,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.weight(1f)
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        SillageTabContent(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            onOpenConcierge = { activeTab = SillageTab.CONCIERGE },
                            onSignOut = handleSignOut
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(containerColor = ObsidianSurface) {
                        SillageTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BurnishedGoldBright,
                                    selectedTextColor = BurnishedGoldBright,
                                    indicatorColor = GoldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    SillageTabContent(
                        activeTab = activeTab,
                        viewModel = viewModel,
                        onOpenConcierge = { activeTab = SillageTab.CONCIERGE },
                        onSignOut = handleSignOut
                    )
                }
            }
        }
    }

    val bottles = (perfumesState as? DataUiState.Success)?.data.orEmpty()
    val detailBottle = remember(detailBottleId, bottles) {
        bottles.firstOrNull { it.id == detailBottleId }
    }
    if (detailBottle != null) {
        BottleDetailBottomSheet(
            bottle = detailBottle,
            onDismiss = { viewModel.openBottleDetail(null) },
            onWearToday = {
                val isOverride = criteria.selectedClimate != null &&
                    detailBottle.climateTag != criteria.selectedClimate &&
                    detailBottle.climateTag != com.example.data.model.ClimateTag.VERSATILE
                viewModel.logWear(detailBottle, isOverride)
            },
            onAskConcierge = { prompt ->
                activeTab = SillageTab.CONCIERGE
                viewModel.askConcierge(prompt)
            },
            onSaveChanges = { climate, fav, notes, sillage, longevity, tod, occ ->
                viewModel.updateBottleDetails(detailBottle.id, climate, fav, notes, sillage, longevity, tod, occ)
            },
            onDelete = { viewModel.deleteBottle(detailBottle) }
        )
    }
}

@Composable
private fun SillageTabContent(
    activeTab: SillageTab,
    viewModel: SillageViewModel,
    onOpenConcierge: () -> Unit,
    onSignOut: () -> Unit
) {
    when (activeTab) {
        SillageTab.PICK -> SelectorScreen(
            viewModel = viewModel,
            onOpenConcierge = onOpenConcierge,
            onSignOut = onSignOut
        )
        SillageTab.CONCIERGE -> ConciergeScreen(viewModel = viewModel)
        SillageTab.VAULT -> CollectionScreen(viewModel = viewModel)
        SillageTab.RULES -> ScenariosHistoryScreen(viewModel = viewModel)
    }
}
