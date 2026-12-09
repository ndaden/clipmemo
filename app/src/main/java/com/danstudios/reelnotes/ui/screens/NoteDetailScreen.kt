package com.danstudios.reelnotes.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.material3.ripple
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.danstudios.reelnotes.ui.theme.*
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
                .background(DarkBackground),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = NeonViolet)
        }
        return
    }

    val currentNote = note!!
    val data = currentNote.structuredData
    val hasThumbnail = !currentNote.thumbnailUrl.isNullOrBlank()
    val scrollState = rememberScrollState()

    // Dynamic portion scaling state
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

    // Dynamic scroll-reactive header opacity (fixes overlapping text over floating buttons)
    val scrollCollapseFraction = remember(scrollState.value, hasThumbnail) {
        if (!hasThumbnail) 1f else (scrollState.value / 320f).coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        // Main scrollable content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
        ) {
            // Hero Thumbnail Section
            if (hasThumbnail) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                ) {
                    AsyncImage(
                        model = currentNote.thumbnailUrl,
                        contentDescription = currentNote.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        DarkBackground.copy(alpha = 0.5f),
                                        DarkBackground
                                    )
                                )
                            )
                    )
                }
            } else {
                Spacer(modifier = Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(modifier = Modifier.height(68.dp))
            }

            // Body Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                // Category, Assigned Collections & Author Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DarkSurfaceElevated)
                                .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stringResource(currentNote.category.labelRes),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }

                        // Collection pill shortcut
                        val assignedCollections = collections.filter { it.id in assignedColIds }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (assignedCollections.isNotEmpty()) NeonViolet.copy(alpha = 0.16f)
                                    else DarkSurface
                                )
                                .border(
                                    1.dp,
                                    if (assignedCollections.isNotEmpty()) NeonViolet.copy(alpha = 0.5f) else DarkBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { showAssignCollections = true }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            val label = if (assignedCollections.isNotEmpty()) {
                                assignedCollections.joinToString(", ") { "${it.emoji} ${it.name}" }
                            } else {
                                "📁 +"
                            }
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (assignedCollections.isNotEmpty()) NeonVioletLight else TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Author Pill
                    if (!currentNote.author.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9999.dp))
                                .background(DarkSurfaceElevated)
                                .border(1.dp, DarkBorder, RoundedCornerShape(9999.dp))
                                .clickable {
                                    UrlLauncher.openInstagramReel(context, currentNote.reelUrl)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = currentNote.author,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonVioletLight
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title
                Text(
                    text = currentNote.title,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    lineHeight = 30.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Primary Action Row: Open on Instagram + Hands-Free Execution Mode (if steps exist)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DarkBorderHover, RoundedCornerShape(14.dp))
                            .clickable {
                                UrlLauncher.openInstagramReel(context, currentNote.reelUrl)
                            },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurfaceElevated)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = NeonVioletLight,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.open_on_instagram),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (data.steps.isNotEmpty()) {
                        val handsFreeLabel = when (currentNote.category) {
                            NoteCategory.RECIPE -> stringResource(R.string.btn_hands_free_recipe)
                            NoteCategory.WORKOUT -> stringResource(R.string.btn_hands_free_workout)
                            else -> stringResource(R.string.btn_hands_free_steps)
                        }
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, NeonViolet, RoundedCornerShape(14.dp))
                                .clickable { showHandsFreeMode = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = NeonViolet.copy(alpha = 0.2f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (currentNote.category == NoteCategory.WORKOUT)
                                        Icons.Default.FitnessCenter
                                    else
                                        Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = NeonVioletLight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = handsFreeLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Personal Notes Card (Displayed prominently if filled, or subtle quick-add CTA)
                if (data.personalNotes.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, EmeraldLight.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable { showEditDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EmeraldSuccess.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.EditNote,
                                        contentDescription = null,
                                        tint = EmeraldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.section_personal_notes),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldLight
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = EmeraldLight,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = data.personalNotes,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Summary Card
                if (currentNote.summary.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(3.dp, 16.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(NeonViolet)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_summary),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonVioletLight
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = currentNote.summary,
                                fontSize = 14.sp,
                                color = TextSecondary,
                                lineHeight = 22.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Recipe Times & Servings Chips
                val hasTimes = data.prepTime != null || data.cookTime != null || data.servings != null
                if (hasTimes) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data.prepTime?.let {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.prep_time_format, it),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldLight
                                )
                            }
                        }
                        data.cookTime?.let {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cook_time_format, it),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RecipeColor
                                )
                            }
                        }
                        if (data.ingredients.isEmpty()) {
                            data.servings?.let { raw ->
                                val template = stringResource(R.string.servings_format, raw)
                                val text = NoteTextFormatter.formatServings(raw, isFrench) { count ->
                                    template.replace(raw, count)
                                }
                                if (text.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(DarkSurfaceElevated)
                                            .border(1.dp, DarkBorder, RoundedCornerShape(10.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = text,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = CyanAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Recipe Ingredients Checklist with Dynamic Portion Scaler & Shopping List Integration
                if (displayedIngredients.isNotEmpty()) {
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
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Places & Spots List (Google Maps 1-Tap)
                if (data.places.isNotEmpty()) {
                    PlacesCardList(
                        places = data.places,
                        onOpenInMaps = { query -> UrlLauncher.openInMaps(context, query) }
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Steps Timeline List with Inline Detected Timers
                if (data.steps.isNotEmpty()) {
                    val stepTitle = when (currentNote.category) {
                        NoteCategory.RECIPE -> stringResource(R.string.step_title_recipe)
                        NoteCategory.WORKOUT -> stringResource(R.string.step_title_workout)
                        else -> stringResource(R.string.step_title_default)
                    }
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
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Tips Card
                if (data.tips.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, RecipeColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = RecipeColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_tips),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RecipeColor
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            for (tip in data.tips) {
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "• ",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RecipeColor
                                    )
                                    Text(
                                        text = tip,
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Key Takeaways Card
                if (data.keyTakeaways.isNotEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.section_takeaways),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            for (point in data.keyTakeaways) {
                                Row(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "• ",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CyanAccent
                                    )
                                    Text(
                                        text = point,
                                        fontSize = 13.sp,
                                        color = TextSecondary,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Quick Add Personal Note + Re-analyze Reel Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (data.personalNotes.isBlank()) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DarkBorderHover),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                        ) {
                            Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_add_personal_note),
                                fontSize = 12.sp,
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
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DarkBorderHover),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonVioletLight)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.btn_reanalyze_reel),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Clickable Tags (jump to filtered search on tap)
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
                                    .background(DarkSurfaceElevated)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onTagClick?.invoke(tag)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "#$tag",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = NeonVioletLight
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Expandable Original Caption
                if (currentNote.rawCaption.isNotBlank()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, DarkBorder, RoundedCornerShape(14.dp))
                            .clickable { showRawCaption = !showRawCaption },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkSurface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.section_original_caption),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextSecondary
                                )
                                Icon(
                                    imageVector = if (showRawCaption) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = showRawCaption) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = DarkBorder)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = currentNote.rawCaption,
                                        fontSize = 12.sp,
                                        color = TextTertiary,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }

                Spacer(modifier = Modifier.navigationBarsPadding().height(96.dp))
            }
        }

        // Scroll-Reactive Solid Header Bar (eliminates text collision under status bar & glass buttons)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (scrollCollapseFraction > 0.65f) {
                        DarkBackground.copy(alpha = 0.96f)
                    } else {
                        Color.Transparent
                    }
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (scrollCollapseFraction <= 0.65f) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    DarkBackground.copy(alpha = 0.72f),
                                    DarkBackground.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        } else {
                            Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassActionButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.btn_back),
                        onClick = onBack
                    )

                    if (scrollCollapseFraction > 0.8f) {
                        Text(
                            text = currentNote.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Edit Note
                        GlassActionButton(
                            icon = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.content_desc_edit),
                            onClick = { showEditDialog = true }
                        )

                        // Favorite
                        GlassActionButton(
                            icon = if (currentNote.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = stringResource(R.string.content_desc_favorite),
                            tint = if (currentNote.isFavorite) GoldStar else TextPrimary,
                            onClick = { viewModel.toggleFavorite(currentNote) }
                        )

                        // Copy Markdown
                        GlassActionButton(
                            icon = Icons.Default.ContentCopy,
                            contentDescription = stringResource(R.string.content_desc_copy),
                            onClick = {
                                clipboardManager.setText(AnnotatedString(currentNote.markdownContent))
                                Toast.makeText(context, context.getString(R.string.toast_note_copied), Toast.LENGTH_SHORT).show()
                            }
                        )

                        // Share
                        GlassActionButton(
                            icon = Icons.Default.Share,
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

                        // Delete
                        GlassActionButton(
                            icon = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.content_desc_delete),
                            tint = ErrorRed,
                            onClick = { showDeleteConfirm = true }
                        )
                    }
                }
            }
            if (scrollCollapseFraction > 0.65f) {
                HorizontalDivider(color = DarkBorder)
            }
        }

        // Bottom Floating Active Timer Bar + Anchored Adaptive Banner Ad
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            if (activeTimerRemainingSec != null && !showHandsFreeMode) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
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

        // Full-Screen Edit Note Overlay (rendered inside root Box so it covers entire screen cleanly)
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

        // Full-Screen Hands-Free Step-by-Step Overlay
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

    // Assign Collections Dialog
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

    // Delete Confirmation Dialog
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = DarkSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.border(1.dp, DarkBorder, RoundedCornerShape(20.dp)),
            title = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.dialog_delete_title),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            },
            text = {
                withLocalized {
                    Text(
                        text = stringResource(R.string.dialog_delete_message),
                        color = TextSecondary,
                        fontSize = 14.sp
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
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(stringResource(R.string.btn_delete), fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            dismissButton = {
                withLocalized {
                    TextButton(
                        onClick = { showDeleteConfirm = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                    ) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                }
            }
        )
    }
}

@Composable
private fun GlassActionButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    tint: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(DarkSurface.copy(alpha = 0.88f))
            .border(1.dp, DarkBorder, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                onClick = onClick
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}
