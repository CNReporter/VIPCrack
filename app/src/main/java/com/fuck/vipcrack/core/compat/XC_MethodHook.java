package com.fuck.vipcrack.core.compat;

import java.lang.reflect.Executable;
import java.util.List;

import io.github.libxposed.api.XposedInterface;

/**
 * Compatibility callback with legacy before/after semantics on top of the
 * libxposed API 102 interception chain.
 */
public abstract class XC_MethodHook implements XposedInterface.Hooker {

    private static final Object[] EMPTY_ARGS = new Object[0];

    public static final class MethodHookParam {
        public final Executable method;
        public final Object thisObject;
        public final Object[] args;
        private Object result;
        private Throwable throwable;
        private boolean returnEarly;

        private MethodHookParam(Executable method, Object thisObject, Object[] args) {
            this.method = method;
            this.thisObject = thisObject;
            this.args = args;
        }

        public Object getResult() {
            return result;
        }

        public void setResult(Object result) {
            this.result = result;
            this.returnEarly = true;
        }

        public Throwable getThrowable() {
            return throwable;
        }

        public boolean hasThrowable() {
            return throwable != null;
        }
    }

    static MethodHookParam createParam(XposedInterface.Chain chain) {
        List<Object> chainArgs = chain.getArgs();
        Object[] args = chainArgs == null || chainArgs.isEmpty()
                ? EMPTY_ARGS
                : chainArgs.toArray(new Object[0]);
        return new MethodHookParam(chain.getExecutable(), chain.getThisObject(), args);
    }

    @Override
    public Object intercept(XposedInterface.Chain chain) throws Throwable {
        MethodHookParam param = createParam(chain);
        beforeHookedMethod(param);
        if (param.returnEarly) {
            return param.result;
        }

        Object result;
        try {
            result = chain.proceed(param.args);
        } catch (Throwable error) {
            param.throwable = error;
            afterHookedMethod(param);
            if (param.returnEarly) {
                return param.result;
            }
            throw error;
        }

        param.result = result;
        afterHookedMethod(param);
        return param.returnEarly ? param.result : result;
    }

    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
    }

    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
    }
}
