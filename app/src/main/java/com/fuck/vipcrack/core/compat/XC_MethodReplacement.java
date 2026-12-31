package com.fuck.vipcrack.core.compat;

import io.github.libxposed.api.XposedInterface;

/** Compatibility callback that skips the original method and returns a new value. */
public abstract class XC_MethodReplacement extends XC_MethodHook {

    @Override
    public final Object intercept(XposedInterface.Chain chain) throws Throwable {
        return replaceHookedMethod(createParam(chain));
    }

    protected abstract Object replaceHookedMethod(MethodHookParam param) throws Throwable;
}
