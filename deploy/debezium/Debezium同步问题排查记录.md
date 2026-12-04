# Debezium 同步问题排查记录

>

---

## 1. 整个同步链条长什么样

```mermaid
flowchart LR
    A[应用程序] -->|POST /connectors| B[Debezium Connect]
    B -->|创建复制槽 / publication| C[(PostgreSQL)]
    C -->|WAL 变更事件| B
    B -->|写入变更消息| D[(Kafka Topic)]
    D --> E[Kafka UI 查看topic与message]
    D --> F[数据湖 / 下游消费者]

    G[curl /connectors] -.验证.-> B
    H[SQL 查 publication / slot] -.验证.-> C
```

按数据流串起来就是：

1. **应用程序**向 Debezium Connect 发 HTTP 请求，提交 connector 配置，创建 connector。
2. **Debezium Connect** 接收配置，连接数据库，创建（或使用已有的）**复制槽 replication slot** 和 **publication**，开始读取 WAL。
3. 数据库的变更通过 WAL 推给 Debezium，Debezium 转成统一的 change event 写入 **Kafka topic**。
4. 在 **Kafka UI** 里能看到 topic 被创建出来，并且 topic 里有 message。
5. 下游（数据湖等）消费 topic，完成同步。

排查时也是这个顺序：**从上游往下游一层层验证，哪一层断了就定位到哪一层**。

---

## 2. 按链路逐层排查

### 2.1 第一层：connector 有没有建起来

应用程序侧实际做的就是往 Connect REST 接口 POST 配置：

```bash
curl -X POST http://<connect-host>:8083/connectors \
  -H "Content-Type: application/json" \
  -d @connector.json
```

配置里最关键的几项（PostgreSQL connector）：

```json
{
  "name": "<connector-name>",
  "config": {
    "connector.class": "io.debezium.connector.postgresql.PostgresConnector",
    "database.hostname": "<host>",
    "database.port": "5432",
    "database.user": "<user>",
    "database.dbname": "<dbname>",
    "database.server.name": "<server-name>",
    "table.include.list": "<schema>.<table1>,<schema>.<table2>",
    "publication.name": "<publication-name>",
    "slot.name": "<slot-name>",
    "plugin.name": "pgoutput",
    "database.history.kafka.bootstrap.servers": "<kafka-broker>:9092",
    "database.history.kafka.topic": "schema-changes.<server-name>"
  }
}
```

> 新版本 Debezium 里 `database.history.*` 已改名为 `schema.history.internal.*`，按实际版本调整。

建完之后用 curl 验证：

```bash
# 列出所有 connector
curl -s http://<connect-host>:8083/connectors

# 看某个 connector 的状态，重点看 tasks[].state 是否为 RUNNING
curl -s http://<connect-host>:8083/connectors/<connector-name>/status

# 看实际生效的配置
curl -s http://<connect-host>:8083/connectors/<connector-name>/config
```

**判定**：connector 和 task 都 RUNNING 才算这层通过。FAILED 时先看 `/status` 返回的 trace，再去 Connect 日志里查具体异常。

---

### 2.2 第二层：数据库里的 publication 和 replication slot

connector 跑起来之后，数据库侧应该能看到对应的对象。

```sql
-- 1) 所有 publication：重点看 puballtables
SELECT pubname,
       pubowner::regrole AS owner,
       puballtables,
       pubinsert, pubupdate, pubdelete, pubtruncate
FROM pg_publication
ORDER BY pubname;

-- 2) 某个 publication 具体包含哪些表
SELECT pubname, schemaname, tablename
FROM pg_publication_tables
WHERE pubname = '<publication-name>'
ORDER BY schemaname, tablename;

-- 3) 复制槽：重点看 active、restart_lsn、confirmed_flush_lsn
SELECT slot_name, plugin, slot_type, database,
       active, active_pid, restart_lsn, confirmed_flush_lsn
FROM pg_replication_slots
ORDER BY slot_name;

-- 4) 当前活跃的 WAL 发送连接（辅助判断 slot 为什么 inactive）
SELECT application_name, state, sent_lsn, write_lsn, flush_lsn, replay_lsn
FROM pg_stat_replication;
```

