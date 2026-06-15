/*
 * Copyright 2026 The Edge English Tutor Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */

package com.google.ai.edge.gallery.english.domain

object EnglishTaskIds {
  const val TUTOR_CHAT = "english_tutor_chat"
  const val SPEAKING = "english_speaking"
  const val GRAMMAR = "english_grammar"
  const val VOCABULARY = "english_vocabulary"
  const val LISTENING = "english_listening"
  const val READING = "english_reading"
  const val IMAGE = "english_image"
  const val COURSE_GENERATOR = "english_course_generator"
}

enum class TutorMode(val label: String, val instruction: String) {
  FREE_CHAT("自由聊天", "Help the learner chat naturally and correct major issues."),
  CHINESE_EXPLANATION("中文解释", "Explain key English points in concise Chinese."),
  IMMERSION("全英文沉浸", "Use English first and keep Chinese only for essential clarification."),
  TEACHER("老师模式", "Act as a patient English teacher with step-by-step feedback."),
  FOREIGN_TEACHER("外教模式", "Act as a native-speaking conversation partner."),
  INTERVIEWER("面试官模式", "Act as an interviewer and ask follow-up questions."),
  BUSINESS("商务英语", "Focus on concise, professional business English."),
  TRAVEL("旅行英语", "Focus on practical travel English in real scenarios."),
}

enum class SpeakingScenario(val label: String) {
  DAILY("日常闲聊"),
  TRAVEL("旅行"),
  RESTAURANT("餐厅点餐"),
  HOTEL("酒店入住"),
  MEETING("工作会议"),
  INTERVIEW("面试"),
  BUSINESS_EMAIL("商务邮件口头表达"),
  IELTS_PART_1("雅思口语 Part 1"),
  IELTS_PART_2("雅思口语 Part 2"),
  IELTS_PART_3("雅思口语 Part 3"),
}
