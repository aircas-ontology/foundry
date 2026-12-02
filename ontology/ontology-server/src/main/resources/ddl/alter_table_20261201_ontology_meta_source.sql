-- =============================================================================
-- ontology_meta 增加 source 列：对象创建来源
-- 口径：MANUAL 手动创建 / ASSET_BUILD 资产构建 / DATASOURCE_BUILD 数据源构建 /
--       LLM_BUILD 大模型构建（凡经 MCP 工具发起的创建、资产构建、数据源构建、导入均记此项）/
--       IMPORT 导入创建 / TOPIC_COPY 主题创建 / CANVAS 画布构建
-- 存量：来源此前未落库，历史对象不回填，保持为空（表示未知）。
-- 该脚本可重复执行。
-- =============================================================================

SET search_path TO ontology;

ALTER TABLE ontology.ontology_meta
    ADD COLUMN IF NOT EXISTS source VARCHAR(32);

COMMENT ON COLUMN ontology.ontology_meta.source IS '对象创建来源：MANUAL 手动创建 / ASSET_BUILD 资产构建 / DATASOURCE_BUILD 数据源构建 / LLM_BUILD 大模型构建 / IMPORT 导入创建 / TOPIC_COPY 主题创建 / CANVAS 画布构建；存量对象为空';
