package com.example.mathkids

object LessonCatalog {
    fun contentFor(operation: MathOperation): LessonContent {
        return when (operation) {
            MathOperation.ADDITION -> addition()
            MathOperation.SUBTRACTION -> subtraction()
            MathOperation.MULTIPLICATION -> multiplication()
            MathOperation.DIVISION -> division()
        }
    }

    private fun addition(): LessonContent {
        return LessonContent(
            operation = MathOperation.ADDITION,
            title = "Учимся складывать",
            explanation = "Сложение помогает узнать, сколько предметов получится вместе. Если к двум яблокам добавить еще три, мы считаем все яблоки сразу.",
            example = "2 яблока + 3 яблока = 5 яблок. Значит, 2 + 3 = 5.",
            tasks = listOf(
                ProblemGenerator.fixedProblem(
                    MathOperation.ADDITION,
                    2,
                    3,
                    "На тарелке 2 яблока. Положили еще 3. Сколько яблок на тарелке?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.ADDITION,
                    4,
                    1,
                    "У Маши 4 карандаша, и ей подарили еще 1. Сколько карандашей стало?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.ADDITION,
                    3,
                    3,
                    "В коробке 3 машинки и рядом еще 3. Сколько машинок всего?"
                )
            )
        )
    }

    private fun subtraction(): LessonContent {
        return LessonContent(
            operation = MathOperation.SUBTRACTION,
            title = "Учимся вычитать",
            explanation = "Вычитание показывает, сколько останется, если часть предметов убрать. Было пять конфет, одну съели, значит конфет стало меньше.",
            example = "5 конфет - 1 конфета = 4 конфеты. Значит, 5 - 1 = 4.",
            tasks = listOf(
                ProblemGenerator.fixedProblem(
                    MathOperation.SUBTRACTION,
                    5,
                    1,
                    "У Саши было 5 конфет. 1 конфету он съел. Сколько осталось?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.SUBTRACTION,
                    7,
                    2,
                    "В песочнице было 7 формочек. 2 забрали домой. Сколько формочек осталось?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.SUBTRACTION,
                    6,
                    3,
                    "На столе лежало 6 кубиков. 3 кубика убрали. Сколько кубиков осталось?"
                )
            )
        )
    }

    private fun multiplication(): LessonContent {
        return LessonContent(
            operation = MathOperation.MULTIPLICATION,
            title = "Учимся умножать",
            explanation = "Умножение помогает быстро сложить одинаковые группы. Если в двух коробках по четыре игрушки, можно посчитать 4 + 4 или сразу 2 раза по 4.",
            example = "2 коробки по 4 игрушки = 8 игрушек. Значит, 2 × 4 = 8.",
            tasks = listOf(
                ProblemGenerator.fixedProblem(
                    MathOperation.MULTIPLICATION,
                    2,
                    4,
                    "В каждой коробке 2 кубика. Коробок 4. Сколько кубиков всего?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.MULTIPLICATION,
                    3,
                    2,
                    "На каждой полке 3 книги. Полок 2. Сколько книг всего?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.MULTIPLICATION,
                    4,
                    2,
                    "У каждого робота 4 колеса. Роботов 2. Сколько колес всего?"
                )
            )
        )
    }

    private fun division(): LessonContent {
        return LessonContent(
            operation = MathOperation.DIVISION,
            title = "Учимся делить",
            explanation = "Деление помогает разложить предметы поровну. Если 8 печений разделить между 2 детьми, каждому достанется одинаковое количество.",
            example = "8 печений ÷ 2 ребенка = 4 печенья каждому. Значит, 8 ÷ 2 = 4.",
            tasks = listOf(
                ProblemGenerator.fixedProblem(
                    MathOperation.DIVISION,
                    8,
                    2,
                    "8 печений делят поровну между 2 детьми. Сколько печений получит каждый?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.DIVISION,
                    6,
                    3,
                    "6 наклеек раскладывают в 3 конверта поровну. Сколько наклеек в каждом?"
                ),
                ProblemGenerator.fixedProblem(
                    MathOperation.DIVISION,
                    10,
                    5,
                    "10 кубиков раскладывают в 5 коробок поровну. Сколько кубиков в каждой?"
                )
            )
        )
    }
}
