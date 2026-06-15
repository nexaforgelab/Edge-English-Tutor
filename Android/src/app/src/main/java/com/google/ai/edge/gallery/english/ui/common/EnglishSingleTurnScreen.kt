/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.ui.common

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.google.ai.edge.gallery.english.domain.SpeakingScenario
import com.google.ai.edge.gallery.english.domain.TutorMode
import com.google.ai.edge.gallery.ui.common.MarkdownText
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import kotlinx.coroutines.launch

enum class EnglishSingleTurnType {
  GRAMMAR,
  VOCABULARY,
  SPEAKING,
  LISTENING,
  READING,
  IMAGE,
  COURSE_GENERATOR,
}

@Composable
fun EnglishSingleTurnScreen(
  modelManagerViewModel: ModelManagerViewModel,
  type: EnglishSingleTurnType,
  modifier: Modifier = Modifier,
  viewModel: EnglishLearningViewModel = hiltViewModel(),
) {
  val modelManagerUiState by modelManagerViewModel.uiState.collectAsState()
  val selectedModel = modelManagerUiState.selectedModel
  val generationState by viewModel.generationState.collectAsState()
  var input by remember(type) { mutableStateOf("") }
  var scenario by remember { mutableStateOf(SpeakingScenario.DAILY) }
  var quickWord by remember { mutableStateOf("") }
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  Column(
    modifier = modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(type.title(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Text(
      "当前模型：${selectedModel.displayName.ifEmpty { selectedModel.name }}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (type == EnglishSingleTurnType.SPEAKING) {
      ScenarioChips(selected = scenario, onSelected = { scenario = it })
    }
    if (type == EnglishSingleTurnType.COURSE_GENERATOR) {
      CourseTopicChips(onSelected = { input = it })
    }

    OutlinedTextField(
      value = input,
      onValueChange = { input = it },
      label = { Text(type.inputLabel()) },
      minLines = if (type == EnglishSingleTurnType.VOCABULARY) 1 else 5,
      modifier = Modifier.fillMaxWidth().heightIn(min = if (type == EnglishSingleTurnType.VOCABULARY) 64.dp else 160.dp),
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
      Button(
        onClick = {
          when (type) {
            EnglishSingleTurnType.GRAMMAR -> viewModel.correctGrammar(selectedModel, input)
            EnglishSingleTurnType.VOCABULARY -> viewModel.generateVocabularyCard(selectedModel, input)
            EnglishSingleTurnType.SPEAKING -> viewModel.analyzeSpeaking(selectedModel, input, scenario)
            EnglishSingleTurnType.LISTENING -> viewModel.analyzeListening(selectedModel, input)
            EnglishSingleTurnType.READING -> viewModel.analyzeReading(selectedModel, input)
            EnglishSingleTurnType.IMAGE ->
              viewModel.generateTutorReply(
                selectedModel,
                "请先根据这段图片描述设计看图学英语练习：$input",
                TutorMode.CHINESE_EXPLANATION,
              )
            EnglishSingleTurnType.COURSE_GENERATOR -> viewModel.generateSceneCourse(selectedModel, input)
          }
        },
        enabled = !generationState.inProgress,
      ) {
        Text(type.actionLabel())
      }
      OutlinedButton(
        onClick = {
          if (generationState.input.isNotBlank()) input = generationState.input
        },
        enabled = generationState.input.isNotBlank() && !generationState.inProgress,
      ) {
        Text("重新编辑")
      }
    }

    when {
      generationState.inProgress -> {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          CircularProgressIndicator(modifier = Modifier.padding(vertical = 8.dp))
          Text("生成中...")
        }
      }
      generationState.error.isNotBlank() -> {
        Text(
          generationState.error,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
      generationState.output.isNotBlank() -> {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { copyToClipboard(context, generationState.output) }) {
            Text("复制结果")
          }
          OutlinedButton(
            onClick = {
              when (type) {
                EnglishSingleTurnType.GRAMMAR -> viewModel.correctGrammar(selectedModel, generationState.input)
                EnglishSingleTurnType.VOCABULARY ->
                  viewModel.generateVocabularyCard(selectedModel, generationState.input)
                EnglishSingleTurnType.SPEAKING ->
                  viewModel.analyzeSpeaking(selectedModel, generationState.input, scenario)
                EnglishSingleTurnType.LISTENING ->
                  viewModel.analyzeListening(selectedModel, generationState.input)
                EnglishSingleTurnType.READING -> viewModel.analyzeReading(selectedModel, generationState.input)
                EnglishSingleTurnType.IMAGE ->
                  viewModel.generateTutorReply(
                    selectedModel,
                    "请先根据这段图片描述设计看图学英语练习：${generationState.input}",
                    TutorMode.CHINESE_EXPLANATION,
                  )
                EnglishSingleTurnType.COURSE_GENERATOR ->
                  viewModel.generateSceneCourse(selectedModel, generationState.input)
              }
            },
          ) {
            Text("重新生成")
          }
          OutlinedButton(
            onClick = {
              generationState.savedSessionId?.let {
                viewModel.setSessionFavorite(it, !generationState.isFavorite)
              }
            },
            enabled = generationState.savedSessionId != null,
          ) {
            Text(if (generationState.isFavorite) "取消收藏" else "收藏结果")
          }
        }
        Text(
          "结果已保存到学习历史。",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth(),
        ) {
          OutlinedTextField(
            value = quickWord,
            onValueChange = { quickWord = it },
            label = { Text("加入单词本") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = {
              val word = quickWord.trim()
              if (word.isNotBlank()) {
                scope.launch {
                  viewModel.addVocabularyWord(word)
                  quickWord = ""
                }
              }
            },
            enabled = quickWord.isNotBlank(),
          ) {
            Text("添加")
          }
        }
        MarkdownText(generationState.output, modifier = Modifier.fillMaxWidth())
      }
      else -> {
        Text(
          type.emptyText(),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }
  }
}

@Composable
private fun CourseTopicChips(onSelected: (String) -> Unit) {
  val suggestions =
    listOf(
      "第一次参加英文站会，想自然汇报进度",
      "外卖送错了，如何礼貌投诉并要求重送",
      "在国外医院描述症状并预约检查",
      "租房看房时询问押金、合同和维修",
      "和外国同事小聊周末但不尴尬",
      "机场转机延误，询问改签和行李",
    )
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("快速生成主题", style = MaterialTheme.typography.titleSmall)
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      suggestions.take(3).forEach { topic ->
        FilterChip(selected = false, onClick = { onSelected(topic) }, label = { Text(topic) })
      }
    }
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      suggestions.drop(3).forEach { topic ->
        FilterChip(selected = false, onClick = { onSelected(topic) }, label = { Text(topic) })
      }
    }
  }
}

@Composable
private fun ScenarioChips(selected: SpeakingScenario, onSelected: (SpeakingScenario) -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("场景", style = MaterialTheme.typography.titleSmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SpeakingScenario.entries.take(4).forEach { scenario ->
        FilterChip(
          selected = selected == scenario,
          onClick = { onSelected(scenario) },
          label = { Text(scenario.label) },
        )
      }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      SpeakingScenario.entries.drop(4).take(4).forEach { scenario ->
        FilterChip(
          selected = selected == scenario,
          onClick = { onSelected(scenario) },
          label = { Text(scenario.label) },
        )
      }
    }
  }
}

