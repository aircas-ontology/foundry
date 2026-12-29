package com.aircas.ptr.foundry.osdk.client;

import com.aircas.ptr.foundry.osdk.ApiException;

import java.lang.reflect.Method;

/**
 * 统一解包 RestResult{code,message,data}：code==200 返回 data，否则抛 OsdkException。
 */
public final class OsdkResponses {

    public static final int SUCCESS_CODE = 200;

    @FunctionalInterface
    public interface Call<T> {
        T get() throws ApiException;
    }

    private OsdkResponses() {
    }

    public static <E, T> T call(Call<E> call) {
        E envelope;
        try {
            envelope = call.get();
        } catch (ApiException e) {
            throw OsdkException.from(e);
        }
        return unwrap(envelope);
    }

    @SuppressWarnings("unchecked")
    public static <T> T unwrap(Object envelope) {
        if (envelope == null) {
            throw new IllegalStateException("响应为空");
        }
        try {
            Method getCode = envelope.getClass().getMethod("getCode");
            Method getMessage = envelope.getClass().getMethod("getMessage");
            int code = ((Number) getCode.invoke(envelope)).intValue();
            if (code != SUCCESS_CODE) {
                throw new OsdkException(code, 0, (String) getMessage.invoke(envelope));
            }
            return (T) envelope.getClass().getMethod("getData").invoke(envelope);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("响应不是 RestResult 结构: " + envelope.getClass().getName(), e);
        }
    }
}
