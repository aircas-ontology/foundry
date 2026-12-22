package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.ontology.controller.validator.RequireSpacePermission;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.controller.validator.OntologyIdVerify;
import com.aircas.ptr.foundry.ontology.model.param.*;
import com.aircas.ptr.foundry.ontology.model.vo.*;
import com.aircas.ptr.foundry.ontology.service.EntityService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import java.util.List;

@Tag(name = "实体管理")
@RestController
@Validated
@RequestMapping("/entity")
public class OntologyEntityController {

    @Resource
    private EntityService entityService;


    @Operation(summary = "根据多个对象下多个实体id查询实体主属性信息")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/query")
    public RestResult<List<EntityIdsQueryVO>> getByEntityIds(@RequestBody @Valid List<EntityIdsQueryParam> params) {
        return RestResult.ofData(entityService.getByEntityIds(params));
    }


    @Operation(summary = "实体分页查询（只返回实体主属性信息列表，可按名称键关键字模糊搜索）")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @GetMapping("/list")
    public RestResult<Page<EntityInfoVO>> getEntities(
            @RequestParam(required = true, name = "ontologyUniqueIdentifier") @Parameter(description = "对象id") @OntologyIdVerify String ontologyUniqueIdentifier,
            @RequestParam(required = false) @Parameter(description = "关键字，按名称键模糊匹配；对象无名称键时回退主键列") String keyword,
            @RequestParam(required = false, defaultValue = "1") Integer pageNum,
            @RequestParam(required = false, defaultValue = "10") Integer pageSize) {
        return RestResult.ofData(entityService.getEntities(ontologyUniqueIdentifier, "", "", keyword, pageNum, pageSize, false));
    }


