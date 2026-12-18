-- 主题服务示例表。新业务表追加到本文件或另起增量脚本，不要改已上线表的历史语句。
CREATE SCHEMA IF NOT EXISTS topic;

CREATE TABLE IF NOT EXISTS topic.topic (
    id          SERIAL PRIMARY KEY,
    name        VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    create_time TIMESTAMP,
    update_time TIMESTAMP
);

COMMENT ON TABLE topic.topic IS '主题示例，演示 controller/service/mapper 分层';
COMMENT ON COLUMN topic.topic.name IS '名称';
COMMENT ON COLUMN topic.topic.description IS '说明';

CREATE TABLE IF NOT EXISTS topic.dict
(
    id          bigserial    PRIMARY KEY,
    dict_name   varchar(128) NOT NULL,
    group_code  varchar(64)  NOT NULL,
    group_name  varchar(128) NOT NULL,
    status      smallint     DEFAULT 0 NOT NULL,
    creator     varchar(64),
    create_time timestamp(6)
);

COMMENT ON TABLE topic.dict IS '字典';
COMMENT ON COLUMN topic.dict.dict_name IS '字典名称';
COMMENT ON COLUMN topic.dict.group_code IS '字典组编号';
COMMENT ON COLUMN topic.dict.group_name IS '字典组名称';
COMMENT ON COLUMN topic.dict.status IS '字典状态：0正常，1删除';
COMMENT ON COLUMN topic.dict.creator IS '创建人';
COMMENT ON COLUMN topic.dict.create_time IS '创建时间';

CREATE INDEX IF NOT EXISTS idx_dict_group_code ON topic.dict (group_code);

CREATE TABLE IF NOT EXISTS topic.task_topic
(
    id              bigserial     PRIMARY KEY,
    task_name       varchar(128)  NOT NULL,
    task_type       varchar(64)   NOT NULL,
    task_region     varchar(128)  NOT NULL,
    region_point    text,
    start_time      timestamp(6)  NOT NULL,
    end_time        timestamp(6)  NOT NULL,
    description     varchar(2000),
    ontology_space  varchar(1024),
    status          smallint      DEFAULT 0 NOT NULL,
    creator         varchar(64),
    create_time     timestamp(6),
    target_count    integer       DEFAULT 0 NOT NULL,
    task_type_stat  text          DEFAULT '[]' NOT NULL,
    event_count     integer       DEFAULT 0 NOT NULL,
    deleted         smallint      DEFAULT 0 NOT NULL
);

COMMENT ON TABLE topic.task_topic IS '任务主题';
COMMENT ON COLUMN topic.task_topic.task_name IS '任务名称';
COMMENT ON COLUMN topic.task_topic.task_type IS '任务类型，由页面传入';
COMMENT ON COLUMN topic.task_topic.task_region IS '任务区域，由页面传入';
COMMENT ON COLUMN topic.task_topic.region_point IS '区域点位，由页面传入';
COMMENT ON COLUMN topic.task_topic.start_time IS '任务开始时间';
COMMENT ON COLUMN topic.task_topic.end_time IS '任务结束时间';
COMMENT ON COLUMN topic.task_topic.description IS '任务描述';
COMMENT ON COLUMN topic.task_topic.ontology_space IS '关联本体空间，多个用逗号分割';
COMMENT ON COLUMN topic.task_topic.status IS '任务状态：0执行中，1执行完成，默认0';
COMMENT ON COLUMN topic.task_topic.creator IS '创建人';
COMMENT ON COLUMN topic.task_topic.create_time IS '创建时间';
COMMENT ON COLUMN topic.task_topic.target_count IS '目标数量';
COMMENT ON COLUMN topic.task_topic.event_count IS '事件数量';
COMMENT ON COLUMN topic.task_topic.deleted IS '是否删除：0未删除，1已删除';

CREATE INDEX IF NOT EXISTS idx_task_topic_query ON topic.task_topic (task_type, task_region, start_time);

