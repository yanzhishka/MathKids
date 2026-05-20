package com.example.mathkids

data class Problem(
    val operation: MathOperation,
    val left: Int,
    val right: Int,
    val answer: Int,
    val options: List<Int>,
    val story: String,
    val hint: String
) {
    val expression: String
        get() = operation.expression(left, right)
}
