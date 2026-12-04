package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val name: String,
    val colorHex: String,
    val updatedAt: Long
)