-- 已建表时补数量字段。创建不写入，编辑时更新目标数量、任务类型统计和事件数量。
ALTER TABLE topic.task_topic ADD COLUMN IF NOT EXISTS target_count integer DEFAULT 0 NOT NULL;
ALTER TABLE topic.task_topic ADD COLUMN IF NOT EXISTS event_count integer DEFAULT 0 NOT NULL;
ALTER TABLE topic.task_topic ADD COLUMN IF NOT EXISTS task_type_stat text DEFAULT '[]' NOT NULL;
ALTER TABLE topic.task_topic DROP COLUMN IF EXISTS sea_count;
ALTER TABLE topic.task_topic DROP COLUMN IF EXISTS air_count;
ALTER TABLE topic.task_topic DROP COLUMN IF EXISTS land_count;
COMMENT ON COLUMN topic.task_topic.task_type_stat IS '任务类型统计，如[{"name":"海上","count":1}]';
ALTER TABLE topic.task_topic ADD COLUMN IF NOT EXISTS deleted smallint DEFAULT 0 NOT NULL;

CREATE TABLE IF NOT EXISTS topic.event_stage
(
    id          bigserial    PRIMARY KEY,
    stage_id    bigint,
    task_code   bigint       NOT NULL,
    stage_name  varchar(128) NOT NULL,
    start_time  timestamp(6) NOT NULL,
    end_time    timestamp(6) NOT NULL,
    event_count integer      DEFAULT 0 NOT NULL,
    event_codes varchar(1024),
    creator     varchar(64),
    create_time timestamp(6),
    deleted     smallint     DEFAULT 0 NOT NULL
);

COMMENT ON TABLE topic.event_stage IS '事件阶段';
COMMENT ON COLUMN topic.event_stage.stage_id IS '第三方阶段编号，对应 event_agg.stage_id';
COMMENT ON COLUMN topic.event_stage.task_code IS '任务编号，对应任务主题 id';
COMMENT ON COLUMN topic.event_stage.stage_name IS '事件阶段名称';
COMMENT ON COLUMN topic.event_stage.start_time IS '事件阶段开始时间';
COMMENT ON COLUMN topic.event_stage.end_time IS '事件阶段结束时间';
COMMENT ON COLUMN topic.event_stage.event_count IS '事件数量';
COMMENT ON COLUMN topic.event_stage.event_codes IS '事件编号，多个用逗号分割';
COMMENT ON COLUMN topic.event_stage.creator IS '创建人';
COMMENT ON COLUMN topic.event_stage.create_time IS '创建时间';

CREATE INDEX IF NOT EXISTS idx_event_stage_task_code ON topic.event_stage (task_code);

ALTER TABLE topic.event_stage ADD COLUMN IF NOT EXISTS stage_id bigint;
COMMENT ON COLUMN topic.event_stage.stage_id IS '第三方阶段编号，对应 event_agg.stage_id';
CREATE INDEX IF NOT EXISTS idx_event_stage_stage_id ON topic.event_stage (stage_id);
ALTER TABLE topic.event_stage ADD COLUMN IF NOT EXISTS event_codes varchar(1024);
ALTER TABLE topic.event_stage ADD COLUMN IF NOT EXISTS deleted smallint DEFAULT 0 NOT NULL;
COMMENT ON COLUMN topic.event_stage.deleted IS '是否删除：0未删除，1已删除';

CREATE TABLE IF NOT EXISTS topic.event_agg
(
    id                           bigserial PRIMARY KEY,
    event_no                     varchar(128),
    event_title                  varchar(256),
    event_time                   timestamp(6),
    status                       varchar(64),
    process                      varchar(256),
    task_name                    varchar(128),
    location                     varchar(256),
    event_lon                    double precision,
    event_lat                    double precision,
    source_type                  varchar(64),
    source_platform              varchar(64),
    confidence                   varchar(32),
    event_content                text,
    stage_id                     bigint       NOT NULL,
    ontology_unique_identifier   varchar(255),
    instance_id                  varchar(128),
    ontology_display_name        varchar(256),
    related_targets              text
);

