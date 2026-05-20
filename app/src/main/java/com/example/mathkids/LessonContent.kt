package com.example.mathkids

data class LessonContent(
    val operation: MathOperation,
    val title: String,
    val explanation: String,
    val example: String,
    val tasks: List<Problem>
)