private fun EnglishSingleTurnType.title(): String =
  when (this) {
    EnglishSingleTurnType.GRAMMAR -> "语法纠错"
    EnglishSingleTurnType.VOCABULARY -> "单词记忆"
    EnglishSingleTurnType.SPEAKING -> "口语陪练"
    EnglishSingleTurnType.LISTENING -> "听力精听"
    EnglishSingleTurnType.READING -> "阅读理解"
    EnglishSingleTurnType.IMAGE -> "图片学英语"
    EnglishSingleTurnType.COURSE_GENERATOR -> "AI 智能造课"
  }

private fun EnglishSingleTurnType.inputLabel(): String =
  when (this) {
    EnglishSingleTurnType.GRAMMAR -> "输入英文句子或段落"
    EnglishSingleTurnType.VOCABULARY -> "输入单词"
    EnglishSingleTurnType.SPEAKING -> "输入你的口语回答"
    EnglishSingleTurnType.LISTENING -> "粘贴英文转写文本"
    EnglishSingleTurnType.READING -> "粘贴英文文章"
    EnglishSingleTurnType.IMAGE -> "输入图片内容描述"
    EnglishSingleTurnType.COURSE_GENERATOR -> "输入想学习的场景、身份、目标或难度"
  }

private fun EnglishSingleTurnType.actionLabel(): String =
  when (this) {
    EnglishSingleTurnType.GRAMMAR -> "开始纠错"
    EnglishSingleTurnType.VOCABULARY -> "生成单词卡"
    EnglishSingleTurnType.SPEAKING -> "开始陪练"
    EnglishSingleTurnType.LISTENING -> "开始精听"
    EnglishSingleTurnType.READING -> "分析文章"
    EnglishSingleTurnType.IMAGE -> "生成练习"
    EnglishSingleTurnType.COURSE_GENERATOR -> "生成场景课"
  }

private fun EnglishSingleTurnType.emptyText(): String =
  when (this) {
    EnglishSingleTurnType.COURSE_GENERATOR -> "输入一个真实场景，AI 会生成配图说明、情景故事、句型、对话、知识点、跟读脚本和课后陪练任务。"
    EnglishSingleTurnType.IMAGE -> "输入图片描述后可生成看图表达练习。"
    EnglishSingleTurnType.LISTENING -> "粘贴英文转写文本后可生成精听练习。"
    else -> "输入内容后即可调用本地模型生成学习结果。"
  }

private fun copyToClipboard(context: Context, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  clipboard.setPrimaryClip(ClipData.newPlainText("english_result", text))
}
