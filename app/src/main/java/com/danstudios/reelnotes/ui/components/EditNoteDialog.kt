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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.domain.model.StepItem
import com.danstudios.reelnotes.ui.theme.*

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
        color = DarkBackground
    ) {
        withLocalized {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.btn_cancel),
                                tint = TextSecondary
                            )
                        }

                        Text(
                            text = stringResource(R.string.edit_note_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonViolet,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.btn_save),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    HorizontalDivider(color = DarkBorder)

                    // Scrollable Form Body
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Personal Notes (Top highlighted field for quick personal memos)
                        Column {
                            Text(
                                text = stringResource(R.string.edit_field_personal_notes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = NeonVioletLight
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = personalNotes,
                                onValueChange = { personalNotes = it },
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.edit_personal_notes_placeholder),
                                        color = TextPlaceholder,
                                        fontSize = 13.sp
                                    )
                                },
                                minLines = 2,
                                maxLines = 5,
                                shape = RoundedCornerShape(12.dp),
                                colors = editTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Title
                        Column {
                            Text(
                                text = stringResource(R.string.edit_field_title),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = editTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Category Selector
                        Column {
                            Text(
                                text = stringResource(R.string.edit_field_category),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NoteCategory.entries.forEach { cat ->
                                    val selected = category == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) NeonViolet.copy(alpha = 0.25f) else DarkSurface)
                                            .border(
                                                1.dp,
                                                if (selected) NeonViolet else DarkBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { category = cat }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${cat.iconEmoji} ${stringResource(cat.labelRes)}",
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) TextPrimary else TextSecondary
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
                                label = { Text(stringResource(R.string.edit_field_prep_time), fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = editTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = cookTime,
                                onValueChange = { cookTime = it },
                                label = { Text(stringResource(R.string.edit_field_cook_time), fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = editTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = servings,
                                onValueChange = { servings = it },
                                label = { Text(stringResource(R.string.edit_field_servings), fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = editTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Ingredients Editor
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.section_ingredients),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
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
                                        placeholder = { Text(stringResource(R.string.edit_ing_qty_hint), fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = editTextFieldColors(),
                                        modifier = Modifier.width(68.dp)
                                    )
                                    OutlinedTextField(
                                        value = ing.unit.orEmpty(),
                                        onValueChange = { ingredients[idx] = ing.copy(unit = it) },
                                        placeholder = { Text(stringResource(R.string.edit_ing_unit_hint), fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = editTextFieldColors(),
                                        modifier = Modifier.width(86.dp)
                                    )
                                    OutlinedTextField(
                                        value = ing.name,
                                        onValueChange = { ingredients[idx] = ing.copy(name = it) },
                                        placeholder = { Text(stringResource(R.string.edit_ing_name_hint), fontSize = 12.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = editTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { ingredients.removeAt(idx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = ErrorRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { ingredients.add(IngredientItem(name = "", amount = "", unit = "")) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DarkBorderHover),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
                            ) {
                                Text(stringResource(R.string.edit_add_ingredient), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // Steps Editor
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.step_title_default),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            steps.forEachIndexed { idx, step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}.",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NeonVioletLight
                                    )
                                    OutlinedTextField(
                                        value = step.instruction,
                                        onValueChange = { steps[idx] = step.copy(instruction = it) },
                                        placeholder = { Text(stringResource(R.string.edit_step_hint), fontSize = 12.sp) },
                                        maxLines = 4,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = editTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { steps.removeAt(idx) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = ErrorRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    steps.add(StepItem(stepNumber = steps.size + 1, instruction = ""))
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, DarkBorderHover),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonVioletLight)
                            ) {
                                Text(stringResource(R.string.edit_add_step), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
}

@Composable
private fun editTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = NeonViolet,
    unfocusedBorderColor = DarkBorder,
    focusedContainerColor = DarkSurfaceElevated,
    unfocusedContainerColor = DarkSurfaceElevated,
    focusedLabelColor = NeonVioletLight,
    unfocusedLabelColor = TextSecondary
)
