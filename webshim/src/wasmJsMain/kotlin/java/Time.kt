package java.time

import kotlin.js.JsNumber

private fun jsNow(): Double = js("Date.now()")
/** Minutes to add to local time to get UTC, at the moment [ms]. */
private fun jsOffset(ms: Double): Int = js("new Date(ms).getTimezoneOffset()")
private fun p2(v: Int) = v.toString().padStart(2, '0')

class DateTimeException(m: String) : RuntimeException(m)

enum class DayOfWeek { MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY; val value: Int get() = ordinal + 1 }

class ZoneId private constructor(internal val fixed: Int?) {
    /** This zone's offset from UTC in milliseconds at [ms]. */
    internal fun offsetAt(ms: Long): Long = if (fixed != null) fixed * 1000L else -jsOffset(ms.toDouble()) * 60_000L
    companion object {
        fun systemDefault() = ZoneId(null)
        /** "UTC", "Z" or a fixed "+03:00" (the browser itself only knows its own zone). */
        fun of(id: String): ZoneId {
            if (id == "UTC" || id == "Z" || id == "GMT") return ZoneId(0)
            val m = Regex("([+-])(\\d{2}):?(\\d{2})?").matchEntire(id) ?: return ZoneId(null)
            val s = (m.groupValues[2].toInt() * 60 + (m.groupValues[3].toIntOrNull() ?: 0)) * 60
            return ZoneId(if (m.groupValues[1] == "-") -s else s)
        }
    }
}

class Instant private constructor(private val ms: Long) {
    fun toEpochMilli() = ms
    fun atZone(z: ZoneId) = ZonedDateTime(LocalDateTime.ofLocalMillis(ms + z.offsetAt(ms)), z)
    override fun toString(): String = LocalDateTime.ofLocalMillis(ms).let { "${it.toLocalDate()}T${p2(it.hour)}:${p2(it.minute)}:${p2(it.second)}.${(ms.mod(1000L)).toString().padStart(3, '0')}Z" }
    companion object {
        fun ofEpochMilli(ms: Long) = Instant(ms)
        fun now() = Instant(jsNow().toLong())
    }
}

class ZonedDateTime internal constructor(private val local: LocalDateTime, private val zone: ZoneId) {
    fun toInstant(): Instant {
        val l = local.localMillis()
        // The offset depends on the moment itself (summer time): settle it in two steps.
        val first = l - zone.offsetAt(l)
        return Instant.ofEpochMilli(l - zone.offsetAt(first))
    }
    fun toLocalDate() = local.toLocalDate()
    fun toLocalDateTime() = local
}

class LocalDate private constructor(private val day: Long) : Comparable<LocalDate> {
    private val ymd: IntArray by lazy {
        // Howard Hinnant's civil-from-days.
        val z = day + 719468
        val era = z.floorDiv(146097L)
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
        intArrayOf((yoe + era * 400).toInt() + (if (m <= 2) 1 else 0), m, d)
    }
    val year get() = ymd[0]
    val monthValue get() = ymd[1]
    val dayOfMonth get() = ymd[2]
    val dayOfWeek: DayOfWeek get() = DayOfWeek.entries[(day + 3).mod(7L).toInt()]
    val dayOfYear: Int get() = (day - of(year, 1, 1).day).toInt() + 1
    fun toEpochDay() = day
    fun plusDays(n: Long) = LocalDate(day + n)
    fun minusDays(n: Long) = LocalDate(day - n)
    fun plusWeeks(n: Long) = plusDays(n * 7)
    fun atStartOfDay() = LocalDateTime(this, 0, 0, 0)
    fun atStartOfDay(z: ZoneId) = ZonedDateTime(atStartOfDay(), z)
    fun isBefore(o: LocalDate) = day < o.day
    fun isAfter(o: LocalDate) = day > o.day
    override fun compareTo(other: LocalDate) = day.compareTo(other.day)
    override fun equals(other: Any?) = other is LocalDate && other.day == day
    override fun hashCode() = day.hashCode()
    override fun toString() = "${year.toString().padStart(4, '0')}-${p2(monthValue)}-${p2(dayOfMonth)}"

    companion object {
        fun ofEpochDay(d: Long) = LocalDate(d)
        fun of(y: Int, m: Int, d: Int): LocalDate {
            val leap = y % 4 == 0 && (y % 100 != 0 || y % 400 == 0)
            val len = when (m) { 2 -> if (leap) 29 else 28; 4, 6, 9, 11 -> 30; in 1..12 -> 31; else -> 0 }
            if (d !in 1..len) throw DateTimeException("Invalid date $y-$m-$d")
            val yy = (if (m <= 2) y - 1 else y).toLong()
            val era = yy.floorDiv(400L)
            val yoe = yy - era * 400
            val doy = (153 * (m + (if (m > 2) -3 else 9)) + 2) / 5 + d - 1
            return LocalDate(era * 146097 + yoe * 365 + yoe / 4 - yoe / 100 + doy - 719468)
        }
        fun now() = LocalDateTime.now().toLocalDate()
        fun now(z: ZoneId) = Instant.now().atZone(z).toLocalDate()
        fun parse(s: CharSequence): LocalDate {
            val m = Regex("(\\d{4})-(\\d{2})-(\\d{2})").matchEntire(s) ?: throw DateTimeException("Text '$s' could not be parsed")
            return of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }
    }
}

class LocalDateTime internal constructor(private val date: LocalDate, val hour: Int, val minute: Int, val second: Int) {
    val year get() = date.year
    val monthValue get() = date.monthValue
    val dayOfMonth get() = date.dayOfMonth
    val dayOfWeek get() = date.dayOfWeek
    fun toLocalDate() = date
    fun atZone(z: ZoneId) = ZonedDateTime(this, z)
    internal fun localMillis() = date.toEpochDay() * 86_400_000L + (hour * 3600L + minute * 60L + second) * 1000L
    override fun toString() = "${date}T${p2(hour)}:${p2(minute)}" + if (second != 0) ":" + p2(second) else ""

    companion object {
        internal fun ofLocalMillis(ms: Long): LocalDateTime {
            val day = ms.floorDiv(86_400_000L)
            val s = (ms.mod(86_400_000L) / 1000).toInt()
            return LocalDateTime(LocalDate.ofEpochDay(day), s / 3600, s / 60 % 60, s % 60)
        }
        fun now() = Instant.now().atZone(ZoneId.systemDefault()).toLocalDateTime()
        fun ofInstant(i: Instant, z: ZoneId) = i.atZone(z).toLocalDateTime()
        fun parse(s: CharSequence): LocalDateTime {
            val m = Regex("(\\d{4}-\\d{2}-\\d{2})T(\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.\\d+)?)?").matchEntire(s) ?: throw DateTimeException("Text '$s' could not be parsed")
            val h = m.groupValues[2].toInt(); val mi = m.groupValues[3].toInt(); val sec = m.groupValues[4].toIntOrNull() ?: 0
            if (h > 23 || mi > 59 || sec > 59) throw DateTimeException("Invalid time")
            return LocalDateTime(LocalDate.parse(m.groupValues[1]), h, mi, sec)
        }
    }
}

class Duration private constructor(private val ms: Long) {
    fun toMinutes() = ms / 60_000
    fun toHours() = ms / 3_600_000
    fun toMillis() = ms
    companion object { fun between(a: LocalDateTime, b: LocalDateTime) = Duration(b.localMillis() - a.localMillis()) }
}
