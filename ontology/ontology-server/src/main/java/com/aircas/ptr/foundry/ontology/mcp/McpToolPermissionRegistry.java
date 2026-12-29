package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.ontology.service.AuthorizationService;

import java.util.Map;
import java.util.Set;

/** MCP 工具权限映射，按「工具类名#方法名」声明所需空间资源类型与读写操作。 */
final class McpToolPermissionRegistry {

    /** 公用数据源工具只要求已认证用户，资源范围由工具按 space_id IS NULL 校验。 */
    private static final Set<String> USER_ONLY = Set.of(
            "DatasourceMcpTools#searchPublicDatasources",
            "DatasourceMcpTools#pageDatasources",
            "DatasourceMcpTools#getDatasourceDetail",
            "DatasourceMcpTools#createDatasource",
            "DatasourceMcpTools#updateDatasource",
            "DatasourceMcpTools#deleteDatasource",
            "DatasourceMcpTools#testDatasourceConnection");

    private static final Set<String> USER_ONLY_WRITE = Set.of(
            "DatasourceMcpTools#createDatasource",
            "DatasourceMcpTools#updateDatasource",
            "DatasourceMcpTools#deleteDatasource");

    record Requirement(AuthorizationService.ResourceType type, AuthorizationService.Operation operation) {
    }

    private static final Requirement OBJECT_READ = req(AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.READ);
    private static final Requirement OBJECT_WRITE = req(AuthorizationService.ResourceType.OBJECT, AuthorizationService.Operation.WRITE);
    private static final Requirement RELATION_READ = req(AuthorizationService.ResourceType.RELATION, AuthorizationService.Operation.READ);
    private static final Requirement RELATION_WRITE = req(AuthorizationService.ResourceType.RELATION, AuthorizationService.Operation.WRITE);
    private static final Requirement FUNCTION_READ = req(AuthorizationService.ResourceType.FUNCTION, AuthorizationService.Operation.READ);
    private static final Requirement FUNCTION_WRITE = req(AuthorizationService.ResourceType.FUNCTION, AuthorizationService.Operation.WRITE);
    private static final Requirement ACTION_READ = req(AuthorizationService.ResourceType.ACTION, AuthorizationService.Operation.READ);
    private static final Requirement ACTION_WRITE = req(AuthorizationService.ResourceType.ACTION, AuthorizationService.Operation.WRITE);
    private static final Requirement SCHEDULE_READ = req(AuthorizationService.ResourceType.SCHEDULE, AuthorizationService.Operation.READ);
    private static final Requirement SCHEDULE_WRITE = req(AuthorizationService.ResourceType.SCHEDULE, AuthorizationService.Operation.WRITE);
    private static final Requirement SPACE_READ = req(AuthorizationService.ResourceType.SPACE, AuthorizationService.Operation.READ);
    private static final Requirement SPACE_WRITE = req(AuthorizationService.ResourceType.SPACE, AuthorizationService.Operation.WRITE);

