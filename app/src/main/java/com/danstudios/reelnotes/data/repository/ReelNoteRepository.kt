package com.danstudios.reelnotes.data.repository

import com.danstudios.reelnotes.data.local.CollectionDao
import com.danstudios.reelnotes.data.local.NoteCollectionCrossRef
import com.danstudios.reelnotes.data.local.ReelNoteDao
import com.danstudios.reelnotes.data.local.ShoppingItemDao
import com.danstudios.reelnotes.data.local.toDomainModel
import com.danstudios.reelnotes.data.local.toEntity
import com.danstudios.reelnotes.domain.model.IngredientItem
import com.danstudios.reelnotes.domain.model.NoteCategory
import com.danstudios.reelnotes.domain.model.NoteCollection
import com.danstudios.reelnotes.domain.model.ReelNote
import com.danstudios.reelnotes.domain.model.ShoppingItem
import com.danstudios.reelnotes.domain.util.ShoppingListAggregator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class ReelNoteRepository(
    private val reelNoteDao: ReelNoteDao,
    private val shoppingItemDao: ShoppingItemDao? = null,
    private val collectionDao: CollectionDao? = null
) {

    fun getAllNotes(): Flow<List<ReelNote>> {
        return reelNoteDao.getAllNotes().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    fun getNoteById(id: Long): Flow<ReelNote?> {
        return reelNoteDao.getNoteById(id).map { it?.toDomainModel() }
    }

    suspend fun getNoteByShortcode(shortcode: String): ReelNote? {
        return reelNoteDao.getNoteByShortcode(shortcode)?.toDomainModel()
    }

    fun getFavoriteNotes(): Flow<List<ReelNote>> {
        return reelNoteDao.getFavoriteNotes().map { list ->
            list.map { it.toDomainModel() }
        }
    }

    fun getNotesByCategory(category: NoteCategory): Flow<List<ReelNote>> {
        return reelNoteDao.getNotesByCategory(category.name).map { list ->
            list.map { it.toDomainModel() }
        }
    }

    fun searchNotes(query: String): Flow<List<ReelNote>> {
        return reelNoteDao.searchNotes(query.trim()).map { list ->
            list.map { it.toDomainModel() }
        }
    }

    suspend fun saveNote(note: ReelNote): Long {
        return reelNoteDao.insertNote(note.toEntity())
    }

    suspend fun updateNote(note: ReelNote) {
        reelNoteDao.updateNote(note.copy(updatedAt = System.currentTimeMillis()).toEntity())
    }

    suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        reelNoteDao.updateFavorite(id = id, isFavorite = isFavorite)
    }

    suspend fun deleteNote(id: Long) {
        reelNoteDao.deleteById(id)
        collectionDao?.deleteCrossRefsForNote(id)
    }

    suspend fun insertAll(notes: List<ReelNote>) {
        for (note in notes) {
            reelNoteDao.insertNote(note.toEntity())
        }
    }

    // --- Shopping List ---

    fun getAllShoppingItems(): Flow<List<ShoppingItem>> {
        val dao = shoppingItemDao ?: return flowOf(emptyList())
        return dao.getAllItems().map { list -> list.map { it.toDomainModel() } }
    }

    suspend fun addIngredientsToShoppingList(
        ingredients: List<IngredientItem>,
        sourceNoteId: Long?,
        sourceNoteTitle: String?,
        useComma: Boolean = false
    ): Int {
        val dao = shoppingItemDao ?: return 0
        val existing = dao.getAllItemsOnce().map { it.toDomainModel() }
        val mergeResult = ShoppingListAggregator.mergeIngredients(
            existingItems = existing,
            newIngredients = ingredients,
            sourceNoteId = sourceNoteId,
            sourceNoteTitle = sourceNoteTitle,
            useComma = useComma
        )
        for (updated in mergeResult.toUpdate) {
            dao.updateItem(updated.toEntity())
        }
        for (inserted in mergeResult.toInsert) {
            dao.insertItem(inserted.toEntity())
        }
        return mergeResult.toUpdate.size + mergeResult.toInsert.size
    }

    suspend fun addManualShoppingItem(name: String, amount: String? = null, unit: String? = null) {
        val dao = shoppingItemDao ?: return
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        dao.insertItem(
            ShoppingItem(
                name = trimmed,
                amount = amount?.trim()?.takeIf { it.isNotEmpty() },
                unit = unit?.trim()?.takeIf { it.isNotEmpty() }
            ).toEntity()
        )
    }

    suspend fun toggleShoppingItemChecked(id: Long, isChecked: Boolean) {
        shoppingItemDao?.updateChecked(id, isChecked)
    }

    suspend fun deleteShoppingItem(id: Long) {
        shoppingItemDao?.deleteById(id)
    }

    suspend fun clearCheckedShoppingItems() {
        shoppingItemDao?.clearCheckedItems()
    }

    suspend fun clearAllShoppingItems() {
        shoppingItemDao?.clearAllItems()
    }

    // --- Collections ---

    fun getAllCollections(): Flow<List<NoteCollection>> {
        val dao = collectionDao ?: return flowOf(emptyList())
        return dao.getAllCollections().map { list -> list.map { it.toDomainModel() } }
    }

    fun getAllNoteCollectionCrossRefs(): Flow<List<NoteCollectionCrossRef>> {
        val dao = collectionDao ?: return flowOf(emptyList())
        return dao.getAllCrossRefs()
    }

    fun getCollectionIdsForNote(noteId: Long): Flow<List<Long>> {
        val dao = collectionDao ?: return emptyFlow()
        return dao.getCollectionIdsForNote(noteId)
    }

    suspend fun createCollection(name: String, emoji: String = "📁"): Long {
        val dao = collectionDao ?: return 0L
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return 0L
        return dao.insertCollection(
            NoteCollection(
                name = trimmed,
                emoji = emoji.trim().ifEmpty { "📁" }
            ).toEntity()
        )
    }

    suspend fun deleteCollection(collectionId: Long) {
        val dao = collectionDao ?: return
        dao.deleteCrossRefsForCollection(collectionId)
        dao.deleteCollectionById(collectionId)
    }

    suspend fun setNoteInCollection(noteId: Long, collectionId: Long, inCollection: Boolean) {
        val dao = collectionDao ?: return
        if (inCollection) {
            dao.insertNoteCollectionCrossRef(NoteCollectionCrossRef(noteId = noteId, collectionId = collectionId))
        } else {
            dao.deleteNoteCollectionCrossRef(noteId = noteId, collectionId = collectionId)
        }
    }
}
