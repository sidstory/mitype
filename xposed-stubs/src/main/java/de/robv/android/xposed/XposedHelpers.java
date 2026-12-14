package de.robv.android.xposed;

/** Compile-time signature stub. The real implementation is supplied by LSPosed. */
public final class XposedHelpers {
    private XposedHelpers() { }
    public static Class<?> findClass(String name, ClassLoader classLoader) { return null; }
    public static XC_MethodHook.Unhook findAndHookMethod(String className, ClassLoader classLoader, String methodName, Object... parameterTypesAndCallback) { return null; }
    public static XC_MethodHook.Unhook findAndHookMethod(Class<?> clazz, String methodName, Object... parameterTypesAndCallback) { return null; }
    public static void setBooleanField(Object object, String fieldName, boolean value) { }
    public static Object getObjectField(Object object, String fieldName) { return null; }
    public static void setObjectField(Object object, String fieldName, Object value) { }
}
