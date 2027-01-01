package android.util

/** Stands in for the platform class, which throws in a JVM test, and keeps what was logged. */
object Log {
    val lines: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())

    @JvmStatic
    fun d(tag: String?, message: String): Int = add(message)

    @JvmStatic
    fun i(tag: String?, message: String): Int = add(message)

    @JvmStatic
    fun w(tag: String?, message: String): Int = add(message)

    @JvmStatic
    fun w(tag: String?, message: String?, error: Throwable?): Int = add("$message $error")

    @JvmStatic
    fun e(tag: String?, message: String): Int = add(message)

    @JvmStatic
    fun e(tag: String?, message: String?, error: Throwable?): Int = add("$message $error")

    private fun add(line: String): Int {
        lines.add(line)
        return 0
    }
}
