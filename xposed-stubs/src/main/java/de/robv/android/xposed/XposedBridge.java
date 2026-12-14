package de.robv.android.xposed;

import java.lang.reflect.Member;
import java.util.Set;

/** Compile-time signature stub. The real implementation is supplied by LSPosed. */
public final class XposedBridge {
    private XposedBridge() { }
    public static XC_MethodHook.Unhook hookMethod(Member method, XC_MethodHook callback) { return null; }
    public static Set<XC_MethodHook.Unhook> hookAllConstructors(Class<?> clazz, XC_MethodHook callback) { return null; }
    public static void log(String message) { }
}
