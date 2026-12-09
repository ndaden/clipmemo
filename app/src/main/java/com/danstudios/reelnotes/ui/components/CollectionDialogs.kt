package com.danstudios.reelnotes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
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
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.NoteCollection
import com.danstudios.reelnotes.ui.theme.*

private val COLLECTION_EMOJIS = listOf("📁", "🍝", "💪", "✈️", "⚡", "🍰", "🛒", "❤️")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateCollectionDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String) -> Unit
) {
    val withLocalized = rememberLocalizedDialogProviders()
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("📁") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.border(1.dp, DarkBorder, RoundedCornerShape(22.dp)),
        title = {
            withLocalized {
                Text(
                    text = stringResource(R.string.dialog_new_collection_title),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        },
        text = {
            withLocalized {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        COLLECTION_EMOJIS.forEach { emoji ->
                            val isSelected = selectedEmoji == emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) NeonViolet.copy(alpha = 0.25f) else DarkSurfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isSelected) NeonViolet else DarkBorder,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedEmoji = emoji }
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.dialog_new_collection_placeholder),
                                color = TextPlaceholder,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = NeonViolet,
                            unfocusedBorderColor = DarkBorder,
                            focusedContainerColor = DarkSurfaceElevated,
                            unfocusedContainerColor = DarkSurfaceElevated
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
                    colors = ButtonDefaults.buttonColors(containerColor = NeonViolet),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.btn_create), fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        },
        dismissButton = {
            withLocalized {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_cancel), color = TextSecondary)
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
    val withLocalized = rememberLocalizedDialogProviders()
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkSurface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.border(1.dp, DarkBorder, RoundedCornerShape(22.dp)),
        title = {
            withLocalized {
                Text(
                    text = stringResource(R.string.dialog_assign_collections_title),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        },
        text = {
            withLocalized {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (collections.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dialog_no_collections_yet),
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    } else {
                        collections.forEach { col ->
                            val isAssigned = col.id in assignedCollectionIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isAssigned) NeonViolet.copy(alpha = 0.14f) else DarkSurfaceElevated)
                                    .border(
                                        1.dp,
                                        if (isAssigned) NeonViolet else DarkBorder,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onToggleCollection(col.id, !isAssigned) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(text = col.emoji, fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = col.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isAssigned) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = NeonVioletLight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteCollection(col.id) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = TextTertiary,
                                            modifier = Modifier.size(15.dp)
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
                                    color = TextPlaceholder,
                                    fontSize = 12.sp
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = NeonViolet,
                                unfocusedBorderColor = DarkBorder,
                                focusedContainerColor = DarkSurfaceElevated,
                                unfocusedContainerColor = DarkSurfaceElevated
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (newName.isNotBlank()) {
                                    onCreateNewAndAssign(newName.trim(), "📁")
                                    newName = ""
                                }
                            },
                            enabled = newName.isNotBlank(),
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (newName.isNotBlank()) NeonViolet else DarkSurfaceElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.btn_create),
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            withLocalized {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.btn_close), color = NeonVioletLight, fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}
