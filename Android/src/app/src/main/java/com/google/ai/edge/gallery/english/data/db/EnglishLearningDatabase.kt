/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      LearningSessionEntity::class,
      VocabularyItemEntity::class,
      SpeakingRecordEntity::class,
      StudyStatEntity::class,
    ],
  version = 2,
  exportSchema = false,
)
abstract class EnglishLearningDatabase : RoomDatabase() {
  abstract fun englishLearningDao(): EnglishLearningDao
}