**判定**：

- `puballtables = t`：整库所有表自动纳入同步，**新增表会自动同步**。
- `puballtables = f`：只同步 `pg_publication_tables` 里列出的表，**新增表不会自动同步**，必须手工 `ALTER PUBLICATION ... ADD TABLE`。
- slot 的 `active = f`：connector 没连上或连接断过，WAL 会持续堆积，注意磁盘空间。
- `pg_publication` 和 `pg_replication_slots` 是实例级共享目录，**在哪个库查都能看到全部对象**；但表属于具体某个库，查 `pg_publication_tables` 要连到那个库执行。

---

### 2.3 第三层：Kafka UI 里 topic 和 message

Debezium PostgreSQL connector 的默认 topic 命名规则：

```
<database.server.name>.<schema>.<table>
```

例如 `<server-name>.public.orders`。另外还会有 schema history topic（如 `schema-changes.<server-name>`）。

在 Kafka UI 里依次确认：

1. topic 列表里有没有目标 topic（ topic 是 Debezium 写入时自动创建的）；
2. 点进 topic 看有没有 message，消息是不是在持续增加；
3. 点开一条 message 看内容：
   - `op`：`c` 新增 / `u` 更新 / `d` 删除 / `r` 快照读；
   - `before` / `after`：变更前后数据；
   - `source.lsn`、`source.ts_ms`：数据库位点和时间，用来确认是不是最新数据。

等价的命令行检查：

```bash
kafka-topics.sh --bootstrap-server <broker>:9092 --list | grep <server-name>

kafka-console-consumer.sh --bootstrap-server <broker>:9092 \
  --topic <server-name>.<schema>.<table> \
  --from-beginning --max-messages 5
```

**判定**：有 topic、有 message、message 内容正确，这一层才算通。如果前面都正常但这里没数据，重点看 `table.include.list` 是否把表过滤掉了。

### 2.4 当前 connector 清单与同步范围

> Debezium Connect 地址：`http://172.16.18.58:8085`。当前共 8 个 connector，**只有&#x20;**`entity-datasource-cdc_1201`**&#x20;是全库同步（`FOR ALL TABLES`）**，其余都是指定表同步，不要一刀切都改成全库。

| # | connector 名称                 | publication 名称                     | 同步范围                    | 备注     |
| - | ---------------------------- | ---------------------------------- | ----------------------- | ------ |
| 1 | `ontology-link-group-cdc`    | ontology_link_group_publication    | 指定表（`puballtables = f`） | 不需要全库  |
| 3 | `ontology-space-cdc`         | ontology_space_publication         | 指定表（`puballtables = f`） | 不需要全库  |
| 4 | `ontology-meta-cdc`          | ontology_meta_publication          | 指定表（`puballtables = f`） | 不需要全库  |
| 5 | `entity-datasource-cdc_1201` | entity_datasource_publication_1201 | **FOR ALL TABLES**（全库）  | 需要全库同步 |
| 7 | `ontology-property-cdc`      | ontology_property_publication      | 指定表（`puballtables = f`） | 不需要全库  |
| 8 | `ontology-action-cdc`        | ontology_action_publication        | 指定表（`puballtables = f`） | 不需要全库  |

> `entity-datasource-cdc_1201`、`entity-datasource-cdc3` 的同步范围待补充，不要凭名字判断，按下面的方法核对实际配置。

查看当前有哪些 connector：

```bash
curl http://172.16.18.58:8085/connectors
```

输出：

```json
["ontology-link-group-cdc","ontology-space-cdc","ontology-meta-cdc","entity-datasource-cdc_1201","ontology-property-cdc","ontology-action-cdc"]
```

逐个核对配置：

```bash
curl -s http://172.16.18.58:8085/connectors/<connector-name>/config
```

重点看 `publication.name`、`slot.name`、`table.include.list`。

**注意**：判断“是不是全库同步”看的是 `pg_publication.puballtables`，不是 connector 名字。只有 `entity-datasource-cdc` 应该是 `puballtables = t`；其他 connector 如果出现 `puballtables = t`，通常说明配置偏离了预期，需要确认是不是把 publication 用混了。

