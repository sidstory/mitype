package dev.mitype.xiaoaitweaks

import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

internal object ImeRestarter {
    const val PACKAGE = "com.xiaomi.type"
    private const val SERVICE = "$PACKAGE/com.mi.ime.MiInputMethodService"

    // All command arguments are fixed. Restore the selection only if force-stop changed it.
    internal val restartScript = """
        [ "$(id -u)" = 0 ] || exit 1
        selected=$(settings --user current get secure default_input_method) || exit 1
        am force-stop --user current $PACKAGE || exit 1
        if [ "${'$'}selected" = "$SERVICE" ] && [ "$(settings --user current get secure default_input_method)" != "$SERVICE" ]; then
            ime set --user current $SERVICE || exit 1
        fi
        am startservice --user current -n $SERVICE || exit 1
        for attempt in 1 2 3 4 5; do
            pidof $PACKAGE && exit 0
            sleep 0.2
        done
        exit 1
    """.trimIndent()

    suspend fun restart(): Boolean = runInterruptible(Dispatchers.IO) {
        val process = try {
            ProcessBuilder("su", "-c", restartScript)
                .redirectErrorStream(true)
                .redirectOutput(File("/dev/null"))
                .start()
        } catch (_: IOException) {
            return@runInterruptible false
        } catch (_: SecurityException) {
            return@runInterruptible false
        }
        try {
            process.waitFor(20, TimeUnit.SECONDS) && process.exitValue() == 0
        } finally {
            if (process.isAlive) process.destroyForcibly()
        }
    }
}
