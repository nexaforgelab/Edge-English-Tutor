/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.domain.usecase

import android.net.Uri
import com.google.ai.edge.gallery.common.processLlmResponse
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.english.domain.SpeakingScenario
import com.google.ai.edge.gallery.english.domain.TutorMode
import com.google.ai.edge.gallery.english.prompts.EnglishTutorPrompts
import com.google.ai.edge.gallery.runtime.runtimeHelper
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@Singleton
class OnDeviceEnglishAiService @Inject constructor() : EnglishAiService {
  override suspend fun chatWithTutor(model: Model, input: String, mode: TutorMode): Result<String> =
    runPrompt(model, EnglishTutorPrompts.tutorUserPrompt(input, mode))

  override suspend fun correctGrammar(model: Model, input: String): Result<String> =
    runPrompt(model, EnglishTutorPrompts.grammarCorrection(input))

  override suspend fun generateVocabularyCard(model: Model, word: String): Result<String> =
    runPrompt(model, EnglishTutorPrompts.vocabularyCard(word))

  override suspend fun analyzeReading(model: Model, article: String): Result<String> =
    runPrompt(model, EnglishTutorPrompts.readingAnalysis(article))

  override suspend fun analyzeSpeaking(
    model: Model,
    input: String,
    scenario: SpeakingScenario,
  ): Result<String> = runPrompt(model, EnglishTutorPrompts.speakingPractice(input, scenario))

  override suspend fun analyzeListening(model: Model, transcript: String): Result<String> =
    runPrompt(model, EnglishTutorPrompts.listeningIntensive(transcript))

  override suspend fun analyzeImageForEnglish(model: Model, imageUri: Uri): Result<String> =
    Result.failure(IllegalStateException("请在图片学英语页面选择图片，并使用支持图片的本地模型。"))

  override suspend fun generateSceneCourse(model: Model, topic: String): Result<String> =
    runPrompt(model, EnglishTutorPrompts.sceneCourse(topic))

  private suspend fun runPrompt(model: Model, prompt: String): Result<String> =
    withContext(Dispatchers.Default) {
      try {
        if (model.name == "empty") {
          return@withContext Result.failure(IllegalStateException("请先在模型中心下载并选择一个本地模型。"))
        }
        while (model.instance == null) {
          delay(100)
        }
        delay(200)
        suspendCancellableCoroutine { continuation ->
          val scope = CoroutineScope(Dispatchers.Default)
          val responseBuilder = StringBuilder()
          model.runtimeHelper.runInference(
            model = model,
            input = prompt,
            resultListener = { partialResult, done, _ ->
              if (!partialResult.startsWith("<ctrl")) {
                responseBuilder.append(partialResult)
              }
              if (done && continuation.isActive) {
                val response = processLlmResponse(responseBuilder.toString()).trim()
                if (response.isEmpty()) {
                  continuation.resume(
                    Result.failure(IllegalStateException("模型没有返回内容，请尝试缩短输入或换一个模型。"))
                  )
                } else {
                  continuation.resume(Result.success(response))
                }
              }
            },
            cleanUpListener = {
              if (continuation.isActive) {
                continuation.resume(
                  Result.failure(IllegalStateException("推理被中断，请重试。"))
                )
              }
            },
            onError = { error ->
              if (continuation.isActive) {
                continuation.resume(
                  Result.failure(IllegalStateException(toChineseError(error)))
                )
              }
            },
            coroutineScope = scope,
          )
          continuation.invokeOnCancellation { model.runtimeHelper.stopResponse(model) }
        }
      } catch (e: Exception) {
        Result.failure(IllegalStateException(toChineseError(e.message ?: ""), e))
      }
    }

  private fun toChineseError(raw: String): String {
    val message = raw.ifBlank { "未知错误" }
    return when {
      message.contains("memory", ignoreCase = true) -> "当前设备内存可能不足，请尝试更小的模型。"
      message.contains("download", ignoreCase = true) -> "模型文件不可用，请先在模型中心重新下载。"
      message.contains("timeout", ignoreCase = true) -> "本地推理超时，请缩短输入后重试。"
      else -> "本地模型运行失败：$message"
    }
  }
}
