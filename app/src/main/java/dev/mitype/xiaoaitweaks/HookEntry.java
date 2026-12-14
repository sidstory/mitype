package dev.mitype.xiaoaitweaks;

import android.app.Application;
import android.content.Context;
import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

public final class HookEntry implements IXposedHookLoadPackage {
    private static final String TARGET = "com.xiaomi.type";

    @Override public void handleLoadPackage(XC_LoadPackage.LoadPackageParam lpparam) {
        if (!TARGET.equals(lpparam.packageName)) return;
        if (ModulePrefs.read(ModulePrefs.MATERIAL, true)) {
            // The gate reads this property in its static initializer.
            try {
                XposedHelpers.findAndHookMethod("android.os.SystemProperties", null, "get",
                        String.class, String.class, new XC_MethodHook() {
                            @Override protected void beforeHookedMethod(MethodHookParam p) {
                                if ("persist.sys.advanced_visual_release".equals(p.args[0])) p.setResult("6");
                            }
                        });
            } catch (Throwable t) {
                XposedBridge.log("XiaoAiTweaks: visual capability property unavailable: " + t);
            }
        }
        XposedHelpers.findAndHookMethod(Application.class, "attach", Context.class, new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                Context context = (Context) p.args[0];
                if (!TARGET.equals(context.getPackageName())) return;
                try {
                    TargetResolver.Targets targets = TargetResolver.resolve(context, lpparam.classLoader);
                    if (targets.getMaterial() != null) install("material", () -> hookMaterial(targets.getMaterial()));
                    if (targets.getRounded() != null) install("rounded", () -> hookRounded(targets.getRounded()));
                    if (targets.getExtras() != null) install("ASR", () -> hookVoiceModeration(targets.getExtras()));
                } catch (Throwable t) {
                    XposedBridge.log("XiaoAiTweaks init failed: " + t);
                }
            }
        });
    }

    private static void install(String feature, Runnable hook) {
        try {
            hook.run();
        } catch (Throwable t) {
            XposedBridge.log("XiaoAiTweaks: " + feature + " hook failed: " + t);
        }
    }

    private static void hookMaterial(TargetResolver.Material material) {
        if (!ModulePrefs.read(ModulePrefs.MATERIAL, true)) return;
        XposedBridge.hookMethod(material.getPreference(), new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if ("hyper_material_enabled".equals(p.args[0]) && ModulePrefs.read(ModulePrefs.MATERIAL, true)) {
                    p.setResult(true);
                }
            }
        });
        try {
            material.getGate().setBoolean(null, true);
        } catch (Throwable t) {
            XposedBridge.log("XiaoAiTweaks: advanced visual gate unavailable: " + t);
        }
        XposedBridge.hookAllConstructors(material.getRefresh().getDeclaringClass(), new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                applyMaterial(material, p.thisObject);
            }
        });
        XposedBridge.hookMethod(material.getRefresh(), new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                applyMaterial(material, p.thisObject);
            }
        });
    }

    private static void applyMaterial(TargetResolver.Material material, Object helper) {
        if (!ModulePrefs.read(ModulePrefs.MATERIAL, true)) return;
        try {
            material.getEnabled().setBoolean(helper, true);
            Map<?, ?> blacklist = (Map<?, ?>) material.getBlacklist().get(helper);
            String packageName = (String) material.getPackageName().get(helper);
            if (blacklist == null || packageName == null || !blacklist.containsKey(packageName)) return;
            Map<Object, Object> copy = new HashMap<>(blacklist);
            copy.remove(packageName);
            material.getBlacklist().set(helper, copy);
        } catch (Throwable t) {
            XposedBridge.log("XiaoAiTweaks material state: " + t);
        }
    }

    private static void hookRounded(Method rounded) {
        XposedBridge.hookMethod(rounded, new XC_MethodHook() {
            @Override protected void beforeHookedMethod(MethodHookParam p) {
                if (ModulePrefs.read(ModulePrefs.ROUNDED, true)) p.setResult(true);
            }
        });
    }

    private static void hookVoiceModeration(Field extras) {
        XposedBridge.hookAllConstructors(extras.getDeclaringClass(), new XC_MethodHook() {
            @Override protected void afterHookedMethod(MethodHookParam p) {
                if (!ModulePrefs.read(ModulePrefs.MODERATION, true)) return;
                try {
                    if (extras.get(p.thisObject) instanceof Map<?, ?> value) {
                        Map<Object, Object> config = new HashMap<>(value);
                        config.put("contentModeration", false);
                        extras.set(p.thisObject, config);
                    }
                } catch (Throwable t) {
                    XposedBridge.log("XiaoAiTweaks ASR config: " + t);
                }
            }
        });
    }
}