COMMENT ON TABLE topic.event_agg IS '聚合事件';
COMMENT ON COLUMN topic.event_agg.id IS '聚合事件编号，自增';
COMMENT ON COLUMN topic.event_agg.event_no IS '事件编号';
COMMENT ON COLUMN topic.event_agg.event_title IS '事件标题';
COMMENT ON COLUMN topic.event_agg.event_time IS '事件发生时间';
COMMENT ON COLUMN topic.event_agg.status IS '事件状态';
COMMENT ON COLUMN topic.event_agg.process IS '进程描述';
COMMENT ON COLUMN topic.event_agg.task_name IS '事件所属任务名称';
COMMENT ON COLUMN topic.event_agg.location IS '事件位置';
COMMENT ON COLUMN topic.event_agg.event_lon IS '事件经度';
COMMENT ON COLUMN topic.event_agg.event_lat IS '事件纬度';
COMMENT ON COLUMN topic.event_agg.source_type IS '情报来源类型';
COMMENT ON COLUMN topic.event_agg.source_platform IS '情报来源平台';
COMMENT ON COLUMN topic.event_agg.confidence IS '置信度';
COMMENT ON COLUMN topic.event_agg.event_content IS '事件内容';
COMMENT ON COLUMN topic.event_agg.stage_id IS '第三方阶段编号，对应 event_stage.stage_id';
COMMENT ON COLUMN topic.event_agg.ontology_unique_identifier IS '关联对象 id，对应 ontology_meta.unique_identifier';
COMMENT ON COLUMN topic.event_agg.instance_id IS '对象实例 id，实例主键值，数字主键按字符串存';
COMMENT ON COLUMN topic.event_agg.ontology_display_name IS '对象展示名称，对应 ontology_meta.display_name';
COMMENT ON COLUMN topic.event_agg.related_targets IS '关联目标，JSON数组，如[{"ontologyUniqueIdentifier":"e1854c49d05e42b19fbcf99ce590ffe0","entityPrimaryKey":4,"ontologyName":"GH6-2205"}]';

CREATE INDEX IF NOT EXISTS idx_event_agg_stage_id ON topic.event_agg (stage_id);

ALTER TABLE topic.event_agg ADD COLUMN IF NOT EXISTS ontology_unique_identifier varchar(255);
ALTER TABLE topic.event_agg ADD COLUMN IF NOT EXISTS instance_id varchar(128);
ALTER TABLE topic.event_agg ADD COLUMN IF NOT EXISTS ontology_display_name varchar(256);
ALTER TABLE topic.event_agg ADD COLUMN IF NOT EXISTS related_targets text;
COMMENT ON COLUMN topic.event_agg.related_targets IS '关联目标，JSON数组，如[{"ontologyUniqueIdentifier":"e1854c49d05e42b19fbcf99ce590ffe0","entityPrimaryKey":4,"ontologyName":"GH6-2205"}]';



CREATE TABLE IF NOT EXISTS topic.event_topic
(
    id               bigserial    PRIMARY KEY,
    event_name       varchar(128) NOT NULL,
    category         varchar(64)  NOT NULL,
    start_time       timestamp(6) NOT NULL,
    end_time         timestamp(6) NOT NULL,
    geo_region       varchar(128) NOT NULL,
    region_point     text,
    description      varchar(2000),
    ontology_space   varchar(1024),
    status           smallint     DEFAULT 0 NOT NULL,
    deleted          smallint     DEFAULT 0 NOT NULL,
    creator          varchar(64),
    create_time      timestamp(6)
);

COMMENT ON TABLE topic.event_topic IS '事件主题';
COMMENT ON COLUMN topic.event_topic.event_name IS '事件名称';
COMMENT ON COLUMN topic.event_topic.category IS '事件主题类别';
COMMENT ON COLUMN topic.event_topic.start_time IS '开始时间，由页面传入';
COMMENT ON COLUMN topic.event_topic.end_time IS '结束时间，由页面传入';
COMMENT ON COLUMN topic.event_topic.geo_region IS '地理区域，由页面传入';
COMMENT ON COLUMN topic.event_topic.region_point IS '区域点，由页面传入';
COMMENT ON COLUMN topic.event_topic.description IS '事件主题描述';
COMMENT ON COLUMN topic.event_topic.ontology_space IS '关联本体空间，多个用逗号分割';
COMMENT ON COLUMN topic.event_topic.status IS '状态：0执行中，1执行成功，2执行失败，默认0';
COMMENT ON COLUMN topic.event_topic.deleted IS '是否删除：0未删除，1已删除，默认0';
COMMENT ON COLUMN topic.event_topic.creator IS '创建人';
COMMENT ON COLUMN topic.event_topic.create_time IS '创建时间';

