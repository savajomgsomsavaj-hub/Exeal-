package com.example.data.local

import com.example.engine.FormulaEngine
import com.example.model.Workbook
import com.example.model.WorkbookSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class WorkspaceFolder(
    val id: String,
    val name: String,
    val colorHex: String,
    val updatedAt: Long
)

class WorkbookRepository(
    private val dao: WorkbookDao,
    private val ownerUid: String
) {
    val workbooks: Flow<List<WorkbookSummary>> = dao.observeWorkbooksForOwner(ownerUid).map { entities ->
        entities.map { entity ->
            WorkbookSummary(
                id = entity.id,
                name = entity.name,
                sheetCount = entity.sheetCount,
                sheetNames = entity.sheetNamesCsv.split("|").filter { it.isNotBlank() },
                updatedAt = entity.updatedAt,
                sector = entity.sector,
                folderId = entity.folderId,
                isFavorite = entity.isFavorite,
                isCloudSynced = entity.isCloudSynced
            )
        }
    }

    val folders: Flow<List<WorkspaceFolder>> = dao.observeFoldersForOwner(ownerUid).map { list ->
        list.map {
            WorkspaceFolder(
                id = it.id,
                name = it.name,
                colorHex = it.colorHex,
                updatedAt = it.updatedAt
            )
        }
    }

    suspend fun ensureSeededAndGetLatest(): Workbook {
        if (dao.countWorkbooksForOwner(ownerUid) == 0) {
            val starters = SampleWorkbooks.createStarterWorkbooks(ownerUid)
            starters.forEach { saveWorkbook(it, updateTimestamp = false) }
        }
        val latest = dao.getLatestWorkbook(ownerUid)
        return if (latest != null) {
            FormulaEngine.recalculateWorkbook(latest.toWorkbook())
        } else {
            val blank = SampleWorkbooks.createBlankWorkbook()
            saveWorkbook(blank)
            blank
        }
    }

    suspend fun loadWorkbook(id: String): Workbook? {
        return dao.getWorkbookById(id, ownerUid)?.toWorkbook()?.let {
            FormulaEngine.recalculateWorkbook(it)
        }
    }

    suspend fun saveWorkbook(workbook: Workbook, updateTimestamp: Boolean = true): Workbook {
        val updated = if (updateTimestamp) {
            workbook.copy(updatedAt = System.currentTimeMillis())
        } else workbook
        dao.upsertWorkbook(WorkbookEntity.fromWorkbook(updated, ownerUid))
        return updated
    }

    suspend fun toggleFavorite(id: String): Workbook? {
        val existing = dao.getWorkbookById(id, ownerUid)?.toWorkbook() ?: return null
        val updated = existing.copy(isFavorite = !existing.isFavorite, updatedAt = System.currentTimeMillis())
        dao.upsertWorkbook(WorkbookEntity.fromWorkbook(updated, ownerUid))
        return updated
    }

    suspend fun assignFolder(workbookId: String, folderId: String?) {
        val existing = dao.getWorkbookById(workbookId, ownerUid)?.toWorkbook() ?: return
        val updated = existing.copy(folderId = folderId, updatedAt = System.currentTimeMillis())
        dao.upsertWorkbook(WorkbookEntity.fromWorkbook(updated, ownerUid))
    }

    suspend fun createOrUpdateFolder(
        name: String,
        colorHex: String = "#217346",
        id: String = UUID.randomUUID().toString()
    ): WorkspaceFolder {
        val folder = FolderEntity(
            id = id,
            ownerUid = ownerUid,
            name = name.trim().take(80),
            colorHex = colorHex,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertFolder(folder)
        return WorkspaceFolder(folder.id, folder.name, folder.colorHex, folder.updatedAt)
    }

    suspend fun deleteFolder(folderId: String) {
        dao.clearFolderFromWorkbooks(folderId, ownerUid)
        dao.deleteFolderById(folderId, ownerUid)
    }

    suspend fun deleteWorkbook(id: String) {
        dao.deleteWorkbookById(id, ownerUid)
    }

    suspend fun clearAllForOwner() {
        dao.deleteAllWorkbooksForOwner(ownerUid)
        dao.deleteAllFoldersForOwner(ownerUid)
    }
}
