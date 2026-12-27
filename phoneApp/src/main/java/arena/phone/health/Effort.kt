package arena.phone.health

class Effort {
    private var total = 0L
    private var count = 0

    fun add(bpm: Int?) {
        if (bpm != null && bpm > 0) {
            total += bpm
            count++
        }
    }

    val average
        get() = if (count > 0) (total / count).toInt() else null
}
