/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "vocabulary_items", indices = [Index(value = ["word"], unique = true)])
data class VocabularyItemEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val word: String,
  val phonetic: String = "",
  val meaningZh: String = "",
  val meaningEn: String = "",
  val partOfSpeech: String = "",
  val exampleSentence: String = "",
  val exampleTranslation: String = "",
  val memoryTip: String = "",
  val synonyms: String = "",
  val antonyms: String = "",
  val confusingWords: String = "",
  val commonCollocations: String = "",
  val source: String = "manual",
  val masteryLevel: String = "new",
  val reviewCount: Int = 0,
  val nextReviewAt: Long? = null,
  val isFavorite: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

