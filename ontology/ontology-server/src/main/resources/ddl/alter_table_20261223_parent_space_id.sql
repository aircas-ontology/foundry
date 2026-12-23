-- ontology_space 记录子空间的父空间
ALTER TABLE ontology.ontology_space
    ADD COLUMN IF NOT EXISTS parent_space_id INTEGER;

COMMENT ON COLUMN ontology.ontology_space.parent_space_id IS '父空间ID；普通空间为空，子空间记录源空间ID';

CREATE INDEX IF NOT EXISTS idx_ontology_space_parent_space_id
    ON ontology.ontology_space (parent_space_id);
