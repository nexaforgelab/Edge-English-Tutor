/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_stats")
data class StudyStatEntity(
  @PrimaryKey val date: String,
  val studyMinutes: Int = 0,
  val chatCount: Int = 0,
  val speakingCount: Int = 0,
  val grammarCount: Int = 0,
  val vocabularyAddedCount: Int = 0,
  val listeningMinutes: Int = 0,
  val readingCount: Int = 0,
)

