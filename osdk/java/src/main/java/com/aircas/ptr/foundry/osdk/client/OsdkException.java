package com.aircas.ptr.foundry.osdk.client;

import com.aircas.ptr.foundry.osdk.ApiException;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class OsdkException extends RuntimeException {

    private final int code;
    private final int httpStatus;

    public OsdkException(int code, int httpStatus, String message) {
        super(message);
        this.code = code;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    static OsdkException from(ApiException e) {
        int httpStatus = e.getCode();
        int code = httpStatus;
        String message = e.getMessage();
        String body = e.getResponseBody();
        if (body != null && !body.isBlank()) {
            try {
                JsonElement parsed = JsonParser.parseString(body);
                if (parsed.isJsonObject()) {
                    JsonObject obj = parsed.getAsJsonObject();
                    if (obj.has("code") && !obj.get("code").isJsonNull()) {
                        code = obj.get("code").getAsInt();
                    }
                    if (obj.has("message") && !obj.get("message").isJsonNull()) {
                        message = obj.get("message").getAsString();
                    }
                }
            } catch (RuntimeException ignored) {
                // 非 JSON 错误体时保留原始 HTTP 异常信息
            }
        }
        return new OsdkException(code, httpStatus, message);
    }
}
