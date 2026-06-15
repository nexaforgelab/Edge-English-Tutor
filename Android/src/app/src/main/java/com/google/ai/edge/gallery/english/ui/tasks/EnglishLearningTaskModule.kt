/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.ui.tasks

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.google.ai.edge.gallery.customtasks.common.CustomTask
import com.google.ai.edge.gallery.customtasks.common.CustomTaskData
import com.google.ai.edge.gallery.customtasks.common.CustomTaskDataForBuiltinTask
import com.google.ai.edge.gallery.data.Category
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.english.domain.EnglishTaskIds
import com.google.ai.edge.gallery.english.domain.SpeakingScenario
import com.google.ai.edge.gallery.english.domain.TutorMode
import com.google.ai.edge.gallery.english.prompts.EnglishTutorPrompts
import com.google.ai.edge.gallery.english.ui.common.EnglishSingleTurnScreen
import com.google.ai.edge.gallery.english.ui.common.EnglishSingleTurnType
import com.google.ai.edge.gallery.english.ui.common.EnglishLearningViewModel
import com.google.ai.edge.gallery.runtime.runtimeHelper
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageAudioClip
import com.google.ai.edge.gallery.ui.common.chat.ChatMessageText
import com.google.ai.edge.gallery.ui.common.chat.ChatSide
import com.google.ai.edge.gallery.ui.llmchat.LlmChatScreen
import com.google.ai.edge.gallery.ui.llmchat.LlmChatViewModel
import com.google.ai.edge.gallery.ui.theme.emptyStateContent
import com.google.ai.edge.gallery.ui.theme.emptyStateTitle
import com.google.ai.edge.litertlm.Contents
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

abstract class EnglishBaseTask : CustomTask {
  override fun initializeModelFn(
    context: Context,
    coroutineScope: CoroutineScope,
    model: Model,
    systemInstruction: Contents?,
    onDone: (String) -> Unit,
  ) {
    model.runtimeHelper.initialize(
      context = context,
      model = model,
      taskId = task.id,
      supportImage = task.id == EnglishTaskIds.IMAGE && model.llmSupportImage,
      supportAudio =
        (task.id == EnglishTaskIds.LISTENING || task.id == EnglishTaskIds.SPEAKING) &&
          model.llmSupportAudio,
      onDone = onDone,
      coroutineScope = coroutineScope,
      systemInstruction = systemInstruction,
    )
  }

  override fun cleanUpModelFn(
    context: Context,
    coroutineScope: CoroutineScope,
    model: Model,
    onDone: () -> Unit,
  ) {
    model.runtimeHelper.cleanUp(model = model, onDone = onDone)
  }
}

class EnglishTutorChatTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.TUTOR_CHAT,
      label = "AI 英语教练",
      category = Category.LLM,
      icon = Icons.AutoMirrored.Outlined.Chat,
      models = mutableListOf(),
      description = "像聊天一样练英语，获得中文解释、重点表达和替代表达。",
      shortDescription = "聊天式英语学习",
      defaultSystemPrompt = EnglishTutorPrompts.tutorSystemPrompt(),
    )

  @Composable
  override fun MainScreen(data: Any) {
    val myData = data as CustomTaskDataForBuiltinTask
    val viewModel: LlmChatViewModel = hiltViewModel()
    val learningViewModel: EnglishLearningViewModel = hiltViewModel()
    var selectedMode by remember { mutableStateOf(TutorMode.FREE_CHAT) }
    val systemPrompt = EnglishTutorPrompts.tutorSystemPrompt(selectedMode)
    LaunchedEffect(systemPrompt) { viewModel.setUISystemPrompt(systemPrompt) }
    LlmChatScreen(
      modelManagerViewModel = myData.modelManagerViewModel,
      navigateUp = myData.onNavUp,
      taskId = task.id,
      viewModel = viewModel,
      allowEditingSystemPrompt = false,
      curSystemPrompt = systemPrompt,
      composableBelowMessageList = { model ->
        TutorModeBar(
          selected = selectedMode,
          onSelected = { mode ->
            selectedMode = mode
            viewModel.applySystemPromptChange(
              task = task,
              model = model,
              newPrompt = EnglishTutorPrompts.tutorSystemPrompt(mode),
              systemPromptUpdatedMessage = "已切换到「${mode.label}」。",
            )
          },
        )
      },
      emptyStateComposable = {
        Box(modifier = Modifier.fillMaxSize()) {
          Column(
            modifier =
              Modifier.align(Alignment.Center).padding(horizontal = 40.dp).padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text("AI 英语教练", style = emptyStateTitle)
            Text(
              "输入中文或英文，模型会给出自然表达、中文解释和练习建议。",
              style = emptyStateContent,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      },
      onGenerateResponseDone = { model ->
        val messages = viewModel.uiState.value.messagesByModel[model.name].orEmpty()
        val lastUser =
          messages.lastOrNull { it is ChatMessageText && it.side == ChatSide.USER }
            as? ChatMessageText
        val lastAgent =
          messages.lastOrNull { it is ChatMessageText && it.side == ChatSide.AGENT }
            as? ChatMessageText
        learningViewModel.saveChatExchange(
          model = model,
          input = lastUser?.content.orEmpty(),
          output = lastAgent?.content.orEmpty(),
        )
      },
    )
  }
}

@Composable
private fun TutorModeBar(selected: TutorMode, onSelected: (TutorMode) -> Unit) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    TutorMode.entries.forEach { mode ->
      FilterChip(
        selected = selected == mode,
        onClick = { onSelected(mode) },
        label = { Text(mode.label) },
      )
    }
  }
}

class EnglishGrammarTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.GRAMMAR,
      label = "语法纠错",
      category = Category.LLM,
      icon = Icons.Outlined.EditNote,
      models = mutableListOf(),
      description = "修正英文句子，解释错误点并给出更自然的表达。",
      shortDescription = "纠错和改写",
    )

  @Composable
  override fun MainScreen(data: Any) {
    EnglishSingleTurnScreen(taskModelManager(data), EnglishSingleTurnType.GRAMMAR)
  }
}

class EnglishVocabularyTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.VOCABULARY,
      label = "单词记忆",
      category = Category.LLM,
      icon = Icons.Outlined.Translate,
      models = mutableListOf(),
      description = "为单词生成释义、例句、搭配、近义词和记忆提示。",
      shortDescription = "AI 单词卡",
    )

  @Composable
  override fun MainScreen(data: Any) {
    EnglishSingleTurnScreen(taskModelManager(data), EnglishSingleTurnType.VOCABULARY)
  }
}

class EnglishSpeakingTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.SPEAKING,
      label = "口语陪练",
      category = Category.LLM,
      icon = Icons.Outlined.RecordVoiceOver,
      models = mutableListOf(),
      description = "按场景改写口语回答，给出自然表达和评分。",
      shortDescription = "场景口语练习",
      defaultSystemPrompt = EnglishTutorPrompts.speakingSystemPrompt(SpeakingScenario.DAILY),
    )

  @Composable
  override fun MainScreen(data: Any) {
    val myData = data as CustomTaskDataForBuiltinTask
    val viewModel: LlmChatViewModel = hiltViewModel()
    val learningViewModel: EnglishLearningViewModel = hiltViewModel()
    var selectedScenario by remember { mutableStateOf(SpeakingScenario.DAILY) }
    val systemPrompt = EnglishTutorPrompts.speakingSystemPrompt(selectedScenario)
    LaunchedEffect(systemPrompt) { viewModel.setUISystemPrompt(systemPrompt) }
    LlmChatScreen(
      modelManagerViewModel = myData.modelManagerViewModel,
      navigateUp = myData.onNavUp,
      taskId = task.id,
      viewModel = viewModel,
      curSystemPrompt = systemPrompt,
      showAudioPicker = true,
      composableBelowMessageList = { model ->
        SpeakingScenarioBar(
          selected = selectedScenario,
          onSelected = { scenario ->
            selectedScenario = scenario
            viewModel.applySystemPromptChange(
              task = task,
              model = model,
              newPrompt = EnglishTutorPrompts.speakingSystemPrompt(scenario),
              systemPromptUpdatedMessage = "已切换到「${scenario.label}」。",
            )
          },
        )
      },
      emptyStateComposable = {
        LearningChatEmptyState(
          title = "口语陪练",
          content = "选择场景后输入回答；支持音频的模型会显示录音入口，并给出转写、纠错、自然表达和评分。",
        )
      },
      onGenerateResponseDone = { model ->
        learningViewModel.saveSpeakingExchange(
          model = model,
          scenario = selectedScenario,
          input = lastUserInput(viewModel, model),
          output = lastAgentText(viewModel, model),
        )
      },
    )
  }
}

