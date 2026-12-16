package com.aircas.ptr.foundry.ontology.utils;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.po.TableColumnDesc;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * 对象主键落数据湖的口径：主键名称与类型放开后，建表语义、类型白名单与类型可比性都在一处判定，
 * 避免「自动关联数据源」与「从数据源建对象」两条链路各写一套。
 */
public final class PrimaryKeyDdl {

    /** 字符串主键的湖列类型：uuid 是 36 字符，留足余量给业务自定义主键。 */
    public static final String VARCHAR_TYPE = "varchar(64)";

    /** 字符串主键无自增能力，由数据库补值，平台新增实例时不必带主键。 */
    public static final String UUID_DEFAULT_VALUE = "gen_random_uuid()";

    /** PostgreSQL 标识符超长的部分会被静默截断，截断后建出来的列名与代码里查的列名不是同一个。 */
    public static final int IDENTIFIER_MAX_BYTES = 63;

    private static final int IDENTIFIER_HASH_HEX_LENGTH = 12;

    private PrimaryKeyDdl() {
    }

    /**
     * 主键类型白名单：整型可由数据库自增、字符串可由数据库默认值补值，
     * 其余类型既补不出主键值也撑不住身份语义（日期/布尔会重复，数组/向量无法比较）。
     */
    public static boolean isSupportedType(OntologyDataTypeEnum dataType) {
        return dataType == OntologyDataTypeEnum.Int
                || dataType == OntologyDataTypeEnum.Long
                || dataType == OntologyDataTypeEnum.String;
    }

    /**
     * 主键属性类型对应的湖列类型。字符串主键用 {@code varchar(64)}（普通 String 属性仍是 text，
     * 只有主键需要长度上限），其余沿用平台默认映射。
     */
    public static String pgType(OntologyDataTypeEnum pkType) {
        return pkType == OntologyDataTypeEnum.String ? VARCHAR_TYPE : OntologyDataTypeEnum.transfer2Pg(pkType);
    }

    /**
     * 填主键列的建表语义：整型走 serial/bigserial 自增，字符串走 varchar + {@code gen_random_uuid()} 默认值。
     * {@code type} 保持 int4/int8 而不写 serial，对外报出的列类型与手动关联、已有表探测的口径一致。
     */
    public static void fillPrimaryKeyColumn(TableColumnDesc column, OntologyDataTypeEnum pkType) {
        column.setType(pgType(pkType));
        column.setAutoIncrement(pkType != OntologyDataTypeEnum.String);
        column.setDefaultValue(pkType == OntologyDataTypeEnum.String ? UUID_DEFAULT_VALUE : null);
    }

    /**
     * 主键类型与数据源列类型能否对应：int4/int8 互为兼容（跨表 JOIN 时 PG 可隐式提升），String 要求字符族。
     * 识别不了的列类型（uuid、jsonb 等）按不匹配处理——这类列与 varchar 主键做 JOIN 时 PG 没有可用操作符，
     * 只会到运行期才暴露。
     */
    public static boolean isTypeMatched(OntologyDataTypeEnum dataType, String lakeColumnType) {
        var lakeFamily = pgTypeFamily(lakeColumnType);
        if (lakeFamily == null) {
            return false;
        }
        return switch (dataType) {
            case Int, Long -> "int".equals(lakeFamily) || "bigint".equals(lakeFamily);
            case String -> "string".equals(lakeFamily);
            default -> false;
        };
    }

    /**
     * PG 列类型归族：忽略长度/精度修饰与写法别名（int4=integer、text=character varying、numeric=decimal）。
     * 识别不了的类型（jsonb、uuid、bytea、geometry、数组、自定义类型等）返回 null 表示不可比较，按类型冲突处理。
     */
    public static String pgTypeFamily(String pgType) {
        if (StringUtils.isEmpty(pgType)) {
            return null;
        }
        return switch (StringUtils.substringBefore(pgType, "(").trim().toLowerCase()) {
            case "bool", "boolean" -> "bool";
            case "int2", "smallint", "int4", "integer", "serial" -> "int";
            case "int8", "bigint", "bigserial" -> "bigint";
            case "real", "float4" -> "float";
            case "float8", "double precision" -> "double";
            case "numeric", "decimal" -> "decimal";
            case "text", "varchar", "character varying", "character", "char", "bpchar", "name" -> "string";
            case "date" -> "date";
            case "timestamp", "timestamptz", "timestamp without time zone", "timestamp with time zone", "datetime" -> "timestamp";
            case "time", "timetz", "time without time zone", "time with time zone" -> "time";
            default -> null;
        };
    }

    /**
     * 拦住会被数据库静默截断的标识符：主键名放开后列名、索引名都由业务名拼成，长度不再由平台兜底。
     */
    public static void checkIdentifierLength(String identifier, String what) {
        if (StringUtils.isEmpty(identifier)) {
            return;
        }
        var bytes = identifier.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > IDENTIFIER_MAX_BYTES) {
            throw new BusinessException(what + "[" + identifier + "]超过 PostgreSQL 标识符长度上限 "
                    + IDENTIFIER_MAX_BYTES + " 字节（当前 " + bytes + " 字节），数据库会静默截断列名，请改用更短的名称",
                    HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 将平台自动拼接的表名、索引名收敛到 PostgreSQL 的 63 字节限制内。
     * 超长时保留 UTF-8 安全的可读前缀，并追加原始完整名称的 SHA-256 短摘要，避免仅截断导致重名。
     */
    public static String shortenIdentifier(String identifier) {
        if (StringUtils.isEmpty(identifier)
                || identifier.getBytes(StandardCharsets.UTF_8).length <= IDENTIFIER_MAX_BYTES) {
            return identifier;
        }
        var hash = sha256Hex(identifier).substring(0, IDENTIFIER_HASH_HEX_LENGTH);
        var suffix = "_" + hash;
        var prefixByteLimit = IDENTIFIER_MAX_BYTES - suffix.getBytes(StandardCharsets.UTF_8).length;
        var prefix = new StringBuilder();
        var usedBytes = 0;
        for (var offset = 0; offset < identifier.length();) {
            var codePoint = identifier.codePointAt(offset);
            var text = new String(Character.toChars(codePoint));
            var codePointBytes = text.getBytes(StandardCharsets.UTF_8).length;
            if (usedBytes + codePointBytes > prefixByteLimit) {
                break;
            }
            prefix.append(text);
            usedBytes += codePointBytes;
            offset += Character.charCount(codePoint);
        }
        return prefix + suffix;
    }

    /**
     * 根据对象 API 和逻辑存储分组生成数据湖实体表名。
     * main 分组使用对象 API，其余分组使用「对象 API_存储分组」并统一执行标识符缩短。
     */
    public static String entityTableName(String objectApiName, String storageGroup) {
        return "main".equals(storageGroup)
                ? objectApiName
                : shortenIdentifier(objectApiName + "_" + storageGroup);
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