    @Operation(summary = "实体搜索（只返回实体主属性信息列表）")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/search")
    public RestResult<Page<EntityInfoVO>> searchEntities(@RequestBody @Valid EntitySearchParam param) {
        return RestResult.ofData(entityService.getEntities(
                param.getOntologyUniqueIdentifier(),
                param.getPropertyName(),
                param.getPropertyValue(),
                param.getPageNum(),
                param.getPageSize(),
                true));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/detail")
    @Operation(summary = "根据实体id查询所有属性（按列返回，动态属性默认id倒序展示前10条）")
    public RestResult<List<EntityPropertyDetailVO>> getEntityDetail(@RequestBody @Valid EntityQueryParam param) {
        return RestResult.ofData(entityService.getEntityDetail(param.getOntologyUniqueIdentifier(), param.getEntityPrimaryKey()));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/row_detail")
    @Operation(summary = "根据实体id查询所有属性（按行返回，每类动态属性默认展示前100条）")
    public RestResult<EntityPropertyRowDetailVO> getEntityPropertyRowDetail(@RequestBody @Valid EntityPropertyRowQueryParam param) {
        return RestResult.ofData(entityService.getEntityPropertyRowDetail(param));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/row_detail/page")
    @Operation(summary = "根据实体id和存储分组分页查询属性行（只查指定分组，返回该组当前页与总行数）")
    public RestResult<Page<EntityPropertyRowDetailVO.PropertyGroupData>> getEntityPropertyRowDetailPage(@RequestBody @Valid EntityPropertyRowPageQueryParam param) {
        return RestResult.ofData(entityService.getEntityPropertyRowDetailPage(param));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/storage_group/query")
    @Operation(summary = "按存储分组查询实例数据（支持属性过滤条件与按实体id过滤，按指定属性排序取前limit条，每行带所属实体在主存储分组的展示名）")
    public RestResult<List<EntityStorageGroupDataVO>> queryByStorageGroup(@RequestBody @Valid List<EntityStorageGroupQueryParam> params) {
        return RestResult.ofData(entityService.queryByStorageGroup(params));
    }

    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @PostMapping("/link")
    @Operation(summary = "查询单对象单个实体所有关联关系")
    public RestResult<List<EntityLinkPropertyVO>> getEntityLinksByPrimaryKey(@RequestBody @Valid EntityQueryParam param) {
        return RestResult.ofData(entityService.getEntityLinksByPrimaryKey(param.getOntologyUniqueIdentifier(), param.getEntityPrimaryKey()));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @PostMapping("/all_link")
    @Operation(summary = "查询多对象下多个实体所有关联关系")
    public RestResult<List<EntityLinksVO>> getAllLinksByEntityIds(@RequestBody @Valid List<EntityIdsQueryParam> params) {
        return RestResult.ofData(entityService.getAllLinksByEntityIds(params));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.RELATION, operation = AuthorizationService.Operation.READ)
    @PostMapping("/link_between")
    @Operation(summary = "查询两个实体之间的关联关系（含正向与反向）")
    public RestResult<List<EntityLinkPropertyVO>> getEntityLinksBetween(@RequestBody @Valid EntityLinkBetweenParam param) {
        return RestResult.ofData(entityService.getEntityLinksBetween(
                param.getOntologyUniqueIdentifierFrom(), param.getEntityPrimaryKeyFrom(),
                param.getOntologyUniqueIdentifierTo(), param.getEntityPrimaryKeyTo()));
    }


    @RequireSpacePermission(value = AuthorizationService.ResourceType.ACTION, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/action/execute")
    @Operation(summary = "执行实体的行为")
    public RestResult<String> executeAction(@RequestBody @Valid EntityActionExecuteParam param) throws Exception {
        return RestResult.ofData(entityService.executeAction(param));
    }


    @Operation(summary = "批量新增实体，返回实体主键列表")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/create")
    public RestResult<List<Object>> createEntities(@RequestBody @Valid EntityCreateParam param) {
        List<Object> ids = entityService.createEntities(param);
        return RestResult.ofData(ids);
    }


    @Operation(summary = "批量插入实体属性")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/insert_property")
    public RestResult insertEntityProperty(@RequestBody @Valid EntityPropertyInsertParam param) {
        entityService.insertEntityProperty(param);
        return RestResult.success();
    }


    @Operation(summary = "更新实体属性")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("/update_property")
    public RestResult updateEntityProperty(@RequestBody @Valid EntityPropertyUpdateParam param) {
        entityService.updateEntityProperty(param);
        return RestResult.success();
    }


    @Operation(summary = "删除实体或已有属性")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/delete")
    public RestResult deleteEntityProperty(@RequestBody @Valid EntityPropertyDeleteParam param) {
        entityService.deleteEntityProperty(param);
        return RestResult.success();
    }

    @Operation(summary = "创建对象下所有实体节点")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/node")
    public RestResult createEntityNodes(@RequestBody @Valid OntologyIdentifierParam param) {
        entityService.createEntityNodes(param.getOntologyIdentifier());
        return RestResult.success();
    }

    @Operation(summary = "补全单个实体节点")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/complete_node_and_relations")
    public RestResult completeEntityNode(@RequestBody @Valid EntityNodeAndRelationsCompleteParam param) {
        entityService.completeEntityNode(param.getOntologyUniqueIdentifier(), param.getEntityPropertyMap());
        return RestResult.success();
    }

    @Operation(summary = "删除单个实体节点和关系")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/delete_node_and_relations")
    public RestResult deleteEntityNodeAndRelations(@RequestBody @Valid EntityNodeAndRelationsDeleteParam param) {
        entityService.deleteEntityNodeAndRelations(param.getOntologyUniqueIdentifier(), param.getEntityPrimaryKey());
        return RestResult.success();
    }

    @Operation(summary = "更新实体关系")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PutMapping("/update_relation")
    public RestResult updateEntityRelation(@RequestBody @Valid EntityRelationUpdateParam param) {
        entityService.updateEntityRelation(param);
        return RestResult.success();
    }


    @Operation(summary = "删除实体关系（按关系id与两端实体主键删除单条边，边不存在时幂等返回）")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @DeleteMapping("/delete_relation")
    public RestResult deleteEntityRelation(@RequestBody @Valid EntityRelationDeleteParam param) {
        entityService.deleteEntityRelation(param.getLinkUniqIdentifier(),
                param.getEntityPrimaryKeyFrom(), param.getEntityPrimaryKeyTo());
        return RestResult.success();
    }


    @Operation(summary = "初始化生成实体数据")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.WRITE)
    @PostMapping("/generate")
    public RestResult generateEntities(@RequestBody @Valid EntityGenerateParam param) {
        entityService.generateEntities(param);
        return RestResult.success();
    }

    @Operation(summary = "实体属性通用查询")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/generic_query")
    public RestResult<Page<List<EntityPropertyGenericQueryVO>>> genericQuery(@RequestBody @Valid EntityPropertyGenericQueryParam param) {
        var res = entityService.genericQuery(param);
        return RestResult.ofData(res);
    }

    @Operation(summary = "实例数据属性查询（支持可选过滤条件，条件自动类型校验）")
    @RequireSpacePermission(value = AuthorizationService.ResourceType.OBJECT, operation = AuthorizationService.Operation.READ)
    @PostMapping("/instance_data/query")
    public RestResult<Page<List<EntityPropertyGenericQueryVO>>> queryInstancePropertyData(
            @RequestBody @Valid EntityInstanceDataQueryParam param) {
        var res = entityService.queryInstancePropertyData(param);
        return RestResult.ofData(res);
    }


}