CREATE TABLE IF NOT EXISTS topic.event_topic_overview
(
    id              bigserial      PRIMARY KEY,
    event_topic_id  bigint         NOT NULL,
    type            varchar(64)    NOT NULL,
    name            varchar(128)   NOT NULL,
    proportion      numeric(12, 4) NOT NULL,
    quantity        integer        NOT NULL,
    creator         varchar(64),
    create_time     timestamp(6)
);

COMMENT ON TABLE topic.event_topic_overview IS '事件主题总览统计';
COMMENT ON COLUMN topic.event_topic_overview.id IS '编号，自增';
COMMENT ON COLUMN topic.event_topic_overview.event_topic_id IS '事件主题编号';
COMMENT ON COLUMN topic.event_topic_overview.type IS '类型';
COMMENT ON COLUMN topic.event_topic_overview.name IS '名称';
COMMENT ON COLUMN topic.event_topic_overview.proportion IS '占比';
COMMENT ON COLUMN topic.event_topic_overview.quantity IS '数量';
COMMENT ON COLUMN topic.event_topic_overview.creator IS '创建人';
COMMENT ON COLUMN topic.event_topic_overview.create_time IS '创建时间';

CREATE INDEX IF NOT EXISTS idx_event_topic_overview_event_topic_id ON topic.event_topic_overview (event_topic_id);

CREATE TABLE IF NOT EXISTS topic.implicit_relation
(
    id               bigserial    PRIMARY KEY,
    belong_space     varchar(128) NOT NULL,
    relation_type    varchar(64)  NOT NULL,
    hop_count        integer      NOT NULL,
    implicit_count   integer      DEFAULT 0 NOT NULL,
    progress_status  smallint     DEFAULT 0 NOT NULL,
    creator          varchar(64),
    create_time      timestamp(6),
    updater          varchar(64),
    update_time      timestamp(6),
    ontology_from    varchar(255),
    entity_primary_key_from varchar(128),
    display_name_from varchar(256)
);

COMMENT ON TABLE topic.implicit_relation IS '隐含关系';
COMMENT ON COLUMN topic.implicit_relation.id IS '编号，自增';
COMMENT ON COLUMN topic.implicit_relation.belong_space IS '所属空间';
COMMENT ON COLUMN topic.implicit_relation.relation_type IS '关联类型，由页面传入';
COMMENT ON COLUMN topic.implicit_relation.hop_count IS '关系跳数，由页面传入';
COMMENT ON COLUMN topic.implicit_relation.implicit_count IS '隐含关系数';
COMMENT ON COLUMN topic.implicit_relation.progress_status IS '进度状态：0未发现，1待校验，2已完成';
COMMENT ON COLUMN topic.implicit_relation.creator IS '创建人，默认admin';
COMMENT ON COLUMN topic.implicit_relation.create_time IS '创建时间';
COMMENT ON COLUMN topic.implicit_relation.updater IS '更新人，默认admin';
COMMENT ON COLUMN topic.implicit_relation.update_time IS '更新时间';

COMMENT ON COLUMN topic.implicit_relation.ontology_from IS '对象开始id';
COMMENT ON COLUMN topic.implicit_relation.entity_primary_key_from IS '实体开始id';
COMMENT ON COLUMN topic.implicit_relation.display_name_from IS '开始实体名称';

DROP INDEX IF EXISTS topic.idx_implicit_relation_start_node_code;

CREATE TABLE IF NOT EXISTS topic.implicit_relation_overview
(
    id                   bigserial    PRIMARY KEY,
    implicit_relation_id bigint       NOT NULL,
    relation_type        varchar(64)  NOT NULL,
    name                 varchar(128) NOT NULL,
    quantity             integer      NOT NULL,
    creator              varchar(64),
    create_time          timestamp(6)
);

COMMENT ON TABLE topic.implicit_relation_overview IS '隐含关系总览统计';
COMMENT ON COLUMN topic.implicit_relation_overview.id IS '编号，自增';
COMMENT ON COLUMN topic.implicit_relation_overview.implicit_relation_id IS '隐含关系编号';
COMMENT ON COLUMN topic.implicit_relation_overview.creator IS '创建人';
COMMENT ON COLUMN topic.implicit_relation_overview.create_time IS '创建时间';

