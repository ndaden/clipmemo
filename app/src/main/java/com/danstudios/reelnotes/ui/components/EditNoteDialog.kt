package com.danstudios.reelnotes.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.theme.visualStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditNoteDialog(
    note: ReelNote,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: NoteCategory,
        servings: String?,
        prepTime: String?,
        cookTime: String?,
        ingredients: List<IngredientItem>,
        steps: List<StepItem>,
        personalNotes: String
    ) -> Unit
) {
    val colors = ClipMemoTheme.colors
    val withLocalized = rememberLocalizedDialogProviders()

    var title by remember(note.id) { mutableStateOf(note.title) }
    var category by remember(note.id) { mutableStateOf(note.category) }
    var servings by remember(note.id) { mutableStateOf(note.structuredData.servings.orEmpty()) }
    var prepTime by remember(note.id) { mutableStateOf(note.structuredData.prepTime.orEmpty()) }
    var cookTime by remember(note.id) { mutableStateOf(note.structuredData.cookTime.orEmpty()) }
    var personalNotes by remember(note.id) { mutableStateOf(note.structuredData.personalNotes) }

    val ingredients = remember(note.id) {
        mutableStateListOf<IngredientItem>().apply {
            addAll(note.structuredData.ingredients)
        }
    }
    val steps = remember(note.id) {
        mutableStateListOf<StepItem>().apply {
            addAll(note.structuredData.steps)
        }
    }

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(10f)
            .imePadding(),
        color = colors.background
    ) {
        withLocalized {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.btn_cancel),
                            tint = colors.textSecondary
                        )
                    }

                    Text(
                        text = stringResource(R.string.edit_note_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )

                    Button(
                        onClick = {
                            onSave(
                                title,
                                category,
                                servings,
                                prepTime,
                                cookTime,
                                ingredients.toList(),
                                steps.toList(),
                                personalNotes
                            )
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.btn_save),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = colors.border)

                // Scrollable Form Body (constrained to 680dp for tablets)
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Personal Notes
                    Column {
                        Text(
                            text = stringResource(R.string.edit_field_personal_notes),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = personalNotes,
                            onValueChange = { personalNotes = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.edit_personal_notes_placeholder),
                                    color = colors.textPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            minLines = 2,
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(14.dp),
                            colors = editTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Title
                    Column {
                        Text(
                            text = stringResource(R.string.edit_field_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(14.dp),
                            colors = editTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Category Selector (Vector icons instead of structural emojis)
                    Column {
                        Text(
                            text = stringResource(R.string.edit_field_category),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoteCategory.activeCategories.forEach { cat ->
                                val selected = category == cat
                                val style = cat.visualStyle()
                                Row(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) style.containerColor else colors.surface)
                                        .border(
                                            1.dp,
                                            if (selected) style.borderColor else colors.border,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable(
                                            role = Role.RadioButton,
                                            onClick = { category = cat }
                                        )
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = style.icon,
                                        contentDescription = null,
                                        tint = if (selected) style.contentColor else colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(cat.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) style.contentColor else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Prep, Cook, Servings Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = prepTime,
                            onValueChange = { prepTime = it },
                            label = { Text(stringResource(R.string.edit_field_prep_time), style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            colors = editTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cookTime,
                            onValueChange = { cookTime = it },
                            label = { Text(stringResource(R.string.edit_field_cook_time), style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            colors = editTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = servings,
                            onValueChange = { servings = it },
                            label = { Text(stringResource(R.string.edit_field_servings), style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            colors = editTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Ingredients Editor
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.section_ingredients),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        ingredients.forEachIndexed { idx, ing ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = ing.amount.orEmpty(),
                                    onValueChange = { ingredients[idx] = ing.copy(amount = it) },
                                    placeholder = { Text(stringResource(R.string.edit_ing_qty_hint), style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = editTextFieldColors(),
                                    modifier = Modifier.width(68.dp)
                                )
                                OutlinedTextField(
                                    value = ing.unit.orEmpty(),
                                    onValueChange = { ingredients[idx] = ing.copy(unit = it) },
                                    placeholder = { Text(stringResource(R.string.edit_ing_unit_hint), style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = editTextFieldColors(),
                                    modifier = Modifier.width(86.dp)
                                )
                                OutlinedTextField(
                                    value = ing.name,
                                    onValueChange = { ingredients[idx] = ing.copy(name = it) },
                                    placeholder = { Text(stringResource(R.string.edit_ing_name_hint), style = MaterialTheme.typography.bodySmall) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = editTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { ingredients.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.content_desc_delete),
                                        tint = colors.dangerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { ingredients.add(IngredientItem(name = "", amount = "", unit = "")) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.accentBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.accentSoft,
                                contentColor = colors.accentText
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.edit_add_ingredient),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Steps Editor
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.step_title_default),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        steps.forEachIndexed { idx, step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.primaryText
                                )
                                OutlinedTextField(
                                    value = step.instruction,
                                    onValueChange = { steps[idx] = step.copy(instruction = it) },
                                    placeholder = { Text(stringResource(R.string.edit_step_hint), style = MaterialTheme.typography.bodySmall) },
                                    maxLines = 4,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = editTextFieldColors(),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { steps.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = stringResource(R.string.content_desc_delete),
                                        tint = colors.dangerText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                steps.add(StepItem(stepNumber = steps.size + 1, instruction = ""))
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.primaryBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = colors.primarySoft,
                                contentColor = colors.primaryText
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.edit_add_step),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun editTextFieldColors(): TextFieldColors {
    val colors = ClipMemoTheme.colors
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        focusedLabelColor = colors.primaryText,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.primary
    )
}
