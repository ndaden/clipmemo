package com.danstudios.reelnotes.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ads.AdPlacementPolicy
import com.danstudios.reelnotes.ads.AdaptiveBannerAd
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.ui.components.AddReelDialog
import com.danstudios.reelnotes.ui.components.AppLogo
import com.danstudios.reelnotes.ui.components.BottomBarTab
import com.danstudios.reelnotes.ui.components.CategoryChipRow
import com.danstudios.reelnotes.ui.components.FloatingBottomBar
import com.danstudios.reelnotes.ui.components.InstagramLoginDialog
import com.danstudios.reelnotes.ui.components.NoteCard
import com.danstudios.reelnotes.ui.components.OnboardingDialog
import com.danstudios.reelnotes.ui.components.ProcessingOverlay
import com.danstudios.reelnotes.ui.components.rememberLocalizedDialogProviders
import com.danstudios.reelnotes.ui.theme.*
import com.danstudios.reelnotes.ui.util.UrlLauncher
import com.danstudios.reelnotes.ui.viewmodel.ReelNotesViewModel
import com.danstudios.reelnotes.ui.viewmodel.UiErrorMessage

@Composable
fun NotesListScreen(
    viewModel: ReelNotesViewModel,
    onNoteClick: (Long) -> Unit,
    onSettingsClick: () -> Unit
) {
    val context = LocalContext.current
    val notes by viewModel.filteredNotes.collectAsState()
    val allNotes by viewModel.allNotes.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val onlyFavorites by viewModel.onlyFavorites.collectAsState()
    val isProcessing by viewModel.isProcessing.collectAsState()
    val processingStage by viewModel.processingStage.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val showOnboarding by viewModel.showOnboarding.collectAsState()
    val restrictedReelInput by viewModel.restrictedReelInput.collectAsState()
    val isPro by viewModel.isPro.collectAsState()
    val withLocalized = rememberLocalizedDialogProviders()

    var showAddDialog by remember { mutableStateOf(false) }
    var addDialogInitialUrl by remember { mutableStateOf("") }
    var showInstagramLoginDialog by remember { mutableStateOf(false) }
    // Texte du Reel bloque a relancer une fois la connexion Instagram etablie.
    var pendingRetryAfterLogin by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Calculate category counts from all notes
    val totalNotesCount = allNotes.size
    val categoryCounts: Map<NoteCategory?, Int> = remember(allNotes) {
        val map = mutableMapOf<NoteCategory?, Int>()
        for (cat in NoteCategory.entries) {
            map[cat] = allNotes.count { it.category == cat }
        }
        map
    }

    LaunchedEffect(errorMessage) {
        errorMessage?.let { err ->
            val msg = when (err) {
                is UiErrorMessage.Resource -> context.getString(err.resId)
                is UiErrorMessage.Text -> err.value
            }
            if (msg.contains("Paramètres") || msg.contains("Settings")) {
                val res = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = context.getString(R.string.tab_settings),
                    duration = SnackbarDuration.Long
                )
                if (res == SnackbarResult.ActionPerformed) {
                    onSettingsClick()
                }
            } else {
                snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
            }
            viewModel.clearError()
        }
    }

    Scaffold(
        containerColor = DarkBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Sleek Header with Modern Logo
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 28.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }

                // Modern Rounded Search Pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                color = TextPlaceholder,
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = NeonVioletLight,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = stringResource(R.string.btn_close),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceElevated,
                            unfocusedContainerColor = DarkSurfaceElevated,
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = DarkBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            cursorColor = NeonVioletLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Category filter row with counts
                CategoryChipRow(
                    selectedCategory = selectedCategory,
                    onlyFavorites = onlyFavorites,
                    onCategorySelected = { viewModel.setCategory(it) },
                    onToggleFavorites = { viewModel.toggleOnlyFavorites() },
                    categoryCounts = categoryCounts,
                    totalNotesCount = totalNotesCount
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Notes list or modern empty state
                if (notes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp)
                            .padding(bottom = 160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Clean icon circle with refined border
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkBorder, CircleShape)
                            ) {
                                val icon = when {
                                    onlyFavorites -> Icons.Outlined.StarOutline
                                    searchQuery.isNotBlank() -> Icons.Default.Search
                                    else -> Icons.Default.Description
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = NeonVioletLight,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = when {
                                    onlyFavorites -> stringResource(R.string.empty_favorites_title)
                                    searchQuery.isNotBlank() -> stringResource(R.string.empty_search_title)
                                    selectedCategory != null -> stringResource(R.string.empty_category_title)
                                    else -> stringResource(R.string.empty_notes_title)
                                },
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = when {
                                    onlyFavorites -> stringResource(R.string.empty_favorites_subtitle)
                                    searchQuery.isNotBlank() -> stringResource(R.string.empty_search_subtitle)
                                    else -> stringResource(R.string.empty_notes_subtitle)
                                },
                                fontSize = 13.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )

                            if (!onlyFavorites && searchQuery.isBlank() && selectedCategory == null) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        addDialogInitialUrl = ""
                                        showAddDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonViolet,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.empty_notes_cta),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedButton(
                                    onClick = {
                                        addDialogInitialUrl = UrlLauncher.SAMPLE_REEL_URL
                                        showAddDialog = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = NeonVioletLight
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.empty_notes_try_sample),
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 160.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(notes, key = { it.id }) { note ->
                            NoteCard(
                                note = note,
                                onClick = { onNoteClick(note.id) },
                                onToggleFavorite = { viewModel.toggleFavorite(note) }
                            )
                        }
                    }
                }
            }

            // Bottom Layout: SnackbarHost (above FloatingBottomBar) + FloatingBottomBar + Adaptive Banner Ad
            val selectedTab = if (onlyFavorites) BottomBarTab.FAVORITES else BottomBarTab.NOTES
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = DarkSurfaceElevated,
                        contentColor = TextPrimary,
                        actionColor = NeonVioletLight,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                FloatingBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        when (tab) {
                            BottomBarTab.NOTES -> {
                                if (onlyFavorites) viewModel.toggleOnlyFavorites()
                                viewModel.setCategory(null)
                            }
                            BottomBarTab.FAVORITES -> {
                                if (!onlyFavorites) viewModel.toggleOnlyFavorites()
                            }
                            BottomBarTab.SETTINGS -> {
                                onSettingsClick()
                            }
                        }
                    },
                    onAddClick = {
                        addDialogInitialUrl = ""
                        showAddDialog = true
                    },
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                if (AdPlacementPolicy.shouldShowHomeBanner(totalNotesCount, isPro)) {
                    AdaptiveBannerAd()
                }
            }
        }
    }

    if (showAddDialog) {
        AddReelDialog(
            onDismiss = { showAddDialog = false },
            initialUrl = addDialogInitialUrl,
            onSubmit = { url, caption ->
                showAddDialog = false
                viewModel.processSharedUrl(
                    sharedText = url,
                    manualCaption = caption,
                    context = context
                )
            }
        )
    }

    // Reel inaccessible : l'utilisateur choisit entre se connecter a Instagram
    // et fournir lui-meme la legende. Les deux issues sont offertes a parite.
    // L'entree reste memorisee pendant la connexion pour permettre la relance,
    // mais la boite est masquee tant que la WebView de login est affichee.
    restrictedReelInput?.takeIf { !showInstagramLoginDialog }?.let { blockedInput ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestrictedReel() },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.border(1.dp, DarkBorder, RoundedCornerShape(24.dp)),
            title = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.restricted_reel_title),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            },
            text = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.restricted_reel_message),
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                withLocalized {
                    Button(
                        onClick = {
                            pendingRetryAfterLogin = true
                            showInstagramLoginDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.restricted_reel_btn_login))
                    }
                }
            },
            dismissButton = {
                withLocalized {
                    TextButton(
                        onClick = {
                            addDialogInitialUrl = blockedInput
                            viewModel.dismissRestrictedReel()
                            showAddDialog = true
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = NeonVioletLight)
                    ) {
                        Text(stringResource(R.string.restricted_reel_btn_paste))
                    }
                }
            }
        )
    }

    if (showOnboarding) {
        OnboardingDialog(
            onDismiss = { viewModel.dismissOnboarding() },
            onTrySampleReel = {
                viewModel.dismissOnboarding()
                addDialogInitialUrl = UrlLauncher.SAMPLE_REEL_URL
                showAddDialog = true
            },
            onConnectInstagram = {
                viewModel.dismissOnboarding()
                showInstagramLoginDialog = true
            }
        )
    }

    if (showInstagramLoginDialog) {
        InstagramLoginDialog(
            onDismiss = {
                showInstagramLoginDialog = false
                pendingRetryAfterLogin = false
            },
            onLoginSuccess = {
                showInstagramLoginDialog = false
                viewModel.refreshInstagramLoginState()
                if (pendingRetryAfterLogin) {
                    pendingRetryAfterLogin = false
                    viewModel.retryRestrictedReel(context)
                }
            }
        )
    }

    if (isProcessing) {
        ProcessingOverlay(stage = processingStage)
    }
}