    private static final Map<String, Requirement> REQUIREMENTS = Map.ofEntries(
            Map.entry("ActionCategoryMcpTools#createActionCategory", ACTION_WRITE),
            Map.entry("ActionCategoryMcpTools#updateActionCategory", ACTION_WRITE),
            Map.entry("ActionCategoryMcpTools#deleteActionCategory", ACTION_WRITE),
            Map.entry("ActionCategoryMcpTools#getActionCategoryTree", ACTION_READ),
            Map.entry("ActionSchedulingMcpTools#createScheduling", SCHEDULE_WRITE),
            Map.entry("ActionSchedulingMcpTools#updateScheduling", SCHEDULE_WRITE),
            Map.entry("ActionSchedulingMcpTools#listScheduling", SCHEDULE_READ),
            Map.entry("ActionSchedulingMcpTools#getSchedulingDetailById", SCHEDULE_READ),
            Map.entry("ActionSchedulingMcpTools#deleteScheduling", SCHEDULE_WRITE),
            Map.entry("ActionSchedulingMcpTools#getSchedulingResult", SCHEDULE_READ),
            Map.entry("ActionSchedulingMcpTools#startScheduling", SCHEDULE_WRITE),
            Map.entry("ActionSchedulingMcpTools#stopScheduling", SCHEDULE_WRITE),
            Map.entry("AgentOntologyBuildMcpTools#persistOntologyBuild", OBJECT_WRITE),
            Map.entry("ContainerRuntimeMcpTools#listContainerRuntimes", FUNCTION_READ),
            Map.entry("ContainerRuntimeMcpTools#startContainer", FUNCTION_WRITE),
            Map.entry("ContainerRuntimeMcpTools#stopContainer", FUNCTION_WRITE),
            Map.entry("ContainerRuntimeMcpTools#restartContainer", FUNCTION_WRITE),
            Map.entry("ContainerRuntimeMcpTools#refreshContainer", FUNCTION_WRITE),
            Map.entry("ContainerRuntimeMcpTools#cleanupContainerFiles", FUNCTION_WRITE),
            Map.entry("DatasourceMcpTools#searchDatasources", OBJECT_READ),
            Map.entry("DatasourceMcpTools#scanTableComments", OBJECT_READ),
            Map.entry("DatasourceMcpTools#scanTableColumns", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listSchemasBySpace", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listTablesBySpace", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listTablesColumnsBySpace", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listSchemasByDatasource", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listTablesByDatasource", OBJECT_READ),
            Map.entry("DatasourceMcpTools#listTablesColumnsByDatasource", OBJECT_READ),
            Map.entry("DatasourceMcpTools#getDataLakeTableColumns", OBJECT_READ),
            Map.entry("DatasourceMcpTools#pageDataLakeTables", OBJECT_READ),
            Map.entry("DatasourceMcpTools#dropDataLakeTable", OBJECT_WRITE),
            Map.entry("DatasourceMcpTools#dropDataLakeColumns", OBJECT_WRITE),
            Map.entry("DatasourceMcpTools#buildObjectFromDatasource", OBJECT_WRITE),
            Map.entry("OntologyActionMcpTools#queryActions", ACTION_READ),
            Map.entry("OntologyActionMcpTools#listActionCategories", ACTION_READ),
            Map.entry("OntologyActionMcpTools#createAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#updateAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#publishAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#unpublishAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#deleteActionByApi", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#pageGetActionByOntologyId", ACTION_READ),
            Map.entry("OntologyActionMcpTools#getActionByApi", ACTION_READ),
            Map.entry("OntologyActionMcpTools#executeAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#testAction", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#executeTree", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#testTree", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#executeTreeBatch", ACTION_WRITE),
            Map.entry("OntologyActionMcpTools#getTreeDefs", ACTION_READ),
            Map.entry("OntologyCategoryMcpTools#listCategoriesBySpace", OBJECT_READ),
            Map.entry("OntologyCategoryMcpTools#listCategoriesFlat", OBJECT_READ),
            Map.entry("OntologyCategoryMcpTools#getCategoryTree", OBJECT_READ),
            Map.entry("OntologyCategoryMcpTools#createCategory", OBJECT_WRITE),
            Map.entry("OntologyCategoryMcpTools#updateCategory", OBJECT_WRITE),
            Map.entry("OntologyCategoryMcpTools#deleteCategory", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#listEntities", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#getEntityPropertyRowDetail", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#getEntitiesByIds", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#searchEntities", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#getEntityDetail", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#getEntityPropertyRowDetailPage", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#getEntityLinksByPrimaryKey", RELATION_READ),
            Map.entry("OntologyEntityMcpTools#getAllLinksByEntityIds", RELATION_READ),
            Map.entry("OntologyEntityMcpTools#getEntityLinksBetween", RELATION_READ),
            Map.entry("OntologyEntityMcpTools#executeEntityAction", ACTION_WRITE),
            Map.entry("OntologyEntityMcpTools#createEntities", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#insertEntityProperty", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#updateEntityProperty", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#deleteEntityProperty", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#createEntityNodes", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#completeEntityNode", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#deleteEntityNodeAndRelations", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#updateEntityRelation", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#generateEntities", OBJECT_WRITE),
            Map.entry("OntologyEntityMcpTools#genericQueryEntityProperties", OBJECT_READ),
            Map.entry("OntologyEntityMcpTools#queryInstancePropertyData", OBJECT_READ),
            Map.entry("OntologyFunctionMcpTools#executeFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#pageGetFunctions", FUNCTION_READ),
            Map.entry("OntologyFunctionMcpTools#createFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#updateFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#getFunctionDetail", FUNCTION_READ),
            Map.entry("OntologyFunctionMcpTools#getFunctionVersions", FUNCTION_READ),
            Map.entry("OntologyFunctionMcpTools#deleteFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#publishFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#unpublishFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#parseFunctionParams", FUNCTION_READ),
            Map.entry("OntologyFunctionMcpTools#getFunctionExecuteResult", FUNCTION_READ),
            Map.entry("OntologyFunctionMcpTools#testFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#validateCompositeFunction", FUNCTION_WRITE),
            Map.entry("OntologyFunctionMcpTools#compileCompositeFunction", FUNCTION_READ),
            Map.entry("OntologyGroupMcpTools#listGroupsBySpace", OBJECT_READ),
            Map.entry("OntologyInstanceUrlMcpTools#saveInstanceUrl", OBJECT_WRITE),
            Map.entry("OntologyInstanceUrlMcpTools#listInstanceUrls", OBJECT_READ),
            Map.entry("OntologyLinkCategoryMcpTools#createLinkCategory", RELATION_WRITE),
            Map.entry("OntologyLinkCategoryMcpTools#updateLinkCategory", RELATION_WRITE),
            Map.entry("OntologyLinkCategoryMcpTools#deleteLinkCategory", RELATION_WRITE),
            Map.entry("OntologyLinkCategoryMcpTools#getLinkCategoryTree", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#queryLinks", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#listLinkCategories", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#createLink", RELATION_WRITE),
            Map.entry("OntologyLinkMcpTools#updateLink", RELATION_WRITE),
            Map.entry("OntologyLinkMcpTools#getLinkByUniqueIdentifier", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#getLinkObjectsByUniqueIdentifier", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#pageGetLinkObjects", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#deleteLink", RELATION_WRITE),
            Map.entry("OntologyLinkMcpTools#getLinkedOntology", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#getLinksByOntology", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#getLinksByGroupId", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#getLinksByCategoryId", RELATION_READ),
            Map.entry("OntologyLinkMcpTools#getLinkGraph", RELATION_READ),
            Map.entry("OntologyMetaMcpTools#searchOntologyMeta", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#getOntologyMetaDetail", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#listOntologyMetaBySpace", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#queryOntologyMetaBySpace", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#createOntology", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#importOntologiesFromJson", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#importOntologiesToSpaceFromJson", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#exportOntology", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#buildObjectWithProperties", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#deleteOntology", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#batchDeleteOntologies", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#updateOntology", OBJECT_WRITE),
            Map.entry("OntologyMetaMcpTools#getOntologyMetaById", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#getOntologyStatistic", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#listOntologyMetaByCategory", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#listOntologyMetaByGroup", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#getOntologyTreeByGroup", OBJECT_READ),
            Map.entry("OntologyMetaMcpTools#getOntologyInheritanceTree", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#queryProperties", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#listPropertyCategories", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#createProperty", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#batchCreateProperties", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#updateProperty", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#batchUpdateProperties", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#deleteProperty", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#getPropertyInfoByOntologyId", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#getPropertyDetailByOntologyId", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#getPropertyDetailById", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#getPropertiesDetailById", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#updatePropertyVisibility", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#getPropertyVisibility", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#autoBindDatasource", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#notifyBuildPipeline", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#getStorageGroup", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#createPropertyCategory", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#updatePropertyCategory", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#deletePropertyCategory", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#getPropertyCategoryTree", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#createMetadataSchema", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#updateMetadataSchema", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#deleteMetadataSchema", OBJECT_WRITE),
            Map.entry("OntologyPropertyMcpTools#getMetadataSchema", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#getMetadataSchemaTree", OBJECT_READ),
            Map.entry("OntologyPropertyMcpTools#getPropertiesByCategory", OBJECT_READ),
            Map.entry("OntologySpaceMcpTools#exportOntologySpace", SPACE_WRITE),
            Map.entry("OntologySpaceMcpTools#importOntologySpaceToTarget", SPACE_WRITE),
            Map.entry("OntologySpaceMcpTools#saveSpaceCanvas", SPACE_WRITE),
            Map.entry("OntologySpaceMcpTools#getSpaceCanvasContent", SPACE_READ),
            Map.entry("OntologySpaceMcpTools#createSubspace", SPACE_WRITE),
            Map.entry("OntologySpaceMcpTools#updateOntologySpace", SPACE_WRITE),
            Map.entry("OntologySpaceMcpTools#getOntologySpaceStatistic", SPACE_READ),
            Map.entry("OntologySpaceMcpTools#deleteOntologySpace", SPACE_WRITE)
    );

    private McpToolPermissionRegistry() {
    }

    static Requirement find(String className, String methodName) {
        return REQUIREMENTS.get(className + "#" + methodName);
    }

    static boolean isUserOnly(String className, String methodName) {
        return USER_ONLY.contains(className + "#" + methodName);
    }

    static boolean isUserOnlyWrite(String className, String methodName) {
        return USER_ONLY_WRITE.contains(className + "#" + methodName);
    }

    private static Requirement req(AuthorizationService.ResourceType type, AuthorizationService.Operation operation) {
        return new Requirement(type, operation);
    }
}
