# 对象服务 OSDK（Java / Python）

把服务端 `/openapi/v1/**` 的 49 个客户 OpenAPI 端点封装为 Java / Python SDK，认证方式为请求头 `X-API-Key`。

## 目录

| 路径 | 说明 |
| --- | --- |
| `openapi.json` | 服务端导出的 OpenAPI 3.1 契约快照（生成器的唯一输入） |
| `gen.sh` | 用 openapi-generator-cli 7.19.0 重新生成 `java/` 与 `python/` |
| `prepare-spec.cjs` | 把契约里的中文 tag 归一为英文 API 分组名（`OpenApiMeta` 等） |
| `java/` | Maven 工程，包名 `com.aircas.ptr.foundry.osdk`；生成代码在 `api/`、`model/`，手写薄封装在 `client/` |
| `python/` | Python 包 `foundry_osdk`；生成代码在 `api/`、`models/`，手写薄封装在 `foundry_osdk/client.py` |

生成的代码不要手改；重新生成会覆盖（`gen.sh` 会保留 `java/.../osdk/client/` 和 `python/foundry_osdk/client.py`）。

## 连接参数

- `baseUrl` 需带服务上下文路径：`http://<host>:37002/ontology`
- `apiKey`：OpenAPI 用户 Key，SDK 放进 `X-API-Key` 请求头

## Java

```java
import com.aircas.ptr.foundry.osdk.client.FoundryOsdkClient;
import com.aircas.ptr.foundry.osdk.client.OsdkException;
import com.aircas.ptr.foundry.osdk.client.OsdkResponses;
import com.aircas.ptr.foundry.osdk.model.OntologySpaceVO;
import com.aircas.ptr.foundry.osdk.model.PageResultMetaSummary;
import java.util.List;

FoundryOsdkClient client = FoundryOsdkClient.builder()
        .baseUrl("http://localhost:37002/ontology")
        .apiKey("your-openapi-key")
        .build();

// OsdkResponses.call 解包 RestResult{code,message,data}：code==200 返回 data，否则抛 OsdkException
List<OntologySpaceVO> spaces = OsdkResponses.call(() -> client.meta().listSpaces(null, null));
PageResultMetaSummary page = OsdkResponses.call(() -> client.meta().listMetas(1, 1, 20));
```

- 生成的 API 方法（`client.meta()` / `action()` / `function()` / `property()` / `relation()` / `scheduling()`）返回 `RestResultXxx` 外壳；想拿 HTTP 状态码、响应头或异步调用时直接用生成方法自带的 `XxxWithHttpInfo`、`XxxAsync`、`XxxCall`。
- 业务失败（`code != 200`）和 HTTP 失败（4xx/5xx，如 400/404）统一抛 `OsdkException`，`getCode()` 为业务 code（HTTP 失败时取响应体 `code`，取不到则回退 HTTP 状态码），`getHttpStatus()` 为 HTTP 状态码（业务失败为 0）。

构建与内网分发：

```bash
cd osdk/java
mvn -DskipTests package
```

产物：`target/foundry-osdk-1.0.0.jar`、`target/lib/`（运行时依赖，由 pom 的 dependency-plugin 复制）。
内网客户可直接把 `foundry-osdk-1.0.0.jar` 与 `target/lib/*` 加入 classpath，或 `mvn install:install-file` 到内网仓库。

## Python

```python
from foundry_osdk.client import FoundryOsdkClient, OsdkException, call

client = FoundryOsdkClient(base_url="http://localhost:37002/ontology", api_key="your-openapi-key")

spaces = call(client.meta.list_spaces)
page = call(client.meta.list_metas, 1, page_num=1, page_size=20)
```

- `call(fn, *args, **kwargs)` 解包 `RestResult{code,message,data}`：`code==200` 返回 `data`，业务失败或 HTTP 失败统一抛 `OsdkException`（`code` / `http_status` / 消息）。
- 也可直接调用生成方法拿外壳：`client.meta.list_spaces()` 返回 `RestResultListOntologySpaceVO`，再用 `foundry_osdk.client.unwrap(...)` 解包。

安装（依赖 `urllib3`、`python-dateutil`、`pydantic>=2`、`typing-extensions`）：

```bash
cd osdk/python
pip install .
```

内网离线环境需提前准备上述依赖的 wheel（`pip download -r requirements.txt -d wheels`）再 `pip install --no-index --find-links wheels .`。

> 说明：当前开发机没有 Python 环境，Python SDK 只由 openapi-generator 生成并人工核对过导入与配置项，未实际运行验证；Java SDK 已用 Maven 编译、打包并离线验证了薄封装解包逻辑。

## 重新生成 / 刷新契约

1. （可选）从运行中的服务刷新契约：

   ```bash
   curl -f http://<host>:37002/ontology/v3/api-docs/openapi -o osdk/openapi.json
   ```

   本次快照是在测试上下文中用 springdoc 从这 6 个 controller 直接导出的（未连运行实例验证上面的分组地址）。

2. 生成两侧 SDK：

   ```bash
   bash osdk/gen.sh
   ```

   依赖：`node`、`java`（11+）。首次运行会下载 `openapi-generator-cli-7.19.0.jar` 到 `osdk/.tools/`（已 gitignore）；内网无法下载时手工放到该路径即可。

3. 新增了中文 `@Tag` 时，先在 `prepare-spec.cjs` 的 `TAG_MAP` 里补英文分组名，否则脚本会报错退出。

已知：openapi-generator 7.19.0 对 OpenAPI 3.1 仍是 beta 支持，生成时会打印 WARN；生成器输出按 tag 分 6 个 API 类（`OpenApiActionApi`、`OpenApiFunctionApi`、`OpenApiMetaApi`、`OpenApiPropertyApi`、`OpenApiRelationApi`、`OpenApiSchedulingApi`）。
