package com.aircas.ptr.foundry.ontology.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
// 显式带 schema，避免部署环境的 search_path 未包含 ontology 时找不到日志表。
@TableName("ontology.ontology_log")
@Document(indexName = "ontology_operation_log", createIndex = true)
@Schema(description = "操作日志")
public class OntologyLog {

    @Schema(description = "日志 ID")
    @TableId(type = IdType.INPUT)
    @Id
    private String id;

    @Schema(description = "日志来源类型：WEB、MCP、OPENAPI")
    @Field(name = "source_type", type = FieldType.Keyword)
    private String sourceType;
    @Schema(description = "资源类型，例如 SPACE、OBJECT、ACTION")
    @Field(name = "resource_type", type = FieldType.Keyword)
    private String resourceType;
    @Schema(description = "操作名称，格式通常为类名#方法名")
    @Field(name = "operation_name", type = FieldType.Keyword)
    private String operationName;

    @Schema(description = "操作用户 ID")
    @Field(name = "user_id", type = FieldType.Integer)
    private Integer userId;
    @Schema(description = "操作用户名")
    @Field(type = FieldType.Keyword)
    private String username;
    @Schema(description = "操作用户角色中文名称")
    @Field(name = "operator_role", type = FieldType.Keyword)
    private String operatorRole;
    @Schema(description = "关联的对象空间 ID")
    @Field(name = "space_id", type = FieldType.Integer)
    private Integer spaceId;
    @Schema(description = "对象空间名称")
    @Transient
    private String spaceName;

    @Schema(description = "请求追踪 ID")
    @Field(name = "request_id", type = FieldType.Keyword)
    private String requestId;
    @Schema(description = "请求 URI")
    @Field(name = "request_uri", type = FieldType.Keyword)
    private String requestUri;
    @Schema(description = "请求参数，JSON 字符串，敏感字段已脱敏")
    @Field(name = "request_params", type = FieldType.Text, index = false)
    private String requestParams;

    @Schema(description = "操作状态：SUCCESS 成功、FAIL 失败、DENIED 拒绝")
    @Field(type = FieldType.Keyword)
    private String status;
    @Schema(description = "失败或拒绝时的消息")
    @Field(type = FieldType.Text, index = false)
    private String message;
    @Schema(description = "请求耗时，单位：毫秒")
    @Field(name = "duration_ms", type = FieldType.Long)
    private Long durationMs;
    @Schema(description = "客户端 IP")
    @Field(name = "client_ip", type = FieldType.Keyword)
    private String clientIp;
    @Schema(description = "日志创建时间")
    @Field(name = "create_time", type = FieldType.Date)
    private Date createTime;
}
