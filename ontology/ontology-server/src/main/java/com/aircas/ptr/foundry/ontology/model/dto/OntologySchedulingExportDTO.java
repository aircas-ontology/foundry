package com.aircas.ptr.foundry.ontology.model.dto;

import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingPeriodTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSchedulingTypeEnum;
import com.aircas.ptr.foundry.ontology.model.param.RuleJudgeGroupParam;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 空间导出文件里的行为调度（定时调度 TASK / 规则调度 RULE）。
 * <p>
 * 引用一律用名称表达：对象用显示名，属性用「对象 apiName.属性 apiName」，行为用行为 api；
 * 规则条件里的对象/属性、entityJson 里的对象/属性标识都按同样口径替换，导入时按新空间重解析。
 * 调度启停状态、xxl-job 任务 id 不导出，导入后一律默认停用。
 */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Data
@Accessors(chain = true)
public class OntologySchedulingExportDTO {

    private ActionSchedulingTypeEnum type;

    private String name;

    private String description;

    private String actionApi;

    /** 调度展示的监控对象显示名；导入时解析为新空间对象 id，解析不到退回行为挂载的单个对象 */
    private String ontologyName;

    /** 定时调度参数；type=TASK 时非空 */
    private Task task;

    /** 规则调度参数；type=RULE 时非空 */
    private Rule rule;

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class Task {

        private String taskCronExpression;

        private ActionSchedulingPeriodTypeEnum periodType;

        /** 实体执行参数 JSON；对象/属性标识已换为名称/属性路径，空间 id 不导出由导入侧重填 */
        private String entityJson;
    }

    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @Data
    @Accessors(chain = true)
    public static class Rule {

        /** 规则数组：对象用显示名、属性用 apiName 表达（propertyId 置空，导入按对象+apiName 解析新属性 id） */
        private List<RuleJudgeGroupParam> judgeRules;

        private String flowDocument;
    }
}
