/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.repository

import android.content.Context
import androidx.core.content.edit
import com.google.ai.edge.gallery.english.data.db.EnglishLearningDao
import com.google.ai.edge.gallery.english.data.db.LearningSessionEntity
import com.google.ai.edge.gallery.english.data.db.SpeakingRecordEntity
import com.google.ai.edge.gallery.english.data.db.StudyStatEntity
import com.google.ai.edge.gallery.english.data.db.VocabularyItemEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

interface EnglishLearningRepository {
  fun observeRecentSessions(limit: Int = 100): Flow<List<LearningSessionEntity>>
  fun observeSessionsByType(type: String, limit: Int = 50): Flow<List<LearningSessionEntity>>
  fun observeVocabulary(query: String = ""): Flow<List<VocabularyItemEntity>>
  fun observeStudyStats(limit: Int = 30): Flow<List<StudyStatEntity>>
  suspend fun saveSession(session: LearningSessionEntity): Long
  suspend fun setSessionFavorite(id: Long, favorite: Boolean)
  suspend fun clearSessions()
  suspend fun saveVocabulary(item: VocabularyItemEntity): Long
  suspend fun updateVocabulary(item: VocabularyItemEntity)
  suspend fun setVocabularyFavorite(id: Long, favorite: Boolean)
  suspend fun updateVocabularyMastery(id: Long, masteryLevel: String)
  suspend fun deleteVocabulary(id: Long)
  suspend fun findVocabularyByWord(word: String): VocabularyItemEntity?
  suspend fun saveSpeakingRecord(record: SpeakingRecordEntity): Long
  suspend fun recordStudyEvent(type: String, minutes: Int = 1)
  suspend fun exportVocabularyCsv(): String
  fun getDefaultModelName(): String
  fun setDefaultModelName(modelName: String)
}