---

## 3. 数据库自身的问题：几个容易踩的坑

### 3.1 中文表名

PG 里未加双引号的标识符会被折叠成小写；如果建表时用了双引号，比如 `"订单表"`，那这个名字就是**精确匹配**的，大小写和字符都必须完全一致。

Debezium 的 `table.include.list`、`table.exclude.list`，以及 publication 里的表名，都必须和数据库里的实际名字对得上，否则表看起来“配置了”但实际没被同步。

排查：

```sql
-- 找出 publication 里带非 ASCII 字符（中文等）的表名
SELECT pubname, schemaname, tablename
FROM pg_publication_tables
WHERE octet_length(tablename) > length(tablename)
ORDER BY 1,2,3;
```

### 3.2 列名大小写敏感

同样的规则：未加引号创建的列名存成小写；加引号创建的列名保留原样，比如 `"UserName"`。Debezium 输出的字段名和数据库里一致，下游数据湖如果按小写取字段，就会取不到值。

排查：

```sql
-- 找出大小写不是全小写的列（被双引号保护过的列名）
SELECT table_schema, table_name, column_name
FROM information_schema.columns
WHERE table_schema NOT IN ('pg_catalog', 'information_schema')
  AND column_name <> lower(column_name)
ORDER BY 1, 2, 3;

-- 找出中文等非 ASCII 列名
SELECT table_schema, table_name, column_name
FROM information_schema.columns
WHERE table_schema NOT IN ('pg_catalog', 'information_schema')
  AND octet_length(column_name) > length(column_name)
ORDER BY 1, 2, 3;
```

> 解决方式：要么下游按实际字段名适配，要么建表时统一用小写 + 下划线命名，不要混用引号标识符。

### 3.3 上次的问题复盘：数据湖的 publication 不是 ALL TABLES

**现象**：connector 状态正常，复制槽正常，已配置的表能同步，但新增的表一直同步不过来，Kafka UI 里看不到对应的 topic / message。

**排查过程**（按本文链路）：

1. curl 查 connector：`/status` 是 RUNNING，排除 Connect 层问题。
2. 数据库查 `pg_replication_slots`：slot 存在且 `active = t`，排除连接层问题。
3. 数据库查 `pg_publication`：发现**数据湖用的那个 publication 的 `puballtables = f`**，也就是显式表清单模式。
4. 查 `pg_publication_tables`：清单里确实没有那张新增的表。

**根因**：数据湖的 publication 不是 `FOR ALL TABLES`，而是显式声明的表列表。新增表没有进入这张 publication，也就从来没进入过 WAL 逻辑复制的范围，Debezium 自然收不到它的变更。

结合 2.4 的清单，当前只有 `entity-datasource-cdc` 是全库同步；其他 connector 本身就不需要全库，它们出“新表不同步”问题时，重点查的是目标表有没有被加进 publication 和 `table.include.list`。

**修复（实际采用的做法）**：

不是往旧 publication 里加表，而是**整体重建**：把旧的 publication 和对应的 connector 都删掉，然后让应用程序重新发一次建 connector 的请求，请求里把 **connector 名字、publication 名字、slot 名字全部换成新的**，由 Debezium 按新配置重新创建 publication / slot，并重新做快照，把表一次性同步过来。

```bash
# 1. 删除旧 connector（注意：删 connector 不会自动删掉 publication 和 slot）
curl -X DELETE http://<connect-host>:8083/connectors/<old-connector-name>
```

```sql
-- 2. 删除旧 publication
DROP PUBLICATION <old-publication-name>;

-- 3. 检查旧 slot 是否还在；如果还在且 active = f，手动删掉，避免 WAL 一直堆积
SELECT slot_name, active FROM pg_replication_slots WHERE slot_name = '<old-slot-name>';
SELECT pg_drop_replication_slot('<old-slot-name>');   -- 仅当 active = f 时执行
```