ALTER TABLE topic.implicit_relation_overview ADD COLUMN IF NOT EXISTS relation_type varchar(64) DEFAULT '' NOT NULL;
ALTER TABLE topic.implicit_relation_overview ADD COLUMN IF NOT EXISTS name varchar(128) DEFAULT '' NOT NULL;
ALTER TABLE topic.implicit_relation_overview ADD COLUMN IF NOT EXISTS quantity integer DEFAULT 0 NOT NULL;
ALTER TABLE topic.implicit_relation_overview DROP COLUMN IF EXISTS found_task_count;
ALTER TABLE topic.implicit_relation_overview DROP COLUMN IF EXISTS found_relation_count;
ALTER TABLE topic.implicit_relation_overview DROP COLUMN IF EXISTS pending_relation_count;
ALTER TABLE topic.implicit_relation_overview DROP COLUMN IF EXISTS saved_relation_count;
ALTER TABLE topic.implicit_relation_overview DROP COLUMN IF EXISTS ignored_relation_count;
COMMENT ON COLUMN topic.implicit_relation_overview.relation_type IS '关联类型';
COMMENT ON COLUMN topic.implicit_relation_overview.name IS '名称';
COMMENT ON COLUMN topic.implicit_relation_overview.quantity IS '数量';

CREATE INDEX IF NOT EXISTS idx_implicit_relation_overview_relation_id
    ON topic.implicit_relation_overview (implicit_relation_id);

CREATE TABLE IF NOT EXISTS topic.upload_file
(
    id                   bigserial    PRIMARY KEY,
    file_name            varchar(256) NOT NULL,
    file_type            varchar(64)  NOT NULL,
    ontology_space       varchar(1024),
    ontology_space_name  varchar(1024),
    upload_path          varchar(1024),
    file_url             varchar(1024),
    entity_primary_key   varchar(128) NOT NULL,
    ontology_unique_identifier varchar(255) NOT NULL,
    extract_progress     integer      DEFAULT 0 NOT NULL,
    uploader             varchar(64),
    extract_time         timestamp(6),
    deleted              smallint     DEFAULT 0 NOT NULL,
    context              text,
    create_time          timestamp(6)
);

COMMENT ON TABLE topic.upload_file IS '上传文件';
COMMENT ON COLUMN topic.upload_file.id IS '文件编号，自增';
COMMENT ON COLUMN topic.upload_file.file_name IS '文件名称';
COMMENT ON COLUMN topic.upload_file.file_type IS '文件类型';
COMMENT ON COLUMN topic.upload_file.ontology_space IS '关联本体空间编号，多个用逗号分割';
COMMENT ON COLUMN topic.upload_file.ontology_space_name IS '关联本体空间名称';
COMMENT ON COLUMN topic.upload_file.upload_path IS '文件上传路径，网盘上传后续补充';
COMMENT ON COLUMN topic.upload_file.file_url IS '文件URL地址';
COMMENT ON COLUMN topic.upload_file.entity_primary_key IS '实例主键';
COMMENT ON COLUMN topic.upload_file.ontology_unique_identifier IS '对象编号';
COMMENT ON COLUMN topic.upload_file.extract_progress IS '抽取进度：0未抽取，1抽取中，2抽取完成，3抽取失败';
COMMENT ON COLUMN topic.upload_file.uploader IS '上传人员，由页面传入，默认admin';
COMMENT ON COLUMN topic.upload_file.extract_time IS '抽取时间';
COMMENT ON COLUMN topic.upload_file.deleted IS '是否删除：0未删除，1已删除';
COMMENT ON COLUMN topic.upload_file.create_time IS '创建时间';

ALTER TABLE topic.upload_file ADD COLUMN IF NOT EXISTS file_url varchar(1024);
COMMENT ON COLUMN topic.upload_file.file_url IS '文件URL地址';
ALTER TABLE topic.upload_file ADD COLUMN IF NOT EXISTS entity_primary_key varchar(128);
COMMENT ON COLUMN topic.upload_file.entity_primary_key IS '实例主键';
ALTER TABLE topic.upload_file ADD COLUMN IF NOT EXISTS ontology_unique_identifier varchar(255);
COMMENT ON COLUMN topic.upload_file.ontology_unique_identifier IS '对象编号';
ALTER TABLE topic.upload_file DROP COLUMN IF EXISTS implicit_relation_id;
ALTER TABLE topic.upload_file ADD COLUMN IF NOT EXISTS context text;
COMMENT ON COLUMN topic.upload_file.context IS '文件内容。txt、doc、docx、pdf、xlsx读取正文，png、jpg暂不识别';

