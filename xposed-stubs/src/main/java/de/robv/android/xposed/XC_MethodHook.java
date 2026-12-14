package de.robv.android.xposed;

/** Compile-time signature stub. The real implementation is supplied by LSPosed. */
public class XC_MethodHook {
    protected void beforeHookedMethod(MethodHookParam param) throws Throwable { }
    protected void afterHookedMethod(MethodHookParam param) throws Throwable { }

    public static class MethodHookParam {
        public Object thisObject;
        public Object[] args;
        public void setResult(Object result) { }
    }

    public class Unhook { }
}
