/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.domain.usecase

import android.net.Uri
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.english.domain.SpeakingScenario
import com.google.ai.edge.gallery.english.domain.TutorMode

interface EnglishAiService {
  suspend fun chatWithTutor(model: Model, input: String, mode: TutorMode): Result<String>
  suspend fun correctGrammar(model: Model, input: String): Result<String>
  suspend fun generateVocabularyCard(model: Model, word: String): Result<String>
  suspend fun analyzeReading(model: Model, article: String): Result<String>
  suspend fun analyzeSpeaking(
    model: Model,
    input: String,
    scenario: SpeakingScenario,
  ): Result<String>
  suspend fun analyzeListening(model: Model, transcript: String): Result<String>
  suspend fun analyzeImageForEnglish(model: Model, imageUri: Uri): Result<String>
  suspend fun generateSceneCourse(model: Model, topic: String): Result<String>
}
