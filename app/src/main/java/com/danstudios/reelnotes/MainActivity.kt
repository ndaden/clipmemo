package com.danstudios.reelnotes

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.danstudios.reelnotes.ads.InterstitialAdController
import com.danstudios.reelnotes.ui.navigation.Screen
import com.danstudios.reelnotes.ui.navigation.safePopBackStack
import com.danstudios.reelnotes.ui.screens.NoteDetailScreen
import com.danstudios.reelnotes.ui.screens.NotesListScreen
import com.danstudios.reelnotes.ui.screens.SettingsScreen
import com.danstudios.reelnotes.ui.screens.ShoppingListScreen
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.theme.ReelNotesTheme
import com.danstudios.reelnotes.ui.theme.ThemeMode
import com.danstudios.reelnotes.ui.viewmodel.ReelNotesViewModel
import com.danstudios.reelnotes.update.InAppUpdateController
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val app by lazy { application as ReelNotesApp }
    private val viewModel: ReelNotesViewModel by viewModels {
        ReelNotesViewModel.Factory(app.repository, app.preferences, app.billingManager)
    }
    private lateinit var inAppUpdateController: InAppUpdateController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        inAppUpdateController = InAppUpdateController(this).also { it.initialize() }
        handleIncomingIntent(intent)

        setContent {
            val preferredLanguage by viewModel.preferredLanguage.collectAsState()
            val themeModeRaw by viewModel.themeMode.collectAsState()
            val isUpdateDownloaded by inAppUpdateController.isUpdateDownloaded.collectAsState()

            val systemDark = isSystemInDarkTheme()
            val resolvedDarkTheme = when (ThemeMode.fromStorage(themeModeRaw)) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            SideEffect {
                val barStyle = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            val locale = remember(preferredLanguage) {
                if (preferredLanguage.startsWith("en", ignoreCase = true)) Locale.ENGLISH else Locale.FRENCH
            }
            val baseContext = LocalContext.current
            val localizedConfiguration = remember(preferredLanguage, locale) {
                Configuration(baseContext.resources.configuration).apply {
                    setLocale(locale)
                }
            }
            val localizedContext = remember(preferredLanguage, locale, baseContext) {
                val configContext = baseContext.createConfigurationContext(localizedConfiguration)
                object : android.content.ContextWrapper(baseContext) {
                    override fun getResources(): android.content.res.Resources = configContext.resources
                    override fun createConfigurationContext(overrideConfiguration: Configuration): android.content.Context {
                        return configContext.createConfigurationContext(overrideConfiguration)
                    }
                }
            }

            CompositionLocalProvider(
                LocalConfiguration provides localizedConfiguration,
                LocalContext provides localizedContext
            ) {
                ReelNotesTheme(darkTheme = resolvedDarkTheme) {
                    val colors = ClipMemoTheme.colors
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = colors.background
                    ) {
                        val navController = rememberNavController()

                        // Navigate directly to note details when a new note is processed
                        // (Interstitial ad is deferred to when the user exits the detail screen)
                        LaunchedEffect(Unit) {
                            viewModel.newlyCreatedNoteId.collectLatest { noteId ->
                                navController.navigate(Screen.NoteDetail.createRoute(noteId))
                            }
                        }

                        // Automatically navigate back to notes list when reel processing starts
                        LaunchedEffect(Unit) {
                            viewModel.navigateToNotesList.collectLatest {
                                navController.navigate(Screen.NotesList.route) {
                                    popUpTo(Screen.NotesList.route) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            }
                        }

                        LaunchedEffect(Unit) {
                            viewModel.isProcessing.collectLatest { isProcessing ->
                                if (isProcessing) {
                                    navController.navigate(Screen.NotesList.route) {
                                        popUpTo(Screen.NotesList.route) {
                                            inclusive = false
                                        }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }

                        LaunchedEffect(Unit) {
                            viewModel.duplicateNoteOpenedEvent.collectLatest {
                                android.widget.Toast.makeText(
                                    localizedContext,
                                    localizedContext.getString(R.string.toast_duplicate_opened),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = Screen.NotesList.route
                        ) {
                            composable(Screen.NotesList.route) {
                                NotesListScreen(
                                    viewModel = viewModel,
                                    onNoteClick = { noteId ->
                                        navController.navigate(Screen.NoteDetail.createRoute(noteId))
                                    },
                                    onSettingsClick = {
                                        navController.navigate(Screen.Settings.route)
                                    },
                                    onShoppingListClick = {
                                        navController.navigate(Screen.ShoppingList.route)
                                    }
                                )
                            }

                            composable(
                                route = Screen.NoteDetail.route,
                                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                            ) { backStackEntry ->
                                val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                                NoteDetailScreen(
                                    noteId = noteId,
                                    viewModel = viewModel,
                                    onBack = {
                                        val shouldShowAd = viewModel.consumeInterstitialOnDetailExit(
                                            isAdAvailable = InterstitialAdController.isAdReady()
                                        )
                                        if (shouldShowAd) {
                                            InterstitialAdController.showInterstitial(this@MainActivity) {
                                                navController.safePopBackStack()
                                            }
                                        } else {
                                            InterstitialAdController.preload(this@MainActivity)
                                            navController.safePopBackStack()
                                        }
                                    },
                                    onTagClick = { tag ->
                                        viewModel.setCategory(null)
                                        viewModel.setSelectedCollection(null)
                                        viewModel.setSearchQuery(tag)
                                        navController.safePopBackStack()
                                    },
                                    onOpenShoppingList = {
                                        navController.navigate(Screen.ShoppingList.route)
                                    }
                                )
                            }

                            composable(Screen.ShoppingList.route) {
                                ShoppingListScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.safePopBackStack() },
                                    onOpenNote = { targetNoteId ->
                                        navController.navigate(Screen.NoteDetail.createRoute(targetNoteId))
                                    }
                                )
                            }

                            composable(Screen.Settings.route) {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.safePopBackStack() }
                                )
                            }
                        }

                        if (isUpdateDownloaded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Card(
                                    modifier = Modifier
                                        .widthIn(max = 680.dp)
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.primaryBorder),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = if (colors.isDark) 0.dp else 4.dp
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_ready_message),
                                            color = colors.textPrimary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Button(
                                            onClick = { inAppUpdateController.completeUpdate() },
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = colors.primary,
                                                contentColor = colors.onPrimary
                                            )
                                        ) {
                                            Text(
                                                text = stringResource(R.string.update_ready_cta),
                                                style = MaterialTheme.typography.labelLarge
                                            )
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

    override fun onResume() {
        super.onResume()
        if (::inAppUpdateController.isInitialized) {
            inAppUpdateController.onResume()
        }
    }

    override fun onDestroy() {
        if (::inAppUpdateController.isInitialized) {
            inAppUpdateController.dispose()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        if (Intent.ACTION_SEND == intent.action && intent.type != null) {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)

            if (!sharedText.isNullOrBlank()) {
                viewModel.processSharedUrl(
                    sharedText = sharedText,
                    context = this
                )
            }
        }
    }
}
