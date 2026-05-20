package com.example.mathkids

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

object DailyChallengeFactory {
    fun todayKey(): String = DATE_FORMAT.format(Date())

    fun yesterdayKey(): String {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }.time.let(DATE_FORMAT::format)
    }

    fun problemForToday(): Problem {
        val calendar = Calendar.getInstance()
        val seed = calendar.get(Calendar.YEAR) * 400 + calendar.get(Calendar.DAY_OF_YEAR)
        val random = Random(seed)
        val operation = MathOperation.entries[seed % MathOperation.entries.size]

        return when (operation) {
            MathOperation.ADDITION -> {
                val left = random.nextInt(3, 13)
                val right = random.nextInt(2, 11)
                dailyProblem(operation, left, right)
            }
            MathOperation.SUBTRACTION -> {
                val left = random.nextInt(8, 19)
                val right = random.nextInt(2, left)
                dailyProblem(operation, left, right)
            }
            MathOperation.MULTIPLICATION -> {
                val left = random.nextInt(2, 8)
                val right = random.nextInt(2, 7)
                dailyProblem(operation, left, right)
            }
            MathOperation.DIVISION -> {
                val right = random.nextInt(2, 7)
                val answer = random.nextInt(2, 7)
                dailyProblem(operation, right * answer, right)
            }
        }
    }

    private fun dailyProblem(operation: MathOperation, left: Int, right: Int): Problem {
        return ProblemGenerator.fixedProblem(
            operation = operation,
            left = left,
            right = right,
            story = "Задание дня: реши пример и получи ежедневный бонус."
        )
    }

    private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.US)
}
