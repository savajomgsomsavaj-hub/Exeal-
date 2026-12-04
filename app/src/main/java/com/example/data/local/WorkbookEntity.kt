package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Workbook

@Entity(tableName = "workbooks")
data class WorkbookEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val sector: String,
    val folderId: String?,
    val isFavorite: Boolean,
    val isCloudSynced: Boolean,
    val activeSheetIndex: Int,
    val sheetCount: Int,
    val sheetNamesCsv: String,
    val payloadJson: String,
    val updatedAt: Long
) {
    fun toWorkbook(): Workbook {
        val payload = WorkbookSerializer.deserializePayload(payloadJson)
        return Workbook(
            id = id,
            name = name,
            sheets = payload.sheets,
            activeSheetIndex = activeSheetIndex,
            updatedAt = updatedAt,
            sector = sector,
            folderId = folderId,
            isFavorite = isFavorite,
            namedRanges = payload.namedRanges,
            isCloudSynced = isCloudSynced
        )
    }

    companion object {
        fun fromWorkbook(workbook: Workbook, ownerUid: String): WorkbookEntity {
            return WorkbookEntity(
                id = workbook.id,
                ownerUid = ownerUid,
                name = workbook.name,
                sector = workbook.sector,
                folderId = workbook.folderId,
                isFavorite = workbook.isFavorite,
                isCloudSynced = workbook.isCloudSynced,
                activeSheetIndex = workbook.activeSheetIndex,
                sheetCount = workbook.sheets.size,
                sheetNamesCsv = workbook.sheets.joinToString("|") { it.name },
                payloadJson = WorkbookSerializer.serializePayload(workbook),
                updatedAt = workbook.updatedAt
            )
        }
    }
}
