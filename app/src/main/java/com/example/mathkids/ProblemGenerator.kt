package com.example.mathkids

import kotlin.random.Random

// Генерирует детские примеры: маленькие числа, понятные истории и честные ответы.
object ProblemGenerator {
    private val random = Random(System.currentTimeMillis())

    fun randomProblem(operation: MathOperation?, difficulty: Difficulty = Difficulty.EASY): Problem {
        val pickedOperation = operation ?: MathOperation.entries.random(random)
        return when (pickedOperation) {
            MathOperation.ADDITION -> {
                val max = when (difficulty) {
                    Difficulty.EASY -> 8
                    Difficulty.MEDIUM -> 13
                    Difficulty.HARD -> 21
                }
                val left = random.nextInt(1, max)
                val right = random.nextInt(1, max)
                createProblem(pickedOperation, left, right, storyFor(pickedOperation, left, right))
            }
            MathOperation.SUBTRACTION -> {
                val max = when (difficulty) {
                    Difficulty.EASY -> 11
                    Difficulty.MEDIUM -> 19
                    Difficulty.HARD -> 31
                }
                val left = random.nextInt(3, max)
                val right = random.nextInt(1, left)
                createProblem(pickedOperation, left, right, storyFor(pickedOperation, left, right))
            }
            MathOperation.MULTIPLICATION -> {
                val max = when (difficulty) {
                    Difficulty.EASY -> 6
                    Difficulty.MEDIUM -> 8
                    Difficulty.HARD -> 11
                }
                val left = random.nextInt(1, max)
                val right = random.nextInt(1, max)
                createProblem(pickedOperation, left, right, storyFor(pickedOperation, left, right))
            }
            MathOperation.DIVISION -> {
                val max = when (difficulty) {
                    Difficulty.EASY -> 6
                    Difficulty.MEDIUM -> 8
                    Difficulty.HARD -> 11
                }
                val right = random.nextInt(2, max)
                val answer = random.nextInt(1, max)

                // Так деление всегда получается без остатка.
                val left = right * answer
                createProblem(pickedOperation, left, right, storyFor(pickedOperation, left, right))
            }
        }
    }

    fun fixedProblem(operation: MathOperation, left: Int, right: Int, story: String): Problem {
        return createProblem(operation, left, right, story)
    }

    private fun createProblem(operation: MathOperation, left: Int, right: Int, story: String): Problem {
        val answer = operation.calculate(left, right)
        return Problem(
            operation = operation,
            left = left,
            right = right,
            answer = answer,
            options = optionsFor(answer),
            story = story,
            hint = hintFor(operation, left, right, answer)
        )
    }

    private fun optionsFor(correctAnswer: Int): List<Int> {
        // Неправильные варианты рядом с ответом, чтобы выбор был осмысленным.
        val options = linkedSetOf(correctAnswer)
        val offsets = listOf(-4, -3, -2, -1, 1, 2, 3, 4, 5).shuffled(random)

        offsets.forEach { offset ->
            val candidate = correctAnswer + offset
            if (candidate >= 0 && options.size < OPTION_COUNT) {
                options.add(candidate)
            }
        }

        while (options.size < OPTION_COUNT) {
            options.add(correctAnswer + random.nextInt(6, 12))
        }

        return options.shuffled(random)
    }

    private fun storyFor(operation: MathOperation, left: Int, right: Int): String {
        return when (operation) {
            MathOperation.ADDITION ->
                "У Лены есть $left яблок, и мама дала еще $right. Сколько яблок стало?"
            MathOperation.SUBTRACTION ->
                "У Димы было $left конфет, $right он отдал другу. Сколько конфет осталось?"
            MathOperation.MULTIPLICATION ->
                "На каждой полке стоит $left игрушек. Полок $right. Сколько игрушек всего?"
            MathOperation.DIVISION ->
                "$left кубиков нужно разложить поровну в $right коробки. Сколько кубиков в каждой?"
        }
    }

    private fun hintFor(operation: MathOperation, left: Int, right: Int, answer: Int): String {
        return when (operation) {
            MathOperation.ADDITION ->
                "Подсказка: начни с $left и досчитай еще $right шага. Получится $answer."
            MathOperation.SUBTRACTION ->
                "Подсказка: представь $left предметов и убери $right. Остаток будет ответом."
            MathOperation.MULTIPLICATION ->
                "Подсказка: это $right одинаковых групп по $left. Можно сложить $left несколько раз."
            MathOperation.DIVISION ->
                "Подсказка: раздавай $left предметов поровну в $right группы. В каждой группе будет $answer."
        }
    }

    private const val OPTION_COUNT = 4
}
