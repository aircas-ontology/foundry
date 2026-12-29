package com.aircas.ptr.foundry.ontology.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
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
public class OntologyLog {

    @TableId(type = IdType.INPUT)
    @Id
    private String id;

    @Field(name = "source_type", type = FieldType.Keyword)
    private String sourceType;
    @Field(name = "resource_type", type = FieldType.Keyword)
    private String resourceType;
    @Field(name = "operation_name", type = FieldType.Keyword)
    private String operationName;

    @Field(name = "user_id", type = FieldType.Integer)
    private Integer userId;
    @Field(type = FieldType.Keyword)
    private String username;
    @Field(name = "operator_role", type = FieldType.Keyword)
    private String operatorRole;
    @Field(name = "space_id", type = FieldType.Integer)
    private Integer spaceId;

    @Field(name = "request_id", type = FieldType.Keyword)
    private String requestId;
    @Field(name = "request_uri", type = FieldType.Keyword)
    private String requestUri;
    @Field(name = "request_params", type = FieldType.Text, index = false)
    private String requestParams;

    @Field(type = FieldType.Keyword)
    private String status;
    @Field(type = FieldType.Text, index = false)
    private String message;
    @Field(name = "duration_ms", type = FieldType.Long)
    private Long durationMs;
    @Field(name = "client_ip", type = FieldType.Keyword)
    private String clientIp;
    @Field(name = "create_time", type = FieldType.Date)
    private Date createTime;
}
