-- 用户 / 角色 / 权限最终表结构与预置数据（PostgreSQL）
-- 权限模型：users -> user_space_role -> sys_role -> sys_role_permission -> sys_permission

ALTER TABLE ontology.users
    ADD COLUMN IF NOT EXISTS user_type varchar(20) NOT NULL DEFAULT 'SYSTEM_USER';
ALTER TABLE ontology.users
    ADD COLUMN IF NOT EXISTS openapi_key varchar(128);
ALTER TABLE ontology.users
    ALTER COLUMN password DROP NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_users_openapi_key
    ON ontology.users (openapi_key)
    WHERE openapi_key IS NOT NULL;

CREATE TABLE IF NOT EXISTS ontology.sys_role (
    id          bigserial PRIMARY KEY,
    role_code   varchar(64) NOT NULL,
    role_name   varchar(128) NOT NULL,
    role_type   varchar(20) NOT NULL,
    is_builtin  boolean NOT NULL DEFAULT false,
    created_by  integer,
    create_time timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sys_role_code UNIQUE (role_code),
    CONSTRAINT ck_sys_role_type CHECK (role_type IN ('USER', 'OPENAPI'))
);

CREATE TABLE IF NOT EXISTS ontology.sys_permission (
    id                        bigserial PRIMARY KEY,
    permission_code           varchar(64) NOT NULL,
    permission_name           varchar(128) NOT NULL,
    resource_type             varchar(20) NOT NULL,
    operation                 varchar(10) NOT NULL,
    exclusive_group           varchar(64),
    required_permission_codes varchar(500),
    sort_order                integer NOT NULL DEFAULT 0,
    create_time               timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time               timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sys_permission_code UNIQUE (permission_code),
    CONSTRAINT ck_sys_permission_resource_type
        CHECK (resource_type IN ('SPACE', 'OBJECT', 'RELATION', 'FUNCTION', 'ACTION', 'SCHEDULE')),
    CONSTRAINT ck_sys_permission_operation CHECK (operation IN ('READ', 'WRITE'))
);

CREATE TABLE IF NOT EXISTS ontology.sys_role_permission (
    id            bigserial PRIMARY KEY,
    role_id       bigint NOT NULL,
    permission_id bigint NOT NULL,
    create_time   timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sys_role_permission UNIQUE (role_id, permission_id),
    CONSTRAINT fk_sys_role_permission_role
        FOREIGN KEY (role_id) REFERENCES ontology.sys_role (id) ON DELETE CASCADE,
    CONSTRAINT fk_sys_role_permission_permission
        FOREIGN KEY (permission_id) REFERENCES ontology.sys_permission (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_sys_role_permission_role
    ON ontology.sys_role_permission (role_id);

CREATE TABLE IF NOT EXISTS ontology.user_space_role (
    id          bigserial PRIMARY KEY,
    user_id     integer NOT NULL,
    space_id    integer,
    role_id     bigint NOT NULL,
    granted_by  integer,
    create_time timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time timestamp(6) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_space_role_user
        FOREIGN KEY (user_id) REFERENCES ontology.users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_space_role_space
        FOREIGN KEY (space_id) REFERENCES ontology.ontology_space (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_space_role_role
        FOREIGN KEY (role_id) REFERENCES ontology.sys_role (id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_user_space_role_user_space
    ON ontology.user_space_role (user_id, (COALESCE(space_id, 0)));
CREATE INDEX IF NOT EXISTS idx_user_space_role_space
    ON ontology.user_space_role (space_id);
CREATE INDEX IF NOT EXISTS idx_user_space_role_role
    ON ontology.user_space_role (role_id);

-- 12 个权限定义
INSERT INTO ontology.sys_permission
    (permission_code, permission_name, resource_type, operation,
     exclusive_group, required_permission_codes, sort_order)
VALUES
    ('SPACE_READ',    '空间读', 'SPACE',    'READ',  NULL,            NULL, 10),
    ('SPACE_WRITE',   '空间写', 'SPACE',    'WRITE', NULL,            NULL, 20),
    ('OBJECT_READ',   '对象读', 'OBJECT',   'READ',  'OBJECT_ACCESS', NULL, 30),
    ('OBJECT_WRITE',  '对象写', 'OBJECT',   'WRITE', 'OBJECT_ACCESS', NULL, 40),
    ('RELATION_READ', '关系读', 'RELATION', 'READ',  NULL,            NULL, 50),
    ('RELATION_WRITE','关系写', 'RELATION', 'WRITE', NULL,            NULL, 60),
    ('FUNCTION_READ', '函数读', 'FUNCTION', 'READ',  NULL,            NULL, 70),
    ('FUNCTION_WRITE','函数写', 'FUNCTION', 'WRITE', NULL,            NULL, 80),
    ('ACTION_READ',   '行为读', 'ACTION',   'READ',  NULL,            NULL, 90),
    ('ACTION_WRITE',  '行为写', 'ACTION',   'WRITE', NULL, 'OBJECT_WRITE,RELATION_WRITE', 100),
    ('SCHEDULE_READ', '调度读', 'SCHEDULE', 'READ',  NULL,            NULL, 110),
    ('SCHEDULE_WRITE','调度写', 'SCHEDULE', 'WRITE', NULL,            NULL, 120)
ON CONFLICT (permission_code) DO NOTHING;

-- 预置角色
INSERT INTO ontology.sys_role (role_code, role_name, role_type, is_builtin)
VALUES
    ('PLATFORM_ADMIN', '平台管理员',        'USER',    true),
    ('NO_PERMISSION',  '无',                'USER',    true),
    ('SPACE_VIEWER',   '空间读角色',        'USER',    true),
    ('SPACE_EDITOR',   '空间写角色',        'USER',    true),
    ('SPACE_ADMIN',    '空间管理员',        'USER',    true),
    ('SPACE_ALL_READ', 'OpenAPI 空间读角色', 'OPENAPI', true),
    ('SPACE_ALL_WRITE','OpenAPI 空间写角色', 'OPENAPI', true)
ON CONFLICT (role_code) DO NOTHING;

-- 预置角色权限：读角色 6 个 READ，写角色 6 个 WRITE
INSERT INTO ontology.sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM ontology.sys_role r
JOIN ontology.sys_permission p ON p.permission_code IN
    ('SPACE_READ', 'OBJECT_READ', 'RELATION_READ', 'FUNCTION_READ', 'ACTION_READ', 'SCHEDULE_READ')
WHERE r.role_code IN ('SPACE_VIEWER', 'SPACE_ALL_READ')
ON CONFLICT (role_id, permission_id) DO NOTHING;

INSERT INTO ontology.sys_role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM ontology.sys_role r
JOIN ontology.sys_permission p ON p.permission_code IN
    ('SPACE_WRITE', 'OBJECT_WRITE', 'RELATION_WRITE', 'FUNCTION_WRITE', 'ACTION_WRITE', 'SCHEDULE_WRITE')
WHERE r.role_code IN ('PLATFORM_ADMIN', 'SPACE_EDITOR', 'SPACE_ADMIN', 'SPACE_ALL_WRITE')
ON CONFLICT (role_id, permission_id) DO NOTHING;
