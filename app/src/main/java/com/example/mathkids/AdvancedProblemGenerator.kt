package com.example.mathkids

import kotlin.math.pow
import kotlin.random.Random

object AdvancedProblemGenerator {
    private val random = Random(System.currentTimeMillis())

    fun randomProblem(topic: AdvancedTopic?): AdvancedProblem {
        return when (topic ?: AdvancedTopic.entries.random(random)) {
            AdvancedTopic.POWERS -> powerProblem()
            AdvancedTopic.ROOTS -> rootProblem()
            AdvancedTopic.LOGARITHMS -> logarithmProblem()
            AdvancedTopic.TRIGONOMETRY -> trigonometryProblem()
        }
    }

    private fun powerProblem(): AdvancedProblem {
        val base = random.nextInt(2, 6)
        val power = random.nextInt(2, 4)
        val answer = base.toDouble().pow(power).toInt()
        return AdvancedProblem(
            topic = AdvancedTopic.POWERS,
            expression = "$base^$power",
            answer = answer,
            options = optionsFor(answer),
            story = "Степень показывает, сколько раз число умножается само на себя.",
            hint = "Начни с основания и умножай его само на себя столько раз, сколько указано сверху."
        )
    }

    private fun rootProblem(): AdvancedProblem {
        val answer = random.nextInt(2, 13)
        val value = answer * answer
        return AdvancedProblem(
            topic = AdvancedTopic.ROOTS,
            expression = "√$value",
            answer = answer,
            options = optionsFor(answer),
            story = "Корень ищет число, которое при умножении на себя даёт исходное число.",
            hint = "Проверь варианты: какое число при умножении на само себя даёт число под корнем?"
        )
    }

    private fun logarithmProblem(): AdvancedProblem {
        val base = random.nextInt(2, 6)
        val answer = random.nextInt(2, 5)
        val value = base.toDouble().pow(answer).toInt()
        return AdvancedProblem(
            topic = AdvancedTopic.LOGARITHMS,
            expression = "log${base.toSubscript()}($value)",
            answer = answer,
            options = optionsFor(answer),
            story = "Логарифм спрашивает: в какую степень нужно возвести основание?",
            hint = "Подумай, какая степень числа $base даёт $value."
        )
    }

    private fun trigonometryProblem(): AdvancedProblem {
        val examples = listOf(
            Triple("sin 0°", 0, "sin 0° = 0"),
            Triple("sin 90°", 1, "sin 90° = 1"),
            Triple("sin 180°", 0, "sin 180° = 0"),
            Triple("cos 0°", 1, "cos 0° = 1"),
            Triple("cos 90°", 0, "cos 90° = 0"),
            Triple("cos 180°", -1, "cos 180° = -1")
        )
        val (expression, answer, hint) = examples.random(random)
        return AdvancedProblem(
            topic = AdvancedTopic.TRIGONOMETRY,
            expression = expression,
            answer = answer,
            options = optionsFor(answer),
            story = "Тригонометрия помогает работать с углами. Здесь только короткие значения.",
            hint = hint
        )
    }

    private fun optionsFor(correctAnswer: Int): List<Int> {
        val options = linkedSetOf(correctAnswer)
        val offsets = listOf(-5, -3, -2, -1, 1, 2, 3, 5).shuffled(random)
        offsets.forEach { offset ->
            if (options.size < OPTION_COUNT) {
                options.add(correctAnswer + offset)
            }
        }
        while (options.size < OPTION_COUNT) {
            options.add(correctAnswer + random.nextInt(6, 12))
        }
        return options.shuffled(random)
    }

    private fun Int.toSubscript(): String {
        return toString().map { digit ->
            when (digit) {
                '0' -> '₀'
                '1' -> '₁'
                '2' -> '₂'
                '3' -> '₃'
                '4' -> '₄'
                '5' -> '₅'
                '6' -> '₆'
                '7' -> '₇'
                '8' -> '₈'
                else -> '₉'
            }
        }.joinToString(separator = "")
    }

    private const val OPTION_COUNT = 4
}
