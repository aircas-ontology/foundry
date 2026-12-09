package com.aircas.ptr.foundry.ontology.model.dto;

import com.aircas.ptr.foundry.ontology.model.common.VisibilityWindow;
import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOperationEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSubjectTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.AggFuncEnum;
import com.aircas.ptr.foundry.ontology.model.enums.BasicFunctionModeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.param.FilterGroupParam;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 空间导出文件里的行为/行为树。
 * <p>
 * 引用一律用名称表达：对象用显示名，属性用「对象 apiName + 属性 apiName」，行为树节点按行为 api 引用，
 * 关系用关系 apiName；导入时据此解析到新空间里重新生成的唯一标识。
 */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Accessors(chain = true)
public class OntologyActionExportDTO {

    private String actionApi;

    private String displayName;

    private String description;

    private String icon;

    private ActionKindEnum actionKind;

    /** 行为状态：2 草稿 / 1 已发布，导入原样恢复 */
    private Integer status;

    /** 行为分类路径，导入时按路径找回分类；找不到时挂根分类 */
    private String categoryPath;

    /** 绑定的算子 api（应用行为）；基础行为与行为树为空 */
    private String functionApi;

    private ActionSubjectTypeEnum subjectType;

    private ActionOperationEnum operation;

    /** 属性值行为的目标存储分组 */
    private String storageGroup;

    /** 挂载对象显示名，首项为创建时选的主要对象 */
    private List<String> ontologyNames;

    /** 行为引用到的属性，格式「对象 apiName.属性 apiName」 */
    private List<String> propertyPaths;

    private List<MappingRow> mappingIns;

    private LinkMapping linkMapping;

    /** 基础函数行为的查询配置（对象/属性已换成名称） */
    private BasicFunction basicFunction;

    /** 行为树定义 JSON，黑板与出参绑定里的对象/属性已换成名称 */
    private String treeDefinition;


    /** 属性引用：属性 apiName 只在所属对象内唯一，必须带对象显示名 */
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class PropertyRef {

        private String ontologyName;

        private String propertyName;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class MappingRow {

        /** 绑定的函数参数名；不绑算子的基础行为为空 */
        private String functionParamName;

        private String functionParamExpression;

        private String parameterName;

        private ActionParamSourceEnum sourceType;

        /** 固定值等来源的配置原样保存；LIST 来源改由 sourceProperties 表达 */
        private String sourceConfig;

        /** LIST 来源按子表行取值的属性列表 */
        private List<PropertyRef> sourceProperties;

        private String paramPath;

        private Integer rowLimit;

        private ActionOutputModeEnum outputMode;

        /** 该行关联的对象显示名 */
        private String ontologyName;

        /** 该行关联的属性 */
        private PropertyRef property;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class LinkMapping {

        private String ontologyLinkApiName;

        private String ontologyLinkName;

        private String ontologyLinkParamExpression;

        private Status targetStatus;

        private List<VisibilityWindow> visibilityWindows;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class BasicFunction {

        /** 查询对象显示名列表，与库里的对象标识同序 */
        private List<String> ontologyNames;

        private BasicFunctionModeEnum mode;

        private AggFuncEnum aggFunc;

        private String targetField;

        private List<String> selectFields;

        private Integer pageNum;

        private Integer pageSize;

        private FilterGroupParam filters;

        private WriteBack writeBack;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class WriteBack {

        private String targetOntologyName;

        private String targetStorageGroup;

        private List<FieldBinding> bindings;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class FieldBinding {

        private String sourceField;

        /** 回写目标属性 apiName（同一对象内唯一，对象由 writeBack 目标给出） */
        private String targetPropertyName;
    }
}
