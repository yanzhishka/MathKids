package com.example.mathkids

enum class MathOperation(
    val title: String,
    val symbol: String,
    val menuTitle: String
) {
    ADDITION("Сложение", "+", "Сложение"),
    SUBTRACTION("Вычитание", "-", "Вычитание"),
    MULTIPLICATION("Умножение", "×", "Умножение"),
    DIVISION("Деление", "÷", "Деление");

    fun calculate(left: Int, right: Int): Int {
        return when (this) {
            ADDITION -> left + right
            SUBTRACTION -> left - right
            MULTIPLICATION -> left * right
            DIVISION -> left / right
        }
    }

    fun expression(left: Int, right: Int): String = "$left $symbol $right"
}
