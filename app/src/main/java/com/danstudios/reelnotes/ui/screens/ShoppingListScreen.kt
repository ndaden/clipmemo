package com.danstudios.reelnotes.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.danstudios.reelnotes.R
import com.danstudios.reelnotes.domain.model.ShoppingItem
import com.danstudios.reelnotes.ui.theme.ClipMemoTheme
import com.danstudios.reelnotes.ui.util.UrlLauncher
import com.danstudios.reelnotes.ui.viewmodel.ReelNotesViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingListScreen(
    viewModel: ReelNotesViewModel,
    onBack: () -> Unit,
    onOpenNote: (Long) -> Unit
) {
    val colors = ClipMemoTheme.colors
    val context = LocalContext.current
    val items by viewModel.shoppingItems.collectAsState()
    var newItemName by remember { mutableStateOf("") }

    val uncheckedCount = items.count { !it.isChecked }
    val checkedCount = items.count { it.isChecked }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.shopping_list_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        if (items.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.shopping_items_remaining, uncheckedCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accentText
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = colors.textPrimary
                        )
                    }
                },
                actions = {
                    if (items.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val text = buildShoppingShareText(
                                    title = context.getString(R.string.shopping_list_title),
                                    items = items
                                )
                                UrlLauncher.shareText(
                                    context = context,
                                    title = context.getString(R.string.shopping_list_title),
                                    text = text,
                                    chooserTitle = context.getString(R.string.shopping_share_list)
                                )
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.shopping_share_list),
                                tint = colors.textPrimary
                            )
                        }
                    }
                    if (checkedCount > 0) {
                        TextButton(
                            onClick = { viewModel.clearCheckedShoppingItems() },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = colors.dangerText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.shopping_clear_checked),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.dangerText
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.background)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                // Quick Manual Item Input Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newItemName,
                        onValueChange = { newItemName = it },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.shopping_add_placeholder),
                                color = colors.textPlaceholder,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newItemName.isNotBlank()) {
                                    viewModel.addManualShoppingItem(newItemName)
                                    newItemName = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.border,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            cursorColor = colors.primary
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    val canAdd = newItemName.isNotBlank()
                    IconButton(
                        onClick = {
                            if (canAdd) {
                                viewModel.addManualShoppingItem(newItemName)
                                newItemName = ""
                            }
                        },
                        enabled = canAdd,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (canAdd) colors.primary else colors.surfaceElevated)
                            .border(1.dp, if (canAdd) colors.primary else colors.border, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(R.string.btn_create),
                            tint = if (canAdd) colors.onPrimary else colors.textPlaceholder
                        )
                    }
                }

                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(colors.accentSoft)
                                    .border(1.dp, colors.accentBorder, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = null,
                                    tint = colors.accentText,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Text(
                                text = stringResource(R.string.shopping_empty_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.shopping_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            ShoppingItemRow(
                                item = item,
                                onToggle = { isChecked -> viewModel.toggleShoppingItemChecked(item.id, isChecked) },
                                onDelete = { viewModel.deleteShoppingItem(item.id) },
                                onOpenSource = item.sourceNoteId?.let { noteId -> { onOpenNote(noteId) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onOpenSource: (() -> Unit)?
) {
    val colors = ClipMemoTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (item.isChecked) colors.successBorder else colors.border,
        animationSpec = tween(durationMillis = 180),
        label = "shopBorder"
    )
    val bgColor by animateColorAsState(
        targetValue = if (item.isChecked) colors.successSoft else colors.surface,
        animationSpec = tween(durationMillis = 180),
        label = "shopBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .toggleable(
                value = item.isChecked,
                role = Role.Checkbox,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = colors.success),
                onValueChange = onToggle
            )
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (item.isChecked) colors.success else colors.background)
                .border(
                    1.5.dp,
                    if (item.isChecked) colors.success else colors.borderStrong,
                    RoundedCornerShape(6.dp)
                )
        ) {
            if (item.isChecked) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                textDecoration = if (item.isChecked) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.isChecked) colors.textTertiary else colors.textPrimary
            )
            if (!item.sourceNoteTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.sourceNoteTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onOpenSource != null) {
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = onOpenSource)
                            .padding(vertical = 2.dp)
                    } else {
                        Modifier
                    }
                )
            }
        }

        val quantity = listOfNotNull(item.amount, item.unit).filter { it.isNotBlank() }.joinToString(" ")
        if (quantity.isNotBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (item.isChecked) colors.surfaceElevated else colors.accentSoft)
                    .border(
                        1.dp,
                        if (item.isChecked) colors.border else colors.accentBorder,
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = quantity,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isChecked) colors.textTertiary else colors.accentText
                )
            }
        }

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.content_desc_delete),
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun buildShoppingShareText(title: String, items: List<ShoppingItem>): String {
    val sb = StringBuilder()
    sb.append(title).append(" (ClipMemo)\n\n")
    for (item in items) {
        val mark = if (item.isChecked) "[x]" else "[ ]"
        val qty = listOfNotNull(item.amount, item.unit).filter { it.isNotBlank() }.joinToString(" ")
        if (qty.isNotBlank()) {
            sb.append("$mark $qty — ${item.name}\n")
        } else {
            sb.append("$mark ${item.name}\n")
        }
    }
    return sb.toString().trim()
}
