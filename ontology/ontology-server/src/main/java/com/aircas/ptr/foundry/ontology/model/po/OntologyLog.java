package com.aircas.ptr.foundry.ontology.model.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Date;

@Data
@Builder
@Accessors(chain = true)
@NoArgsConstructor
@AllArgsConstructor
@TableName("ontology_log")
public class OntologyLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sourceType;
    private String resourceType;
    private String operationName;

    private Integer userId;
    private String username;
    private String operatorRole;
    private Integer spaceId;

    private String requestId;
    private String requestUri;
    private String requestParams;

    private String status;
    private String message;
    private Long durationMs;
    private String clientIp;
    private Date createTime;
}
