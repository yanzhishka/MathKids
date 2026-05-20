package com.example.mathkids

data class AdvancedProblem(
    val topic: AdvancedTopic,
    val expression: String,
    val answer: Int,
    val options: List<Int>,
    val story: String,
    val hint: String
)
