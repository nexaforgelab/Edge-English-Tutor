/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "learning_sessions")
data class LearningSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val type: String,
  val title: String,
  val inputText: String,
  val outputText: String,
  val modelName: String,
  val createdAt: Long = System.currentTimeMillis(),
  val durationSeconds: Int = 0,
  val score: Int? = null,
  val isFavorite: Boolean = false,
)