@Singleton
class DefaultEnglishLearningRepository
@Inject
constructor(
  private val dao: EnglishLearningDao,
  @ApplicationContext context: Context,
) : EnglishLearningRepository {
  private val prefs =
    context.getSharedPreferences("edge_english_tutor_settings", Context.MODE_PRIVATE)

  override fun observeRecentSessions(limit: Int): Flow<List<LearningSessionEntity>> =
    dao.observeRecentSessions(limit)

  override fun observeSessionsByType(type: String, limit: Int): Flow<List<LearningSessionEntity>> =
    dao.observeSessionsByType(type, limit)

  override fun observeVocabulary(query: String): Flow<List<VocabularyItemEntity>> =
    dao.observeVocabulary(query)

  override fun observeStudyStats(limit: Int): Flow<List<StudyStatEntity>> =
    dao.observeStudyStats(limit)

  override suspend fun saveSession(session: LearningSessionEntity): Long {
    val id = dao.insertSession(session)
    recordStudyEvent(type = session.type, minutes = (session.durationSeconds / 60).coerceAtLeast(1))
    return id
  }

  override suspend fun setSessionFavorite(id: Long, favorite: Boolean) {
    dao.setSessionFavorite(id, favorite)
  }

  override suspend fun clearSessions() {
    dao.clearSessions()
  }

  override suspend fun saveVocabulary(item: VocabularyItemEntity): Long {
    recordStudyEvent(type = "vocabulary")
    return dao.upsertVocabulary(item.copy(updatedAt = System.currentTimeMillis()))
  }

  override suspend fun updateVocabulary(item: VocabularyItemEntity) {
    dao.updateVocabulary(item.copy(updatedAt = System.currentTimeMillis()))
  }

  override suspend fun setVocabularyFavorite(id: Long, favorite: Boolean) {
    dao.setVocabularyFavorite(id, favorite, System.currentTimeMillis())
  }

  override suspend fun updateVocabularyMastery(id: Long, masteryLevel: String) {
    val nextReviewAt =
      when (masteryLevel) {
        "learning" -> System.currentTimeMillis() + ONE_DAY_MS
        "familiar" -> System.currentTimeMillis() + THREE_DAYS_MS
        "mastered" -> System.currentTimeMillis() + SEVEN_DAYS_MS
        else -> System.currentTimeMillis()
      }
    dao.updateVocabularyMastery(id, masteryLevel, nextReviewAt, System.currentTimeMillis())
  }

  override suspend fun deleteVocabulary(id: Long) {
    dao.deleteVocabulary(id)
  }

  override suspend fun findVocabularyByWord(word: String): VocabularyItemEntity? =
    dao.findVocabularyByWord(word.trim())

  override suspend fun saveSpeakingRecord(record: SpeakingRecordEntity): Long {
    recordStudyEvent(type = "speaking")
    return dao.insertSpeakingRecord(record)
  }

  override suspend fun recordStudyEvent(type: String, minutes: Int) {
    val today = LocalDate.now().toString()
    val current = dao.getStudyStat(today) ?: StudyStatEntity(date = today)
    val updated =
      when (type) {
        "chat" -> current.copy(studyMinutes = current.studyMinutes + minutes, chatCount = current.chatCount + 1)
        "speaking" ->
          current.copy(
            studyMinutes = current.studyMinutes + minutes,
            speakingCount = current.speakingCount + 1,
          )
        "grammar" ->
          current.copy(
            studyMinutes = current.studyMinutes + minutes,
            grammarCount = current.grammarCount + 1,
          )
        "vocabulary" ->
          current.copy(
            studyMinutes = current.studyMinutes + minutes,
            vocabularyAddedCount = current.vocabularyAddedCount + 1,
          )
        "listening" ->
          current.copy(
            studyMinutes = current.studyMinutes + minutes,
            listeningMinutes = current.listeningMinutes + minutes,
          )
        "reading" ->
          current.copy(
            studyMinutes = current.studyMinutes + minutes,
            readingCount = current.readingCount + 1,
          )
        else -> current.copy(studyMinutes = current.studyMinutes + minutes)
      }
    dao.upsertStudyStat(updated)
  }

  override suspend fun exportVocabularyCsv(): String {
    val items = dao.exportVocabularySnapshot()
    val header =
      listOf(
          "word",
          "phonetic",
          "meaningZh",
          "meaningEn",
          "partOfSpeech",
          "exampleSentence",
          "memoryTip",
          "synonyms",
          "confusingWords",
          "masteryLevel",
          "reviewCount",
          "isFavorite",
        )
        .joinToString(",")
    val rows =
      items.map { item ->
        listOf(
            item.word,
            item.phonetic,
            item.meaningZh,
            item.meaningEn,
            item.partOfSpeech,
            item.exampleSentence,
            item.memoryTip,
            item.synonyms,
            item.confusingWords,
            item.masteryLevel,
            item.reviewCount.toString(),
            item.isFavorite.toString(),
          )
          .joinToString(",") { it.csvEscape() }
      }
    return (listOf(header) + rows).joinToString("\n")
  }

  override fun getDefaultModelName(): String = prefs.getString(KEY_DEFAULT_MODEL, "") ?: ""

  override fun setDefaultModelName(modelName: String) {
    prefs.edit { putString(KEY_DEFAULT_MODEL, modelName) }
  }

  private companion object {
    const val KEY_DEFAULT_MODEL = "default_model_name"
    const val ONE_DAY_MS = 24L * 60L * 60L * 1000L
    const val THREE_DAYS_MS = 3L * ONE_DAY_MS
    const val SEVEN_DAYS_MS = 7L * ONE_DAY_MS
  }
}

private fun String.csvEscape(): String {
  val normalized = replace("\r", " ").replace("\n", " ")
  return if (normalized.any { it == ',' || it == '"' }) {
    "\"${normalized.replace("\"", "\"\"")}\""
  } else {
    normalized
  }
}