CREATE INDEX IF NOT EXISTS idx_upload_file_name ON topic.upload_file (file_name);

CREATE TABLE IF NOT EXISTS topic.upload_file_overview
(
    id                 bigserial PRIMARY KEY,
    file_id            bigint       NOT NULL,
    file_total         integer      NOT NULL,
    extract_list       text         NOT NULL,
    target_count       integer      NOT NULL,
    implicit_relation  integer      NOT NULL,
    creator            varchar(64),
    create_time        timestamp(6)
);

COMMENT ON TABLE topic.upload_file_overview IS '文件总览统计';
COMMENT ON COLUMN topic.upload_file_overview.id IS '文件总览统计编号，自增';
COMMENT ON COLUMN topic.upload_file_overview.file_id IS '文件编号';
COMMENT ON COLUMN topic.upload_file_overview.file_total IS '文件总数';
COMMENT ON COLUMN topic.upload_file_overview.extract_list IS '抽取列表，如[{"name":"实体","quantity":1,"proportion":0.25}]';
COMMENT ON COLUMN topic.upload_file_overview.target_count IS '关联目标数量';
COMMENT ON COLUMN topic.upload_file_overview.implicit_relation IS '隐含关系';
COMMENT ON COLUMN topic.upload_file_overview.creator IS '创建人';
COMMENT ON COLUMN topic.upload_file_overview.create_time IS '创建时间';

CREATE INDEX IF NOT EXISTS idx_upload_file_overview_file_id ON topic.upload_file_overview (file_id);

CREATE TABLE IF NOT EXISTS topic.implicit_relation_check
(
    id                   bigserial    PRIMARY KEY,
    implicit_relation_id bigint       NOT NULL,
    ontology_from        varchar(255),
    entity_primary_key_from varchar(128),
    display_name_from    varchar(256),
    ontology_to          varchar(255),
    entity_primary_key_to varchar(128),
    display_name_to      varchar(256),
    relation_chain       text         NOT NULL,
    instance_list        text,
    link_uniq_identifier varchar(255),
    link_ontology_from   varchar(255),
    status               smallint     DEFAULT 0 NOT NULL,
    creator              varchar(64),
    create_time          timestamp(6)
);

COMMENT ON TABLE topic.implicit_relation_check IS '隐含关系校验';
COMMENT ON COLUMN topic.implicit_relation_check.id IS '编号，自增';
COMMENT ON COLUMN topic.implicit_relation_check.implicit_relation_id IS '隐含关系编号';
COMMENT ON COLUMN topic.implicit_relation_check.relation_chain IS '关系链路，每一层为开始实体名称和结束实体名称拼接，多层逗号分割';
COMMENT ON COLUMN topic.implicit_relation_check.instance_list IS '对象实例集合，如[{"entityPrimaryKey":"4","ontologyUniqueIdentifier":"ea512d439cd34c6ebbcde6b692261ab5"}]';
COMMENT ON COLUMN topic.implicit_relation_check.link_uniq_identifier IS '对象关系编号，保存校验时用于更新实体关系';
COMMENT ON COLUMN topic.implicit_relation_check.link_ontology_from IS '对象关系的开始对象编号，用于按关系方向写入实体';
ALTER TABLE topic.implicit_relation_check ADD COLUMN IF NOT EXISTS instance_list text;
ALTER TABLE topic.implicit_relation_check ADD COLUMN IF NOT EXISTS link_uniq_identifier varchar(255);
ALTER TABLE topic.implicit_relation_check ADD COLUMN IF NOT EXISTS link_ontology_from varchar(255);
COMMENT ON COLUMN topic.implicit_relation_check.link_uniq_identifier IS '对象关系编号，保存校验时用于更新实体关系';
COMMENT ON COLUMN topic.implicit_relation_check.link_ontology_from IS '对象关系的开始对象编号，用于按关系方向写入实体';

CREATE INDEX IF NOT EXISTS idx_implicit_relation_check_relation_id
    ON topic.implicit_relation_check (implicit_relation_id);

