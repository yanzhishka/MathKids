package com.example.mathkids

import kotlin.random.Random

// Собирает короткие раунды, которые можно пройти за несколько касаний.
object MiniGameFactory {
    private val random = Random(System.currentTimeMillis())

    fun countGame(): CountGameState {
        return CountGameState(target = random.nextInt(3, 11))
    }

    fun matchGame(previousRoundsWon: Int = 0): MatchGameState {
        val pairs = buildList<MatchPair> {
            var id = 1
            while (size < PAIR_COUNT) {
                val operation = MathOperation.entries.random(random)
                val problem = ProblemGenerator.randomProblem(operation, Difficulty.EASY)

                // Ответы не повторяются, иначе матчинг станет неоднозначным.
                if (none { it.answer == problem.answer }) {
                    add(
                        MatchPair(
                            id = id,
                            expression = problem.expression,
                            answer = problem.answer,
                            operation = operation
                        )
                    )
                    id += 1
                }
            }
        }
        return MatchGameState(
            pairs = pairs,
            answerOptions = pairs.map { it.answer }.shuffled(random),
            roundsWon = previousRoundsWon
        )
    }

    private const val PAIR_COUNT = 3
}
