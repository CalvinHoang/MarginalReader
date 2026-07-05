package com.marginalreader.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.marginalreader.app.domain.model.FeedView

@Entity(tableName = "saved_views")
data class SavedViewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val feedUrl: String,
    val position: Int,
)

fun SavedViewEntity.toDomain(): FeedView = FeedView(id = id, label = label, feedUrl = feedUrl)
