package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.NoteCollection
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme

private val COLLECTION_EMOJIS = listOf("📁", "🍝", "💪", "✈️", "⚡", "🍰", "🛒", "❤️")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCollectionDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String) -> Unit
) {
    val colors = ClipMemoTheme.colors
    val withLocalized = rememberLocalizedDialogProviders()
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("📁") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(24.dp)),
        title = {
            withLocalized {
                Text(
                    text = stringResource(R.string.dialog_new_collection_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }
        },
        text = {
            withLocalized {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLLECTION_EMOJIS.forEach { emoji ->
                            val isSelected = selectedEmoji == emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colors.primarySoft else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.primaryBorder else colors.border,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(
                                        role = Role.RadioButton,
                                        onClick = { selectedEmoji = emoji }
                                    )
                            ) {
                                if (emoji == "📁") {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = if (isSelected) colors.primaryText else colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(text = emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.dialog_new_collection_placeholder),
                                color = colors.textPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedContainerColor = colors.background,
                            unfocusedContainerColor = colors.background,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            withLocalized {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onCreate(name.trim(), selectedEmoji)
                        }
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.btn_create), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            withLocalized {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.btn_cancel), color = colors.textSecondary)
                }
            }
        }
    )
}

@Composable
fun AssignCollectionsDialog(
    collections: List<NoteCollection>,
    assignedCollectionIds: Set<Long>,
    onToggleCollection: (Long, Boolean) -> Unit,
    onCreateNewAndAssign: (name: String, emoji: String) -> Unit,
    onDeleteCollection: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ClipMemoTheme.colors
    val withLocalized = rememberLocalizedDialogProviders()
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(24.dp)),
        title = {
            withLocalized {
                Text(
                    text = stringResource(R.string.dialog_assign_collections_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
            }
        },
        text = {
            withLocalized {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (collections.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_no_collections_yet),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    } else {
                        collections.forEach { col ->
                            val isAssigned = col.id in assignedCollectionIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isAssigned) colors.primarySoft else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isAssigned) colors.primaryBorder else colors.border,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable(
                                        role = Role.Checkbox,
                                        onClick = { onToggleCollection(col.id, !isAssigned) }
                                    )
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (col.emoji == "📁" || col.emoji.isBlank()) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = if (isAssigned) colors.primaryText else colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Text(text = col.emoji, fontSize = 16.sp)
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAssigned) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = colors.primaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteCollection(col.id) },
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = stringResource(R.string.content_desc_delete),
                                            tint = colors.textTertiary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quick inline create collection input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.dialog_new_collection_placeholder),
                                    color = colors.textPlaceholder,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.background,
                                unfocusedContainerColor = colors.background,
                                cursorColor = colors.primary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        val canCreate = newName.isNotBlank()
                        IconButton(
                            onClick = {
                                if (canCreate) {
                                    onCreateNewAndAssign(newName.trim(), "📁")
                                    newName = ""
                                }
                            },
                            enabled = canCreate,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (canCreate) colors.primary else colors.surfaceElevated)
                                .border(1.dp, if (canCreate) colors.primary else colors.border, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.btn_create),
                                tint = if (canCreate) colors.onPrimary else colors.textPlaceholder
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            withLocalized {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.btn_close),
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    )
}
