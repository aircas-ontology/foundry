-- ========== 1) 校验函数 ==========
CREATE OR REPLACE FUNCTION public.f_guard_table_ddl()
RETURNS event_trigger
LANGUAGE plpgsql
AS $function$
DECLARE
v_relid   oid;
    v_relname text;
    v_dup     text;
BEGIN
    -- 本次 DDL 影响到的所有"真实表"（普通表 + 分区主表）
FOR v_relid IN
SELECT DISTINCT d.objid
FROM pg_event_trigger_ddl_commands() d
         JOIN pg_class     c ON c.oid = d.objid
         JOIN pg_namespace n ON n.oid = c.relnamespace
WHERE d.classid = 'pg_class'::regclass
          AND c.relkind IN ('r', 'p')          -- 索引/视图/物化视图/toast 自动跳过
          AND c.relpersistence <> 't'          -- 临时表放行
          AND n.nspname NOT IN ('pg_catalog', 'information_schema', 'pg_toast')
    LOOP
SELECT c.relname INTO v_relname FROM pg_class c WHERE c.oid = v_relid;

-- ① 表名含中文
IF v_relname ~ '[一-鿿㐀-䶿]' THEN
            RAISE EXCEPTION '禁止建表/改表：表名 "%" 含中文字符', v_relname
                USING ERRCODE = '42P16';
END IF;

        -- ② 存在仅大小写不同的重复列名（name / NAME / NAMe）
SELECT string_agg(x.cols, '  ||  ') INTO v_dup
FROM (
         SELECT string_agg(quote_ident(a.attname), ' = ') AS cols
         FROM pg_attribute a
         WHERE a.attrelid = v_relid
           AND a.attnum > 0
           AND NOT a.attisdropped
         GROUP BY lower(a.attname)
         HAVING count(*) > 1
     ) x;

IF v_dup IS NOT NULL THEN
            RAISE EXCEPTION '禁止建表/改表：表 "%" 存在仅大小写不同的列名 -> %', v_relname, v_dup
                USING ERRCODE = '42P16';
END IF;
END LOOP;
END;
$function$;

-- ========== 2) 事件触发器 ==========
DROP EVENT TRIGGER IF EXISTS et_guard_table_ddl;
CREATE EVENT TRIGGER et_guard_table_ddl
    ON ddl_command_end
    WHEN tag IN ('CREATE TABLE', 'CREATE TABLE AS', 'ALTER TABLE', 'SELECT INTO')
    EXECUTE FUNCTION public.f_guard_table_ddl();