CREATE TABLE IF NOT EXISTS topic.intelligent_qa_history
(
    id                 bigserial PRIMARY KEY,
    dialogue_group_id  bigint   NOT NULL,
    task_topic_id      bigint   NOT NULL,
    content            text     NOT NULL,
    return_result      text,
    deleted            smallint DEFAULT 0 NOT NULL,
    create_time        timestamp(6)
);

ALTER TABLE topic.intelligent_qa_history ADD COLUMN IF NOT EXISTS dialogue_group_id bigint;
ALTER TABLE topic.intelligent_qa_history ALTER COLUMN return_result DROP NOT NULL;

COMMENT ON TABLE topic.intelligent_qa_history IS '智能问答历史';
COMMENT ON COLUMN topic.intelligent_qa_history.id IS '编号，自增';
COMMENT ON COLUMN topic.intelligent_qa_history.dialogue_group_id IS '对话组编号';
COMMENT ON COLUMN topic.intelligent_qa_history.task_topic_id IS '任务主题编号';
COMMENT ON COLUMN topic.intelligent_qa_history.content IS '内容';
COMMENT ON COLUMN topic.intelligent_qa_history.return_result IS '返回结果';
COMMENT ON COLUMN topic.intelligent_qa_history.deleted IS '是否删除：0未删除，1已删除';
COMMENT ON COLUMN topic.intelligent_qa_history.create_time IS '创建时间';

CREATE INDEX IF NOT EXISTS idx_intelligent_qa_history_task_topic_id
    ON topic.intelligent_qa_history (task_topic_id);

CREATE TABLE IF NOT EXISTS topic.entity_property_record
(
    id                           bigserial PRIMARY KEY,
    file_id                      bigint NOT NULL,
    entity_primary_key           varchar(128),
    ontology_unique_identifier   varchar(255),
    data_primary_key             varchar(128),
    storage_group                varchar(128),
    property_api_name            varchar(128),
    property_display_name        varchar(256),
    property_uniq_identifier     varchar(255),
    property_value               text,
    category_id                  bigint,
    metadata                     text,
    modified                     integer,
    start_position               integer,
    end_position                 integer,
    create_time                  timestamp(6)
);

COMMENT ON TABLE topic.entity_property_record IS '实体属性记录';
COMMENT ON COLUMN topic.entity_property_record.id IS '编号，自增';
COMMENT ON COLUMN topic.entity_property_record.file_id IS '文件编号';
COMMENT ON COLUMN topic.entity_property_record.entity_primary_key IS '实例主键';
COMMENT ON COLUMN topic.entity_property_record.ontology_unique_identifier IS '对象编号';
COMMENT ON COLUMN topic.entity_property_record.data_primary_key IS '数据主键';
COMMENT ON COLUMN topic.entity_property_record.storage_group IS '属性存储分组，如main';
COMMENT ON COLUMN topic.entity_property_record.property_api_name IS '属性接口名称';
COMMENT ON COLUMN topic.entity_property_record.property_display_name IS '属性显示名称';
COMMENT ON COLUMN topic.entity_property_record.property_uniq_identifier IS '属性唯一标识';
COMMENT ON COLUMN topic.entity_property_record.property_value IS '属性值，如8';
COMMENT ON COLUMN topic.entity_property_record.category_id IS '属性分类编号';
COMMENT ON COLUMN topic.entity_property_record.metadata IS '属性元数据，JSON文本';
COMMENT ON COLUMN topic.entity_property_record.modified IS '是否修改：1已修改';
COMMENT ON COLUMN topic.entity_property_record.start_position IS '开始位置';
COMMENT ON COLUMN topic.entity_property_record.end_position IS '结束位置';
COMMENT ON COLUMN topic.entity_property_record.create_time IS '创建时间';

ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS data_primary_key varchar(128);
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS storage_group varchar(128);
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS property_value text;
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS category_id bigint;
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS metadata text;
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS modified integer;
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS start_position integer;
ALTER TABLE topic.entity_property_record ADD COLUMN IF NOT EXISTS end_position integer;
COMMENT ON COLUMN topic.entity_property_record.data_primary_key IS '数据主键';
COMMENT ON COLUMN topic.entity_property_record.storage_group IS '属性存储分组，如main';
COMMENT ON COLUMN topic.entity_property_record.property_value IS '属性值，如8';
COMMENT ON COLUMN topic.entity_property_record.category_id IS '属性分类编号';
COMMENT ON COLUMN topic.entity_property_record.metadata IS '属性元数据，JSON文本';
COMMENT ON COLUMN topic.entity_property_record.modified IS '是否修改：1已修改';
COMMENT ON COLUMN topic.entity_property_record.start_position IS '开始位置';
COMMENT ON COLUMN topic.entity_property_record.end_position IS '结束位置';

