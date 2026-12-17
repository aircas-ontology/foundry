-- =============================================================================
-- ontology_action_mapping_in 增加 group_index 列：参数行的分组号
-- 背景：应用行为的出参在编辑页按「第 1 组 / 第 2 组」分组配置（每组一套写回目标），
--       入参方向同样可能出现多组候选；原表没有分组列，详情回显和执行都无法还原组界。
-- 口径：入参行、出参行都按前端给的组号原样存（0 起，对应编辑页「第 N+1 组」）；
--       为空表示没分组，按单组口径处理，存量行为不受影响。
-- 该脚本可重复执行。
-- =============================================================================

SET search_path TO ontology;

ALTER TABLE ontology.ontology_action_mapping_in
    ADD COLUMN IF NOT EXISTS group_index INT;

COMMENT ON COLUMN ontology.ontology_action_mapping_in.group_index IS '参数行的分组号（0 起，编辑页第 N+1 组）；为空按单组处理';
