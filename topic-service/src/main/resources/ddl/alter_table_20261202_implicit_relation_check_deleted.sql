-- =============================================================================
-- implicit_relation_check 增加 deleted 列：关系数据逻辑删除
-- 背景：关系数据页的单条删除需要保留记录，不做物理删除；删除发现任务时级联把
--       任务下的校验行一并置为已删除。
-- 口径：列表、分页、关系路径查询只取 deleted = 0；status（待校验/已保存/已忽略）
--       与删除标记相互独立，已忽略的行仍可被删除。
-- 该脚本可重复执行。
-- =============================================================================

SET search_path TO topic;

ALTER TABLE topic.implicit_relation_check
    ADD COLUMN IF NOT EXISTS deleted smallint DEFAULT 0 NOT NULL;

COMMENT ON COLUMN topic.implicit_relation_check.deleted IS '是否删除：0未删除，1已删除';
