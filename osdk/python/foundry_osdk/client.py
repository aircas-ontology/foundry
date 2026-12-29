# coding: utf-8
"""对象服务 OpenAPI SDK 薄封装：聚合 6 个分组 API，统一解包 RestResult{code,message,data}。"""

import json
from typing import Any, Callable

from foundry_osdk.api import (
    OpenApiActionApi,
    OpenApiFunctionApi,
    OpenApiMetaApi,
    OpenApiPropertyApi,
    OpenApiRelationApi,
    OpenApiSchedulingApi,
)
from foundry_osdk.api_client import ApiClient
from foundry_osdk.configuration import Configuration
from foundry_osdk.exceptions import ApiException

SUCCESS_CODE = 200


class OsdkException(Exception):
    def __init__(self, code, http_status, message):
        super().__init__(message)
        self.code = code
        self.http_status = http_status

    @classmethod
    def from_api_exception(cls, exc: ApiException) -> "OsdkException":
        code = exc.status
        message = exc.reason or str(exc)
        if exc.body:
            try:
                payload = json.loads(exc.body)
            except (TypeError, ValueError):
                payload = None
            if isinstance(payload, dict):
                if payload.get("code") is not None:
                    code = payload["code"]
                if payload.get("message") is not None:
                    message = payload["message"]
        return cls(code, exc.status, message)


def unwrap(envelope: Any) -> Any:
    if envelope is None:
        raise OsdkException(500, 0, "响应为空")
    code = getattr(envelope, "code", None)
    if code != SUCCESS_CODE:
        raise OsdkException(code, 0, getattr(envelope, "message", None))
    return getattr(envelope, "data", None)


def call(fn: Callable[..., Any], *args, **kwargs) -> Any:
    try:
        envelope = fn(*args, **kwargs)
    except ApiException as exc:
        raise OsdkException.from_api_exception(exc) from exc
    return unwrap(envelope)


class FoundryOsdkClient:
    """base_url 需带服务上下文路径，例如 http://localhost:37002/ontology。"""

    def __init__(self, base_url: str, api_key: str):
        if not base_url:
            raise ValueError("baseUrl 不能为空")
        if not api_key:
            raise ValueError("apiKey 不能为空")
        configuration = Configuration()
        configuration.host = base_url.rstrip("/")
        configuration.api_key["X-API-Key"] = api_key
        self.api_client = ApiClient(configuration)
        self.meta = OpenApiMetaApi(self.api_client)
        self.action = OpenApiActionApi(self.api_client)
        self.function = OpenApiFunctionApi(self.api_client)
        self.property = OpenApiPropertyApi(self.api_client)
        self.relation = OpenApiRelationApi(self.api_client)
        self.scheduling = OpenApiSchedulingApi(self.api_client)
