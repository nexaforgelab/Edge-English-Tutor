/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EnglishLearningDao {
  @Query("SELECT * FROM learning_sessions ORDER BY createdAt DESC LIMIT :limit")
  fun observeRecentSessions(limit: Int = 100): Flow<List<LearningSessionEntity>>

  @Query("SELECT * FROM learning_sessions WHERE type = :type ORDER BY createdAt DESC LIMIT :limit")
  fun observeSessionsByType(type: String, limit: Int = 50): Flow<List<LearningSessionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: LearningSessionEntity): Long

  @Query("UPDATE learning_sessions SET isFavorite = :favorite WHERE id = :id")
  suspend fun setSessionFavorite(id: Long, favorite: Boolean)

  @Query("DELETE FROM learning_sessions")
  suspend fun clearSessions()

  @Query(
    """
      SELECT * FROM vocabulary_items
      WHERE word LIKE '%' || :query || '%' OR meaningZh LIKE '%' || :query || '%'
      ORDER BY updatedAt DESC
    """
  )
  fun observeVocabulary(query: String = ""): Flow<List<VocabularyItemEntity>>

  @Query("SELECT * FROM vocabulary_items ORDER BY updatedAt DESC")
  suspend fun exportVocabularySnapshot(): List<VocabularyItemEntity>

  @Query("SELECT * FROM vocabulary_items WHERE LOWER(word) = LOWER(:word) LIMIT 1")
  suspend fun findVocabularyByWord(word: String): VocabularyItemEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertVocabulary(item: VocabularyItemEntity): Long

  @Update suspend fun updateVocabulary(item: VocabularyItemEntity)

  @Query("UPDATE vocabulary_items SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
  suspend fun setVocabularyFavorite(id: Long, favorite: Boolean, updatedAt: Long)

  @Query(
    """
      UPDATE vocabulary_items
      SET masteryLevel = :masteryLevel,
        reviewCount = reviewCount + 1,
        nextReviewAt = :nextReviewAt,
        updatedAt = :updatedAt
      WHERE id = :id
    """
  )
  suspend fun updateVocabularyMastery(
    id: Long,
    masteryLevel: String,
    nextReviewAt: Long?,
    updatedAt: Long,
  )

  @Query("DELETE FROM vocabulary_items WHERE id = :id")
  suspend fun deleteVocabulary(id: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSpeakingRecord(record: SpeakingRecordEntity): Long

  @Query("SELECT * FROM study_stats ORDER BY date DESC LIMIT :limit")
  fun observeStudyStats(limit: Int = 30): Flow<List<StudyStatEntity>>

  @Query("SELECT * FROM study_stats WHERE date = :date LIMIT 1")
  suspend fun getStudyStat(date: String): StudyStatEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertStudyStat(stat: StudyStatEntity)
}