@Composable
private fun SpeakingScenarioBar(
  selected: SpeakingScenario,
  onSelected: (SpeakingScenario) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    SpeakingScenario.entries.forEach { scenario ->
      FilterChip(
        selected = selected == scenario,
        onClick = { onSelected(scenario) },
        label = { Text(scenario.label) },
      )
    }
  }
}

class EnglishListeningTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.LISTENING,
      label = "听力精听",
      category = Category.LLM,
      icon = Icons.Outlined.Headphones,
      models = mutableListOf(),
      description = "将英文转写拆句讲解，生成关键词、连读弱读提示和听写题。",
      shortDescription = "逐句精听",
      defaultSystemPrompt = EnglishTutorPrompts.listeningSystemPrompt(),
    )

  @Composable
  override fun MainScreen(data: Any) {
    val myData = data as CustomTaskDataForBuiltinTask
    val viewModel: LlmChatViewModel = hiltViewModel()
    val learningViewModel: EnglishLearningViewModel = hiltViewModel()
    LaunchedEffect(task) { viewModel.setUISystemPrompt(task.defaultSystemPrompt) }
    LlmChatScreen(
      modelManagerViewModel = myData.modelManagerViewModel,
      navigateUp = myData.onNavUp,
      taskId = task.id,
      viewModel = viewModel,
      curSystemPrompt = task.defaultSystemPrompt,
      showAudioPicker = true,
      emptyStateComposable = {
        LearningChatEmptyState(
          title = "听力精听",
          content = "添加音频或粘贴英文转写，模型会生成逐句讲解、关键词和听写练习。",
        )
      },
      onGenerateResponseDone = { model ->
        learningViewModel.saveChatExchange(
          model = model,
          input = lastUserInput(viewModel, model),
          output = lastAgentText(viewModel, model),
          type = "listening",
          title = "听力精听",
        )
      },
    )
  }
}

class EnglishReadingTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.READING,
      label = "阅读理解",
      category = Category.LLM,
      icon = Icons.AutoMirrored.Outlined.MenuBook,
      models = mutableListOf(),
      description = "分析文章难度、生词、长难句、阅读题和中文讲解。",
      shortDescription = "文章精读",
    )

  @Composable
  override fun MainScreen(data: Any) {
    EnglishSingleTurnScreen(taskModelManager(data), EnglishSingleTurnType.READING)
  }
}

class EnglishCourseGeneratorTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.COURSE_GENERATOR,
      label = "AI 智能造课",
      category = Category.LLM,
      icon = Icons.Outlined.AutoAwesome,
      models = mutableListOf(),
      description = "输入任意真实场景，自动生成配图说明、情景故事、句型、对话、知识点和跟读脚本。",
      shortDescription = "自动生成场景课",
    )

  @Composable
  override fun MainScreen(data: Any) {
    SafeCourseGeneratorScreen()
  }
}

