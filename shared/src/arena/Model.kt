package arena
enum class Sport {
    BOXING
}

enum class Action {
    UNKNOWN,
    IDLE,
    JAB,
    CROSS,
    UPPERCUT,
    BLOCK,
}

fun Sport.moves() = listOf(Action.JAB, Action.CROSS, Action.UPPERCUT, Action.BLOCK)

fun Enum<*>.label() = name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
