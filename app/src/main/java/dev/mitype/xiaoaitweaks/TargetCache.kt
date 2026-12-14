package dev.mitype.xiaoaitweaks

/** One snapshot per host installation. Only successfully bound descriptors are saved. */
internal class TargetCache(version: String, private val saved: Map<String, *>) {
    companion object {
        private const val SCHEMA = 2

        fun version(code: Long, name: String?, updatedAt: Long): String =
            "$SCHEMA/${BuildConfig.VERSION_CODE}/${BuildConfig.VERSION_NAME}/$code/${name.orEmpty()}/$updatedAt"
    }

    private val entries = mutableMapOf("version" to version)
    private val sameVersion = saved["version"] == version

    val changed get() = entries != saved
    val snapshot: Map<String, String> get() = entries

    fun <T : Any> resolve(
        key: String,
        scan: () -> String,
        bind: (String) -> T
    ): T {
        val cached = if (sameVersion) saved[key] as? String else null
        if (cached != null) {
            try {
                val result = bind(cached)
                entries[key] = cached
                return result
            } catch (_: Exception) {
                // Missing member or invalid descriptor. Retry only this feature.
            } catch (_: LinkageError) {
                // The class may still exist but reference a removed type.
            }
        }
        val descriptor = scan()
        val result = bind(descriptor)
        entries[key] = descriptor
        return result
    }
}