@Composable
private fun SafeCourseGeneratorScreen() {
  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Text(
      "AI 智能造课",
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      "这台设备上的端侧模型初始化会触发原生崩溃。课程生成已改为安全的本地智能生成，请回到“练习”页，使用顶部的智能课程工作台或“一键生成新课”。",
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      "输入任意场景后，应用会直接生成情景故事、常用句型、对话、知识点、跟读脚本和练习任务。",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

class EnglishImageTask @Inject constructor() : EnglishBaseTask() {
  override val task: Task =
    Task(
      id = EnglishTaskIds.IMAGE,
      label = "图片学英语",
      category = Category.LLM,
      icon = Icons.Outlined.Collections,
      models = mutableListOf(),
      description = "看图生成英文描述、关键词、常用句子和对话练习。",
      shortDescription = "看图学表达",
      defaultSystemPrompt = EnglishTutorPrompts.imageLearningSystemPrompt(),
    )

  @Composable
  override fun MainScreen(data: Any) {
    val myData = data as CustomTaskDataForBuiltinTask
    val viewModel: LlmChatViewModel = hiltViewModel()
    val learningViewModel: EnglishLearningViewModel = hiltViewModel()
    LaunchedEffect(task) { viewModel.setUISystemPrompt(task.defaultSystemPrompt) }
    LlmChatScreen(
      modelManagerViewModel = myData.modelManagerViewModel,
      navigateUp = myData.onNavUp,
      taskId = task.id,
      viewModel = viewModel,
      curSystemPrompt = task.defaultSystemPrompt,
      showImagePicker = true,
      emptyStateComposable = {
        LearningChatEmptyState(
          title = "图片学英语",
          content = "选择图片后输入学习要求，模型会生成图片描述、关键词、常用表达和情景对话。",
        )
      },
      onGenerateResponseDone = { model ->
        learningViewModel.saveChatExchange(
          model = model,
          input = lastUserInput(viewModel, model),
          output = lastAgentText(viewModel, model),
          type = "image",
          title = "图片学英语",
        )
      },
    )
  }
}

@Composable
private fun LearningChatEmptyState(title: String, content: String) {
  Box(modifier = Modifier.fillMaxSize()) {
    Column(
      modifier = Modifier.align(Alignment.Center).padding(horizontal = 40.dp).padding(bottom = 48.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(title, style = emptyStateTitle)
      Text(
        content,
        style = emptyStateContent,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

private fun lastUserInput(viewModel: LlmChatViewModel, model: Model): String {
  val messages = viewModel.uiState.value.messagesByModel[model.name].orEmpty()
  val lastUserText =
    (messages.lastOrNull { it is ChatMessageText && it.side == ChatSide.USER } as? ChatMessageText)
      ?.content
      .orEmpty()
  if (lastUserText.isNotBlank()) return lastUserText
  if (messages.any { it is ChatMessageAudioClip && it.side == ChatSide.USER }) return "音频输入"
  return if (messages.any { it is com.google.ai.edge.gallery.ui.common.chat.ChatMessageImage && it.side == ChatSide.USER }) {
    "图片输入"
  } else {
    ""
  }
}

private fun lastAgentText(viewModel: LlmChatViewModel, model: Model): String =
  (viewModel.uiState.value.messagesByModel[model.name].orEmpty()
      .lastOrNull { it is ChatMessageText && it.side == ChatSide.AGENT } as? ChatMessageText)
    ?.content
    .orEmpty()

private fun taskModelManager(data: Any) =
  when (data) {
    is CustomTaskData -> data.modelManagerViewModel
    is CustomTaskDataForBuiltinTask -> data.modelManagerViewModel
    else -> error("Unsupported task data type: ${data::class.java.name}")
  }

@Module
@InstallIn(SingletonComponent::class)
internal object EnglishLearningTaskModule {
  @Provides @IntoSet fun provideTutorTask(): CustomTask = EnglishTutorChatTask()

  @Provides @IntoSet fun provideGrammarTask(): CustomTask = EnglishGrammarTask()

  @Provides @IntoSet fun provideVocabularyTask(): CustomTask = EnglishVocabularyTask()

  @Provides @IntoSet fun provideSpeakingTask(): CustomTask = EnglishSpeakingTask()

  @Provides @IntoSet fun provideListeningTask(): CustomTask = EnglishListeningTask()

  @Provides @IntoSet fun provideReadingTask(): CustomTask = EnglishReadingTask()

  @Provides @IntoSet fun provideCourseGeneratorTask(): CustomTask = EnglishCourseGeneratorTask()

  @Provides @IntoSet fun provideImageTask(): CustomTask = EnglishImageTask()
}