CREATE INDEX IF NOT EXISTS idx_entity_property_record_file_id
    ON topic.entity_property_record (file_id);

ALTER TABLE IF EXISTS topic.update_property RENAME TO entity_property_history;
ALTER INDEX IF EXISTS topic.idx_update_property_entity RENAME TO idx_entity_property_history_entity;

CREATE TABLE IF NOT EXISTS topic.entity_property_history
(
    id                  bigserial PRIMARY KEY,
    data_primary_key    varchar(128) NOT NULL,
    entity_primary_key  varchar(128) NOT NULL,
    storage_group       varchar(128) NOT NULL,
    ontology_identifier varchar(255) NOT NULL,
    props               text         NOT NULL,
    success             smallint     DEFAULT 0 NOT NULL,
    create_time         timestamp(6)
);

COMMENT ON TABLE topic.entity_property_history IS '实体属性历史';
COMMENT ON COLUMN topic.entity_property_history.id IS '编号，自增';
COMMENT ON COLUMN topic.entity_property_history.data_primary_key IS '数据主键';
COMMENT ON COLUMN topic.entity_property_history.entity_primary_key IS '实体主键';
COMMENT ON COLUMN topic.entity_property_history.storage_group IS '属性存储分组，如main';
COMMENT ON COLUMN topic.entity_property_history.ontology_identifier IS '对象编号';
COMMENT ON COLUMN topic.entity_property_history.props IS '属性列表，如[{"propertyApiName":"name","propertyValues":1}]';
COMMENT ON COLUMN topic.entity_property_history.success IS '是否更新成功：0失败，1成功';
COMMENT ON COLUMN topic.entity_property_history.create_time IS '创建时间';

ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS file_id bigint;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS batch_id varchar(64);
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS property_api_name varchar(128);
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS property_display_name varchar(256);
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS property_uniq_identifier varchar(255);
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS property_value text;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS category_id bigint;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS metadata text;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS modified integer;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS start_position integer;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS end_position integer;
ALTER TABLE topic.entity_property_history ADD COLUMN IF NOT EXISTS record_id bigint;
ALTER TABLE topic.entity_property_history ALTER COLUMN props DROP NOT NULL;
COMMENT ON COLUMN topic.entity_property_history.file_id IS '文件编号';
COMMENT ON COLUMN topic.entity_property_history.batch_id IS '同一次确认保存的批次编号';
COMMENT ON COLUMN topic.entity_property_history.property_api_name IS '属性接口名称';
COMMENT ON COLUMN topic.entity_property_history.property_display_name IS '属性显示名称';
COMMENT ON COLUMN topic.entity_property_history.property_uniq_identifier IS '属性唯一标识';
COMMENT ON COLUMN topic.entity_property_history.property_value IS '属性值';
COMMENT ON COLUMN topic.entity_property_history.category_id IS '属性分类编号';
COMMENT ON COLUMN topic.entity_property_history.metadata IS '属性元数据，JSON文本';
COMMENT ON COLUMN topic.entity_property_history.modified IS '是否修改：1已修改';
COMMENT ON COLUMN topic.entity_property_history.start_position IS '开始位置';
COMMENT ON COLUMN topic.entity_property_history.end_position IS '结束位置';
COMMENT ON COLUMN topic.entity_property_history.record_id IS '实体属性记录编号，对应entity_property_record.id';

CREATE INDEX IF NOT EXISTS idx_entity_property_history_file
    ON topic.entity_property_history (file_id, batch_id);

CREATE INDEX IF NOT EXISTS idx_entity_property_history_record
    ON topic.entity_property_history (record_id);

CREATE INDEX IF NOT EXISTS idx_entity_property_history_entity
    ON topic.entity_property_history (ontology_identifier, entity_primary_key);


