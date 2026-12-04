package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkbookDao {
    @Query("SELECT * FROM workbooks WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC")
    fun observeWorkbooksForOwner(ownerUid: String): Flow<List<WorkbookEntity>>

    @Query("SELECT * FROM folders WHERE ownerUid = :ownerUid ORDER BY name ASC")
    fun observeFoldersForOwner(ownerUid: String): Flow<List<FolderEntity>>

    @Query("SELECT * FROM workbooks WHERE id = :id AND ownerUid = :ownerUid LIMIT 1")
    suspend fun getWorkbookById(id: String, ownerUid: String): WorkbookEntity?

    @Query("SELECT * FROM workbooks WHERE ownerUid = :ownerUid ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestWorkbook(ownerUid: String): WorkbookEntity?

    @Query("SELECT COUNT(*) FROM workbooks WHERE ownerUid = :ownerUid")
    suspend fun countWorkbooksForOwner(ownerUid: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkbook(workbook: WorkbookEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: FolderEntity)

    @Query("DELETE FROM workbooks WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteWorkbookById(id: String, ownerUid: String)

    @Query("DELETE FROM folders WHERE id = :id AND ownerUid = :ownerUid")
    suspend fun deleteFolderById(id: String, ownerUid: String)

    @Query("UPDATE workbooks SET folderId = NULL WHERE folderId = :folderId AND ownerUid = :ownerUid")
    suspend fun clearFolderFromWorkbooks(folderId: String, ownerUid: String)

    @Query("DELETE FROM workbooks WHERE ownerUid = :ownerUid")
    suspend fun deleteAllWorkbooksForOwner(ownerUid: String)

    @Query("DELETE FROM folders WHERE ownerUid = :ownerUid")
    suspend fun deleteAllFoldersForOwner(ownerUid: String)
}
