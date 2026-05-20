package com.example.mathkids

enum class AdvancedTopic(
    val title: String,
    val description: String
) {
    POWERS(
        title = "Степени",
        description = "короткие примеры вида 2^3"
    ),
    ROOTS(
        title = "Корни",
        description = "квадратные корни из точных квадратов"
    ),
    LOGARITHMS(
        title = "Логарифмы",
        description = "короткие log с целым ответом"
    ),
    TRIGONOMETRY(
        title = "Тригонометрия",
        description = "sin и cos для знакомых углов"
    );
}
