package id.rflihmmm.sakura.data

data class ReminderTime(
    val hour: Int,
    val minute: Int,
) {
    override fun toString(): String = "%02d:%02d".format(hour, minute)
}

fun parseReminderTime(value: String): ReminderTime? {
    if (value.length != 5 || value[2] != ':') return null
    val hour = value.substring(0, 2).toIntOrNull() ?: return null
    val minute = value.substring(3, 5).toIntOrNull() ?: return null
    return ReminderTime(hour, minute).takeIf { it.hour in 0..23 && it.minute in 0..59 }
}

fun isValidReminderTime(value: String): Boolean = parseReminderTime(value) != null
