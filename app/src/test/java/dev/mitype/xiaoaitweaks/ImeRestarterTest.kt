package dev.mitype.xiaoaitweaks

import org.junit.Assert.assertEquals
import org.junit.Test

class ImeRestarterTest {
    private val service = "com.xiaomi.type/com.mi.ime.MiInputMethodService"
    private val stop = "am force-stop --user current com.xiaomi.type"
    private val start = "am startservice --user current -n $service"

    // Run the actual script with shell functions standing in for Android commands.
    private fun simulate(
        uid: Int = 0,
        selected: String = service,
        afterStop: String = selected,
        fail: String = ""
    ): Pair<Int, List<String>> {
        val stub = """
            PATH=/nonexistent
            current='$selected'
            id() { echo $uid; }
            settings() { echo "${'$'}current"; }
            am() {
                echo "am $*"
                [ "$1" != "$fail" ] || return 1
                current='$afterStop'
            }
            ime() { echo "ime $*"; }
            pidof() { [ "$fail" != "pidof" ] && [ "$1" = "com.xiaomi.type" ]; }
            sleep() { :; }
        """.trimIndent()
        val process = ProcessBuilder("sh", "-c", stub + "\n" + ImeRestarter.restartScript)
            .redirectErrorStream(true).start()
        val commands = process.inputStream.bufferedReader().use { it.readLines() }
        return process.waitFor() to commands
    }

    @Test fun noRootSkipsAllChanges() {
        assertEquals(1 to emptyList<String>(), simulate(uid = 2000))
    }

    @Test fun restartsWithoutSwitchingAnotherKeyboard() {
        assertEquals(0 to listOf(stop, start), simulate(selected = "other/.Ime"))
    }

    @Test fun restoresSelectedImeOnlyWhenSystemChangesIt() {
        assertEquals(0 to listOf(stop, start), simulate())
        assertEquals(0 to listOf(stop, "ime set --user current $service", start),
            simulate(afterStop = "other/.Ime"))
    }

    @Test fun failureToStopStartOrFindProcessTriggersFallback() {
        assertEquals(1 to listOf(stop), simulate(fail = "force-stop"))
        assertEquals(1 to listOf(stop, start), simulate(fail = "startservice"))
        assertEquals(1 to listOf(stop, start), simulate(fail = "pidof"))
    }
}
