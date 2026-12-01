package com.aircas.ptr.foundry.ontology.model.dto;

import com.aircas.ptr.foundry.common.constant.FunctionParamTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionLanguageEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionModelEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Accessors(chain = true)
public class OntologyFunctionDTO {

    private String displayName;


    private String functionApi;

    private String description;

    private FunctionModelEnum model;

    private FunctionTypeEnum type;

    /**
     * 版本号；空间导出时每个 api 只带最新版本，导入按 api+version 判重
     */
    private String version;

    /** 脚本语言，仅 CUSTOMIZE 有值 */
    private FunctionLanguageEnum language;

    /** 发布状态：0 未发布 / 1 已发布 */
    private Integer publish;

    private Integer status;

    /** 自定义函数代码；外部API/基础查询/函数编排存的是各自配置的 JSON，原样导出 */
    private String code;

    /** 已存在函数类型（外部API）的引入全限定名 */
    private String referenceName;

    /** 限流配置快照 JSON，原样恢复，不依赖限流模板在其他环境是否存在 */
    private String rateLimitConfig;

    /**
     * 完整参数定义（入参与出参），导入时按此重建 function_param；
     * 旧版导出文件没有该段时回退用 inputParams 生成占位脚本
     */
    private List<ParamDef> parameters;

    private List<InputParam> inputParams;


    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class InputParam {

        private String paramName;

        private String paramType;
    }

    /**
     * function_param 行的导出结构，字段与库表一一对应，导入时原样重建。
     */
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class ParamDef {

        private String paramName;

        private FunctionParamTypeEnum paramType;

        /** 参数结构 JSON */
        private String paramSchema;

        private Integer paramOrder;

        private String description;

        private String typeReferenceName;

        /** 参数完整类型文本（声明原样，如 List<List<Point>>） */
        private String typeText;

        private FunctionParamCategoryEnum category;

        /** 子字段 JSON */
        private String fields;
    }
}
