/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.ModelTraining
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.google.ai.edge.gallery.data.Model
import com.google.ai.edge.gallery.data.ModelDownloadStatusType
import com.google.ai.edge.gallery.data.Task
import com.google.ai.edge.gallery.english.data.db.StudyStatEntity
import com.google.ai.edge.gallery.english.data.db.VocabularyItemEntity
import com.google.ai.edge.gallery.english.domain.EnglishTaskIds
import com.google.ai.edge.gallery.english.ui.common.EnglishLearningViewModel
import com.google.ai.edge.gallery.ui.common.tos.TosViewModel
import com.google.ai.edge.gallery.ui.modelmanager.ModelManagerViewModel
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import java.text.DecimalFormat
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.launch

private enum class EnglishTab(val label: String, val icon: ImageVector) {
  HOME("首页", Icons.Outlined.School),
  PRACTICE("练习", Icons.Outlined.AutoAwesome),
  WORDS("单词", Icons.Outlined.Bookmarks),
  MODELS("模型", Icons.Outlined.ModelTraining),
  PROFILE("我的", Icons.Outlined.Person),
}

private data class LearningEntry(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val taskId: String,
)

private data class PassiveLesson(
  val id: String,
  val title: String,
  val scene: String,
  val duration: String,
  val level: String,
  val outcome: String,
  val story: String,
  val pattern: String,
  val phrases: List<Pair<String, String>>,
  val lines: List<DialogueLine>,
  val knowledge: List<KnowledgeCard>,
  val taskId: String,
  val icon: ImageVector,
  val track: String = "日常",
  val recommendation: String = "适合作为今天的短课，先听再跟读。",
  val imageHint: String = "真实生活场景配图",
  val practiceSteps: List<String> = emptyList(),
  val mistakeAlerts: List<String> = emptyList(),
  val shadowing: List<String> = emptyList(),
  val challenge: String = "",
)

private data class DialogueLine(
  val speaker: String,
  val english: String,
  val chinese: String,
)

private data class KnowledgeCard(
  val title: String,
  val body: String,
)

private const val TAG = "EdgeEnglishHome"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  modelManagerViewModel: ModelManagerViewModel,
  tosViewModel: TosViewModel,
  navigateToTaskScreen: (Task) -> Unit,
  onModelsClicked: () -> Unit,
  onNotificationsClicked: () -> Unit,
  enableAnimation: Boolean,
  modifier: Modifier = Modifier,
) {
  val modelUiState by modelManagerViewModel.uiState.collectAsState()
  val learningViewModel: EnglishLearningViewModel = hiltViewModel()
  val sessions by learningViewModel.recentSessions.collectAsState()
  val vocabulary by learningViewModel.vocabulary.collectAsState()
  val stats by learningViewModel.studyStats.collectAsState()
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  val openEnglishTask: (String) -> Unit = { taskId ->
    if (taskId == EnglishTaskIds.COURSE_GENERATOR) {
      selectedTab = EnglishTab.PRACTICE.ordinal
    } else {
      navigateToEnglishTask(modelManagerViewModel, taskId, navigateToTaskScreen)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
        title = {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("端侧英语教练", style = MaterialTheme.typography.titleMedium)
            Text(
              "Edge English Tutor",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      )
    },
    bottomBar = {
      NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        EnglishTab.entries.forEachIndexed { index, tab ->
          NavigationBarItem(
            selected = selectedTab == index,
            onClick = {
              if (tab == EnglishTab.MODELS) {
                selectedTab = index
              } else {
                selectedTab = index
              }
            },
            icon = { Icon(tab.icon, contentDescription = null) },
            label = { Text(tab.label) },
          )
        }
      }
    },
  ) { innerPadding ->
    val contentModifier =
      Modifier.fillMaxSize()
        .padding(innerPadding)
        .background(MaterialTheme.colorScheme.background)
    when (EnglishTab.entries[selectedTab]) {
      EnglishTab.HOME ->
        DashboardPage(
          modifier = contentModifier,
          stats = stats.firstOrNull { it.date == LocalDate.now().toString() },
          vocabularyCount = vocabulary.size,
          masteredWordCount = vocabulary.count { it.masteryLevel == "mastered" },
          streakDays = calculateStreak(stats),
          currentModel = resolveCurrentModel(modelManagerViewModel, learningViewModel),
          onModelsClicked = onModelsClicked,
          onEntryClicked = openEnglishTask,
        )
      EnglishTab.PRACTICE ->
        PracticePage(
          modifier = contentModifier,
          onEntryClicked = openEnglishTask,
        )
      EnglishTab.WORDS ->
        VocabularyPage(
          modifier = contentModifier,
          words = vocabulary,
          onGenerateCard = {
            navigateToEnglishTask(
              modelManagerViewModel,
              EnglishTaskIds.VOCABULARY,
              navigateToTaskScreen,
            )
          },
          onAddWord = { word ->
            scope.launch { learningViewModel.addVocabularyWord(word) }
          },
          onToggleFavorite = learningViewModel::setVocabularyFavorite,
          onUpdateMastery = learningViewModel::updateVocabularyMastery,
          onDeleteWord = learningViewModel::deleteVocabulary,
          onExport = {
            scope.launch {
              val csv = learningViewModel.exportVocabularyCsv()
              copyToClipboard(context, "edge_english_words.csv", csv)
            }
          },
        )
      EnglishTab.MODELS ->
        ModelCenterPage(
          modifier = contentModifier,
          modelManagerViewModel = modelManagerViewModel,
          learningViewModel = learningViewModel,
          onOpenFullModelCenter = onModelsClicked,
        )
      EnglishTab.PROFILE ->
        ProfilePage(
          modifier = contentModifier,
          stats = stats,
          sessions = sessions,
          onOpenModelCenter = onModelsClicked,
          onToggleFavorite = learningViewModel::setSessionFavorite,
          onClearHistory = learningViewModel::clearLearningHistory,
        )
    }
  }
}

