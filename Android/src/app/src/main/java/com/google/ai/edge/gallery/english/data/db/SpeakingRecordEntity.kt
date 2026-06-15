/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "speaking_records")
data class SpeakingRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val scenario: String,
  val userText: String,
  val correctedText: String,
  val nativeExpression: String,
  val feedbackZh: String,
  val scoreFluency: Int = 0,
  val scoreGrammar: Int = 0,
  val scoreVocabulary: Int = 0,
  val scoreNaturalness: Int = 0,
  val createdAt: Long = System.currentTimeMillis(),
)

