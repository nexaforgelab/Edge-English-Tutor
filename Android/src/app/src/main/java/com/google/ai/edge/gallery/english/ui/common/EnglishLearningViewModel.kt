/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.ui.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.english.data.db.LearningSessionEntity
import com.google.ai.edge.gallery.english.data.db.SpeakingRecordEntity
import com.google.ai.edge.gallery.english.data.db.StudyStatEntity
import com.google.ai.edge.gallery.english.data.db.VocabularyItemEntity
import com.google.ai.edge.gallery.english.data.repository.EnglishLearningRepository
import com.google.ai.edge.gallery.english.domain.SpeakingScenario
import com.google.ai.edge.gallery.english.domain.TutorMode
import com.google.ai.edge.gallery.english.domain.usecase.EnglishAiService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EnglishGenerationState(
  val input: String = "",
  val output: String = "",
  val inProgress: Boolean = false,
  val error: String = "",
  val savedSessionId: Long? = null,
  val isFavorite: Boolean = false,
)

@HiltViewModel
class EnglishLearningViewModel
@Inject
constructor(
  private val aiService: EnglishAiService,
  private val repository: EnglishLearningRepository,
) : ViewModel() {
  private val _generationState = MutableStateFlow(EnglishGenerationState())
  val generationState = _generationState.asStateFlow()

  val recentSessions: StateFlow<List<LearningSessionEntity>> =
    repository
      .observeRecentSessions()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val vocabulary: StateFlow<List<VocabularyItemEntity>> =
    repository
      .observeVocabulary()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val studyStats: StateFlow<List<StudyStatEntity>> =
    repository
      .observeStudyStats()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  fun defaultModelName(): String = repository.getDefaultModelName()

  fun setDefaultModelName(modelName: String) {
    repository.setDefaultModelName(modelName)
  }

  fun setSessionFavorite(id: Long, favorite: Boolean) {
    viewModelScope.launch {
      repository.setSessionFavorite(id, favorite)
      _generationState.update {
        if (it.savedSessionId == id) it.copy(isFavorite = favorite) else it
      }
    }
  }

  fun setVocabularyFavorite(id: Long, favorite: Boolean) {
    viewModelScope.launch { repository.setVocabularyFavorite(id, favorite) }
  }

  fun updateVocabularyMastery(id: Long, masteryLevel: String) {
    viewModelScope.launch { repository.updateVocabularyMastery(id, masteryLevel) }
  }

  fun deleteVocabulary(id: Long) {
    viewModelScope.launch { repository.deleteVocabulary(id) }
  }

  fun clearLearningHistory() {
    viewModelScope.launch { repository.clearSessions() }
  }

  suspend fun exportVocabularyCsv(): String = repository.exportVocabularyCsv()

  fun addVocabularyFromText(text: String) {
    viewModelScope.launch { addVocabularyWord(text) }
  }

  fun generateTutorReply(model: Model, input: String, mode: TutorMode) {
    generate(
      model = model,
      input = input,
      type = "chat",
      title = "AI 英语教练",
      call = { aiService.chatWithTutor(model, input, mode) },
    )
  }

  fun correctGrammar(model: Model, input: String) {
    generate(
      model = model,
      input = input,
      type = "grammar",
      title = "语法纠错",
      call = { aiService.correctGrammar(model, input) },
    )
  }

  fun analyzeSpeaking(model: Model, input: String, scenario: SpeakingScenario) {
    generate(
      model = model,
      input = input,
      type = "speaking",
      title = "口语陪练 - ${scenario.label}",
      call = { aiService.analyzeSpeaking(model, input, scenario) },
    )
  }

  fun generateVocabularyCard(model: Model, word: String) {
    generate(
      model = model,
      input = word,
      type = "vocabulary",
      title = "单词卡 - $word",
      call = { aiService.generateVocabularyCard(model, word) },
      onSaved = { output ->
        repository.saveVocabulary(
          VocabularyItemEntity(
            word = word.trim(),
            meaningZh = output.take(500),
            memoryTip = output,
            source = "ai",
          )
        )
      },
    )
  }

  fun analyzeReading(model: Model, article: String) {
    generate(
      model = model,
      input = article,
      type = "reading",
      title = "阅读理解",
      call = { aiService.analyzeReading(model, article) },
    )
  }

  fun analyzeListening(model: Model, transcript: String) {
    generate(
      model = model,
      input = transcript,
      type = "listening",
      title = "听力精听",
      call = { aiService.analyzeListening(model, transcript) },
    )
  }

  fun generateSceneCourse(model: Model, topic: String) {
    generate(
      model = model,
      input = topic,
      type = "course",
      title = "AI 场景课 - ${topic.take(24)}",
      call = { aiService.generateSceneCourse(model, topic) },
    )
  }

  suspend fun addVocabularyWord(word: String) {
    if (word.isBlank()) return
    val normalized = word.trim()
    val existing = repository.findVocabularyByWord(normalized)
    repository.saveVocabulary(existing ?: VocabularyItemEntity(word = normalized))
  }

  fun saveChatExchange(
    model: Model,
    input: String,
    output: String,
    type: String = "chat",
    title: String = "AI 英语教练",
  ) {
    if (input.isBlank() || output.isBlank()) return
    viewModelScope.launch {
      repository.saveSession(
        LearningSessionEntity(
          type = type,
          title = title,
          inputText = input,
          outputText = output,
          modelName = model.displayName.ifEmpty { model.name },
        )
      )
    }
  }

  fun saveSpeakingExchange(
    model: Model,
    scenario: SpeakingScenario,
    input: String,
    output: String,
  ) {
    if (output.isBlank()) return
    viewModelScope.launch {
      repository.saveSession(
        LearningSessionEntity(
          type = "speaking",
          title = "口语陪练 - ${scenario.label}",
          inputText = input.ifBlank { "音频输入" },
          outputText = output,
          modelName = model.displayName.ifEmpty { model.name },
        )
      )
      repository.saveSpeakingRecord(
        SpeakingRecordEntity(
          scenario = scenario.label,
          userText = input.ifBlank { "音频输入" },
          correctedText = output,
          nativeExpression = output,
          feedbackZh = output,
        )
      )
    }
  }

  fun clearResult() {
    _generationState.value = EnglishGenerationState()
  }

  private fun generate(
    model: Model,
    input: String,
    type: String,
    title: String,
    call: suspend () -> Result<String>,
    onSaved: suspend (String) -> Unit = {},
  ) {
    if (input.isBlank()) {
      _generationState.update { it.copy(error = "请输入要练习的内容。") }
      return
    }

    viewModelScope.launch {
      val startedAt = System.currentTimeMillis()
      _generationState.value =
        EnglishGenerationState(input = input, inProgress = true, error = "", output = "")
      val result = call()
      result
        .onSuccess { output ->
          _generationState.value =
            EnglishGenerationState(input = input, output = output, inProgress = false)
          val sessionId = repository.saveSession(
            LearningSessionEntity(
              type = type,
              title = title,
              inputText = input,
              outputText = output,
              modelName = model.displayName.ifEmpty { model.name },
              durationSeconds = ((System.currentTimeMillis() - startedAt) / 1000).toInt(),
            )
          )
          _generationState.update { it.copy(savedSessionId = sessionId) }
          onSaved(output)
        }
        .onFailure { throwable ->
          _generationState.value =
            EnglishGenerationState(
              input = input,
              inProgress = false,
              error = throwable.message ?: "本地模型运行失败，请稍后重试。",
            )
        }
    }
  }
}