```bash
# 4. 让应用程序重新发建 connector 的请求，配置里换成全新的名字：
#    name / publication.name / slot.name 都用新值（例如加版本号或日期后缀）
curl -X POST http://<connect-host>:8083/connectors \
  -H "Content-Type: application/json" \
  -d @connector-new.json
```

新 connector 起来后：

- `publication.name` 用新名字，Debezium 会按新配置重建 publication（若 `publication.autocreate.mode` 是 `disabled`，则需要先手工 `CREATE PUBLICATION ... FOR ALL TABLES`）；
- `slot.name` 用新名字，从当前位点重新做快照，全部表都会进入同步；
- 如果 `database.server.name` 也改了，Kafka topic 前缀会跟着变，下游订阅要同步调整；
- 新请求里如果还写了 `table.include.list`，要把需要同步的表都列上——即使 publication 是 `FOR ALL TABLES`，Debezium 仍会按 include list 过滤。

**注意**：旧 slot 一定要确认清理掉。`DELETE connector` 并不保证把 slot 删掉，残留的 inactive slot 会一直保留 WAL，时间长了会撑爆磁盘。

**经验教训**：

- 目前只有 `entity-datasource-cdc` 是全库同步，其余 connector 只同步指定表；判断时对照 2.4 的清单，不要看到 `puballtables = f` 就一律当成故障。
- 对需要全库同步的 `entity-datasource-cdc`，新增表时发现 publication 不是 ALL TABLES，优先走“删旧 publication + 删旧 connector + 换新名字重建”的流程。
- 重建时 connector name / publication name / slot name 全部换新，避免新旧对象混在一起导致状态判断混乱。
- 删除 connector 后必须手工确认并清理旧 slot。
- 排查“新表不同步”类问题，先查 publication，再查 connector，顺序不要反。

---

## 4. 排查 Checklist（按顺序执行）

- [ ] 1\. `curl /connectors/<name>/status`，connector 和 task 是否 RUNNING
- [ ] 2\. `curl /connectors/<name>/config`，确认 `table.include.list`、`publication.name`、`slot.name` 配置正确
- [ ] 3\. `pg_replication_slots`，slot 是否存在、`active` 是否为 `t`
- [ ] 4\. `pg_publication.puballtables` 是 `t` 还是 `f`（对照 2.4 判断该 connector 是否应该全库）
- [ ] 5\. `pg_publication_tables`，目标表是否在 publication 里
- [ ] 6\. 表名/列名是否有中文、大小写是否被引号保护过
- [ ] 7\. Kafka UI 里 topic 是否创建、是否有 message、`op` 字段是否正确
- [ ] 8\. 下游消费端位点是否正常，是否卡在某个 offset

---

## 5. 常用命令速查

```bash
# 列出 connector
curl -s http://<connect-host>:8083/connectors

# connector 状态
curl -s http://<connect-host>:8083/connectors/<connector-name>/status

# connector 配置
curl -s http://<connect-host>:8083/connectors/<connector-name>/config

# 重启 connector（改完配置后）
curl -X POST http://<connect-host>:8083/connectors/<connector-name>/restart

# 删除 connector（重建链路时使用）
curl -X DELETE http://<connect-host>:8083/connectors/<connector-name>

# 列出 topic
kafka-topics.sh --bootstrap-server <broker>:9092 --list

# 消费 topic 前几条消息
kafka-console-consumer.sh --bootstrap-server <broker>:9092 \
  --topic <topic> --from-beginning --max-messages 5
```


```sql
-- publication 概况
SELECT pubname, puballtables FROM pg_publication ORDER BY pubname;

-- publication 包含的表
SELECT pubname, schemaname, tablename FROM pg_publication_tables ORDER BY 1,2,3;

-- 复制槽
SELECT slot_name, slot_type, database, active, restart_lsn FROM pg_replication_slots;

-- 重建链路：删旧 publication / 旧 slot（slot 必须 active = f 才能删）
DROP PUBLICATION <old-publication-name>;
SELECT pg_drop_replication_slot('<old-slot-name>');
```

> 如果目标库是 Kingbase，系统视图名称和 SQL 大体兼容，但 `pubtruncate`、`pubviaroot` 等新字段可能不存在，报错时删掉对应字段即可。
