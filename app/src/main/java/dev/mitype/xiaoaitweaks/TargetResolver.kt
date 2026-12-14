package dev.mitype.xiaoaitweaks

import android.content.Context
import android.os.Build
import de.robv.android.xposed.XposedBridge
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.wrap.DexField
import org.luckypray.dexkit.wrap.DexMethod
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.lang.reflect.Modifier

object TargetResolver {
    private const val PREFS = "xiaoaitweaks_dexkit"
    private const val STRING = "java.lang.String"
    private const val MAP = "java.util.Map"

    class Material(
        val preference: Method,
        val refresh: Method,
        val gate: Field,
        val enabled: Field,
        val packageName: Field,
        val blacklist: Field
    )

    class Targets(val material: Material?, val rounded: Method?, val extras: Field?)

    @JvmStatic
    @Synchronized
    fun resolve(context: Context, loader: ClassLoader): Targets {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        @Suppress("DEPRECATION")
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        val version = TargetCache.version(code, info.versionName, info.lastUpdateTime)
        // The IME can start before the first unlock.
        val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cache = TargetCache(version, prefs.all)
        val bridge = lazy {
            XposedBridge.log("XiaoAiTweaks: DexKit scan $version")
            runCatching {
                System.loadLibrary("dexkit")
                DexKitBridge.create(context.applicationInfo.sourceDir)
            }
        }

        fun <T : Any> target(key: String, scan: (DexKitBridge) -> String, bind: (String) -> T): T? =
            try {
                cache.resolve(key, { scan(bridge.value.getOrThrow()) }, bind)
            } catch (t: Throwable) {
                XposedBridge.log("XiaoAiTweaks: DexKit $key failed: $t")
                null
            }

        try {
            val material = target("material", ::findMaterial) { bindMaterial(it, loader) }
            val rounded = target("rounded", ::findRounded) {
                DexMethod(it).getMethodInstance(loader).apply {
                    require(parameterCount == 0 && returnType == java.lang.Boolean.TYPE && !Modifier.isStatic(modifiers))
                }
            }
            val extras = target("asr_extras", ::findExtras) {
                DexField(it).getFieldInstance(loader).apply {
                    require(type == Map::class.java && !Modifier.isStatic(modifiers))
                    isAccessible = true
                }
            }
            if (cache.changed) {
                val editor = prefs.edit().clear()
                cache.snapshot.forEach { (key, value) -> editor.putString(key, value) }
                editor.apply()
            }
            if (!bridge.isInitialized()) XposedBridge.log("XiaoAiTweaks: DexKit cache hit $version")
            return Targets(material, rounded, extras)
        } finally {
            if (bridge.isInitialized()) bridge.value.getOrNull()?.close()
        }
    }

    private fun findMaterial(bridge: DexKitBridge): String {
        val refresh = bridge.findMethod {
            matcher {
                paramCount = 0
                returnType = "void"
                usingStrings("hyper_material_enabled", "packageMaterialVersions", "blacklistPackageMaterialVersions")
            }
        }.single()
        val preference = refresh.invokes.single {
            it.paramTypeNames == listOf(STRING, "boolean") && it.returnTypeName == "boolean"
        }
        val fields = refresh.usingFields.map { it.field }
        val owner = refresh.className
        // The helper reads its capability flag just before the external static visual gate.
        val gate = fields.single { it.typeName == "boolean" && it.className != owner && Modifier.isStatic(it.modifiers) }
        val enabled = fields.takeWhile { it != gate }.single { it.className == owner && it.typeName == "boolean" }
        val own = fields.filter { it.className == owner }.distinctBy { it.descriptor }
        val packageName = own.single { it.typeName == STRING }
        // Match each Map read to the corresponding null-check label, in DEX instruction order.
        val maps = own.filter { it.typeName == MAP }
        val labels = refresh.usingStrings.filter { it == "packageMaterialVersions" || it == "blacklistPackageMaterialVersions" }
        require(maps.size == 2 && labels.size == 2 && labels.distinct().size == 2)
        val blacklist = maps[labels.indexOf("blacklistPackageMaterialVersions")]
        return listOf(preference.descriptor, refresh.descriptor, gate.descriptor, enabled.descriptor,
            packageName.descriptor, blacklist.descriptor).joinToString("\n")
    }

    private fun bindMaterial(value: String, loader: ClassLoader): Material {
        val parts = value.lines()
        require(parts.size == 6)
        val preference = DexMethod(parts[0]).getMethodInstance(loader)
        val refresh = DexMethod(parts[1]).getMethodInstance(loader)
        val bool = java.lang.Boolean.TYPE
        require(Modifier.isStatic(preference.modifiers) && preference.returnType == bool)
        require(preference.parameterTypes.contentEquals(arrayOf(String::class.java, bool)))
        require(refresh.parameterCount == 0 && refresh.returnType == Void.TYPE && !Modifier.isStatic(refresh.modifiers))
        fun field(index: Int, expected: Class<*>, static: Boolean = false) =
            DexField(parts[index]).getFieldInstance(loader).apply {
                require(type == expected && Modifier.isStatic(modifiers) == static)
                require(static || declaringClass == refresh.declaringClass)
                isAccessible = true
            }
        return Material(preference, refresh, field(2, bool, true), field(3, bool),
            field(4, String::class.java), field(5, Map::class.java))
    }

    private fun findRounded(bridge: DexKitBridge): String {
        val render = bridge.findMethod {
            matcher { usingStrings("InnerShadowRenderer", "uRadii", "uResolution") }
        }.single()
        return render.invokes.single { it.paramCount == 0 && it.returnTypeName == "boolean" }.descriptor
    }

    private fun findExtras(bridge: DexKitBridge): String {
        val config = bridge.findClass {
            matcher {
                usingStrings("AsrConfig(businessTag=", ", extras=")
                methods {
                    add {
                        name = "<init>"
                        paramTypes(STRING, STRING, MAP, STRING)
                    }
                }
            }
        }.single()
        return config.fields.single { it.typeName == MAP && !Modifier.isStatic(it.modifiers) }.descriptor
    }
}
