package com.danstudios.reelnotes.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.ads.AdaptiveBannerAd
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.util.PortionScaler
import com.danstudios.reelnotes.ui.components.ActiveTimerBar
import com.danstudios.reelnotes.ui.components.AssignCollectionsDialog
import com.danstudios.reelnotes.ui.components.EditNoteDialog
import com.danstudios.reelnotes.ui.components.HandsFreeModeDialog
import com.danstudios.reelnotes.ui.components.PlacesCardList
import com.danstudios.reelnotes.ui.components.RecipeChecklist
import com.danstudios.reelnotes.ui.components.StepList
import com.danstudios.reelnotes.ui.components.rememberLocalizedDialogProviders
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.theme.visualStyle
import com.danstudios.reelnotes.ui.util.NoteTextFormatter
import com.danstudios.reelnotes.ui.util.UrlLauncher
import com.danstudios.reelnotes.ui.viewmodel.ReelNotesViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteDetailScreen(
    noteId: Long,
    viewModel: ReelNotesViewModel,
    onBack: () -> Unit,
    onTagClick: ((String) -> Unit)? = null,
    onOpenShoppingList: (() -> Unit)? = null
) {
    val colors = ClipMemoTheme.colors
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val note by viewModel.getNoteById(noteId).collectAsState(initial = null)
    val isPro by viewModel.isPro.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val assignedColIdsList by viewModel.getCollectionIdsForNote(noteId).collectAsState(initial = emptyList())
    val assignedColIds = remember(assignedColIdsList) { assignedColIdsList.toSet() }

    val isFrench = LocalConfiguration.current.locales[0].language.startsWith("fr", ignoreCase = true)
    val withLocalized = rememberLocalizedDialogProviders()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRawCaption by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showHandsFreeMode by remember { mutableStateOf(false) }
    var showAssignCollections by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Active Step Timer state
    var activeTimerRemainingSec by remember { mutableStateOf<Int?>(null) }
    var isTimerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(activeTimerRemainingSec, isTimerRunning) {
        val rem = activeTimerRemainingSec
        if (rem != null && isTimerRunning && rem > 0) {
            delay(1000L)
            val next = (activeTimerRemainingSec ?: 0) - 1
            activeTimerRemainingSec = next
            if (next <= 0) {
                isTimerRunning = false
                try {
                    val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 600)
                } catch (_: Exception) {
                    // Ignore audio hardware limitations on headless CI
                }
            }
        }
    }

    BackHandler {
        when {
            showHandsFreeMode -> showHandsFreeMode = false
            showEditDialog -> showEditDialog = false
            showAssignCollections -> showAssignCollections = false
            showDeleteConfirm -> showDeleteConfirm = false
            else -> onBack()
        }
    }

    if (note == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colors.primary)
        }
        return
    }

    val currentNote = note!!
    val data = currentNote.structuredData
    val hasThumbnail = !currentNote.thumbnailUrl.isNullOrBlank()
    val scrollState = rememberScrollState()
    val categoryStyle = currentNote.category.visualStyle()

    val baseServings = remember(data.servings) {
        PortionScaler.parseBaseServings(data.servings)
    }
    var currentServings by remember(currentNote.id, baseServings) {
        mutableIntStateOf(baseServings)
    }
    val displayedIngredients = remember(data.ingredients, baseServings, currentServings, isFrench) {
        PortionScaler.scaleIngredients(
            ingredients = data.ingredients,
            baseServings = baseServings,
            targetServings = currentServings,
            useComma = isFrench
        )
    }

    val scrollCollapseFraction = remember(scrollState.value, hasThumbnail) {
        if (!hasThumbnail) 1f else (scrollState.value / 260f).coerceIn(0f, 1f)
    }
    val showCollapsedTitle = remember(scrollState.value, hasThumbnail, scrollCollapseFraction) {
        if (hasThumbnail) scrollCollapseFraction > 0.75f else scrollState.value > 140
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Scrollable Editorial Article Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hasThumbnail) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(244.dp)
                ) {
                    AsyncImage(
                        model = currentNote.thumbnailUrl,
                        contentDescription = currentNote.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top scrim for floating back/action bar readability
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.50f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // Subtle bottom transition into background canvas
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        colors.background
                                    )
                                )
                            )
                    )
                }
            } else {
                Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(modifier = Modifier.height(72.dp))
            }

            // Constrained Editorial Reading Column (max 680dp for tablets & landscape)
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                // Category Badge + Collections Pill + Author Pill
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category Pill with Vector Icon
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(categoryStyle.containerColor)
                            .border(1.dp, categoryStyle.borderColor, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = categoryStyle.icon,
                            contentDescription = null,
                            tint = categoryStyle.contentColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(currentNote.category.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = categoryStyle.contentColor
                        )
                    }

                    // Collection Assignment Pill (Vector Folder Icon — no structural emoji!)
                    val assignedCollections = collections.filter { it.id in assignedColIds }
                    val hasAssigned = assignedCollections.isNotEmpty()
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasAssigned) colors.primarySoft else colors.surface)
                            .border(
                                1.dp,
                                if (hasAssigned) colors.primaryBorder else colors.border,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(
                                role = Role.Button,
                                onClick = { showAssignCollections = true }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (hasAssigned) Icons.Outlined.Folder else Icons.Outlined.CreateNewFolder,
                            contentDescription = null,
                            tint = if (hasAssigned) colors.primaryText else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (hasAssigned) {
                                assignedCollections.joinToString(", ") { it.name }
                            } else {
                                stringResource(R.string.collections_label)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (hasAssigned) colors.primaryText else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Creator Handle Pill
                    if (!currentNote.author.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                                .clickable(
                                    role = Role.Button,
                                    onClick = { UrlLauncher.openInstagramReel(context, currentNote.reelUrl) }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentNote.author,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Editorial Headline
                Text(
                    text = currentNote.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )

                // Prep / Cook / Servings Metadata Chips with Vector Icons
                val hasTimes = data.prepTime != null || data.cookTime != null || (data.servings != null && data.ingredients.isEmpty())
                if (hasTimes) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data.prepTime?.let {
                            DetailMetaChip(
                                icon = Icons.Outlined.Schedule,
                                text = stringResource(R.string.prep_time_format, it),
                                textColor = colors.successText,
                                bgColor = colors.successSoft,
                                borderColor = colors.successBorder
                            )
                        }
                        data.cookTime?.let {
                            DetailMetaChip(
                                icon = Icons.Outlined.LocalFireDepartment,
                                text = stringResource(R.string.cook_time_format, it),
                                textColor = colors.warningText,
                                bgColor = colors.warningSoft,
                                borderColor = colors.warningBorder
                            )
                        }
                        if (data.ingredients.isEmpty()) {
                            data.servings?.let { raw ->
                                val template = stringResource(R.string.servings_format, raw)
                                val text = NoteTextFormatter.formatServings(raw, isFrench) { count ->
                                    template.replace(raw, count)
                                }
                                if (text.isNotBlank()) {
                                    DetailMetaChip(
                                        icon = Icons.Outlined.Group,
                                        text = text,
                                        textColor = colors.accentText,
                                        bgColor = colors.accentSoft,
                                        borderColor = colors.accentBorder
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Primary & Secondary Action Buttons (>= 48dp touch height, crisp contrast)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { UrlLauncher.openInstagramReel(context, currentNote.reelUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surface,
                            contentColor = colors.textPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            tint = colors.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.open_on_instagram),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (data.steps.isNotEmpty()) {
                        val handsFreeLabel = when (currentNote.category) {
                            NoteCategory.RECIPE -> stringResource(R.string.btn_hands_free_recipe)
                            NoteCategory.WORKOUT -> stringResource(R.string.btn_hands_free_workout)
                            else -> stringResource(R.string.btn_hands_free_steps)
                        }
                        Button(
                            onClick = { showHandsFreeMode = true },
                            modifier = Modifier
                                .weight(1.1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (currentNote.category == NoteCategory.WORKOUT)
                                    Icons.Outlined.FitnessCenter
                                else
                                    Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = handsFreeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Personal Notes Callout Card
                if (data.personalNotes.isNotBlank()) {
                    Card(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.successSoft),
                        border = BorderStroke(1.dp, colors.successBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.EditNote,
                                        contentDescription = null,
                                        tint = colors.successText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.section_personal_notes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.successText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                    tint = colors.successText,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = data.personalNotes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Editorial Summary Card
                if (currentNote.summary.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.border),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = if (colors.isDark) 0.dp else 1.dp
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(3.dp, 16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(colors.primary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_summary),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.primaryText
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentNote.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Recipe Content Tabs: Ingredients first, then Preparation Steps
                val hasIngredients = displayedIngredients.isNotEmpty()
                val hasSteps = data.steps.isNotEmpty()
                val stepTitle = when (currentNote.category) {
                    NoteCategory.RECIPE -> stringResource(R.string.step_title_recipe)
                    NoteCategory.WORKOUT -> stringResource(R.string.step_title_workout)
                    else -> stringResource(R.string.step_title_default)
                }

                if (hasIngredients && hasSteps) {
                    var selectedDetailTab by rememberSaveable(currentNote.id) { mutableIntStateOf(0) }

                    // Warm Bistro Segmented Tab Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            Triple(0, stringResource(R.string.section_ingredients), displayedIngredients.size),
                            Triple(1, stepTitle, data.steps.size)
                        )
                        tabs.forEach { (tabIndex, label, count) ->
                            val isSelected = selectedDetailTab == tabIndex
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colors.primary else Color.Transparent)
                                    .clickable { selectedDetailTab = tabIndex }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.onPrimary else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) colors.onPrimary.copy(alpha = 0.18f)
                                                else colors.surfaceElevated
                                            )
                                            .padding(horizontal = 7.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) colors.onPrimary else colors.textTertiary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    androidx.compose.animation.AnimatedContent(
                        targetState = selectedDetailTab,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (androidx.compose.animation.slideInHorizontally(
                                animationSpec = tween(220),
                                initialOffsetX = { if (forward) it / 4 else -it / 4 }
                            ) + androidx.compose.animation.fadeIn(tween(180))).togetherWith(
                                androidx.compose.animation.slideOutHorizontally(
                                    animationSpec = tween(180),
                                    targetOffsetX = { if (forward) -it / 4 else it / 4 }
                                ) + androidx.compose.animation.fadeOut(tween(150))
                            )
                        },
                        label = "detailTabContent"
                    ) { tab ->
                        if (tab == 0) {
                            RecipeChecklist(
                                ingredients = displayedIngredients,
                                baseServings = baseServings,
                                currentServings = currentServings,
                                onServingsChange = { newServings -> currentServings = newServings },
                                onToggleIngredient = { index, isChecked ->
                                    viewModel.updateIngredientChecked(currentNote, index, isChecked)
                                },
                                onAddToShoppingList = {
                                    val unchecked = displayedIngredients.filter { !it.isChecked }
                                    if (unchecked.isEmpty()) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.toast_all_ingredients_checked),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        viewModel.addIngredientsToShoppingList(
                                            ingredients = unchecked,
                                            sourceNoteId = currentNote.id,
                                            sourceNoteTitle = currentNote.title
                                        ) { addedCount ->
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.toast_added_to_shopping_list, addedCount),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            onOpenShoppingList?.invoke()
                                        }
                                    }
                                }
                            )
                        } else {
                            StepList(
                                title = stepTitle,
                                steps = data.steps,
                                onToggleStep = { stepNumber, isDone ->
                                    viewModel.updateStepDone(currentNote, stepNumber, isDone)
                                },
                                onStartTimer = { totalSeconds, _ ->
                                    activeTimerRemainingSec = totalSeconds
                                    isTimerRunning = true
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    if (hasIngredients) {
                        RecipeChecklist(
                            ingredients = displayedIngredients,
                            baseServings = baseServings,
                            currentServings = currentServings,
                            onServingsChange = { newServings -> currentServings = newServings },
                            onToggleIngredient = { index, isChecked ->
                                viewModel.updateIngredientChecked(currentNote, index, isChecked)
                            },
                            onAddToShoppingList = {
                                val unchecked = displayedIngredients.filter { !it.isChecked }
                                if (unchecked.isEmpty()) {
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.toast_all_ingredients_checked),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    viewModel.addIngredientsToShoppingList(
                                        ingredients = unchecked,
                                        sourceNoteId = currentNote.id,
                                        sourceNoteTitle = currentNote.title
                                    ) { addedCount ->
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.toast_added_to_shopping_list, addedCount),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        onOpenShoppingList?.invoke()
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    if (hasSteps) {
                        StepList(
                            title = stepTitle,
                            steps = data.steps,
                            onToggleStep = { stepNumber, isDone ->
                                viewModel.updateStepDone(currentNote, stepNumber, isDone)
                            },
                            onStartTimer = { totalSeconds, _ ->
                                activeTimerRemainingSec = totalSeconds
                                isTimerRunning = true
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Places & Spots List (Google Maps 1-Tap)
                if (data.places.isNotEmpty()) {
                    PlacesCardList(
                        places = data.places,
                        onOpenInMaps = { query -> UrlLauncher.openInMaps(context, query) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Tips Callout Card
                if (data.tips.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.warningSoft),
                        border = BorderStroke(1.dp, colors.warningBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = colors.warningText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_tips),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.warningText
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            for (tip in data.tips) {
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•  ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.warningText
                                    )
                                    Text(
                                        text = tip,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Key Takeaways Card
                if (data.keyTakeaways.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.accentSoft),
                        border = BorderStroke(1.dp, colors.accentBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_takeaways),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.accentText
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            for (point in data.keyTakeaways) {
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•  ",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accentText
                                    )
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Secondary Actions Row: Quick Add Personal Note + Re-analyze Reel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (data.personalNotes.isBlank()) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.borderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.surface,
                                contentColor = colors.textSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_add_personal_note),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.processSharedUrl(
                                sharedText = currentNote.reelUrl,
                                context = context,
                                forceReanalyzeNoteId = currentNote.id
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.primaryBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = colors.surface,
                            contentColor = colors.primaryText
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_reanalyze_reel),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Clickable Tags
                if (currentNote.tags.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        currentNote.tags.forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.surfaceElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { onTagClick?.invoke(tag) }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primaryText
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Collapsible Original Caption
                if (currentNote.rawCaption.isNotBlank()) {
                    Card(
                        onClick = { showRawCaption = !showRawCaption },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.section_original_caption),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textSecondary
                                )
                                Icon(
                                    imageVector = if (showRawCaption) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = showRawCaption) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = colors.border)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = currentNote.rawCaption,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textTertiary
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                Spacer(modifier = Modifier.navigationBarsPadding().height(104.dp))
            }
        }

        // Scroll-Reactive Top Bar (Uncrowded 48dp Touch Targets + Clean Overflow Menu)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (scrollCollapseFraction > 0.65f) {
                        colors.background
                    } else {
                        Color.Transparent
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DetailTopIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.btn_back),
                    onClick = onBack
                )

                if (showCollapsedTitle) {
                    Text(
                        text = currentNote.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailTopIconButton(
                        icon = if (currentNote.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.content_desc_favorite),
                        tint = if (currentNote.isFavorite) colors.star else colors.textPrimary,
                        onClick = { viewModel.toggleFavorite(currentNote) }
                    )

                    DetailTopIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.content_desc_edit),
                        onClick = { showEditDialog = true }
                    )

                    DetailTopIconButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = stringResource(R.string.content_desc_share),
                        onClick = {
                            UrlLauncher.shareText(
                                context = context,
                                title = currentNote.title,
                                text = currentNote.markdownContent,
                                chooserTitle = context.getString(R.string.share_note_title)
                            )
                        }
                    )

                    Box {
                        DetailTopIconButton(
                            icon = Icons.Default.MoreVert,
                            contentDescription = stringResource(R.string.content_desc_more_actions),
                            onClick = { showOverflowMenu = true }
                        )

                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = colors.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.content_desc_copy),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        tint = colors.textSecondary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    clipboardManager.setText(AnnotatedString(currentNote.markdownContent))
                                    Toast.makeText(context, context.getString(R.string.toast_note_copied), Toast.LENGTH_SHORT).show()
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.btn_manage_collections),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.CreateNewFolder,
                                        contentDescription = null,
                                        tint = colors.textSecondary
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showAssignCollections = true
                                }
                            )

                            HorizontalDivider(color = colors.border)

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.btn_delete),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.dangerText
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = null,
                                        tint = colors.dangerText
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            }
            if (scrollCollapseFraction > 0.65f) {
                HorizontalDivider(color = colors.border)
            }
        }

        // Bottom Floating Active Timer Bar + Anchored Adaptive Banner Ad
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (activeTimerRemainingSec != null && !showHandsFreeMode) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    ActiveTimerBar(
                        remainingSeconds = activeTimerRemainingSec ?: 0,
                        isRunning = isTimerRunning,
                        onTogglePause = { isTimerRunning = !isTimerRunning },
                        onAddOneMin = {
                            activeTimerRemainingSec = (activeTimerRemainingSec ?: 0) + 60
                            isTimerRunning = true
                        },
                        onStop = {
                            activeTimerRemainingSec = null
                            isTimerRunning = false
                        }
                    )
                }
            }
            AdaptiveBannerAd(isPro = isPro)
        }

        if (showEditDialog) {
            EditNoteDialog(
                note = currentNote,
                onDismiss = { showEditDialog = false },
                onSave = { newTitle, newCat, newServings, newPrep, newCook, newIngs, newSteps, newNotes ->
                    showEditDialog = false
                    viewModel.saveEditedNote(
                        originalNote = currentNote,
                        newTitle = newTitle,
                        newCategory = newCat,
                        newServings = newServings,
                        newPrepTime = newPrep,
                        newCookTime = newCook,
                        newIngredients = newIngs,
                        newSteps = newSteps,
                        newPersonalNotes = newNotes
                    )
                    Toast.makeText(context, context.getString(R.string.toast_note_updated), Toast.LENGTH_SHORT).show()
                }
            )
        }

        if (showHandsFreeMode) {
            HandsFreeModeDialog(
                title = currentNote.title,
                steps = data.steps,
                ingredients = displayedIngredients,
                activeTimerRemainingSec = activeTimerRemainingSec,
                isTimerRunning = isTimerRunning,
                onStartTimer = { secs, _ ->
                    activeTimerRemainingSec = secs
                    isTimerRunning = true
                },
                onToggleTimerPause = { isTimerRunning = !isTimerRunning },
                onAddOneMinute = {
                    activeTimerRemainingSec = (activeTimerRemainingSec ?: 0) + 60
                    isTimerRunning = true
                },
                onStopTimer = {
                    activeTimerRemainingSec = null
                    isTimerRunning = false
                },
                onToggleStepDone = { stepNum, isDone ->
                    viewModel.updateStepDone(currentNote, stepNum, isDone)
                },
                onDismiss = { showHandsFreeMode = false }
            )
        }
    }

    if (showAssignCollections) {
        AssignCollectionsDialog(
            collections = collections,
            assignedCollectionIds = assignedColIds,
            onToggleCollection = { colId, assign ->
                viewModel.setNoteInCollection(currentNote.id, colId, assign)
            },
            onCreateNewAndAssign = { name, emoji ->
                viewModel.createCollection(name = name, emoji = emoji, assignNoteId = currentNote.id)
            },
            onDeleteCollection = { colId ->
                viewModel.deleteCollection(colId)
            },
            onDismiss = { showAssignCollections = false }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(22.dp)),
            title = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.dialog_delete_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.dialog_delete_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            },
            confirmButton = {
                withLocalized {
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.deleteNote(currentNote.id)
                            onBack()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.danger,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.btn_delete), fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                withLocalized {
                    TextButton(
                        onClick = { showDeleteConfirm = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)
                    ) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun DetailMetaChip(
    icon: ImageVector,
    text: String,
    textColor: Color,
    bgColor: Color,
    borderColor: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun DetailTopIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = ClipMemoTheme.colors.textPrimary,
    modifier: Modifier = Modifier
) {
    val colors = ClipMemoTheme.colors
    // Full 48x48dp Android touch target surrounding a 38dp frosted circular surface
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, radius = 22.dp),
                onClick = onClick
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.surface.copy(alpha = 0.92f))
                .border(1.dp, colors.border, CircleShape)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
