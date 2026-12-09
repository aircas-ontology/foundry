package com.aircas.ptr.foundry.ontology.repository.handler;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code ontology_property.property_type} 的容错读取。
 * <p>
 * MyBatis 默认按枚举名读写该列（{@code Bool} / {@code Int}），但库里存在按枚举 value 写入的行
 * （{@code Boolean}），默认处理器会抛 {@code No enum constant ...OntologyDataTypeEnum.Boolean}，
 * 一条脏值就让整张属性表的查询失败（全量同步、属性列表都会挂）。
 * <p>
 * 只放宽读取：先按枚举名精确匹配，再按 value 忽略大小写，再按枚举名忽略大小写，都对不上记一次
 * WARN 并返回 null（该属性按无类型处理，不影响整行其余字段入库）。写入与默认行为一致，仍写
 * {@code name()}，存量与新数据格式不变。
 */
@Slf4j
public class OntologyDataTypeTolerantTypeHandler extends BaseTypeHandler<OntologyDataTypeEnum> {

    /** 同一个非法值只告警一次，避免全表扫描刷屏 */
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, OntologyDataTypeEnum parameter, JdbcType jdbcType) throws SQLException {
        ps.setString(i, parameter.name());
    }

    @Override
    public OntologyDataTypeEnum getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return parse(rs.getString(columnName), columnName);
    }

    @Override
    public OntologyDataTypeEnum getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return parse(rs.getString(columnIndex), "column-" + columnIndex);
    }

    @Override
    public OntologyDataTypeEnum getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return parse(cs.getString(columnIndex), "column-" + columnIndex);
    }

    private OntologyDataTypeEnum parse(String raw, String column) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.trim();
        try {
            return OntologyDataTypeEnum.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            // 继续按 value / 忽略大小写找
        }
        for (var type : OntologyDataTypeEnum.values()) {
            if (type.name().equalsIgnoreCase(value) || type.getValue().equalsIgnoreCase(value)) {
                return type;
            }
        }
        if (WARNED.add(value)) {
            log.warn("property_type[{}]（列 {}）无法识别为 OntologyDataTypeEnum，该属性按无类型处理，请核对是否为脏数据", value, column);
        }
        return null;
    }
}