@Composable
private fun DashboardPage(
  stats: StudyStatEntity?,
  vocabularyCount: Int,
  masteredWordCount: Int,
  streakDays: Int,
  currentModel: Model?,
  onModelsClicked: () -> Unit,
  onEntryClicked: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val lessons = passiveLessons()
  val speakEnglish = rememberEnglishSpeaker()
  val dailyLesson = lessons[LocalDate.now().dayOfYear % lessons.size]
  var selectedLessonId by remember { mutableStateOf(dailyLesson.id) }
  val selectedLesson = lessons.firstOrNull { it.id == selectedLessonId } ?: lessons.first()

  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PageIntro(
        title = "打开就学",
        subtitle = "今日课程已排好，先听英文，再看句型，最后交给 AI 陪练。",
      )
    }
    item {
      DailyLessonCard(
        lesson = selectedLesson,
        onStartPractice = { onEntryClicked(selectedLesson.taskId) },
        onSpeakLesson = { speakEnglish(selectedLesson.spokenScript()) },
      )
    }
    item {
      SmartLearningPlanCard(
        lessons = lessons,
        onGenerateCourse = { onEntryClicked(EnglishTaskIds.COURSE_GENERATOR) },
      )
    }
    item {
      TodayProgressCard(
        stats = stats,
        vocabularyCount = vocabularyCount,
        masteredWordCount = masteredWordCount,
        streakDays = streakDays,
      )
    }
    item {
      LessonScriptCard(lesson = selectedLesson, onSpeak = speakEnglish)
    }
    item {
      Text("今天先记住这 3 句", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(selectedLesson.lines) { line ->
      DialogueLineCard(line = line, onSpeak = speakEnglish)
    }
    item {
      Text("顺手学一个规则", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(selectedLesson.knowledge) { item ->
      KnowledgePointCard(item = item)
    }
    item {
      LearningChecklistCard(lesson = selectedLesson)
    }
    item {
      Text("更多懒人场景课", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(lessons) { lesson ->
      PassiveLessonRow(
        lesson = lesson,
        selected = lesson.id == selectedLesson.id,
        onClick = { selectedLessonId = lesson.id },
      )
    }
    item {
      CurrentModelCard(currentModel = currentModel, onModelsClicked = onModelsClicked)
    }
    item {
      Text("学完再用 AI 加练", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(homeEntries()) { entry ->
      FeatureRow(entry = entry, onClick = { onEntryClicked(entry.taskId) })
    }
  }
}

@Composable
private fun PracticePage(modifier: Modifier = Modifier, onEntryClicked: (String) -> Unit) {
  val baseLessons = remember { passiveLessons() }
  val generatedLessons = remember { mutableStateListOf<PassiveLesson>() }
  val lessons = generatedLessons + baseLessons
  val speakEnglish = rememberEnglishSpeaker()
  val tracks = remember(lessons) { listOf("全部") + lessons.map { it.track }.distinct() }
  var selectedTrack by remember { mutableStateOf("全部") }
  val filteredLessons =
    remember(lessons, selectedTrack) {
      if (selectedTrack == "全部") lessons else lessons.filter { it.track == selectedTrack }
    }
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      PageIntro(
        title = "场景课程",
        subtitle = "生活、职场、旅行、应急都排好了；想学别的，让 AI 现做一节。",
      )
    }
    item {
      CourseLibraryStatsCard(
        totalCount = lessons.size,
        trackCount = tracks.size - 1,
        generatedCount = generatedLessons.size,
      )
    }
    item {
      CourseGeneratorCard(
        onGenerateCourse = {
          generatedLessons.add(
            0,
            buildSmartGeneratedLesson(
              "一节适合今天学习的真实场景英语课",
              generatedLessons.size + 1,
            ),
          )
          selectedTrack = "全部"
        }
      )
    }
    item {
      SmartCourseBuilderCard(
        generatedCount = generatedLessons.size,
        onGenerate = { topic ->
          generatedLessons.add(0, buildSmartGeneratedLesson(topic, generatedLessons.size + 1))
          selectedTrack = "全部"
        },
      )
    }
    item {
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        tracks.forEach { track ->
          FilterChip(
            selected = selectedTrack == track,
            onClick = { selectedTrack = track },
            label = { Text(track) },
          )
        }
      }
    }
    items(filteredLessons) { lesson ->
      CourseOverviewCard(
        lesson = lesson,
        onPractice = { onEntryClicked(lesson.taskId) },
        onSpeak = { speakEnglish(lesson.spokenScript()) },
      )
    }
    item {
      Text("自由工具", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
    items(practiceEntries()) { entry ->
      FeatureRow(entry = entry, onClick = { onEntryClicked(entry.taskId) })
    }
  }
}

@Composable
private fun PageIntro(title: String, subtitle: String) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      title,
      style = MaterialTheme.typography.headlineSmall,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Text(
      subtitle,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun CourseLibraryStatsCard(totalCount: Int, trackCount: Int, generatedCount: Int) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Row(
      Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      SmallStatCell("课程", "${totalCount} 节", Modifier.weight(1f))
      SmallStatCell("主题", "${trackCount} 类", Modifier.weight(1f))
      SmallStatCell("生成", "${generatedCount} 节", Modifier.weight(1f))
    }
  }
}

@Composable
private fun DailyLessonCard(
  lesson: PassiveLesson,
  onStartPractice: () -> Unit,
  onSpeakLesson: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AssistChip(onClick = {}, label = { Text("今日推荐") })
        Text("${lesson.duration} · ${lesson.level}", style = MaterialTheme.typography.labelLarge)
      }
      Text(
        lesson.title,
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      SceneIllustration(lesson = lesson)
      Text(
        lesson.outcome,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AssistChip(onClick = {}, label = { Text(lesson.scene) })
        AssistChip(onClick = {}, label = { Text(lesson.track) })
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onSpeakLesson,
        ) {
          Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("播放英文")
        }
        OutlinedButton(
          onClick = onStartPractice,
        ) {
          Text("AI 陪练")
        }
      }
    }
  }
}

@Composable
private fun SmartLearningPlanCard(lessons: List<PassiveLesson>, onGenerateCourse: () -> Unit) {
  val nextLessons = lessons.drop(1).take(3)
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
          Text("智能学习路径", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "先高频生活，再职场表达；临时需求交给 AI 现做一节。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
      nextLessons.forEachIndexed { index, lesson ->
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Box(
            modifier =
              Modifier.size(34.dp)
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
          ) {
            Text("${index + 2}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
          }
          Column(Modifier.weight(1f)) {
            Text(lesson.title, fontWeight = FontWeight.Bold)
            Text(
              lesson.recommendation,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              style = MaterialTheme.typography.bodySmall,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
      Button(onClick = onGenerateCourse) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Text("AI 自动生成新课")
      }
    }
  }
}

@Composable
private fun TodayProgressCard(
  stats: StudyStatEntity?,
  vocabularyCount: Int,
  masteredWordCount: Int,
  streakDays: Int,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("今天只要完成 3 步", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        SmallStatCell("看课", "3 分钟", Modifier.weight(1f))
        SmallStatCell("跟读", "3 句", Modifier.weight(1f))
        SmallStatCell("复现", "1 场景", Modifier.weight(1f))
      }
      Text(
        "当前记录：${stats?.studyMinutes ?: 0} 分钟 · 连续 $streakDays 天 · 单词 $masteredWordCount/$vocabularyCount",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
      )
    }
  }
}

@Composable
private fun LessonScriptCard(lesson: PassiveLesson, onSpeak: (String) -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(lesson.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("先看懂场景", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
      Text(lesson.story, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("今天的句型", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          lesson.pattern,
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
        SpeakButton(text = lesson.pattern, onSpeak = onSpeak)
      }
      lesson.phrases.forEach { (english, chinese) ->
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(english, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
          Text(chinese, color = MaterialTheme.colorScheme.onSurfaceVariant)
          SpeakButton(text = english, onSpeak = onSpeak)
        }
      }
      if (lesson.shadowing.isNotEmpty()) {
        Text("懒人跟读脚本", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        lesson.shadowing.take(4).forEach { sentence ->
          Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(sentence, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SpeakButton(text = sentence, onSpeak = onSpeak)
          }
        }
      }
    }
  }
}

@Composable
private fun DialogueLineCard(line: DialogueLine, onSpeak: (String) -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(line.speaker, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          line.english,
          modifier = Modifier.weight(1f),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        SpeakButton(text = line.english, onSpeak = onSpeak)
      }
      Text(line.chinese, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun KnowledgePointCard(item: KnowledgeCard) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      Text(item.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
  }
}

@Composable
private fun LearningChecklistCard(lesson: PassiveLesson) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("懒人复习清单", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      lesson.practiceSteps.take(4).forEachIndexed { index, step ->
        Text("${index + 1}. $step", color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (lesson.mistakeAlerts.isNotEmpty()) {
        Text("别踩坑", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        lesson.mistakeAlerts.take(3).forEach { alert ->
          Text("· $alert", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      if (lesson.challenge.isNotBlank()) {
        Text("最后 30 秒", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Text(lesson.challenge, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
private fun PassiveLessonRow(lesson: PassiveLesson, selected: Boolean, onClick: () -> Unit) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
      ),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(lesson.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(lesson.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
          "${lesson.track} · ${lesson.scene} · ${lesson.duration}",
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          style = MaterialTheme.typography.bodySmall,
        )
      }
      Text(if (selected) "学习中" else "查看", style = MaterialTheme.typography.labelMedium)
    }
  }
}

@Composable
private fun SmartCourseBuilderCard(generatedCount: Int, onGenerate: (String) -> Unit) {
  var topic by remember { mutableStateOf("") }
  val suggestions =
    listOf(
      "明天和外国客户开需求会",
      "孩子学校老师打电话沟通",
      "健身房私教体验课",
      "海外看牙描述疼痛",
      "机场行李丢失",
      "入职第一天自我介绍",
      "线上会议听不清对方",
      "酒店房间空调坏了",
      "客户临时增加需求",
      "药店买感冒药",
      "取包裹核对证件",
      "入境海关回答问题",
      "小组作业分工",
      "向老师申请延期",
      "家长会问孩子表现",
      "租车问保险和押金",
      "收到 offer 问福利",
      "线上故障向老板汇报",
    )
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(42.dp)
              .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Column(Modifier.weight(1f)) {
          Text("智能课程工作台", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            if (generatedCount == 0) "不用等模型，输入场景即可生成一节可播放课程。"
            else "已生成 $generatedCount 节临时课程，新的会排在最前面。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        suggestions.forEach { suggestion ->
          FilterChip(
            selected = topic == suggestion,
            onClick = { topic = suggestion },
            label = { Text(suggestion) },
          )
        }
      }
      OutlinedTextField(
        value = topic,
        onValueChange = { topic = it },
        label = { Text("想学什么真实场景") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Button(
        onClick = {
          val cleanTopic =
            topic.trim().ifBlank {
              suggestions[(System.currentTimeMillis() % suggestions.size).toInt()]
            }
          onGenerate(cleanTopic)
          topic = ""
        },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(if (topic.isBlank()) "随机生成一节" else "立即生成课程")
      }
    }
  }
}

@Composable
private fun CourseGeneratorCard(onGenerateCourse: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
          Text("AI 自动生成场景课", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "直接生成完整课程讲义、情景对话、跟读脚本和练习任务，不用先进入模型页。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
      Button(onClick = onGenerateCourse) { Text("一键生成新课") }
    }
  }
}

@Composable
private fun CourseOverviewCard(
  lesson: PassiveLesson,
  onPractice: () -> Unit,
  onSpeak: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(lesson.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
          Text(lesson.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            "${lesson.track} · ${lesson.scene} · ${lesson.duration} · ${lesson.level}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }
      SceneIllustration(lesson = lesson)
      Text(lesson.outcome, color = MaterialTheme.colorScheme.onSurfaceVariant)
      if (lesson.practiceSteps.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          lesson.practiceSteps.take(3).forEachIndexed { index, step ->
            Text(
              "${index + 1}. $step",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Text(
        lesson.lines.first().english,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(lesson.lines.first().chinese, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onSpeak) {
          Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("播放")
        }
        OutlinedButton(onClick = onPractice) { Text("学完用 AI 演练") }
      }
    }
  }
}

@Composable
private fun SceneIllustration(lesson: PassiveLesson, inverted: Boolean = false) {
  val containerColor =
    if (inverted) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
    else MaterialTheme.colorScheme.surfaceContainerHigh
  val contentColor =
    if (inverted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(86.dp)
        .background(containerColor, RoundedCornerShape(8.dp))
        .padding(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize(),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(52.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(lesson.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          lesson.scene,
          color = contentColor,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          lesson.imageHint,
          color = contentColor.copy(alpha = 0.82f),
          style = MaterialTheme.typography.bodySmall,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun SpeakButton(text: String, onSpeak: (String) -> Unit) {
  IconButton(onClick = { onSpeak(text) }, modifier = Modifier.size(36.dp)) {
    Icon(Icons.Outlined.RecordVoiceOver, contentDescription = "播放英文", tint = MaterialTheme.colorScheme.primary)
  }
}

@Composable
private fun rememberEnglishSpeaker(): (String) -> Unit {
  val context = LocalContext.current
  var ready by remember { mutableStateOf(false) }
  var speaker by remember { mutableStateOf<TextToSpeech?>(null) }
  DisposableEffect(context) {
    var tts: TextToSpeech? = null
    tts =
      TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS) {
          tts?.language = Locale.US
          selectBestEnglishVoice(tts)?.let { voice -> tts?.voice = voice }
          tts?.setSpeechRate(0.9f)
          tts?.setPitch(1.04f)
          ready = true
        }
      }
    speaker = tts
    onDispose {
      ready = false
      speaker?.stop()
      speaker?.shutdown()
      speaker = null
    }
  }
  return remember(ready, speaker) {
    { text: String ->
      val cleanText = text.trim()
      if (ready && cleanText.isNotEmpty()) {
        speaker?.let { tts -> speakNaturally(tts, cleanText) }
      }
    }
  }
}

private fun selectBestEnglishVoice(tts: TextToSpeech?): Voice? {
  val voices = tts?.voices ?: return null
  return voices
    .filter { it.locale.language == Locale.ENGLISH.language }
    .sortedWith(
      compareByDescending<Voice> { it.locale == Locale.US }
        .thenBy { it.isNetworkConnectionRequired }
        .thenByDescending { it.quality }
        .thenBy { it.latency }
    )
    .firstOrNull()
}

private fun speakNaturally(tts: TextToSpeech, text: String) {
  val pieces = splitForSpeech(text)
  if (pieces.isEmpty()) return
  tts.stop()
  pieces.forEachIndexed { index, piece ->
    val mode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
    tts.speak(piece, mode, Bundle(), "edge_english_piece_${piece.hashCode()}_$index")
    if (index < pieces.lastIndex) {
      tts.playSilentUtterance(180L, TextToSpeech.QUEUE_ADD, "edge_english_pause_$index")
    }
  }
}

private fun splitForSpeech(text: String): List<String> =
  text
    .replace("\n", ". ")
    .split(Regex("(?<=[.!?])\\s+"))
    .map { it.trim().trim('.', ' ', '\n', '\t') }
    .filter { it.isNotBlank() }
    .map { piece ->
      if (piece.endsWith("?") || piece.endsWith("!") || piece.endsWith(".")) piece else "$piece."
    }

@Composable
private fun VocabularyPage(
  words: List<VocabularyItemEntity>,
  onGenerateCard: () -> Unit,
  onAddWord: (String) -> Unit,
  onToggleFavorite: (Long, Boolean) -> Unit,
  onUpdateMastery: (Long, String) -> Unit,
  onDeleteWord: (Long) -> Unit,
  onExport: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var newWord by remember { mutableStateOf("") }
  var search by remember { mutableStateOf("") }
  val filteredWords =
    remember(words, search) {
      val query = search.trim()
      if (query.isBlank()) {
        words
      } else {
        words.filter {
          it.word.contains(query, ignoreCase = true) ||
            it.meaningZh.contains(query, ignoreCase = true) ||
            it.meaningEn.contains(query, ignoreCase = true)
        }
      }
    }
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("单词本", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedButton(onClick = onExport, enabled = words.isNotEmpty()) {
          Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("导出")
        }
      }
    }
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = newWord,
            onValueChange = { newWord = it },
            label = { Text("添加单词") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = {
                onAddWord(newWord)
                newWord = ""
              },
              enabled = newWord.isNotBlank(),
            ) {
              Text("保存")
            }
            OutlinedButton(onClick = onGenerateCard) { Text("AI 生成单词卡") }
          }
        }
      }
    }
    item {
      OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        label = { Text("搜索单词") },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    if (filteredWords.isEmpty()) {
      item { EmptyCard("还没有单词，先添加一个今天遇到的新词。") }
    } else {
      items(filteredWords) { item ->
        VocabularyCard(
          item = item,
          onToggleFavorite = { onToggleFavorite(item.id, !item.isFavorite) },
          onNextMastery = { onUpdateMastery(item.id, nextMastery(item.masteryLevel)) },
          onDelete = { onDeleteWord(item.id) },
        )
      }
    }
  }
}

@Composable
private fun VocabularyCard(
  item: VocabularyItemEntity,
  onToggleFavorite: () -> Unit,
  onNextMastery: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(Modifier.weight(1f)) {
          Text(item.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(masteryLabel(item.masteryLevel), style = MaterialTheme.typography.labelMedium)
        }
        IconButton(onClick = onToggleFavorite) {
          Icon(
            if (item.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
            contentDescription = null,
            tint = if (item.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      val meaning = item.meaningZh.ifBlank { item.meaningEn }.ifBlank { item.memoryTip }
      if (meaning.isNotBlank()) {
        Text(
          meaning,
          maxLines = 4,
          overflow = TextOverflow.Ellipsis,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onNextMastery) {
          Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("复习")
        }
        OutlinedButton(onClick = onDelete) {
          Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
          Text("删除")
        }
      }
    }
  }
}

@Composable
private fun ModelCenterPage(
  modelManagerViewModel: ModelManagerViewModel,
  learningViewModel: EnglishLearningViewModel,
  onOpenFullModelCenter: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val uiState by modelManagerViewModel.uiState.collectAsState()
  val defaultModelName = learningViewModel.defaultModelName()
  val models =
    remember(uiState.tasks, uiState.modelDownloadStatus) {
      modelManagerViewModel
        .getAllModels()
        .filter { it.isLlm }
        .distinctBy { it.name }
        .sortedBy { it.sizeInBytes.takeIf { size -> size > 0L } ?: Long.MAX_VALUE }
        .take(8)
    }
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("模型中心", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        TextButton(onClick = onOpenFullModelCenter) { Text("完整管理") }
      }
    }
    if (models.isEmpty()) {
      item { EmptyCard("模型列表加载中。") }
    } else {
      items(models) { model ->
        val status = uiState.modelDownloadStatus[model.name]?.status
        ModelSummaryCard(
          model = model,
          status = status,
          isDefault = model.name == defaultModelName,
          onDownload = { modelManagerViewModel.downloadModel(null, model) },
          onDelete = { modelManagerViewModel.deleteModel(model) },
          onSetDefault = { learningViewModel.setDefaultModelName(model.name) },
        )
      }
    }
  }
}

@Composable
private fun ProfilePage(
  stats: List<StudyStatEntity>,
  sessions: List<com.google.ai.edge.gallery.english.data.db.LearningSessionEntity>,
  onOpenModelCenter: () -> Unit,
  onToggleFavorite: (Long, Boolean) -> Unit,
  onClearHistory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text("我的", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    }
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("学习统计", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("累计学习 ${stats.sumOf { it.studyMinutes }} 分钟")
          Text("AI 教练 ${stats.sumOf { it.chatCount }} 次")
          Text("口语陪练 ${stats.sumOf { it.speakingCount }} 次")
          Text("语法纠错 ${stats.sumOf { it.grammarCount }} 次")
          Text("听力精听 ${stats.sumOf { it.listeningMinutes }} 分钟")
          Text("阅读理解 ${stats.sumOf { it.readingCount }} 次")
        }
      }
    }
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("本地数据与隐私", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text("学习内容保存在本机。联网仅用于模型下载与授权配置。")
          OutlinedButton(onClick = onOpenModelCenter) { Text("模型管理") }
          OutlinedButton(
            onClick = { context.startActivity(Intent(context, OssLicensesMenuActivity::class.java)) }
          ) {
            Text("Open Source Licenses / 开源许可")
          }
        }
      }
    }
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("学习历史", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        TextButton(onClick = onClearHistory, enabled = sessions.isNotEmpty()) { Text("清空") }
      }
    }
    if (sessions.isEmpty()) {
      item { EmptyCard("完成一次练习后，历史会保存在这里。") }
    } else {
      items(sessions.take(20)) { session ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
          Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(session.title, fontWeight = FontWeight.Bold)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(session.modelName, style = MaterialTheme.typography.labelMedium)
              TextButton(onClick = { onToggleFavorite(session.id, !session.isFavorite) }) {
                Text(if (session.isFavorite) "取消收藏" else "收藏")
              }
            }
            Text(
              session.outputText,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FeatureRow(entry: LearningEntry, onClick: () -> Unit) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(8.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier =
          Modifier.size(42.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(entry.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      }
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
          entry.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun CurrentModelCard(currentModel: Model?, onModelsClicked: () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    shape = RoundedCornerShape(8.dp),
  ) {
    Row(
      Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(Icons.Outlined.ModelTraining, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
      Column(Modifier.weight(1f)) {
        Text("当前模型", style = MaterialTheme.typography.labelMedium)
        Text(
          currentModel?.displayName?.ifEmpty { currentModel.name } ?: "尚未选择",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      TextButton(onClick = onModelsClicked) { Text("模型中心") }
    }
  }
}

@Composable
private fun SmallStatCell(label: String, value: String, modifier: Modifier = Modifier) {
  Column(
    modifier =
      modifier
        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp))
        .padding(10.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
    Text(value, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun ModelSummaryCard(
  model: Model,
  status: ModelDownloadStatusType?,
  isDefault: Boolean,
  onDownload: () -> Unit,
  onDelete: () -> Unit,
  onSetDefault: () -> Unit,
) {
  val downloaded = status == ModelDownloadStatusType.SUCCEEDED
  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f)) {
          Text(
            model.displayName.ifEmpty { model.name },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            "${formatBytes(model.sizeInBytes)} · 预计内存 ${formatBytes(model.minDeviceMemoryInGb?.let { it * 1024L * 1024L * 1024L } ?: model.totalBytes)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
          )
        }
        if (isDefault) {
          AssistChip(onClick = {}, label = { Text("默认") })
        }
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        modelUseTags(model).forEach { tag ->
          AssistChip(onClick = {}, label = { Text(tag) })
        }
      }
      if (status == ModelDownloadStatusType.FAILED) {
        Text(
          "下载失败，请检查网络或 Hugging Face 授权后重试。",
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!downloaded) {
          Button(onClick = onDownload) { Text("下载") }
        } else {
          OutlinedButton(onClick = onDelete) { Text("删除") }
          Button(onClick = onSetDefault, enabled = !isDefault) { Text("设为默认") }
        }
      }
    }
  }
}

@Composable
private fun EmptyCard(text: String) {
  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Text(
      text,
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

private fun resolveCurrentModel(
  modelManagerViewModel: ModelManagerViewModel,
  learningViewModel: EnglishLearningViewModel,
): Model? {
  val defaultName = learningViewModel.defaultModelName()
  if (defaultName.isNotBlank()) {
    modelManagerViewModel.getModelByName(defaultName)?.let { return it }
  }
  return modelManagerViewModel.getAllDownloadedModels().firstOrNull()
}

private fun navigateToEnglishTask(
  modelManagerViewModel: ModelManagerViewModel,
  taskId: String,
  navigateToTaskScreen: (Task) -> Unit,
) {
  val task = modelManagerViewModel.getTaskById(taskId)
  Log.d(TAG, "entry clicked taskId=$taskId found=${task != null}")
  if (task != null) {
    navigateToTaskScreen(task)
  }
}

private fun calculateStreak(stats: List<StudyStatEntity>): Int {
  val activeDates = stats.filter { it.studyMinutes > 0 }.map { it.date }.toSet()
  var streak = 0
  var cursor = LocalDate.now()
  while (activeDates.contains(cursor.toString())) {
    streak += 1
    cursor = cursor.minusDays(1)
  }
  return streak
}

private fun masteryLabel(level: String): String =
  when (level) {
    "learning" -> "学习中"
    "familiar" -> "熟悉"
    "mastered" -> "已掌握"
    else -> "新词"
  }

private fun nextMastery(level: String): String =
  when (level) {
    "new" -> "learning"
    "learning" -> "familiar"
    "familiar" -> "mastered"
    else -> "mastered"
  }

private fun modelUseTags(model: Model): List<String> {
  val tags = mutableListOf("聊天", "语法", "单词", "阅读")
  if (model.llmSupportImage) tags.add("图片")
  if (model.llmSupportAudio) tags.add("听力")
  tags.add(if (model.sizeInBytes in 1 until 1_000_000_000) "低内存" else "效果优先")
  return tags.take(6)
}

private fun PassiveLesson.spokenScript(): String =
  buildString {
    appendLine(pattern)
    lines.forEach { appendLine(it.english) }
    phrases.take(4).forEach { appendLine(it.first) }
    shadowing.take(4).forEach { appendLine(it) }
  }

private fun copyToClipboard(context: Context, label: String, text: String) {
  val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
  clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

private data class SmartCourseBlueprint(
  val track: String,
  val scene: String,
  val duration: String,
  val level: String,
  val pattern: String,
  val phrases: List<Pair<String, String>>,
  val lines: List<DialogueLine>,
  val knowledge: List<KnowledgeCard>,
  val icon: ImageVector,
  val taskId: String = EnglishTaskIds.SPEAKING,
  val practiceSteps: List<String> = emptyList(),
  val mistakeAlerts: List<String> = emptyList(),
  val shadowing: List<String> = emptyList(),
  val challenge: String = "",
)

private fun buildSmartGeneratedLesson(topic: String, index: Int): PassiveLesson {
  val cleanTopic = topic.trim().ifBlank { "真实生活沟通" }
  val blueprint = chooseSmartCourseBlueprint(cleanTopic)
  val title = "智能生成：${cleanTopic.take(16)}"
  val outcome =
    "围绕“$cleanTopic”生成一节可直接学习的场景课：先听英文，再记句型，最后用 AI 复现。"
  val story =
    "你马上会遇到“$cleanTopic”这个真实场景。课程先给你一个稳妥开口，再准备可替换表达，避免临场只会说简单词。"
  val imageHint = "根据“$cleanTopic”生成真实场景封面：人物正在沟通，桌面或环境里能看出具体任务。"
  val adaptivePhrases =
    listOf(
      "I'm here about $cleanTopic." to "我是来处理“$cleanTopic”这件事的。",
      "Could you walk me through the next step?" to "可以带我过一下下一步吗？",
      "Let me make sure I understand." to "我确认一下我理解对了。",
    )
  val adaptiveLines =
    listOf(
      DialogueLine("你", "I'm here about $cleanTopic, and I want to explain it clearly.", "我是来处理“$cleanTopic”的，我想把它说清楚。"),
      DialogueLine("对方", "Sure. What would you like to know first?", "当然。你想先了解什么？"),
      DialogueLine("你", "Could you walk me through the next step?", "可以带我过一下下一步吗？"),
    )
  val adaptiveKnowledge =
    listOf(
      KnowledgeCard("先把主题说出来", "I'm here about... 能快速告诉对方你为什么来，适合客服、职场、学校和医疗场景。"),
      KnowledgeCard("walk me through 很实用", "它表示“带我一步步过一下”，比 explain 更适合流程类问题。"),
    )
  val allPhrases = (blueprint.phrases + adaptivePhrases).distinctBy { it.first }.take(8)
  val allLines = (blueprint.lines + adaptiveLines).take(6)
  val allKnowledge = (blueprint.knowledge + adaptiveKnowledge).take(6)
  return PassiveLesson(
    id = "smart_${System.currentTimeMillis()}_$index",
    title = title,
    scene = blueprint.scene,
    duration = blueprint.duration,
    level = blueprint.level,
    outcome = outcome,
    story = story,
    pattern = blueprint.pattern,
    phrases = allPhrases,
    lines = allLines,
    knowledge = allKnowledge,
    taskId = blueprint.taskId,
    icon = blueprint.icon,
    track = "智能生成",
    recommendation = "根据你的输入即时生成，适合临时抱佛脚和真实任务前预习。",
    imageHint = imageHint,
    practiceSteps =
      blueprint.practiceSteps.ifEmpty {
        listOf(
          "先听完整英文，不暂停，只抓住“$cleanTopic”的核心词。",
          "第二遍跟读主句：${blueprint.pattern}",
          "把省略号替换成你的真实信息，说出 1 个完整版本。",
          "点 AI 演练，让模型扮演对方追问你 2 个问题。",
        )
      },
    mistakeAlerts =
      blueprint.mistakeAlerts.ifEmpty {
        listOf(
          "不要一上来堆单词，先用一句完整开场说明目的。",
          "听不懂时用 Could you repeat that?，不要假装听懂。",
          "最后一定确认 next step，否则对话容易停在半路。",
        )
      },
    shadowing =
      blueprint.shadowing.ifEmpty {
        listOf(
          "I'm here about $cleanTopic.",
          "Let me make sure I understand.",
          "Could you walk me through the next step?",
          "That works for me. Thank you.",
        )
      },
    challenge = blueprint.challenge.ifBlank { "用 30 秒说清楚“$cleanTopic”：目的、问题、请求、下一步各一句。" },
  )
}

private fun chooseSmartCourseBlueprint(topic: String): SmartCourseBlueprint {
  val lower = topic.lowercase()
  fun has(vararg words: String) = words.any { lower.contains(it.lowercase()) || topic.contains(it) }
  return when {
    has("医生", "医院", "牙", "疼", "症状", "检查", "doctor", "hospital", "dentist") ->
      SmartCourseBlueprint(
        track = "应急",
        scene = "医疗沟通",
        duration = "11 分钟",
        level = "A2-B1",
        pattern = "I've been having ... since ... Could you check ...?",
        phrases =
          listOf(
            "I've been having..." to "我一直有...",
            "since yesterday" to "从昨天开始",
            "It gets worse when..." to "当...时会更严重",
            "Could you check..." to "可以检查一下...吗",
            "Is it serious?" to "严重吗？",
          ),
        lines =
          listOf(
            DialogueLine("你", "I've been having pain on this side since yesterday.", "从昨天开始，我这边一直疼。"),
            DialogueLine("医生", "Does it get worse when you eat or drink?", "吃东西或喝东西时会更严重吗？"),
            DialogueLine("你", "Yes. Could you check if it's serious?", "会。可以帮我检查一下是否严重吗？"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("since 说明起点", "症状从某个时间开始，用 since yesterday / since this morning。"),
            KnowledgeCard("get worse 很实用", "描述病情变化时说 It gets worse when...，医生更容易判断。"),
            KnowledgeCard("先事实后请求", "先说症状和时间，再问 Could you check...? 结构更清楚。"),
          ),
        icon = Icons.Outlined.Headphones,
      )
    has("机场", "航班", "行李", "酒店", "签证", "旅行", "打车", "airport", "flight", "hotel") ->
      SmartCourseBlueprint(
        track = "旅行",
        scene = "旅行应对",
        duration = "10 分钟",
        level = "A2-B1",
        pattern = "I'm trying to ... Could you help me with ...?",
        phrases =
          listOf(
            "I'm trying to..." to "我想要...",
            "Could you help me with..." to "可以帮我处理...吗",
            "the next available option" to "下一个可用选择",
            "checked baggage" to "托运行李",
            "where should I go?" to "我应该去哪儿？",
          ),
        lines =
          listOf(
            DialogueLine("你", "I'm trying to sort out my travel plan.", "我想处理一下我的旅行安排。"),
            DialogueLine("你", "Could you help me with the next available option?", "可以帮我看看下一个可用选择吗？"),
            DialogueLine("工作人员", "Sure. Let me check that for you.", "当然。我帮你查一下。"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("sort out 表示处理清楚", "旅行出问题时，sort out my flight / booking / baggage 都能用。"),
            KnowledgeCard("option 比 plan 更灵活", "不确定结果时问 available options，会显得更自然。"),
            KnowledgeCard("请求要具体", "Could you help me with... 后接具体事项，对方更容易帮。"),
          ),
        icon = Icons.AutoMirrored.Outlined.MenuBook,
      )
    has("客户", "需求", "会议", "项目", "老板", "同事", "汇报", "入职", "工作", "meeting", "client", "project") ->
      SmartCourseBlueprint(
        track = "职场",
        scene = "职场沟通",
        duration = "12 分钟",
        level = "B1",
        pattern = "From my side, ... The main question is ...",
        phrases =
          listOf(
            "From my side" to "从我这边来看",
            "the main question is" to "主要问题是",
            "align on the next step" to "对齐下一步",
            "timeline and scope" to "时间线和范围",
            "Does that work for you?" to "这样你可以接受吗？",
          ),
        lines =
          listOf(
            DialogueLine("你", "From my side, the current scope is clear.", "从我这边看，当前范围是清楚的。"),
            DialogueLine("你", "The main question is the timeline and the next step.", "主要问题是时间线和下一步。"),
            DialogueLine("对方", "That makes sense. Let's align on it today.", "有道理。我们今天对齐一下。"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("From my side 很职场", "它比 I think 更像在同步自己的视角。"),
            KnowledgeCard("align on 是协作高频词", "align on timeline / scope / next steps 都能直接套。"),
            KnowledgeCard("先范围再问题", "先说清楚已确定的部分，再说 main question，会议更稳。"),
          ),
        icon = Icons.Outlined.School,
        taskId = EnglishTaskIds.TUTOR_CHAT,
      )
    has("老师", "学校", "孩子", "作业", "家长", "class", "teacher", "school") ->
      SmartCourseBlueprint(
        track = "生活服务",
        scene = "学校沟通",
        duration = "9 分钟",
        level = "A2-B1",
        pattern = "I'm calling about ... Could you let me know ...?",
        phrases =
          listOf(
            "I'm calling about..." to "我打电话是关于...",
            "Could you let me know..." to "可以告诉我...吗",
            "homework" to "作业",
            "schedule change" to "日程变化",
            "anything I should prepare" to "我需要准备的东西",
          ),
        lines =
          listOf(
            DialogueLine("你", "I'm calling about my child's class schedule.", "我打电话是想问孩子的课程安排。"),
            DialogueLine("你", "Could you let me know if anything has changed?", "可以告诉我有没有什么变化吗？"),
            DialogueLine("老师", "Sure. I'll send the details by email.", "当然。我会邮件发详细信息。"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("I'm calling about 开场很稳", "电话里先说明主题，对方马上知道你要处理什么。"),
            KnowledgeCard("let me know 语气自然", "它比 tell me 更柔和，适合老师和客服。"),
            KnowledgeCard("if anything has changed", "用 if 引导不确定情况，适合确认信息。"),
          ),
        icon = Icons.Outlined.EditNote,
      )
    has("餐厅", "外卖", "购物", "退货", "银行", "健身", "租房", "客服", "delivery", "refund", "gym", "rent") ->
      SmartCourseBlueprint(
        track = "生活服务",
        scene = "服务沟通",
        duration = "9 分钟",
        level = "A2-B1",
        pattern = "I'd like to ask about ... Could you explain ...?",
        phrases =
          listOf(
            "I'd like to ask about..." to "我想问一下...",
            "Could you explain..." to "可以解释一下...吗",
            "policy" to "政策/规则",
            "fee" to "费用",
            "what are my options?" to "我有哪些选择？",
          ),
        lines =
          listOf(
            DialogueLine("你", "I'd like to ask about the policy before I decide.", "我决定前想先问一下政策。"),
            DialogueLine("你", "Could you explain the fees and my options?", "可以解释一下费用和我的选择吗？"),
            DialogueLine("工作人员", "Of course. Here are the main options.", "当然。主要选择如下。"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("policy 是服务场景万能词", "退换货、取消、会员、租房规则都可以叫 policy。"),
            KnowledgeCard("before I decide 很好用", "表达你还没决定，对方通常会给更多信息。"),
            KnowledgeCard("options 让对话更开放", "问 options 比只问 yes/no 更容易拿到解决方案。"),
          ),
        icon = Icons.Outlined.Collections,
      )
    else ->
      SmartCourseBlueprint(
        track = "日常",
        scene = "真实对话",
        duration = "8 分钟",
        level = "A2-B1",
        pattern = "I'm here to ... Could you help me ...?",
        phrases =
          listOf(
            "I'm here to..." to "我是来...",
            "Could you help me..." to "可以帮我...吗",
            "I'm not sure how to say this" to "我不太确定怎么说",
            "Could you repeat that?" to "可以再说一遍吗",
            "That works for me" to "这样我可以",
          ),
        lines =
          listOf(
            DialogueLine("你", "I'm here to ask about this situation.", "我是来咨询这个情况的。"),
            DialogueLine("你", "I'm not sure how to say this clearly in English.", "我不太确定怎么用英文说清楚。"),
            DialogueLine("对方", "No problem. Tell me what you need.", "没问题。告诉我你需要什么。"),
          ),
        knowledge =
          listOf(
            KnowledgeCard("不会说也可以先开口", "I'm not sure how to say this 能帮你自然争取时间。"),
            KnowledgeCard("Could you repeat that? 必备", "听不懂时直接请求重复，比假装听懂更好。"),
            KnowledgeCard("That works for me 表示接受", "确认方案时用它，比 OK 更自然。"),
          ),
        icon = Icons.Outlined.RecordVoiceOver,
      )
  }
}

private fun passiveLessons(): List<PassiveLesson> =
  (
    listOf(
    PassiveLesson(
      id = "coffee_order",
      title = "咖啡店 8 分钟开口课",
      scene = "点餐",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "学完能自然地点单、改甜度、确认外带，不再只会说 coffee please。",
      story = "你在咖啡店排队，轮到你时只需要把饮品、规格、冷热和外带说清楚。今天不背长句，只掌握一个万能结构。",
      pattern = "Could I get a ..., with ..., to go?",
      phrases =
        listOf(
          "Could I get..." to "我可以要...",
          "less ice" to "少冰",
          "to go" to "外带",
          "That's all, thanks." to "就这些，谢谢",
        ),
      lines =
        listOf(
          DialogueLine("你", "Could I get an iced latte with less ice, to go?", "我可以要一杯少冰冰拿铁外带吗？"),
          DialogueLine("店员", "Sure. What size would you like?", "当然。你想要什么杯型？"),
          DialogueLine("你", "Medium, please. That's all, thanks.", "中杯就好。就这些，谢谢。"),
        ),
      knowledge =
        listOf(
          KnowledgeCard("get 比 want 更自然", "点餐时 Could I get... 听起来更礼貌、更口语；I want... 容易显得生硬。"),
          KnowledgeCard("修饰信息放后面", "先说核心物品 an iced latte，再补 with less ice / to go，表达会更稳。"),
        ),
      taskId = EnglishTaskIds.SPEAKING,
      icon = Icons.Outlined.RecordVoiceOver,
      track = "日常",
      recommendation = "高频又低压力，适合打开 App 的第一节课。",
      imageHint = "咖啡柜台、菜单牌、外带杯和排队点单的真实画面。",
    ),
    PassiveLesson(
      id = "commute_delay",
      title = "迟到解释不尴尬",
      scene = "通勤",
      duration = "7 分钟",
      level = "A2-B1",
      outcome = "学会解释迟到、给出预计到达时间，并自然表达歉意。",
      story = "你在路上堵车，马上要到公司或课堂。比起只说 I am late，更好的表达是先道歉，再说明原因和预计时间。",
      pattern = "Sorry, I'm running late because ... I'll be there in ...",
      phrases =
        listOf(
          "running late" to "要迟到了",
          "stuck in traffic" to "堵在路上",
          "I'll be there in..." to "我大概...后到",
          "Thanks for waiting." to "谢谢你等我",
        ),
      lines =
        listOf(
          DialogueLine("你", "Sorry, I'm running late because I'm stuck in traffic.", "抱歉，我堵在路上，要迟到了。"),
          DialogueLine("你", "I'll be there in about ten minutes.", "我大概十分钟后到。"),
          DialogueLine("同事", "No worries. Thanks for letting me know.", "没事，谢谢你告诉我。"),
        ),
      knowledge =
        listOf(
          KnowledgeCard("running late 是固定说法", "它表示“进度落后、快迟到”，比 I will be late 更自然。"),
          KnowledgeCard("because 后面直接接原因", "because I'm stuck in traffic / because the train is delayed 都可以直接套用。"),
        ),
      taskId = EnglishTaskIds.SPEAKING,
      icon = Icons.Outlined.Headphones,
      track = "日常",
      recommendation = "迟到解释每天都可能用到，先学会不慌张表达。",
      imageHint = "通勤路上看手机发消息，背景是地铁或拥堵街道。",
    ),
    PassiveLesson(
      id = "meeting_opinion",
      title = "会议里温和表达不同意见",
      scene = "工作会议",
      duration = "10 分钟",
      level = "B1",
      outcome = "学会不同意但不冒犯，能补充理由并提出替代方案。",
      story = "会议里直接说 I disagree 有时太硬。先认可对方，再说顾虑，最后给替代方案，会更像职场英语。",
      pattern = "I see your point, but I'm a bit concerned about ... Maybe we could ...",
      phrases =
        listOf(
          "I see your point" to "我理解你的意思",
          "I'm concerned about..." to "我担心...",
          "Maybe we could..." to "也许我们可以...",
          "a safer option" to "更稳妥的选择",
        ),
      lines =
        listOf(
          DialogueLine("你", "I see your point, but I'm a bit concerned about the timeline.", "我理解你的意思，但我有点担心时间线。"),
          DialogueLine("你", "Maybe we could start with a smaller version first.", "也许我们可以先做一个小版本。"),
          DialogueLine("同事", "That sounds like a safer option.", "这听起来是更稳妥的选择。"),
        ),
      knowledge =
        listOf(
          KnowledgeCard("先 soften，再表达观点", "I see your point / That makes sense 能先降低冲突感。"),
          KnowledgeCard("concerned about 后接名词", "timeline, budget, quality, user feedback 都能放在 about 后面。"),
        ),
      taskId = EnglishTaskIds.TUTOR_CHAT,
      icon = Icons.AutoMirrored.Outlined.Chat,
      track = "职场",
      recommendation = "职场沟通最怕太硬，这节课练温和表达不同意见。",
      imageHint = "会议桌、笔记本电脑、同事讨论方案的工作场景。",
    ),
    PassiveLesson(
      id = "travel_checkin",
      title = "酒店入住全流程",
      scene = "旅行",
      duration = "9 分钟",
      level = "A2-B1",
      outcome = "学会办理入住、询问早餐和退房时间。",
      story = "到酒店前台时，不需要复杂语法。用 I have a reservation 和 Could you tell me... 就能覆盖大部分场景。",
      pattern = "I have a reservation under ... Could you tell me ...?",
      phrases =
        listOf(
          "under Wang" to "登记在 Wang 名下",
          "check-in" to "入住",
          "breakfast included" to "含早餐",
          "check-out time" to "退房时间",
        ),
      lines =
        listOf(
          DialogueLine("你", "Hi, I have a reservation under Wang.", "你好，我有一个 Wang 名下的预订。"),
          DialogueLine("你", "Is breakfast included?", "包含早餐吗？"),
          DialogueLine("你", "Could you tell me the check-out time?", "可以告诉我退房时间吗？"),
        ),
      knowledge =
        listOf(
          KnowledgeCard("under 表示“在...名下”", "酒店、餐厅预订都常说 under + 姓氏。"),
          KnowledgeCard("Could you tell me 更像请求", "比 What is the check-out time? 更礼貌，也更适合前台沟通。"),
        ),
      taskId = EnglishTaskIds.SPEAKING,
      icon = Icons.AutoMirrored.Outlined.MenuBook,
      track = "旅行",
      recommendation = "旅行刚需场景，能覆盖入住、早餐和退房时间。",
      imageHint = "酒店前台、行李箱、房卡和办理入住的画面。",
    ),
    PassiveLesson(
      id = "interview_intro",
      title = "面试自我介绍 30 秒",
      scene = "面试",
      duration = "12 分钟",
      level = "B1",
      outcome = "用三段式讲清背景、能力和目标，不再临场乱说。",
      story = "Tell me about yourself 不是让你讲人生故事，而是让你证明“我适合这个岗位”。今天只背一个 30 秒结构。",
      pattern = "I have a background in ... I'm good at ... Now I'm looking for ...",
      phrases =
        listOf(
          "a background in..." to "...方面的背景",
          "I'm good at..." to "我擅长...",
          "hands-on experience" to "实操经验",
          "I'm looking for..." to "我正在寻找...",
        ),
      lines =
        listOf(
          DialogueLine("你", "I have a background in customer support and operations.", "我有客服和运营方面的背景。"),
          DialogueLine("你", "I'm good at solving user problems and improving workflows.", "我擅长解决用户问题并优化流程。"),
          DialogueLine("你", "Now I'm looking for a role where I can grow with the team.", "现在我希望找一个能和团队一起成长的岗位。"),
        ),
      knowledge =
        listOf(
          KnowledgeCard("自我介绍要服务岗位", "背景、能力、目标三段就够，少讲无关经历。"),
          KnowledgeCard("where 引导岗位期待", "a role where I can... 表示“一个我可以...的岗位”。"),
        ),
      taskId = EnglishTaskIds.SPEAKING,
      icon = Icons.Outlined.EditNote,
      track = "职场",
      recommendation = "面试开场最容易卡壳，用 30 秒结构先稳住。",
      imageHint = "面试桌前递简历、笔记本电脑和正式但自然的对话。",
    ),
    ) + expandedPassiveLessons() + deepPassiveLessons()
  ).map { it.withDefaultStudyPack() }

private fun PassiveLesson.withDefaultStudyPack(): PassiveLesson =
  copy(
    practiceSteps = practiceSteps.ifEmpty { defaultPracticeSteps(pattern, lines) },
    mistakeAlerts = mistakeAlerts.ifEmpty { defaultMistakeAlerts(pattern) },
    shadowing = shadowing.ifEmpty { defaultShadowing(lines, pattern) },
    challenge = challenge.ifBlank { "把主句换成你的真实信息，再完整说出一遍对话开场。" },
  )

private fun expandedPassiveLessons(): List<PassiveLesson> =
  listOf(
    sceneLesson(
      id = "restaurant_allergy",
      title = "餐厅说明忌口和过敏",
      track = "生活服务",
      scene = "餐厅",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能说明不吃什么、是否过敏，并确认菜里有没有相关食材。",
      story = "你到餐厅点餐，但有忌口或过敏。别只说 no nuts，先说明情况，再确认菜品安全。",
      pattern = "I'm allergic to ... Does this dish have any ...?",
      phrases =
        listOf(
          "I'm allergic to..." to "我对...过敏",
          "Does this dish have..." to "这道菜里有...吗",
          "without peanuts" to "不要花生",
          "Just to be safe" to "为了保险起见",
        ),
      lines =
        listOf(
          DialogueLine("你", "I'm allergic to peanuts. Does this dish have any nuts?", "我对花生过敏。这道菜里有坚果吗？"),
          DialogueLine("服务员", "Let me check with the kitchen.", "我帮你跟厨房确认一下。"),
          DialogueLine("你", "Thanks. Just to be safe, could you make it without peanuts?", "谢谢。保险起见，可以不要花生吗？"),
        ),
      ruleTitle = "allergic to 后接过敏源",
      ruleBody = "I'm allergic to peanuts / seafood / dairy 都可以直接套用。",
      recommendation = "吃饭最实用的安全表达，适合先听熟。",
      imageHint = "餐桌、菜单、服务员确认食材，旁边有过敏提示符号。",
      icon = Icons.Outlined.Collections,
    ),
    sceneLesson(
      id = "delivery_problem",
      title = "外卖送错了怎么投诉",
      track = "生活服务",
      scene = "外卖",
      duration = "9 分钟",
      level = "A2-B1",
      outcome = "能说明订单错误、请求重送或退款，语气礼貌但清楚。",
      story = "外卖到了，但菜品不对。你需要把问题说清楚，并提出合理诉求。",
      pattern = "I received the wrong order. Could you ...?",
      phrases =
        listOf(
          "wrong order" to "错误订单",
          "missing item" to "少了一样东西",
          "send a replacement" to "重送一份",
          "issue a refund" to "办理退款",
        ),
      lines =
        listOf(
          DialogueLine("你", "Hi, I received the wrong order.", "你好，我收到的订单不对。"),
          DialogueLine("你", "One item is missing, and this is not what I ordered.", "少了一样，而且这个不是我点的。"),
          DialogueLine("你", "Could you send a replacement or issue a refund?", "可以重送一份或退款吗？"),
        ),
      ruleTitle = "received 比 got 更正式一点",
      ruleBody = "投诉或客服场景用 I received... 更清楚，也更礼貌。",
      recommendation = "生活服务高频刚需，学完马上能用。",
      imageHint = "外卖袋、手机订单页面、桌上放着送错的餐盒。",
      icon = Icons.Outlined.EditNote,
    ),
    sceneLesson(
      id = "return_refund",
      title = "商店退换货不心虚",
      track = "生活服务",
      scene = "购物",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能说明商品问题、询问退换货政策，并要求退款。",
      story = "你买的东西尺寸不合适或有质量问题。把原因、票据、诉求说清楚就够了。",
      pattern = "I'd like to return this because ...",
      phrases =
        listOf(
          "return this" to "退掉这个",
          "exchange it" to "换一个",
          "the receipt" to "小票",
          "refund" to "退款",
        ),
      lines =
        listOf(
          DialogueLine("你", "I'd like to return this because it doesn't fit.", "我想退掉这个，因为不合适。"),
          DialogueLine("店员", "Do you have the receipt?", "你有小票吗？"),
          DialogueLine("你", "Yes. Could I get a refund to my card?", "有。可以退回到我的卡里吗？"),
        ),
      ruleTitle = "I'd like to 比 I want to 更礼貌",
      ruleBody = "服务场景里 I'd like to return / exchange / ask 更自然。",
      recommendation = "出国购物必备课，表达明确又不冒犯。",
      imageHint = "收银台、购物袋、小票和一件准备退换的衣服。",
      icon = Icons.Outlined.Translate,
    ),
    sceneLesson(
      id = "doctor_symptoms",
      title = "医院描述症状",
      track = "应急",
      scene = "医院",
      duration = "10 分钟",
      level = "A2-B1",
      outcome = "能描述疼痛位置、持续时间和严重程度。",
      story = "看医生时不要只说 I feel bad。按位置、时间、程度说，医生更容易判断。",
      pattern = "I've had ... for ... It hurts when ...",
      phrases =
        listOf(
          "I've had a headache" to "我头疼",
          "for two days" to "持续两天",
          "It hurts when..." to "当...时会疼",
          "on a scale of one to ten" to "按 1 到 10 分",
        ),
      lines =
        listOf(
          DialogueLine("你", "I've had a sore throat for two days.", "我嗓子疼两天了。"),
          DialogueLine("医生", "Do you have a fever?", "你发烧吗？"),
          DialogueLine("你", "A little. It hurts when I swallow.", "有一点。吞咽的时候会疼。"),
        ),
      ruleTitle = "I've had 表示持续到现在",
      ruleBody = "症状从过去开始并持续到现在，用 I've had... for... 很自然。",
      recommendation = "应急场景优先级很高，建议收藏并多听几遍。",
      imageHint = "诊室、医生记录病情，病人指向喉咙或额头。",
      icon = Icons.Outlined.Headphones,
    ),
    sceneLesson(
      id = "airport_delay",
      title = "机场延误和改签",
      track = "旅行",
      scene = "机场",
      duration = "10 分钟",
      level = "B1",
      outcome = "能询问延误原因、改签方案和行李是否会跟上。",
      story = "航班延误时，先确认状态，再问可选方案。你需要听懂 delay, rebook, connection。",
      pattern = "My flight is delayed. Could you help me rebook ...?",
      phrases =
        listOf(
          "delayed" to "延误",
          "rebook my flight" to "改签航班",
          "connecting flight" to "转机航班",
          "checked baggage" to "托运行李",
        ),
      lines =
        listOf(
          DialogueLine("你", "My flight is delayed, and I might miss my connection.", "我的航班延误了，我可能赶不上转机。"),
          DialogueLine("你", "Could you help me rebook the next available flight?", "可以帮我改签到下一班可用航班吗？"),
          DialogueLine("工作人员", "Let me check your options.", "我来帮你查一下选择。"),
        ),
      ruleTitle = "might 表示不确定但有可能",
      ruleBody = "I might miss my connection 听起来比 I will miss 更准确。",
      recommendation = "旅行应急必学，避免在机场只会排队等。",
      imageHint = "机场航显屏显示 delayed，旅客拿护照和登机牌询问柜台。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    sceneLesson(
      id = "taxi_directions",
      title = "打车说明路线",
      track = "旅行",
      scene = "打车",
      duration = "7 分钟",
      level = "A2",
      outcome = "能确认目的地、路线偏好和下车点。",
      story = "打车时别只说地址。补一句 drop me off at... 可以让司机知道具体下车点。",
      pattern = "Could you drop me off at ...?",
      phrases =
        listOf(
          "drop me off" to "让我下车",
          "take the faster route" to "走更快的路线",
          "near the entrance" to "入口附近",
          "How long will it take?" to "要多久？",
        ),
      lines =
        listOf(
          DialogueLine("你", "Could you drop me off near the main entrance?", "可以让我在主入口附近下车吗？"),
          DialogueLine("司机", "Sure. Do you want the faster route?", "可以。你想走更快的路线吗？"),
          DialogueLine("你", "Yes, please. How long will it take?", "好的。大概需要多久？"),
        ),
      ruleTitle = "drop off 是交通场景核心短语",
      ruleBody = "drop me off at / near 后面接具体地点，很好用。",
      recommendation = "短小高频，适合通勤和旅行反复播放。",
      imageHint = "出租车后座、手机地图路线、目的地入口。",
      icon = Icons.Outlined.RecordVoiceOver,
    ),
    sceneLesson(
      id = "standup_update",
      title = "英文站会汇报进度",
      track = "职场",
      scene = "站会",
      duration = "10 分钟",
      level = "B1",
      outcome = "能用三句话说昨天做了什么、今天做什么、卡点是什么。",
      story = "站会不是长篇汇报。你只需要用 Yesterday, Today, Blocker 三段结构。",
      pattern = "Yesterday I worked on ... Today I'll ... I'm blocked by ...",
      phrases =
        listOf(
          "worked on" to "处理了",
          "I'll focus on" to "我会专注于",
          "blocked by" to "被...卡住",
          "need input from" to "需要...的意见",
        ),
      lines =
        listOf(
          DialogueLine("你", "Yesterday I worked on the login issue.", "昨天我处理了登录问题。"),
          DialogueLine("你", "Today I'll focus on testing the new flow.", "今天我会专注测试新流程。"),
          DialogueLine("你", "I'm blocked by one API question and need input from backend.", "我被一个 API 问题卡住了，需要后端意见。"),
        ),
      ruleTitle = "worked on 不等于 finished",
      ruleBody = "worked on 表示处理过，不承诺已经完成，适合站会汇报。",
      recommendation = "职场英语核心课，适合工作日早上听。",
      imageHint = "团队站会白板、任务看板、同事围着电脑同步进度。",
      icon = Icons.Outlined.School,
    ),
    sceneLesson(
      id = "deadline_pushback",
      title = "礼貌争取延期",
      track = "职场",
      scene = "项目沟通",
      duration = "9 分钟",
      level = "B1",
      outcome = "能说明当前风险，并提出新的合理截止时间。",
      story = "延期不是说 I can't do it。先说明风险，再给替代时间和计划。",
      pattern = "To keep the quality, could we move the deadline to ...?",
      phrases =
        listOf(
          "keep the quality" to "保证质量",
          "move the deadline" to "调整截止时间",
          "realistic timeline" to "现实的时间线",
          "deliver by Friday" to "周五前交付",
        ),
      lines =
        listOf(
          DialogueLine("你", "To keep the quality, could we move the deadline to Friday?", "为了保证质量，可以把截止时间调整到周五吗？"),
          DialogueLine("你", "That would give us enough time to test it properly.", "这样我们就有足够时间好好测试。"),
          DialogueLine("经理", "Okay, send me the updated timeline.", "可以，把更新时间线发我。"),
        ),
      ruleTitle = "To keep... 是很好的理由开头",
      ruleBody = "To keep the quality / timeline / user experience 能把延期说得更专业。",
      recommendation = "职场保命表达，学会以后不再硬扛 deadline。",
      imageHint = "项目时间线、日历截止日期、团队讨论排期。",
      icon = Icons.Outlined.EditNote,
    ),
    sceneLesson(
      id = "ask_for_help",
      title = "向同事求助不显弱",
      track = "职场",
      scene = "协作",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能说明自己卡在哪里，并请求具体帮助。",
      story = "求助不要只说 Can you help me。先说你试过什么，再问一个具体问题。",
      pattern = "I've tried ..., but I'm stuck on ... Could you take a look?",
      phrases =
        listOf(
          "I'm stuck on..." to "我卡在...",
          "take a look" to "看一下",
          "I've tried..." to "我试过...",
          "when you have a minute" to "你有空时",
        ),
      lines =
        listOf(
          DialogueLine("你", "I've tried restarting it, but I'm stuck on the same error.", "我试过重启，但还是卡在同一个错误。"),
          DialogueLine("你", "Could you take a look when you have a minute?", "你有空时可以帮我看一下吗？"),
          DialogueLine("同事", "Sure, send me the details.", "可以，把细节发我。"),
        ),
      ruleTitle = "具体求助更容易得到回应",
      ruleBody = "把 I've tried... 和 I'm stuck on... 说出来，对方更容易判断怎么帮你。",
      recommendation = "适合所有工作场景，尤其是远程协作。",
      imageHint = "电脑错误提示、同事看屏幕、聊天窗口请求帮助。",
      icon = Icons.AutoMirrored.Outlined.Chat,
    ),
    sceneLesson(
      id = "follow_up_email",
      title = "跟进邮件和消息",
      track = "职场",
      scene = "邮件跟进",
      duration = "8 分钟",
      level = "B1",
      outcome = "能礼貌提醒对方回复，不催得难看。",
      story = "对方没回消息时，不要只写 Any update? 加一点上下文和请求会更专业。",
      pattern = "Just following up on ... Could you let me know ...?",
      phrases =
        listOf(
          "following up on" to "跟进",
          "when you get a chance" to "你方便时",
          "let me know" to "告诉我",
          "next steps" to "下一步",
        ),
      lines =
        listOf(
          DialogueLine("你", "Just following up on the proposal I sent yesterday.", "跟进一下我昨天发的方案。"),
          DialogueLine("你", "Could you let me know your thoughts when you get a chance?", "你方便时可以告诉我你的想法吗？"),
          DialogueLine("对方", "Thanks for the reminder. I'll review it today.", "谢谢提醒。我今天会看。"),
        ),
      ruleTitle = "Just following up 是柔和提醒",
      ruleBody = "它比 Why haven't you replied? 礼貌太多，适合邮件和 Slack。",
      recommendation = "商务消息常用，可直接复制改写。",
      imageHint = "邮箱界面、未读消息、简洁商务跟进邮件。",
      icon = Icons.Outlined.EditNote,
    ),
    sceneLesson(
      id = "performance_feedback",
      title = "接受反馈并确认下一步",
      track = "职场",
      scene = "反馈沟通",
      duration = "9 分钟",
      level = "B1",
      outcome = "能听到负面反馈后稳住，确认改进方向和下一步。",
      story = "收到反馈时先感谢，再复述理解，最后问下一步。这样显得成熟可靠。",
      pattern = "Thanks for the feedback. I understand that ... I'll work on ...",
      phrases =
        listOf(
          "I understand that..." to "我理解...",
          "work on" to "改进",
          "next time" to "下次",
          "clearer expectations" to "更清晰的预期",
        ),
      lines =
        listOf(
          DialogueLine("你", "Thanks for the feedback. I understand that the report needs to be clearer.", "谢谢反馈。我理解这份报告需要更清晰。"),
          DialogueLine("你", "I'll work on the structure and send an updated version tomorrow.", "我会改进结构，明天发更新版。"),
          DialogueLine("经理", "Good. Please make the key risks easier to see.", "好。请把主要风险写得更明显。"),
        ),
      ruleTitle = "Thanks for the feedback 不等于认输",
      ruleBody = "这是专业回应方式，后面接 I understand / I'll work on 就很完整。",
      recommendation = "适合想提高职场成熟度的学习路径。",
      imageHint = "一对一会议、反馈文档、经理和员工平静讨论。",
      icon = Icons.Outlined.School,
    ),
    sceneLesson(
      id = "lost_wallet",
      title = "钱包丢了求助",
      track = "应急",
      scene = "失物求助",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能描述丢失物品、最后出现地点，并请求帮助。",
      story = "发现钱包不见时，先说物品，再说最后在哪里看到，最后问去哪报失。",
      pattern = "I lost my ... I last saw it ... Where can I report it?",
      phrases =
        listOf(
          "I lost my wallet" to "我钱包丢了",
          "last saw it" to "最后看到它",
          "lost and found" to "失物招领",
          "report it" to "报失",
        ),
      lines =
        listOf(
          DialogueLine("你", "I lost my wallet. I last saw it near the cafe.", "我钱包丢了。最后是在咖啡店附近看到的。"),
          DialogueLine("你", "Where can I report it?", "我可以去哪里报失？"),
          DialogueLine("工作人员", "Please go to the lost and found desk.", "请去失物招领处。"),
        ),
      ruleTitle = "last saw it 说明线索",
      ruleBody = "报失时说最后位置，比只说 I lost it 更有帮助。",
      recommendation = "旅行和日常都可能遇到，应急课程建议先收藏。",
      imageHint = "失物招领柜台、钱包、地图上的最后位置标记。",
      icon = Icons.Outlined.Headphones,
    ),
    sceneLesson(
      id = "rent_viewing",
      title = "租房看房问清楚",
      track = "生活服务",
      scene = "租房",
      duration = "11 分钟",
      level = "B1",
      outcome = "能询问租金、押金、维修、账单和合同期限。",
      story = "看房时不能只问 price。押金、账单、维修责任都要问清楚。",
      pattern = "Is ... included in the rent?",
      phrases =
        listOf(
          "deposit" to "押金",
          "utilities" to "水电网等账单",
          "maintenance" to "维修",
          "lease term" to "租期",
        ),
      lines =
        listOf(
          DialogueLine("你", "Is water and electricity included in the rent?", "水电费包含在房租里吗？"),
          DialogueLine("你", "How much is the deposit?", "押金是多少？"),
          DialogueLine("房东", "The deposit is one month's rent, and utilities are separate.", "押金是一个月房租，水电另算。"),
        ),
      ruleTitle = "included in 表示是否包含",
      ruleBody = "Is breakfast included? Is Wi-Fi included? Is electricity included? 都是同一结构。",
      recommendation = "长期生活场景必备，信息密度高但很实用。",
      imageHint = "看房客厅、钥匙、租房合同和账单清单。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    sceneLesson(
      id = "bank_card_issue",
      title = "银行卡不能用了",
      track = "生活服务",
      scene = "银行",
      duration = "9 分钟",
      level = "A2-B1",
      outcome = "能说明卡不能刷、询问冻结原因和解决方式。",
      story = "付款失败或卡被冻结时，去银行或联系客服要说清楚发生了什么。",
      pattern = "My card isn't working. Could you check if ...?",
      phrases =
        listOf(
          "isn't working" to "不能用了",
          "blocked" to "被冻结",
          "transaction" to "交易",
          "verify my identity" to "验证身份",
        ),
      lines =
        listOf(
          DialogueLine("你", "My card isn't working. Could you check if it's blocked?", "我的卡不能用了。可以帮我查一下是不是被冻结了吗？"),
          DialogueLine("客服", "I need to verify your identity first.", "我需要先验证你的身份。"),
          DialogueLine("你", "Sure. What information do you need?", "好的。你需要什么信息？"),
        ),
      ruleTitle = "isn't working 可用于设备和卡片",
      ruleBody = "My card / phone / app isn't working 都能表示不能正常使用。",
      recommendation = "海外生活很常见，适合生活服务路径。",
      imageHint = "银行卡、ATM、手机银行页面和客服窗口。",
      icon = Icons.Outlined.Translate,
    ),
    sceneLesson(
      id = "haircut_request",
      title = "理发说清楚需求",
      track = "生活服务",
      scene = "理发",
      duration = "7 分钟",
      level = "A2",
      outcome = "能说明剪短多少、两边怎么处理、不要太短。",
      story = "理发最怕说不清。用 take a little off 和 not too short 可以降低翻车概率。",
      pattern = "Could you take a little off the ...?",
      phrases =
        listOf(
          "take a little off" to "稍微剪掉一点",
          "not too short" to "不要太短",
          "the sides" to "两边",
          "just trim it" to "修一下就好",
        ),
      lines =
        listOf(
          DialogueLine("你", "Could you take a little off the sides?", "可以把两边稍微剪短一点吗？"),
          DialogueLine("你", "Please don't make it too short.", "请不要剪太短。"),
          DialogueLine("理发师", "Sure. Just a trim on top?", "可以。上面只修一下吗？"),
        ),
      ruleTitle = "take off 表示剪掉/去掉",
      ruleBody = "take a little off the top/sides 是理发店最常用表达。",
      recommendation = "低成本高收益，学完就能避免理发焦虑。",
      imageHint = "理发椅、镜子、发型参考图和理发师沟通长度。",
      icon = Icons.Outlined.RecordVoiceOver,
    ),
    sceneLesson(
      id = "first_meetup",
      title = "第一次见面小聊",
      track = "社交",
      scene = "初次见面",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能自然破冰、问近况和延续话题。",
      story = "社交开场不要背复杂句。用 How do you know...? 和 What do you do? 就够。",
      pattern = "How do you know ...?",
      phrases =
        listOf(
          "Nice to meet you" to "很高兴认识你",
          "How do you know..." to "你怎么认识...",
          "What do you do?" to "你做什么工作？",
          "That sounds interesting" to "听起来很有意思",
        ),
      lines =
        listOf(
          DialogueLine("你", "Nice to meet you. How do you know Alex?", "很高兴认识你。你怎么认识 Alex 的？"),
          DialogueLine("对方", "We used to work together.", "我们以前一起工作过。"),
          DialogueLine("你", "That's cool. What do you do now?", "挺好的。你现在做什么工作？"),
        ),
      ruleTitle = "How do you know... 是自然破冰句",
      ruleBody = "聚会里问共同联系人，比直接问隐私更自然。",
      recommendation = "社交恐惧友好，短句多、压力小。",
      imageHint = "朋友聚会、两个人自然寒暄、桌上有饮料和小食。",
      icon = Icons.AutoMirrored.Outlined.Chat,
    ),
    sceneLesson(
      id = "decline_invite",
      title = "礼貌拒绝邀请",
      track = "社交",
      scene = "邀约",
      duration = "7 分钟",
      level = "A2-B1",
      outcome = "能拒绝但不冷漠，并给出下次可能。",
      story = "拒绝邀请时不要只说 No。感谢、原因、替代时间三步更自然。",
      pattern = "Thanks for inviting me, but I can't make it. Maybe next time?",
      phrases =
        listOf(
          "can't make it" to "去不了",
          "Thanks for inviting me" to "谢谢邀请",
          "Maybe next time" to "下次吧",
          "I already have plans" to "我已经有安排了",
        ),
      lines =
        listOf(
          DialogueLine("你", "Thanks for inviting me, but I can't make it tonight.", "谢谢邀请，但我今晚去不了。"),
          DialogueLine("你", "I already have plans. Maybe next time?", "我已经有安排了。下次可以吗？"),
          DialogueLine("朋友", "No worries. See you next time.", "没事。下次见。"),
        ),
      ruleTitle = "make it 表示能否到场",
      ruleBody = "I can make it / I can't make it 是邀约场景高频表达。",
      recommendation = "人际边界必修课，语气自然不生硬。",
      imageHint = "手机聊天邀约、日历安排、礼貌回复消息。",
      icon = Icons.Outlined.EditNote,
    ),
    sceneLesson(
      id = "weekend_chat",
      title = "周末闲聊不尴尬",
      track = "社交",
      scene = "闲聊",
      duration = "8 分钟",
      level = "A2",
      outcome = "能问周末、回应活动，并追问一句。",
      story = "闲聊不需要观点深刻。问一句 How was your weekend? 再追问细节就够。",
      pattern = "How was your weekend? Did you ...?",
      phrases =
        listOf(
          "pretty good" to "挺好的",
          "laid-back" to "轻松的",
          "Did you do anything fun?" to "做了什么有趣的事吗",
          "That sounds nice" to "听起来不错",
        ),
      lines =
        listOf(
          DialogueLine("你", "How was your weekend?", "你周末过得怎么样？"),
          DialogueLine("同事", "Pretty good. I went hiking.", "挺好的。我去徒步了。"),
          DialogueLine("你", "That sounds nice. Where did you go?", "听起来不错。你去哪儿了？"),
        ),
      ruleTitle = "追问一句就能延续话题",
      ruleBody = "Where did you go? Who did you go with? How was it? 都很好用。",
      recommendation = "适合每天通勤路上听一遍，培养自然寒暄。",
      imageHint = "办公室茶水间、同事拿咖啡轻松聊天。",
      icon = Icons.Outlined.Headphones,
    ),
    sceneLesson(
      id = "supermarket_checkout",
      title = "超市结账听懂问题",
      track = "日常",
      scene = "超市",
      duration = "7 分钟",
      level = "A2",
      outcome = "能听懂袋子、会员、付款方式等收银台问题。",
      story = "超市结账时问题很短但很快。先熟悉几个固定问法，就不会慌。",
      pattern = "Would you like a bag?",
      phrases =
        listOf(
          "a bag" to "袋子",
          "receipt" to "小票",
          "card or cash" to "刷卡还是现金",
          "membership card" to "会员卡",
        ),
      lines =
        listOf(
          DialogueLine("收银员", "Would you like a bag?", "你需要袋子吗？"),
          DialogueLine("你", "Yes, please. Could I also get a receipt?", "需要。也可以给我小票吗？"),
          DialogueLine("收银员", "Card or cash?", "刷卡还是现金？"),
        ),
      ruleTitle = "Would you like...? 是服务场景问法",
      ruleBody = "它比 Do you want...? 更礼貌，听到后回答 Yes, please / No, thanks。",
      recommendation = "日常高频输入课，适合被动听熟。",
      imageHint = "超市收银台、购物篮、收银员递袋子和小票。",
      icon = Icons.Outlined.Translate,
    ),
    sceneLesson(
      id = "phone_reschedule",
      title = "电话改约时间",
      track = "日常",
      scene = "电话",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能打电话说明需要改时间，并确认新的预约。",
      story = "电话里最怕听不清。你只要掌握 reschedule 和 confirm，就能处理大多数预约。",
      pattern = "I'd like to reschedule my appointment to ...",
      phrases =
        listOf(
          "reschedule" to "改时间",
          "appointment" to "预约",
          "available" to "有空档",
          "confirm" to "确认",
        ),
      lines =
        listOf(
          DialogueLine("你", "I'd like to reschedule my appointment to Friday afternoon.", "我想把预约改到周五下午。"),
          DialogueLine("对方", "We have 3 p.m. available.", "我们下午三点有空档。"),
          DialogueLine("你", "That works. Could you confirm it by text?", "可以。能短信确认一下吗？"),
        ),
      ruleTitle = "That works 表示这个时间可以",
      ruleBody = "确认时间时不用一直说 OK，That works 更自然。",
      recommendation = "电话场景难但常见，建议配合播放反复听。",
      imageHint = "手机通话界面、日历预约、手边的笔记。",
      icon = Icons.Outlined.RecordVoiceOver,
    ),
    sceneLesson(
      id = "train_ticket",
      title = "买火车票问班次",
      track = "旅行",
      scene = "火车站",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能询问下一班、票价、座位和站台。",
      story = "在车站先问下一班，再确认站台和是否需要换乘。",
      pattern = "When is the next train to ...?",
      phrases =
        listOf(
          "next train" to "下一班火车",
          "platform" to "站台",
          "one-way ticket" to "单程票",
          "transfer" to "换乘",
        ),
      lines =
        listOf(
          DialogueLine("你", "When is the next train to Oxford?", "下一班去牛津的火车是什么时候？"),
          DialogueLine("售票员", "It leaves at 2:15 from platform four.", "2:15 发车，四号站台。"),
          DialogueLine("你", "Great. One one-way ticket, please.", "好的。请给我一张单程票。"),
        ),
      ruleTitle = "leaves at 表示交通发车时间",
      ruleBody = "The train leaves at 2:15 / The bus leaves at 9 都是同一结构。",
      recommendation = "旅行交通高频课，句子短，适合边走边听。",
      imageHint = "火车站售票窗口、站台信息屏和车票。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    sceneLesson(
      id = "sightseeing_recommendation",
      title = "请当地人推荐玩法",
      track = "旅行",
      scene = "旅行咨询",
      duration = "8 分钟",
      level = "A2-B1",
      outcome = "能询问本地推荐、避开游客坑，并确认距离。",
      story = "旅行时别只查榜单。问当地人 What would you recommend? 常能得到更真实建议。",
      pattern = "What would you recommend around here?",
      phrases =
        listOf(
          "around here" to "这附近",
          "local favorite" to "本地人喜欢的地方",
          "touristy" to "游客味太重的",
          "within walking distance" to "步行范围内",
        ),
      lines =
        listOf(
          DialogueLine("你", "What would you recommend around here?", "这附近你推荐什么？"),
          DialogueLine("当地人", "There's a small market that's a local favorite.", "有个小市场，本地人很喜欢。"),
          DialogueLine("你", "Is it within walking distance?", "步行能到吗？"),
        ),
      ruleTitle = "would recommend 比 recommend 更委婉",
      ruleBody = "What would you recommend? 是非常自然的询问建议方式。",
      recommendation = "让旅行更像真实交流，而不是只会查地图。",
      imageHint = "街角地图、游客向当地人询问推荐的小店。",
      icon = Icons.Outlined.Collections,
    ),
    sceneLesson(
      id = "gym_membership",
      title = "健身房办卡和试课",
      track = "日常",
      scene = "健身房",
      duration = "9 分钟",
      level = "A2-B1",
      outcome = "能询问试课、月费、取消政策和开放时间。",
      story = "办健身卡前要问 trial, monthly fee, cancellation，不要直接签。",
      pattern = "Do you offer a free trial?",
      phrases =
        listOf(
          "free trial" to "免费试用/试课",
          "monthly fee" to "月费",
          "cancellation policy" to "取消政策",
          "peak hours" to "高峰时段",
        ),
      lines =
        listOf(
          DialogueLine("你", "Do you offer a free trial?", "你们有免费试用吗？"),
          DialogueLine("工作人员", "Yes, you can try one class for free.", "有，你可以免费试一节课。"),
          DialogueLine("你", "Great. What's the monthly fee after that?", "很好。之后月费是多少？"),
        ),
      ruleTitle = "Do you offer...? 适合询问服务",
      ruleBody = "Do you offer classes / discounts / trials 都是自然问法。",
      recommendation = "生活服务加健康场景，句型可迁移到很多店铺。",
      imageHint = "健身房前台、课程表、会员卡和器械区。",
      icon = Icons.Outlined.School,
    ),
  )

private fun deepPassiveLessons(): List<PassiveLesson> =
  listOf(
    quickSceneLesson(
      id = "package_pickup",
      title = "取包裹核对信息",
      track = "生活服务",
      scene = "快递柜台",
      pattern = "I'm here to pick up a package under ...",
      focus = "pick up a package" to "取包裹",
      firstLine = DialogueLine("你", "I'm here to pick up a package under Chen.", "我是来取 Chen 名下的包裹。"),
      askLine = DialogueLine("你", "Could you check this tracking number for me?", "可以帮我查一下这个物流单号吗？"),
      replyLine = DialogueLine("工作人员", "Sure. May I see your ID?", "可以。可以看一下你的证件吗？"),
      ruleTitle = "under + 姓名表示名下",
      ruleBody = "酒店、预订、取件都可以说 under Chen / under my name。",
      icon = Icons.Outlined.Download,
    ),
    quickSceneLesson(
      id = "pharmacy_cold_medicine",
      title = "药店买感冒药",
      track = "生活服务",
      scene = "药店",
      pattern = "I'm looking for something for ...",
      focus = "something for a cold" to "治感冒的药",
      firstLine = DialogueLine("你", "I'm looking for something for a cold.", "我想找点治感冒的药。"),
      askLine = DialogueLine("你", "Do I need to take it with food?", "这个需要饭后吃吗？"),
      replyLine = DialogueLine("药剂师", "Yes, take it after meals and drink plenty of water.", "需要，饭后吃，并多喝水。"),
      ruleTitle = "something for... 很自然",
      ruleBody = "药店里不知道药名时，用 something for headache/cough/cold 直接说明症状。",
      icon = Icons.Outlined.Headphones,
    ),
    quickSceneLesson(
      id = "phone_plan",
      title = "办理手机套餐",
      track = "生活服务",
      scene = "营业厅",
      pattern = "I'd like a plan with ...",
      focus = "data plan" to "流量套餐",
      firstLine = DialogueLine("你", "I'd like a plan with more data but no long contract.", "我想要流量多一点、但没有长期合约的套餐。"),
      askLine = DialogueLine("你", "Could you explain the monthly fee and cancellation policy?", "可以解释一下月费和取消政策吗？"),
      replyLine = DialogueLine("工作人员", "This plan is monthly, and you can cancel anytime.", "这个套餐按月付，可以随时取消。"),
      ruleTitle = "with 后面加需求",
      ruleBody = "a plan with more data / international calls / no contract 都可以直接套。",
      icon = Icons.Outlined.Translate,
    ),
    quickSceneLesson(
      id = "internet_outage",
      title = "家里网络断了报修",
      track = "生活服务",
      scene = "网络客服",
      pattern = "My internet has been down since ...",
      focus = "has been down" to "一直断网",
      firstLine = DialogueLine("你", "My internet has been down since this morning.", "我家网络从今天早上开始一直断。"),
      askLine = DialogueLine("你", "Could you check if there is an outage in my area?", "可以查一下我这片区是不是故障了吗？"),
      replyLine = DialogueLine("客服", "I can see an outage. A technician is working on it.", "我看到有故障。技术人员正在处理。"),
      ruleTitle = "down 可表示服务不可用",
      ruleBody = "internet/app/server is down 都表示系统或服务不能正常使用。",
      icon = Icons.Outlined.ModelTraining,
    ),
    quickSceneLesson(
      id = "utility_bill",
      title = "看不懂水电账单",
      track = "生活服务",
      scene = "账单咨询",
      pattern = "Could you help me understand this charge?",
      focus = "this charge" to "这笔费用",
      firstLine = DialogueLine("你", "Could you help me understand this charge?", "可以帮我看懂这笔费用吗？"),
      askLine = DialogueLine("你", "Is this a one-time fee or a monthly fee?", "这是一次性费用还是每月费用？"),
      replyLine = DialogueLine("客服", "It's a one-time setup fee.", "这是一次性的开通费。"),
      ruleTitle = "charge 泛指收费项目",
      ruleBody = "不确定是账单、服务费还是扣款时，用 charge 很安全。",
      icon = Icons.Outlined.EditNote,
    ),
    quickSceneLesson(
      id = "neighbor_noise",
      title = "和邻居沟通噪音",
      track = "日常",
      scene = "邻里沟通",
      pattern = "Would it be possible to keep it down after ...?",
      focus = "keep it down" to "小声一点",
      firstLine = DialogueLine("你", "Would it be possible to keep it down after 10 p.m.?", "晚上十点后可以稍微小声一点吗？"),
      askLine = DialogueLine("你", "I have an early meeting tomorrow.", "我明天一早有会。"),
      replyLine = DialogueLine("邻居", "Sorry about that. We'll keep it quiet.", "不好意思。我们会小声点。"),
      ruleTitle = "Would it be possible... 很委婉",
      ruleBody = "和邻居、同事沟通不便要求时，这个开头比 Please stop 更柔和。",
      icon = Icons.AutoMirrored.Outlined.Chat,
    ),
    quickSceneLesson(
      id = "home_repair",
      title = "家里维修预约",
      track = "生活服务",
      scene = "维修预约",
      pattern = "The ... is not working. Could someone come by?",
      focus = "come by" to "上门来看看",
      firstLine = DialogueLine("你", "The heater is not working. Could someone come by?", "暖气不能用了。可以有人上门看看吗？"),
      askLine = DialogueLine("你", "What time slots are available this week?", "这周有哪些可预约时段？"),
      replyLine = DialogueLine("客服", "We have Thursday morning or Friday afternoon.", "我们有周四上午或周五下午。"),
      ruleTitle = "time slot 表示预约时段",
      ruleBody = "预约维修、医生、课程都可以问 What time slots are available?",
      icon = Icons.Outlined.School,
    ),
    quickSceneLesson(
      id = "parking_ticket",
      title = "停车罚单申诉",
      track = "应急",
      scene = "停车管理",
      pattern = "I'd like to appeal this ticket because ...",
      focus = "appeal this ticket" to "申诉这张罚单",
      firstLine = DialogueLine("你", "I'd like to appeal this ticket because the sign was unclear.", "我想申诉这张罚单，因为标志不清楚。"),
      askLine = DialogueLine("你", "Could you tell me what evidence I need to provide?", "可以告诉我需要提供什么证据吗？"),
      replyLine = DialogueLine("工作人员", "Please upload photos and a short explanation.", "请上传照片和简短说明。"),
      ruleTitle = "appeal 表示正式申诉",
      ruleBody = "罚单、决定、结果都可以 appeal，语气比 complain 更正式。",
      icon = Icons.Outlined.EditNote,
    ),
    quickSceneLesson(
      id = "police_report",
      title = "报警说明发生了什么",
      track = "应急",
      scene = "报警",
      pattern = "I'd like to report ... It happened at ...",
      focus = "report an incident" to "报告一起事件",
      firstLine = DialogueLine("你", "I'd like to report an incident. It happened at the station.", "我想报案。事情发生在车站。"),
      askLine = DialogueLine("你", "No one is hurt, but my bag was stolen.", "没人受伤，但我的包被偷了。"),
      replyLine = DialogueLine("警员", "Please stay where you are and describe the bag.", "请待在原地并描述一下包。"),
      ruleTitle = "先安全，再细节",
      ruleBody = "应急沟通先说明是否有人受伤，再说地点、物品、时间。",
      icon = Icons.Outlined.Headphones,
    ),
    quickSceneLesson(
      id = "lost_passport",
      title = "护照丢失求助",
      track = "应急",
      scene = "使馆/警局",
      pattern = "I lost my passport and need help with ...",
      focus = "temporary travel document" to "临时旅行证件",
      firstLine = DialogueLine("你", "I lost my passport and need help with a temporary travel document.", "我护照丢了，需要办理临时旅行证件。"),
      askLine = DialogueLine("你", "What documents should I prepare?", "我需要准备哪些材料？"),
      replyLine = DialogueLine("工作人员", "You need a police report, photos, and proof of identity.", "你需要报案记录、照片和身份证明。"),
      ruleTitle = "need help with 后接事项",
      ruleBody = "need help with a document / booking / report 可以清楚说明需求。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    quickSceneLesson(
      id = "immigration_entry",
      title = "入境海关回答问题",
      track = "旅行",
      scene = "入境",
      pattern = "I'm here for ... I'll stay for ...",
      focus = "purpose of visit" to "访问目的",
      firstLine = DialogueLine("你", "I'm here for a business trip. I'll stay for five days.", "我是来商务出差的，会停留五天。"),
      askLine = DialogueLine("你", "I have a hotel reservation and a return ticket.", "我有酒店预订和返程票。"),
      replyLine = DialogueLine("海关", "Thank you. Enjoy your stay.", "谢谢。祝你旅途愉快。"),
      ruleTitle = "入境回答要短而准",
      ruleBody = "目的、停留时间、住宿和返程信息说清楚即可，不需要讲太多故事。",
      icon = Icons.Outlined.RecordVoiceOver,
    ),
    quickSceneLesson(
      id = "car_rental",
      title = "租车取车问保险",
      track = "旅行",
      scene = "租车",
      pattern = "Does this include insurance and roadside assistance?",
      focus = "roadside assistance" to "道路救援",
      firstLine = DialogueLine("你", "Does this include insurance and roadside assistance?", "这个包含保险和道路救援吗？"),
      askLine = DialogueLine("你", "Could you show me where the fuel policy is written?", "可以告诉我燃油政策写在哪里吗？"),
      replyLine = DialogueLine("工作人员", "It's here. Please return the car with a full tank.", "在这里。请满油还车。"),
      ruleTitle = "include 用来确认是否包含",
      ruleBody = "租车、酒店、门票、套餐都可以问 Does this include...?",
      icon = Icons.Outlined.Collections,
    ),
    quickSceneLesson(
      id = "hotel_room_problem",
      title = "酒店房间有问题",
      track = "旅行",
      scene = "酒店投诉",
      pattern = "There seems to be a problem with ...",
      focus = "a problem with the room" to "房间有问题",
      firstLine = DialogueLine("你", "There seems to be a problem with the air conditioner.", "空调好像有点问题。"),
      askLine = DialogueLine("你", "Could someone take a look or change my room?", "可以有人来看一下，或者帮我换房吗？"),
      replyLine = DialogueLine("前台", "I'm sorry. We'll send someone up right away.", "抱歉。我们马上派人上去。"),
      ruleTitle = "seems to be 更缓和",
      ruleBody = "投诉时用 There seems to be... 比直接说 Your room is bad 更稳。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
    ),
    quickSceneLesson(
      id = "restaurant_reservation",
      title = "餐厅订位和改时间",
      track = "旅行",
      scene = "餐厅订位",
      pattern = "I'd like to make a reservation for ...",
      focus = "make a reservation" to "预订",
      firstLine = DialogueLine("你", "I'd like to make a reservation for two at 7 p.m.", "我想订今晚七点两个人的位置。"),
      askLine = DialogueLine("你", "Could we move it to 7:30 if possible?", "如果可以的话，能改到七点半吗？"),
      replyLine = DialogueLine("餐厅", "Yes, we can hold the table until 7:30.", "可以，我们可以把桌子留到七点半。"),
      ruleTitle = "for two 表示人数",
      ruleBody = "订餐厅时说 for two / for four，时间放后面最自然。",
      icon = Icons.Outlined.Collections,
    ),
    quickSceneLesson(
      id = "museum_ticket",
      title = "买门票问优惠",
      track = "旅行",
      scene = "景点门票",
      pattern = "Do you have any discounts for ...?",
      focus = "student discount" to "学生优惠",
      firstLine = DialogueLine("你", "Do you have any discounts for students?", "学生有优惠吗？"),
      askLine = DialogueLine("你", "Is the audio guide included in the ticket?", "语音导览包含在票里吗？"),
      replyLine = DialogueLine("工作人员", "The audio guide is five dollars extra.", "语音导览另收五美元。"),
      ruleTitle = "extra 表示额外收费",
      ruleBody = "It's extra / five dollars extra 在门票、酒店、服务里都常见。",
      icon = Icons.Outlined.Translate,
    ),
    quickSceneLesson(
      id = "travel_insurance_claim",
      title = "旅行保险理赔",
      track = "旅行",
      scene = "保险客服",
      pattern = "I'd like to file a claim for ...",
      focus = "file a claim" to "提交理赔",
      firstLine = DialogueLine("你", "I'd like to file a claim for my delayed baggage.", "我想为行李延误提交理赔。"),
      askLine = DialogueLine("你", "What receipts or documents do you need?", "你们需要哪些收据或文件？"),
      replyLine = DialogueLine("客服", "Please send the airline report and your purchase receipts.", "请发送航空公司报告和购买收据。"),
      ruleTitle = "file a claim 是保险固定说法",
      ruleBody = "保险、报销、补偿类场景都可以用 file a claim。",
      icon = Icons.Outlined.EditNote,
    ),
    quickSceneLesson(
      id = "lost_luggage",
      title = "托运行李没到",
      track = "旅行",
      scene = "行李柜台",
      pattern = "My checked bag didn't arrive.",
      focus = "checked bag" to "托运行李",
      firstLine = DialogueLine("你", "My checked bag didn't arrive.", "我的托运行李没有到。"),
      askLine = DialogueLine("你", "Could you help me file a missing baggage report?", "可以帮我登记行李丢失报告吗？"),
      replyLine = DialogueLine("工作人员", "Of course. Please show me your baggage tag.", "当然。请给我看一下行李票。"),
      ruleTitle = "baggage tag 是关键凭证",
      ruleBody = "行李问题一定会用到 baggage tag / baggage claim number。",
      icon = Icons.Outlined.Headphones,
    ),
    quickSceneLesson(
      id = "project_kickoff",
      title = "客户项目启动会",
      track = "职场",
      scene = "项目启动",
      pattern = "Let's align on the goal, scope, and timeline.",
      focus = "align on" to "对齐",
      firstLine = DialogueLine("你", "Let's align on the goal, scope, and timeline.", "我们先对齐目标、范围和时间线。"),
      askLine = DialogueLine("你", "What would success look like for you?", "对你来说，什么样算成功？"),
      replyLine = DialogueLine("客户", "We need a working demo by the end of the month.", "我们月底前需要一个可运行的演示。"),
      ruleTitle = "success look like 是需求澄清句",
      ruleBody = "问客户期待时，这句比 What do you want? 更专业。",
      icon = Icons.Outlined.School,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "product_demo",
      title = "产品演示开场",
      track = "职场",
      scene = "产品演示",
      pattern = "I'll walk you through three key features.",
      focus = "walk you through" to "带你过一遍",
      firstLine = DialogueLine("你", "I'll walk you through three key features.", "我会带你看三个关键功能。"),
      askLine = DialogueLine("你", "Please stop me anytime if you have questions.", "有问题随时打断我。"),
      replyLine = DialogueLine("客户", "Sounds good. Let's start with the dashboard.", "好的。我们从仪表盘开始吧。"),
      ruleTitle = "演示要先给路线图",
      ruleBody = "three key features / the main flow / a quick overview 都能让听众不迷路。",
      icon = Icons.Outlined.ModelTraining,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "scope_negotiation",
      title = "需求范围谈判",
      track = "职场",
      scene = "范围谈判",
      pattern = "That is possible, but it would affect ...",
      focus = "affect the timeline" to "影响时间线",
      firstLine = DialogueLine("你", "That is possible, but it would affect the timeline.", "这可以做，但会影响时间线。"),
      askLine = DialogueLine("你", "Could we prioritize the must-have items first?", "我们可以先优先处理必须项吗？"),
      replyLine = DialogueLine("客户", "Yes, let's separate must-haves from nice-to-haves.", "可以，我们把必须项和加分项分开。"),
      ruleTitle = "possible but... 是谈判句型",
      ruleBody = "先承认可行，再说明代价，比直接拒绝更容易推进。",
      icon = Icons.AutoMirrored.Outlined.Chat,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "bug_report",
      title = "线上故障汇报",
      track = "职场",
      scene = "故障同步",
      pattern = "We found an issue affecting ...",
      focus = "affecting users" to "影响用户",
      firstLine = DialogueLine("你", "We found an issue affecting some users during login.", "我们发现一个影响部分用户登录的问题。"),
      askLine = DialogueLine("你", "We're checking the logs and will share an update in ten minutes.", "我们正在查日志，十分钟后同步更新。"),
      replyLine = DialogueLine("经理", "Good. Please include impact and next steps.", "好。请包含影响范围和下一步。"),
      ruleTitle = "故障汇报四要素",
      ruleBody = "issue, impact, action, next update 是线上问题同步的核心。",
      icon = Icons.Outlined.EditNote,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "salary_expectation",
      title = "面试谈薪资期望",
      track = "职场",
      scene = "面试谈薪",
      pattern = "Based on the role and market range, I'm looking for ...",
      focus = "market range" to "市场范围",
      firstLine = DialogueLine("你", "Based on the role and market range, I'm looking for around 80K.", "基于岗位和市场范围，我期望大约八万。"),
      askLine = DialogueLine("你", "I'm also open to discussing the full package.", "我也愿意讨论整体薪酬包。"),
      replyLine = DialogueLine("面试官", "Thanks. We can share more details after the next round.", "谢谢。下一轮后我们可以分享更多细节。"),
      ruleTitle = "full package 不只工资",
      ruleBody = "谈薪时 package 包含工资、奖金、福利、假期等整体待遇。",
      icon = Icons.Outlined.Person,
      taskId = EnglishTaskIds.SPEAKING,
    ),
    quickSceneLesson(
      id = "ask_for_leave",
      title = "向经理请假",
      track = "职场",
      scene = "请假",
      pattern = "I'd like to take ... off because ...",
      focus = "take Friday off" to "周五请假",
      firstLine = DialogueLine("你", "I'd like to take Friday off because of a family matter.", "我想周五请假，因为家里有事。"),
      askLine = DialogueLine("你", "I'll finish the urgent tasks before I leave.", "我会在离开前完成紧急任务。"),
      replyLine = DialogueLine("经理", "Okay. Please update the team before Thursday.", "可以。请周四前同步团队。"),
      ruleTitle = "take ... off 是请假固定说法",
      ruleBody = "take a day off / take Friday off / take next week off 都常用。",
      icon = Icons.Outlined.EditNote,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "networking_event",
      title = "行业活动自然破冰",
      track = "职场",
      scene = "行业社交",
      pattern = "What brought you to this event?",
      focus = "brought you here" to "是什么让你来这里",
      firstLine = DialogueLine("你", "Hi, I'm Chen. What brought you to this event?", "你好，我是 Chen。你为什么来这个活动？"),
      askLine = DialogueLine("你", "I'm interested in learning how teams use AI tools.", "我对团队如何使用 AI 工具很感兴趣。"),
      replyLine = DialogueLine("对方", "Same here. I work in product operations.", "我也是。我做产品运营。"),
      ruleTitle = "What brought you... 比 Why are you here 更自然",
      ruleBody = "社交破冰要轻松一点，这个问法更友好。",
      icon = Icons.AutoMirrored.Outlined.Chat,
      taskId = EnglishTaskIds.SPEAKING,
    ),
    quickSceneLesson(
      id = "presentation_qna",
      title = "演讲后回答提问",
      track = "职场",
      scene = "Q&A",
      pattern = "That's a great question. The short answer is ...",
      focus = "short answer" to "简短回答",
      firstLine = DialogueLine("你", "That's a great question. The short answer is yes.", "这是个很好的问题。简短回答是，可以。"),
      askLine = DialogueLine("你", "The reason is that we tested it with real users.", "原因是我们用真实用户测试过。"),
      replyLine = DialogueLine("听众", "Could you share one example?", "可以分享一个例子吗？"),
      ruleTitle = "先给短答案，再解释",
      ruleBody = "Q&A 不要一上来绕。先答 yes/no/it depends，再补理由。",
      icon = Icons.Outlined.RecordVoiceOver,
      taskId = EnglishTaskIds.SPEAKING,
    ),
    quickSceneLesson(
      id = "office_hours",
      title = "找老师 office hours",
      track = "校园",
      scene = "老师答疑",
      pattern = "I have a question about ... Could you clarify ...?",
      focus = "clarify" to "讲清楚/澄清",
      firstLine = DialogueLine("你", "I have a question about the assignment.", "我有个作业相关的问题。"),
      askLine = DialogueLine("你", "Could you clarify what you expect in the final section?", "可以讲清楚最后一部分你期待什么吗？"),
      replyLine = DialogueLine("老师", "Sure. I want to see your own analysis, not just a summary.", "当然。我想看到你自己的分析，而不只是总结。"),
      ruleTitle = "clarify 适合学术提问",
      ruleBody = "当你不是完全不懂，而是需要更清楚要求时，用 clarify。",
      icon = Icons.AutoMirrored.Outlined.MenuBook,
      taskId = EnglishTaskIds.READING,
    ),
    quickSceneLesson(
      id = "assignment_extension",
      title = "申请作业延期",
      track = "校园",
      scene = "作业延期",
      pattern = "Would it be possible to get an extension until ...?",
      focus = "get an extension" to "获得延期",
      firstLine = DialogueLine("你", "Would it be possible to get an extension until Monday?", "可以延期到周一吗？"),
      askLine = DialogueLine("你", "I had a medical appointment and need a little more time.", "我有一个医疗预约，需要多一点时间。"),
      replyLine = DialogueLine("老师", "I can give you two extra days.", "我可以给你额外两天。"),
      ruleTitle = "extension 是延期名词",
      ruleBody = "作业、项目、截止时间都可以 ask for an extension。",
      icon = Icons.Outlined.EditNote,
      taskId = EnglishTaskIds.READING,
    ),
    quickSceneLesson(
      id = "group_project_roles",
      title = "小组作业分工",
      track = "校园",
      scene = "小组项目",
      pattern = "How should we divide the work?",
      focus = "divide the work" to "分工",
      firstLine = DialogueLine("你", "How should we divide the work?", "我们应该怎么分工？"),
      askLine = DialogueLine("你", "I can handle the slides if someone takes the research part.", "如果有人负责调研，我可以做幻灯片。"),
      replyLine = DialogueLine("同学", "That works. I'll take the research part.", "可以。我负责调研。"),
      ruleTitle = "I'll handle/take... 表示承担任务",
      ruleBody = "分工时用 I can handle... / I'll take... 都很自然。",
      icon = Icons.Outlined.School,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "campus_orientation",
      title = "校园问路和报到",
      track = "校园",
      scene = "校园报到",
      pattern = "Could you point me to ...?",
      focus = "point me to" to "指给我去...",
      firstLine = DialogueLine("你", "Could you point me to the registration desk?", "可以告诉我报到处在哪吗？"),
      askLine = DialogueLine("你", "Is it in this building or across the street?", "是在这栋楼里还是街对面？"),
      replyLine = DialogueLine("志愿者", "It's on the second floor of this building.", "就在这栋楼二楼。"),
      ruleTitle = "point me to 比 where is 更口语",
      ruleBody = "问路时 Could you point me to...? 很自然，也很礼貌。",
      icon = Icons.Outlined.School,
    ),
    quickSceneLesson(
      id = "parent_teacher_meeting",
      title = "家长会问学习情况",
      track = "亲子",
      scene = "家长会",
      pattern = "How is my child doing in ...?",
      focus = "doing in class" to "课堂表现",
      firstLine = DialogueLine("你", "How is my child doing in class?", "我孩子在课堂上表现怎么样？"),
      askLine = DialogueLine("你", "Is there anything we should practice at home?", "有什么我们在家需要练习的吗？"),
      replyLine = DialogueLine("老师", "Reading aloud for ten minutes a day would help.", "每天朗读十分钟会有帮助。"),
      ruleTitle = "How is ... doing? 问表现",
      ruleBody = "孩子、项目、团队状态都可以用 How is ... doing?",
      icon = Icons.Outlined.School,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "daycare_pickup",
      title = "幼儿园接送沟通",
      track = "亲子",
      scene = "接送",
      pattern = "I'm here to pick up ...",
      focus = "pick up my child" to "接孩子",
      firstLine = DialogueLine("你", "I'm here to pick up my child, Leo.", "我是来接我的孩子 Leo 的。"),
      askLine = DialogueLine("你", "Did he eat well today?", "他今天吃得好吗？"),
      replyLine = DialogueLine("老师", "Yes, and he took a short nap after lunch.", "吃得不错，午饭后还小睡了一会儿。"),
      ruleTitle = "pick up 可用于接人",
      ruleBody = "接孩子、接朋友、取包裹都可以用 pick up。",
      icon = Icons.Outlined.Person,
    ),
    quickSceneLesson(
      id = "vet_visit",
      title = "宠物看医生",
      track = "生活服务",
      scene = "宠物医院",
      pattern = "My dog has been ... since ...",
      focus = "has been vomiting" to "一直呕吐",
      firstLine = DialogueLine("你", "My dog has been coughing since last night.", "我的狗从昨晚开始一直咳嗽。"),
      askLine = DialogueLine("你", "Should I bring any records or food information?", "我需要带记录或食物信息吗？"),
      replyLine = DialogueLine("兽医", "Please bring vaccination records if you have them.", "如果有疫苗记录，请带上。"),
      ruleTitle = "宠物症状也用 has been",
      ruleBody = "描述持续状态时，用 has been coughing/eating less/acting tired。",
      icon = Icons.Outlined.Headphones,
    ),
    quickSceneLesson(
      id = "birthday_invite",
      title = "邀请朋友参加生日",
      track = "社交",
      scene = "邀请",
      pattern = "I'm having ... Would you like to come?",
      focus = "would you like to come" to "你想来吗",
      firstLine = DialogueLine("你", "I'm having a small birthday dinner on Saturday.", "我周六有个小型生日晚餐。"),
      askLine = DialogueLine("你", "Would you like to come?", "你想来吗？"),
      replyLine = DialogueLine("朋友", "I'd love to. What time should I be there?", "我很想去。我几点到？"),
      ruleTitle = "I'm having... 可表示举办",
      ruleBody = "聚会、晚餐、会议都可以说 I'm having a party/dinner/meeting。",
      icon = Icons.AutoMirrored.Outlined.Chat,
    ),
    quickSceneLesson(
      id = "apology_mistake",
      title = "为失误道歉并补救",
      track = "社交",
      scene = "道歉",
      pattern = "I'm sorry about ... I'll make it right by ...",
      focus = "make it right" to "补救",
      firstLine = DialogueLine("你", "I'm sorry about the confusion. I'll make it right.", "对这次混乱我很抱歉。我会补救。"),
      askLine = DialogueLine("你", "I'll send the correct file in five minutes.", "我五分钟内发正确文件。"),
      replyLine = DialogueLine("对方", "Thanks for fixing it quickly.", "谢谢你这么快处理。"),
      ruleTitle = "道歉要加行动",
      ruleBody = "只说 sorry 不够，后面接 I'll... 才像真正解决问题。",
      icon = Icons.Outlined.EditNote,
    ),
    quickSceneLesson(
      id = "compliment_response",
      title = "自然回应夸奖",
      track = "社交",
      scene = "回应夸奖",
      pattern = "Thank you. That means a lot.",
      focus = "means a lot" to "对我很重要",
      firstLine = DialogueLine("你", "Thank you. That means a lot.", "谢谢。这对我很重要。"),
      askLine = DialogueLine("你", "I worked hard on that presentation.", "我确实为那次展示花了很多心思。"),
      replyLine = DialogueLine("朋友", "It really showed.", "真的看得出来。"),
      ruleTitle = "接受夸奖不用急着否定",
      ruleBody = "英语里自然接受 compliment 很重要，Thank you + 一句补充就好。",
      icon = Icons.Outlined.Star,
    ),
    quickSceneLesson(
      id = "online_meeting_tech",
      title = "线上会议技术问题",
      track = "职场",
      scene = "线上会议",
      pattern = "I think my audio is cutting out.",
      focus = "cutting out" to "断断续续",
      firstLine = DialogueLine("你", "I think my audio is cutting out.", "我的声音好像断断续续。"),
      askLine = DialogueLine("你", "Could you give me a second to reconnect?", "可以给我一分钟重新连接吗？"),
      replyLine = DialogueLine("同事", "Sure, we'll wait.", "可以，我们等你。"),
      ruleTitle = "cut out 描述声音/网络中断",
      ruleBody = "Your audio is cutting out / The video froze 都是线上会议高频句。",
      icon = Icons.Outlined.Headphones,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
    quickSceneLesson(
      id = "doctor_followup",
      title = "复诊说明恢复情况",
      track = "应急",
      scene = "复诊",
      pattern = "It's getting better, but I still have ...",
      focus = "getting better" to "正在好转",
      firstLine = DialogueLine("你", "It's getting better, but I still have some pain.", "正在好转，但我还是有点疼。"),
      askLine = DialogueLine("你", "Should I continue the medicine for a few more days?", "我还需要继续吃几天药吗？"),
      replyLine = DialogueLine("医生", "Yes, finish the course and come back if it gets worse.", "需要，吃完整个疗程，如果变严重再回来。"),
      ruleTitle = "getting better/worse 描述变化",
      ruleBody = "复诊要说变化趋势，不只是重复症状。",
      icon = Icons.Outlined.Headphones,
    ),
    quickSceneLesson(
      id = "emergency_location",
      title = "紧急电话说明位置",
      track = "应急",
      scene = "紧急电话",
      pattern = "I'm at ... near ... Please send help.",
      focus = "send help" to "派人来帮忙",
      firstLine = DialogueLine("你", "I'm at the north entrance near the bus stop.", "我在公交站附近的北入口。"),
      askLine = DialogueLine("你", "Someone needs medical help. Please send help.", "有人需要医疗帮助。请派人来。"),
      replyLine = DialogueLine("接线员", "Stay on the line and tell me what happened.", "不要挂断，告诉我发生了什么。"),
      ruleTitle = "紧急电话先报位置",
      ruleBody = "位置、人数、伤情、危险是否持续，是紧急通话最重要的信息。",
      icon = Icons.Outlined.RecordVoiceOver,
    ),
    quickSceneLesson(
      id = "job_offer_questions",
      title = "收到 offer 后问清楚",
      track = "职场",
      scene = "Offer 沟通",
      pattern = "Could you clarify the details of ...?",
      focus = "clarify the details" to "澄清细节",
      firstLine = DialogueLine("你", "Could you clarify the details of the benefits package?", "可以说明一下福利待遇的细节吗？"),
      askLine = DialogueLine("你", "I'd also like to understand the start date and remote policy.", "我也想了解入职日期和远程政策。"),
      replyLine = DialogueLine("HR", "Of course. I'll send you a written summary today.", "当然。我今天会给你发书面总结。"),
      ruleTitle = "offer 不要只看薪资",
      ruleBody = "start date, benefits, remote policy, probation 都要问清楚。",
      icon = Icons.Outlined.Person,
      taskId = EnglishTaskIds.TUTOR_CHAT,
    ),
  )

private fun quickSceneLesson(
  id: String,
  title: String,
  track: String,
  scene: String,
  pattern: String,
  focus: Pair<String, String>,
  firstLine: DialogueLine,
  askLine: DialogueLine,
  replyLine: DialogueLine,
  ruleTitle: String,
  ruleBody: String,
  icon: ImageVector,
  duration: String = "8 分钟",
  level: String = "A2-B1",
  taskId: String = EnglishTaskIds.SPEAKING,
): PassiveLesson =
  sceneLesson(
    id = id,
    title = title,
    track = track,
    scene = scene,
    duration = duration,
    level = level,
    outcome = "能在${scene}场景中完成关键沟通：说明情况、提出请求、确认下一步。",
    story = "这个场景常见但容易卡壳。先用主句开口，再用一句具体请求把对话推进，最后确认对方给出的下一步。",
    pattern = pattern,
    phrases =
      listOf(
        focus,
        pattern to "今日主句",
        "Could you help me with this?" to "可以帮我处理一下吗？",
        "Let me confirm the next step." to "我确认一下下一步。",
      ),
    lines = listOf(firstLine, askLine, replyLine),
    ruleTitle = ruleTitle,
    ruleBody = ruleBody,
    recommendation = "可直接播放，被动听熟后再点 AI 演练。",
    imageHint = "$scene 场景，人物正在沟通，画面能看出任务细节。",
    icon = icon,
    taskId = taskId,
    practiceSteps =
      listOf(
        "听一遍三句对话，只抓住场景和目的。",
        "跟读主句：$pattern",
        "把人名、时间、地点换成你的真实信息。",
        "用 AI 演练让对方追问一个细节。",
      ),
    mistakeAlerts =
      listOf(
        "不要只说一个单词，要用完整句说明目的。",
        "请求帮助时用 Could you，语气更稳。",
        "结尾要确认 next step，不要让对话悬着。",
      ),
    shadowing = listOf(pattern, firstLine.english, askLine.english, "Let me confirm the next step."),
    challenge = "用 30 秒复述：我是谁、我要处理什么、我希望对方怎么帮我。",
  )

private fun sceneLesson(
  id: String,
  title: String,
  track: String,
  scene: String,
  duration: String,
  level: String,
  outcome: String,
  story: String,
  pattern: String,
  phrases: List<Pair<String, String>>,
  lines: List<DialogueLine>,
  ruleTitle: String,
  ruleBody: String,
  recommendation: String,
  imageHint: String,
  icon: ImageVector,
  taskId: String = EnglishTaskIds.SPEAKING,
  practiceSteps: List<String> = emptyList(),
  mistakeAlerts: List<String> = emptyList(),
  shadowing: List<String> = emptyList(),
  challenge: String = "",
): PassiveLesson =
  PassiveLesson(
    id = id,
    title = title,
    scene = scene,
    duration = duration,
    level = level,
    outcome = outcome,
    story = story,
    pattern = pattern,
    phrases = phrases,
    lines = lines,
    knowledge = listOf(KnowledgeCard(ruleTitle, ruleBody)),
    taskId = taskId,
    icon = icon,
    track = track,
    recommendation = recommendation,
    imageHint = imageHint,
    practiceSteps = practiceSteps.ifEmpty { defaultPracticeSteps(pattern, lines) },
    mistakeAlerts = mistakeAlerts.ifEmpty { defaultMistakeAlerts(pattern) },
    shadowing = shadowing.ifEmpty { defaultShadowing(lines, pattern) },
    challenge = challenge.ifBlank { "把主句换成你的真实信息，再完整说出一遍对话开场。" },
  )

private fun defaultPracticeSteps(pattern: String, lines: List<DialogueLine>): List<String> =
  listOf(
    "先听主句：$pattern",
    "跟读第一句：${lines.firstOrNull()?.english.orEmpty()}",
    "遮住中文，只看英文说出意思。",
    "把关键词替换成自己的真实信息，再说一次。",
  )

private fun defaultMistakeAlerts(pattern: String): List<String> =
  listOf(
    "不要逐词翻译中文，先套住主句结构：$pattern",
    "请求别人帮忙时多用 Could you / I'd like to，语气更自然。",
    "对方给出方案后，用 That works / Let me confirm 来收尾。",
  )

private fun defaultShadowing(lines: List<DialogueLine>, pattern: String): List<String> =
  (listOf(pattern) + lines.map { it.english })
    .filter { it.isNotBlank() }
    .take(5)

private fun homeEntries(): List<LearningEntry> =
  listOf(
    LearningEntry("AI 智能造课", "输入任意真实场景，自动生成完整课程", Icons.Outlined.AutoAwesome, EnglishTaskIds.COURSE_GENERATOR),
    LearningEntry("AI 英语教练", "聊天式学习，中英双语解释", Icons.AutoMirrored.Outlined.Chat, EnglishTaskIds.TUTOR_CHAT),
    LearningEntry("语法纠错", "修正句子、解释错误点", Icons.Outlined.EditNote, EnglishTaskIds.GRAMMAR),
    LearningEntry("单词记忆", "生成释义、例句和记忆提示", Icons.Outlined.Translate, EnglishTaskIds.VOCABULARY),
    LearningEntry("阅读理解", "摘要、生词和长难句分析", Icons.AutoMirrored.Outlined.MenuBook, EnglishTaskIds.READING),
  )

private fun practiceEntries(): List<LearningEntry> =
  listOf(
    LearningEntry("AI 智能造课", "自动生成配图、句型、对话、知识点和跟读脚本", Icons.Outlined.AutoAwesome, EnglishTaskIds.COURSE_GENERATOR),
    LearningEntry("AI 教练", "自由聊天、老师、外教、面试官", Icons.AutoMirrored.Outlined.Chat, EnglishTaskIds.TUTOR_CHAT),
    LearningEntry("口语", "场景对话和自然表达改写", Icons.Outlined.RecordVoiceOver, EnglishTaskIds.SPEAKING),
    LearningEntry("语法", "纠错、解释和相似例句", Icons.Outlined.EditNote, EnglishTaskIds.GRAMMAR),
    LearningEntry("听力", "转写文本的逐句精听", Icons.Outlined.Headphones, EnglishTaskIds.LISTENING),
    LearningEntry("阅读", "文章难度、生词、题目解析", Icons.AutoMirrored.Outlined.MenuBook, EnglishTaskIds.READING),
    LearningEntry("图片", "看图描述、词汇和情景对话", Icons.Outlined.Collections, EnglishTaskIds.IMAGE),
  )

private fun formatBytes(bytes: Long): String {
  if (bytes <= 0L) return "-"
  val formatter = DecimalFormat("#.#")
  val gb = bytes / 1024.0 / 1024.0 / 1024.0
  if (gb >= 1) return "${formatter.format(gb)} GB"
  val mb = bytes / 1024.0 / 1024.0
  return "${formatter.format(mb)} MB"
}
