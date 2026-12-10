package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.util.IdGenerator;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.constant.FunctionConstant;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.common.VisibilityWindow;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyActionExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyCreateDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyFunctionDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceCreateDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceDTO;
import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionStatusEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ActionSubjectTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyExportTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.OntologySourceEnum;
import com.aircas.ptr.foundry.ontology.model.enums.SpaceTypeEnum;
import com.aircas.ptr.foundry.ontology.model.enums.Status;
import com.aircas.ptr.foundry.ontology.model.param.ActionBasicFunctionConfig;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceCanvasCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.CategoryNode;
import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.ActionCategoryCreateParam;
import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceUpdateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyCategory;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.FunctionParamPO;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.po.OntologyActionLink;
import com.aircas.ptr.foundry.ontology.model.po.OntologyActionMappingIn;
import com.aircas.ptr.foundry.ontology.model.po.OntologyCategory;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkCategory;
import com.aircas.ptr.foundry.ontology.model.po.ActionCategory;
import com.aircas.ptr.foundry.ontology.model.po.PropertyCategory;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.view.OntologyStatisticsCountView;
import com.aircas.ptr.foundry.ontology.model.view.SpaceStatisticsCountView;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceCanvasCreateVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceStatisticVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceVO;
import com.aircas.ptr.foundry.ontology.model.vo.OntologyTopicStatisticVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.*;
import com.aircas.ptr.foundry.ontology.service.OntologyCategoryService;
import com.aircas.ptr.foundry.ontology.service.ActionCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
import com.aircas.ptr.foundry.ontology.service.OntologyLinkCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologyPropertyService;
import com.aircas.ptr.foundry.ontology.service.PropertyCategoryService;
import com.aircas.ptr.foundry.ontology.service.OntologySpaceService;
import com.aircas.ptr.foundry.ontology.service.TableMetadataService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.google.common.collect.Lists;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.model.dto.EntityNodeExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyInstancesExportDTO;
import com.aircas.ptr.foundry.ontology.model.dto.OntologyLinkDTO;
import com.aircas.ptr.foundry.ontology.model.enums.QueryOpEnum;
import com.aircas.ptr.foundry.ontology.model.param.OntologySubspaceCreateParam;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.SubspacePropertyFilter;
import com.aircas.ptr.foundry.ontology.model.vo.OntologySubspaceCreateVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.SubspacePropertyFilterMapper;
import com.aircas.ptr.foundry.ontology.service.EntityService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;


@Service
@RequiredArgsConstructor
@Slf4j
public class OntologySpaceServiceImpl extends ServiceImpl<OntologySpaceMapper, OntologySpace> implements OntologySpaceService {

    // 管理员可查看全部主题，不按创建人过滤
    private static final Set<String> TOPIC_ADMIN_USERNAMES = Set.of("admin", "admin1");

    private static final String CONFLICT_TYPE_ONTOLOGY = "ONTOLOGY";
    private static final String CONFLICT_TYPE_PROPERTY = "PROPERTY";
    private static final String CONFLICT_TYPE_LINK = "LINK";
    private static final String REASON_FIELD_CONFLICT = "FIELD_CONFLICT";
    private static final String REASON_DELETED_BY_OTHERS = "DELETED_BY_OTHERS";
    private static final String REASON_DELETE_CONFLICT = "DELETE_CONFLICT";
    private static final String REASON_NAME_CONFLICT = "NAME_CONFLICT";
    private static final String REASON_API_NAME_IMMUTABLE = "API_NAME_IMMUTABLE";
    private static final String REASON_ENDPOINT_IMMUTABLE = "ENDPOINT_IMMUTABLE";
    private static final String REASON_INVALID_BASE = "INVALID_BASE";
    private static final String REASON_PROPERTY_DELETE_FORBIDDEN = "PROPERTY_DELETE_FORBIDDEN";
    private static final String REASON_PARENT_DELETED = "PARENT_DELETED";

    private final OntologyMetaMapper metaMapper;

    private final OntologyActionMapper actionMapper;

    private final OntologyPropertyMapper propertyMapper;

    private final OntologyLinkGroupMapper linkMapper;

    private final FunctionMapper functionMapper;

    private final FunctionParamMapper functionParamMapper;

    private final OntologyActionMappingInMapper actionMappingInMapper;

    private final OntologyActionLinkMapper actionLinkMapper;

    private final ActionHandleRuleMapper ruleMapper;

    private final ActionHandleTaskMapper taskMapper;

    private final OntologySpaceMapper spaceMapper;

    private final OntologyCategoryMapper categoryMapper;

    private final OntologyCategoryService categoryService;

    private final TableMetadataService tableMetadataService;

    private final OntologyMetaServiceImpl ontologyMetaService;

    private final OntologyPropertyService ontologyPropertyService;

    private final OntologyLinkGroupService ontologyLinkGroupService;

    private final OntologyLinkCategoryMapper ontologyLinkCategoryMapper;

    private final PropertyCategoryService propertyCategoryService;

    private final OntologyLinkCategoryService ontologyLinkCategoryService;

    private final ActionCategoryService actionCategoryService;

    private final EntityService entityService;

    private final SubspacePropertyFilterMapper subspacePropertyFilterMapper;

    // 导入的是历史导出文件，字段会随版本增删，未知字段一律忽略
    private final ObjectMapper jsonMapper = new ObjectMapper()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

    @Lazy
    @Resource
    private OntologySpaceServiceImpl proxy;


    @Transactional(transactionManager = "chainedTransactionManager")
    @Override
    public Integer createSpace(OntologySpaceCreateParam param) {
        return doCreateSpace(param, SpaceTypeEnum.SPACE.getValue());
    }

    /**
     * 创建空间/子空间公共流程：根据 type 写入类型（0=空间，1=主题/子空间），并记录创建用户名。
     */
    private Integer doCreateSpace(OntologySpaceCreateParam param, Integer type) {
        //check param
        var space = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
                .eq(OntologySpace::getDisplayName, param.getDisplayName())
                .or().eq(OntologySpace::getApiName, param.getApiName()));
        PreconditionUtils.checkArgument(space == null, "空间显示名称或api名称已存在", HttpStatus.BAD_REQUEST);
        //create space
        var userContext = UserContextHolder.get();
        var ontologySpace = OntologySpace.builder()
                .description(param.getDescription())
                .icon(param.getIconUrl())
                .displayName(param.getDisplayName())
                .apiName(param.getApiName())
                .username(userContext == null ? null : userContext.getUsername())
                .type(type)
                .build();
        spaceMapper.insert(ontologySpace);
        //create new schema &  table_filed_mapping table
        tableMetadataService.initSpaceSchema(param.getApiName());
        // 默认创建对象（本地对象）分类树根节点
        createDefaultOntologyCategoryRoot(ontologySpace.getId());
        // 默认创建关系分类树根节点
        createDefaultLinkCategoryRoot(ontologySpace.getId());
        // 默认创建行为分类树根节点：行为分类是创建行为的必填项，没有根节点则本空间无法创建任何行为
        createDefaultActionCategoryRoot(ontologySpace.getId());
        return ontologySpace.getId();
    }

    @Transactional(transactionManager = "chainedTransactionManager", rollbackFor = Exception.class)
    @Override
    public OntologySpaceCanvasCreateVO createSpaceWithCanvasContent(OntologySpaceCanvasCreateParam param) {
        Integer spaceId = param.getSpaceId();
        PreconditionUtils.checkNotNull(spaceId, "spaceId is empty", HttpStatus.BAD_REQUEST);
        // 锁空间行，让同一空间的画布保存串行执行，避免两个请求同时基于旧快照互相覆盖
        var space = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
                .eq(OntologySpace::getId, spaceId)
                .last("FOR UPDATE"));
        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);

        // ===== 数据库现状 =====
        var dbMetas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyMeta::getId));
        Map<String, OntologyMeta> dbMetaByUid = dbMetas.stream()
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v, (a, b) -> a));
        List<OntologyProperty> dbProperties = dbMetas.isEmpty() ? Lists.newArrayList()
                : propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                .in(OntologyProperty::getOntologyUniqueIdentifier, dbMetaByUid.keySet())
                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyProperty::getId));
        Map<String, OntologyProperty> dbPropertyByUid = dbProperties.stream()
                .collect(Collectors.toMap(OntologyProperty::getUniqueIdentifier, v -> v, (a, b) -> a));
        var dbLinks = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyLinkGroup::getId));
        Map<String, OntologyLinkGroup> dbLinkByUid = dbLinks.stream()
                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, v -> v, (a, b) -> a));

        var structuralConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
        var fieldConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
        var base = param.getBase();
        boolean createOnly = base == null;
        // base 模式下 current 列表是"完整画布"，缺字段会被误判成全删，直接当结构错误拒绝
        if (!createOnly && (param.getOntologies() == null || param.getLinks() == null)) {
            addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, null, null, null,
                    REASON_INVALID_BASE, "带 base 保存时必须同时传完整的 ontologies 和 links 列表");
        }

        // ===== base / current 结构校验 =====
        Map<String, OntologySpaceCanvasCreateParam.CanvasOntology> baseOntologyByUid = new LinkedHashMap<>();
        Map<String, CanvasPropertyRef> basePropertyByUid = new LinkedHashMap<>();
        Map<String, OntologySpaceCanvasCreateParam.CanvasLink> baseLinkByUid = new LinkedHashMap<>();
        if (base != null) {
            for (var baseOntology : safeList(base.getOntologies())) {
                String uid = baseOntology.getUniqueIdentifier();
                if (StringUtils.isBlank(uid)) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null,
                            baseOntology.getApiName(), baseOntology.getDisplayName(), null,
                            REASON_INVALID_BASE, "base 中的对象缺少 uniqueIdentifier");
                    continue;
                }
                if (baseOntologyByUid.put(uid, baseOntology) != null) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
                            baseOntology.getApiName(), baseOntology.getDisplayName(), null,
                            REASON_INVALID_BASE, "base 中对象 uniqueIdentifier 重复：" + uid);
                }
                for (var baseProperty : safeList(baseOntology.getProperties())) {
                    String propertyUid = baseProperty.getUniqueIdentifier();
                    if (StringUtils.isBlank(propertyUid)) {
                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
                                baseProperty.getApiName(), baseProperty.getDisplayName(), uid,
                                REASON_INVALID_BASE, "base 中的属性缺少 uniqueIdentifier");
                        continue;
                    }
                    if (basePropertyByUid.put(propertyUid, new CanvasPropertyRef(uid, baseProperty)) != null) {
                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                                baseProperty.getApiName(), baseProperty.getDisplayName(), uid,
                                REASON_INVALID_BASE, "base 中属性 uniqueIdentifier 重复：" + propertyUid);
                    }
                }
            }
            for (var baseLink : safeList(base.getLinks())) {
                String uid = baseLink.getUniqueIdentifier();
                if (StringUtils.isBlank(uid)) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, null,
                            baseLink.getApiName(), baseLink.getName(), null,
                            REASON_INVALID_BASE, "base 中的关系缺少 uniqueIdentifier");
                    continue;
                }
                if (baseLinkByUid.put(uid, baseLink) != null) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
                            baseLink.getApiName(), baseLink.getName(), null,
                            REASON_INVALID_BASE, "base 中关系 uniqueIdentifier 重复：" + uid);
                }
            }
        }

        Map<String, OntologySpaceCanvasCreateParam.CanvasOntology> currentOntologyByUid = new LinkedHashMap<>();
        Map<String, CanvasPropertyRef> currentPropertyByUid = new LinkedHashMap<>();
        Map<String, OntologySpaceCanvasCreateParam.CanvasLink> currentLinkByUid = new LinkedHashMap<>();
        var ontologyCreates = new ArrayList<OntologySpaceCanvasCreateParam.CanvasOntology>();
        var propertyCreates = new ArrayList<CanvasPropertyCreate>();
        var linkCreates = new ArrayList<OntologySpaceCanvasCreateParam.CanvasLink>();

        for (var ontology : safeList(param.getOntologies())) {
            String uid = ontology.getUniqueIdentifier();
            if (StringUtils.isBlank(uid)) {
                ontologyCreates.add(ontology);
                // 空串同样是"新增"：统一成 null，后续按 ownerOntologyUid == null 判断归属
                uid = null;
            } else if (createOnly) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
                        ontology.getApiName(), ontology.getDisplayName(), null,
                        REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
            } else if (!baseOntologyByUid.containsKey(uid)) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
                        ontology.getApiName(), ontology.getDisplayName(), null,
                        REASON_INVALID_BASE, "对象不在 base 中：" + uid);
            } else if (currentOntologyByUid.put(uid, ontology) != null) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
                        ontology.getApiName(), ontology.getDisplayName(), null,
                        REASON_INVALID_BASE, "对象 uniqueIdentifier 重复：" + uid);
            }
            for (var property : safeList(ontology.getProperties())) {
                String propertyUid = property.getUniqueIdentifier();
                if (StringUtils.isBlank(propertyUid)) {
                    propertyCreates.add(new CanvasPropertyCreate(uid, ontology, property));
                    continue;
                }
                if (createOnly) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            property.getApiName(), property.getDisplayName(), uid,
                            REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
                    continue;
                }
                var baseRef = basePropertyByUid.get(propertyUid);
                if (baseRef == null) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            property.getApiName(), property.getDisplayName(), uid,
                            REASON_INVALID_BASE, "属性不在 base 中：" + propertyUid);
                    continue;
                }
                if (uid == null || !Objects.equals(baseRef.ownerOntologyUid, uid)) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            property.getApiName(), property.getDisplayName(), uid,
                            REASON_INVALID_BASE, "属性不能移动到其他对象下：" + propertyUid);
                    continue;
                }
                if (currentPropertyByUid.put(propertyUid, new CanvasPropertyRef(uid, property)) != null) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            property.getApiName(), property.getDisplayName(), uid,
                            REASON_INVALID_BASE, "属性 uniqueIdentifier 重复：" + propertyUid);
                }
            }
        }

        for (var link : safeList(param.getLinks())) {
            String uid = link.getUniqueIdentifier();
            if (StringUtils.isBlank(uid)) {
                linkCreates.add(link);
                continue;
            }
            if (createOnly) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
                        link.getApiName(), link.getName(), null,
                        REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
                continue;
            }
            if (!baseLinkByUid.containsKey(uid)) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
                        link.getApiName(), link.getName(), null,
                        REASON_INVALID_BASE, "关系不在 base 中：" + uid);
                continue;
            }
            if (currentLinkByUid.put(uid, link) != null) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
                        link.getApiName(), link.getName(), null,
                        REASON_INVALID_BASE, "关系 uniqueIdentifier 重复：" + uid);
            }
        }

        // ===== 对象 diff =====
        var ontologyUpdates = new ArrayList<CanvasOntologyUpdate>();
        Map<String, CanvasOntologyUpdate> ontologyUpdateByUid = new LinkedHashMap<>();
        var ontologyDeletes = new LinkedHashSet<String>();
        for (var current : currentOntologyByUid.values()) {
            String uid = current.getUniqueIdentifier();
            var baseOntology = baseOntologyByUid.get(uid);
            var db = dbMetaByUid.get(uid);
            if (db == null) {
                if (ontologyUserEdited(current, baseOntology)) {
                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_ONTOLOGY, uid, current.getApiName(),
                            current.getDisplayName(), null, REASON_DELETED_BY_OTHERS,
                            "该对象已被他人删除，本次修改未保存");
                }
                continue;
            }
            if (!Objects.equals(current.getApiName(), db.getApiName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, current.getApiName(),
                        current.getDisplayName(), null, REASON_API_NAME_IMMUTABLE,
                        "对象 apiName 不允许修改，请删除后重建");
                continue;
            }
            var merge = mergeOntology(baseOntology, current, db);
            if (!merge.conflicts.isEmpty()) {
                fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_ONTOLOGY, uid,
                        current.getApiName(), current.getDisplayName(), null));
            }
            if (!merge.writes.isEmpty()) {
                var update = new CanvasOntologyUpdate(uid, merge.writes);
                ontologyUpdates.add(update);
                ontologyUpdateByUid.put(uid, update);
            }
        }
        for (var entry : baseOntologyByUid.entrySet()) {
            String uid = entry.getKey();
            if (currentOntologyByUid.containsKey(uid)) {
                continue;
            }
            var db = dbMetaByUid.get(uid);
            if (db == null) {
                continue;
            }
            if (ontologyDbChanged(db, entry.getValue())) {
                addFieldConflict(fieldConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
                        db.getDisplayName(), null, REASON_DELETE_CONFLICT,
                        "该对象在加载后已被他人修改，本次删除未执行");
                continue;
            }
            ontologyDeletes.add(uid);
        }

        // ===== 属性 diff =====
        var propertyDeletes = new LinkedHashSet<String>();
        var propertyUpdates = new ArrayList<CanvasPropertyUpdate>();
        Map<String, CanvasPropertyUpdate> propertyUpdateByUid = new LinkedHashMap<>();
        Map<String, List<OntologySpaceCanvasCreateParam.CanvasProperty>> currentPropertiesByOwner = new HashMap<>();
        for (var currentOntology : currentOntologyByUid.values()) {
            currentPropertiesByOwner.put(currentOntology.getUniqueIdentifier(),
                    safeList(currentOntology.getProperties()));
        }
        for (var currentOntology : safeList(param.getOntologies())) {
            String ownerUid = currentOntology.getUniqueIdentifier();
            var baseOntology = ownerUid == null ? null : baseOntologyByUid.get(ownerUid);
            if (baseOntology == null) {
                continue;
            }
            Set<String> currentPropertyUids = safeList(currentOntology.getProperties()).stream()
                    .map(OntologySpaceCanvasCreateParam.CanvasProperty::getUniqueIdentifier)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toSet());
            for (var baseProperty : safeList(baseOntology.getProperties())) {
                String propertyUid = baseProperty.getUniqueIdentifier();
                if (StringUtils.isBlank(propertyUid) || currentPropertyUids.contains(propertyUid)) {
                    continue;
                }
                var dbProperty = dbPropertyByUid.get(propertyUid);
                if (dbProperty == null) {
                    continue;
                }
                if (propertyDbChanged(dbProperty, baseProperty)) {
                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            dbProperty.getApiName(), dbProperty.getDisplayName(), ownerUid,
                            REASON_DELETE_CONFLICT, "该属性在加载后已被他人修改，本次删除未执行");
                    continue;
                }
                // 同一保存里已有别的属性接手主键/标题键时允许删除（落库前先清旧标记再删）
                var ownerProperties = currentPropertiesByOwner.get(ownerUid);
                boolean primaryKeyLeftUncovered = isOne(dbProperty.getIsPrimaryKey())
                        && !hasFinalKey(ownerUid, ownerProperties, basePropertyByUid, true);
                boolean titleKeyLeftUncovered = isOne(dbProperty.getIsTitleKey())
                        && !hasFinalKey(ownerUid, ownerProperties, basePropertyByUid, false);
                if (primaryKeyLeftUncovered || titleKeyLeftUncovered) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            dbProperty.getApiName(), dbProperty.getDisplayName(), ownerUid,
                            REASON_PROPERTY_DELETE_FORBIDDEN, "主键和标题键属性不能删除");
                    continue;
                }
                propertyDeletes.add(propertyUid);
            }
        }

        for (var currentOntology : safeList(param.getOntologies())) {
            String ownerUid = StringUtils.isBlank(currentOntology.getUniqueIdentifier())
                    ? null : currentOntology.getUniqueIdentifier();
            boolean ownerIsNew = ownerUid == null;
            boolean ownerDeletedByOthers = !ownerIsNew && !dbMetaByUid.containsKey(ownerUid);
            for (var currentProperty : safeList(currentOntology.getProperties())) {
                String propertyUid = currentProperty.getUniqueIdentifier();
                if (StringUtils.isBlank(propertyUid)) {
                    if (ownerDeletedByOthers) {
                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
                                currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
                                REASON_PARENT_DELETED, "属性所属对象已被他人删除，本次新增未执行");
                    }
                    continue;
                }
                var baseRef = basePropertyByUid.get(propertyUid);
                if (baseRef == null) {
                    // 结构校验阶段已记录 INVALID_BASE
                    continue;
                }
                var dbProperty = dbPropertyByUid.get(propertyUid);
                if (dbProperty == null) {
                    if (propertyUserEdited(currentProperty, baseRef.property)) {
                        addFieldConflict(fieldConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                                currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
                                REASON_DELETED_BY_OTHERS, "该属性已被他人删除，本次修改未保存");
                    }
                    continue;
                }
                // 未绑定数据源的属性可以改 apiName；已绑定数据源的属性列映射按 apiName 走，不允许改
                if (!Objects.equals(currentProperty.getApiName(), dbProperty.getApiName())
                        && isDatasourceBound(dbProperty)) {
                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
                            currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
                            REASON_API_NAME_IMMUTABLE, "属性已关联数据源，apiName 不允许修改，请先解除数据源绑定");
                    continue;
                }
                var merge = mergeProperty(baseRef.property, currentProperty, dbProperty);
                if (!merge.conflicts.isEmpty()) {
                    fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_PROPERTY, propertyUid,
                            currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid));
                }
                if (!merge.writes.isEmpty()) {
                    var update = new CanvasPropertyUpdate(propertyUid, dbProperty, merge.writes);
                    propertyUpdates.add(update);
                    propertyUpdateByUid.put(propertyUid, update);
                }
            }
        }

        // ===== 最终存活集合的唯一性校验 =====
        Set<String> finalApiNames = new LinkedHashSet<>();
        Map<String, String> displayNameToFinalApiName = new LinkedHashMap<>();
        Set<String> ontologyApiNames = new HashSet<>();
        Set<String> ontologyDisplayNames = new HashSet<>();
        for (var db : dbMetas) {
            String uid = db.getUniqueIdentifier();
            if (ontologyDeletes.contains(uid)) {
                continue;
            }
            var update = ontologyUpdateByUid.get(uid);
            String displayName = update != null && update.writes.containsKey("displayName")
                    ? (String) update.writes.get("displayName") : db.getDisplayName();
            finalApiNames.add(db.getApiName());
            displayNameToFinalApiName.put(displayName, db.getApiName());
            if (!ontologyApiNames.add(db.getApiName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
                        displayName, null, REASON_NAME_CONFLICT, "对象 apiName 重复：" + db.getApiName());
            }
            if (!ontologyDisplayNames.add(displayName)) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
                        displayName, null, REASON_NAME_CONFLICT, "对象名称重复：" + displayName);
            }
        }
        for (var create : ontologyCreates) {
            finalApiNames.add(create.getApiName());
            displayNameToFinalApiName.put(create.getDisplayName(), create.getApiName());
            if (!ontologyApiNames.add(create.getApiName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, create.getApiName(),
                        create.getDisplayName(), null, REASON_NAME_CONFLICT,
                        "对象 apiName 重复：" + create.getApiName());
            }
            if (!ontologyDisplayNames.add(create.getDisplayName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, create.getApiName(),
                        create.getDisplayName(), null, REASON_NAME_CONFLICT,
                        "对象名称重复：" + create.getDisplayName());
            }
        }

        Map<OntologySpaceCanvasCreateParam.CanvasOntology, String> newOntologyKeys = new IdentityHashMap<>();
        for (int i = 0; i < ontologyCreates.size(); i++) {
            newOntologyKeys.put(ontologyCreates.get(i), "new#" + i);
        }
        Map<String, Set<String>> propertyApiNames = new HashMap<>();
        Map<String, Set<String>> propertyDisplayNames = new HashMap<>();
        for (var dbProperty : dbProperties) {
            String ownerUid = dbProperty.getOntologyUniqueIdentifier();
            if (ontologyDeletes.contains(ownerUid) || propertyDeletes.contains(dbProperty.getUniqueIdentifier())) {
                continue;
            }
            var update = propertyUpdateByUid.get(dbProperty.getUniqueIdentifier());
            String displayName = update != null && update.writes.containsKey("displayName")
                    ? (String) update.writes.get("displayName") : dbProperty.getDisplayName();
            String apiName = update != null && update.writes.containsKey("apiName")
                    ? (String) update.writes.get("apiName") : dbProperty.getApiName();
            if (!propertyApiNames.computeIfAbsent(ownerUid, k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(apiName)) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, dbProperty.getUniqueIdentifier(),
                        apiName, displayName, ownerUid, REASON_NAME_CONFLICT,
                        "属性 apiName 重复：" + apiName);
            }
            if (!propertyDisplayNames.computeIfAbsent(ownerUid, k -> new HashSet<>()).add(displayName)) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, dbProperty.getUniqueIdentifier(),
                        dbProperty.getApiName(), displayName, ownerUid, REASON_NAME_CONFLICT,
                        "属性名称重复：" + displayName);
            }
        }
        for (var create : propertyCreates) {
            String ownerKey = create.ownerOntologyUid != null
                    ? create.ownerOntologyUid : newOntologyKeys.get(create.ownerOntology);
            if (!propertyApiNames.computeIfAbsent(ownerKey, k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(create.property.getApiName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
                        create.property.getApiName(), create.property.getDisplayName(),
                        create.ownerOntologyUid, REASON_NAME_CONFLICT,
                        "属性 apiName 重复：" + create.property.getApiName());
            }
            if (!propertyDisplayNames.computeIfAbsent(ownerKey, k -> new HashSet<>())
                    .add(create.property.getDisplayName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
                        create.property.getApiName(), create.property.getDisplayName(),
                        create.ownerOntologyUid, REASON_NAME_CONFLICT,
                        "属性名称重复：" + create.property.getDisplayName());
            }
        }

        // ===== 关系 diff =====
        var linkDeletes = new LinkedHashSet<String>();
        var linkUpdates = new ArrayList<CanvasLinkUpdate>();
        var newLinkCreates = new ArrayList<CanvasLinkCreate>();
        for (var current : currentLinkByUid.values()) {
            String uid = current.getUniqueIdentifier();
            var baseLink = baseLinkByUid.get(uid);
            var dbLink = dbLinkByUid.get(uid);
            if (dbLink == null) {
                if (linkUserEdited(current, baseLink)) {
                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
                            current.getName(), null, REASON_DELETED_BY_OTHERS,
                            "该关系已被他人删除，本次修改未保存");
                }
                continue;
            }
            if (ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierFrom())
                    || ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierTo())) {
                continue;
            }
            String fromApiName = resolveFinalApiName(current.getFromOntologyApiName(),
                    finalApiNames, displayNameToFinalApiName);
            String toApiName = resolveFinalApiName(current.getToOntologyApiName(),
                    finalApiNames, displayNameToFinalApiName);
            if (fromApiName == null || toApiName == null) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
                        current.getName(), null, REASON_PARENT_DELETED, "关系端点对象不存在或已被删除");
                continue;
            }
            var dbFrom = dbMetaByUid.get(dbLink.getOntologyUniqueIdentifierFrom());
            var dbTo = dbMetaByUid.get(dbLink.getOntologyUniqueIdentifierTo());
            if (!Objects.equals(fromApiName, dbFrom == null ? null : dbFrom.getApiName())
                    || !Objects.equals(toApiName, dbTo == null ? null : dbTo.getApiName())) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
                        current.getName(), null, REASON_ENDPOINT_IMMUTABLE,
                        "关系两端对象不允许修改，请删除后重建");
                continue;
            }
            var merge = mergeLink(baseLink, current, dbLink);
            if (!merge.conflicts.isEmpty()) {
                fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_LINK, uid,
                        current.getApiName(), current.getName(), null));
            }
            if (!merge.writes.isEmpty()) {
                linkUpdates.add(new CanvasLinkUpdate(uid, merge.writes));
            }
        }
        for (var entry : baseLinkByUid.entrySet()) {
            String uid = entry.getKey();
            if (currentLinkByUid.containsKey(uid)) {
                continue;
            }
            var dbLink = dbLinkByUid.get(uid);
            if (dbLink == null) {
                continue;
            }
            if (ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierFrom())
                    || ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierTo())) {
                continue;
            }
            if (linkDbChanged(dbLink, entry.getValue())) {
                addFieldConflict(fieldConflicts, CONFLICT_TYPE_LINK, uid, dbLink.getApiName(),
                        dbLink.getName(), null, REASON_DELETE_CONFLICT,
                        "该关系在加载后已被他人修改，本次删除未执行");
                continue;
            }
            linkDeletes.add(uid);
        }
        for (var create : linkCreates) {
            String fromApiName = resolveFinalApiName(create.getFromOntologyApiName(),
                    finalApiNames, displayNameToFinalApiName);
            String toApiName = resolveFinalApiName(create.getToOntologyApiName(),
                    finalApiNames, displayNameToFinalApiName);
            if (fromApiName == null || toApiName == null) {
                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, null, create.getApiName(),
                        create.getName(), null, REASON_PARENT_DELETED, "关系端点对象不存在或已被删除");
                continue;
            }
            newLinkCreates.add(new CanvasLinkCreate(create, fromApiName, toApiName));
        }

        // ===== 结构性冲突：整单不写 =====
        var allConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
        allConflicts.addAll(structuralConflicts);
        allConflicts.addAll(fieldConflicts);
        if (!structuralConflicts.isEmpty()) {
            return OntologySpaceCanvasCreateVO.builder()
                    .spaceId(spaceId)
                    .committed(false)
                    .saved(zeroSummary())
                    .conflicts(allConflicts)
                    .canvas(getSpaceCanvasContent(spaceId))
                    .build();
        }

        // ===== 落库：先删后建，最后建关系 =====
        // deleteOntology 会级联删属性/关系，这里把它们也算进本次删除数量
        var summary = zeroSummary()
                .setDeletedPropertyCount((int) dbProperties.stream()
                        .filter(p -> ontologyDeletes.contains(p.getOntologyUniqueIdentifier())).count())
                .setDeletedLinkCount((int) dbLinks.stream()
                        .filter(l -> ontologyDeletes.contains(l.getOntologyUniqueIdentifierFrom())
                                || ontologyDeletes.contains(l.getOntologyUniqueIdentifierTo())).count());
        for (String uid : linkDeletes) {
            ontologyLinkGroupService.deleteLinkByLinkUniqueIdentifier(uid);
            summary.setDeletedLinkCount(summary.getDeletedLinkCount() + 1);
        }
        for (String uid : propertyDeletes) {
            clearPropertyKeysBeforeDelete(dbPropertyByUid.get(uid));
            ontologyPropertyService.deleteProperty(uid);
            summary.setDeletedPropertyCount(summary.getDeletedPropertyCount() + 1);
        }
        for (String uid : ontologyDeletes) {
            ontologyMetaService.deleteOntology(uid);
            summary.setDeletedOntologyCount(summary.getDeletedOntologyCount() + 1);
        }
        // 对象改名放在创建之前，避免"把 A 改名释放名称、再新建同名对象"被唯一索引拦下
        for (var update : ontologyUpdates) {
            var wrapper = new LambdaUpdateWrapper<OntologyMeta>()
                    .eq(OntologyMeta::getUniqueIdentifier, update.uid)
                    .set(OntologyMeta::getUpdateTime, new Date());
            if (update.writes.containsKey("displayName")) {
                wrapper.set(OntologyMeta::getDisplayName, update.writes.get("displayName"));
            }
            if (update.writes.containsKey("description")) {
                wrapper.set(OntologyMeta::getDescription, update.writes.get("description"));
            }
            if (update.writes.containsKey("iconUrl")) {
                wrapper.set(OntologyMeta::getIcon, update.writes.get("iconUrl"));
            }
            metaMapper.update(null, wrapper);
            summary.setUpdatedOntologyCount(summary.getUpdatedOntologyCount() + 1);
        }

        Integer defaultOntologyCategoryId = ontologyCreates.isEmpty() ? null : getOntologyCategoryRoot(spaceId);
        Map<OntologySpaceCanvasCreateParam.CanvasOntology, String> createdOntologyUid = new IdentityHashMap<>();
        Map<String, String> uidByFinalApiName = new HashMap<>();
        for (var db : dbMetas) {
            if (!ontologyDeletes.contains(db.getUniqueIdentifier())) {
                uidByFinalApiName.put(db.getApiName(), db.getUniqueIdentifier());
            }
        }
        for (var create : ontologyCreates) {
            var metaParam = new OntologyMetaCreateParam()
                    .setDisplayName(create.getDisplayName())
                    .setApiName(create.getApiName())
                    .setDescription(create.getDescription())
                    .setIconUrl(create.getIconUrl())
                    .setCategoryId(defaultOntologyCategoryId);
            metaParam.setSpaceId(spaceId);
            String uid = ontologyMetaService.createOntology(metaParam, OntologySourceEnum.CANVAS);
            createdOntologyUid.put(create, uid);
            uidByFinalApiName.put(create.getApiName(), uid);
            summary.setCreatedOntologyCount(summary.getCreatedOntologyCount() + 1);
        }

        // 先降后升：主键/标题键切换（含两个属性互换）时，先把所有要清掉的旧标记清掉，
        // 否则 updateProperty/createProperty 的"主键已存在/标题键已存在"校验会中途报错
        for (var update : propertyUpdates) {
            if (!update.needsKeyClear()) {
                continue;
            }
            var keyClearWrapper = new LambdaUpdateWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getUniqueIdentifier, update.uid)
                    .set(OntologyProperty::getUpdateTime, new Date());
            if (isOne(update.db.getIsPrimaryKey())) {
                keyClearWrapper.set(OntologyProperty::getIsPrimaryKey, 0);
            }
            if (isOne(update.db.getIsTitleKey())) {
                keyClearWrapper.set(OntologyProperty::getIsTitleKey, 0);
            }
            propertyMapper.update(null, keyClearWrapper);
        }
        for (var update : propertyUpdates) {
            applyCanvasPropertyUpdate(update);
            summary.setUpdatedPropertyCount(summary.getUpdatedPropertyCount() + 1);
        }

        Map<String, Integer> propertyCategoryRootByOwner = new HashMap<>();
        for (var create : propertyCreates) {
            String ownerUid = create.ownerOntologyUid != null
                    ? create.ownerOntologyUid : createdOntologyUid.get(create.ownerOntology);
            if (ownerUid == null) {
                continue;
            }
            Integer categoryId = propertyCategoryRootByOwner
                    .computeIfAbsent(ownerUid, this::getPropertyCategoryRoot);
            var propertyParam = buildPropertyCreateParam(ownerUid, create.property, categoryId);
            if (propertyParam.getDataType() == null) {
                propertyParam.setDataType(OntologyDataTypeEnum.String);
            }
            ontologyPropertyService.createProperty(propertyParam);
            summary.setCreatedPropertyCount(summary.getCreatedPropertyCount() + 1);
        }

        Integer defaultLinkCategoryId = newLinkCreates.isEmpty() ? null : getLinkCategoryRoot(spaceId);
        for (var create : newLinkCreates) {
            var linkApiName = StringUtils.isNotBlank(create.link.getApiName())
                    ? create.link.getApiName()
                    : ("relation_" + IdGenerator.generateUUID());
            var linkParam = new OntologyLinkCreateParam()
                    .setName(create.link.getName())
                    .setApiName(linkApiName)
                    .setDescription(create.link.getDescription())
                    .setOntologyUniqueIdentifierFrom(uidByFinalApiName.get(create.fromApiName))
                    .setOntologyUniqueIdentifierTo(uidByFinalApiName.get(create.toApiName))
                    .setType(OntologyLinkTypeEnum.OTHER)
                    .setSpaceId(spaceId)
                    .setCategoryId(defaultLinkCategoryId);
            ontologyLinkGroupService.createLink(linkParam);
            summary.setCreatedLinkCount(summary.getCreatedLinkCount() + 1);
        }
        for (var update : linkUpdates) {
            var wrapper = new LambdaUpdateWrapper<OntologyLinkGroup>()
                    .eq(OntologyLinkGroup::getUniqueIdentifier, update.uid)
                    .set(OntologyLinkGroup::getUpdateTime, new Date());
            if (update.writes.containsKey("name")) {
                wrapper.set(OntologyLinkGroup::getName, update.writes.get("name"));
            }
            if (update.writes.containsKey("apiName")) {
                wrapper.set(OntologyLinkGroup::getApiName, update.writes.get("apiName"));
            }
            if (update.writes.containsKey("description")) {
                wrapper.set(OntologyLinkGroup::getDescription, update.writes.get("description"));
            }
            linkMapper.update(null, wrapper);
            summary.setUpdatedLinkCount(summary.getUpdatedLinkCount() + 1);
        }

        return OntologySpaceCanvasCreateVO.builder()
                .spaceId(spaceId)
                .committed(true)
                .saved(summary)
                .conflicts(allConflicts)
                .canvas(getSpaceCanvasContent(spaceId))
                .build();
    }

    @Override
    public OntologySpaceCanvasCreateParam getSpaceCanvasContent(Integer spaceId) {
        var space = spaceMapper.selectById(spaceId);
        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);

        var canvas = new OntologySpaceCanvasCreateParam()
                .setSpaceId(spaceId)
                .setOntologies(Lists.newArrayList())
                .setLinks(Lists.newArrayList());

        var metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyMeta::getId));
        if (CollectionUtils.isEmpty(metas)) {
            return canvas;
        }

        var properties = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                .in(OntologyProperty::getOntologyUniqueIdentifier,
                        metas.stream().map(OntologyMeta::getUniqueIdentifier).collect(Collectors.toList()))
                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyProperty::getId));
        var propertiesByOntology = properties.stream()
                .collect(Collectors.groupingBy(OntologyProperty::getOntologyUniqueIdentifier));

        // 关系端点以对象 apiName 表达，与创建时 fromOntologyApiName/toOntologyApiName 的解析口径一致
        var apiNameByUid = metas.stream()
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));
        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
                .orderByAsc(OntologyLinkGroup::getId));

        canvas.setOntologies(metas.stream()
                .map(meta -> new OntologySpaceCanvasCreateParam.CanvasOntology()
                        .setUniqueIdentifier(meta.getUniqueIdentifier())
                        .setDisplayName(meta.getDisplayName())
                        .setApiName(meta.getApiName())
                        .setDescription(meta.getDescription())
                        .setIconUrl(meta.getIcon())
                        .setProperties(propertiesByOntology.getOrDefault(meta.getUniqueIdentifier(), Lists.newArrayList())
                                .stream().map(this::buildCanvasProperty).collect(Collectors.toList())))
                .collect(Collectors.toList()));
        //端点对象已停用/已删除的关系在画布上连不出线，不返回
        canvas.setLinks(links.stream()
                .filter(link -> apiNameByUid.containsKey(link.getOntologyUniqueIdentifierFrom())
                        && apiNameByUid.containsKey(link.getOntologyUniqueIdentifierTo()))
                .map(link -> new OntologySpaceCanvasCreateParam.CanvasLink()
                        .setUniqueIdentifier(link.getUniqueIdentifier())
                        .setName(link.getName())
                        .setApiName(link.getApiName())
                        .setDescription(link.getDescription())
                        .setFromOntologyApiName(apiNameByUid.get(link.getOntologyUniqueIdentifierFrom()))
                        .setToOntologyApiName(apiNameByUid.get(link.getOntologyUniqueIdentifierTo())))
                .collect(Collectors.toList()));
        return canvas;
    }

    private OntologySpaceCanvasCreateParam.CanvasProperty buildCanvasProperty(OntologyProperty property) {
        return new OntologySpaceCanvasCreateParam.CanvasProperty()
                .setUniqueIdentifier(property.getUniqueIdentifier())
                .setDisplayName(property.getDisplayName())
                .setApiName(property.getApiName())
                .setDataType(property.getPropertyType())
                .setStorageGroup(property.getStorageGroup())
                .setDescription(property.getDescription())
                .setIsPrimaryKey(property.getIsPrimaryKey() != null && property.getIsPrimaryKey() == 1)
                .setIsTitleKey(property.getIsTitleKey() != null && property.getIsTitleKey() == 1)
                .setDefaultValue(property.getDefaultValue());
    }

    private OntologyPropertyCreateParam buildPropertyCreateParam(String ontologyUniqueIdentifier,
                                                                 OntologySpaceCanvasCreateParam.CanvasProperty canvasProperty,
                                                                 Integer propertyCategoryId) {
        var propertyParam = new OntologyPropertyCreateParam()
                .setDisplayName(canvasProperty.getDisplayName())
                .setApiName(canvasProperty.getApiName())
                .setDataType(canvasProperty.getDataType())
                .setDescription(canvasProperty.getDescription())
                .setIsPrimaryKey(Boolean.TRUE.equals(canvasProperty.getIsPrimaryKey()))
                .setIsTitleKey(Boolean.TRUE.equals(canvasProperty.getIsTitleKey()))
                .setDefaultValue(canvasProperty.getDefaultValue())
                .setStorageGroup(canvasProperty.getStorageGroup())
                .setCategoryId(propertyCategoryId);
        propertyParam.setOntologyIdentifier(ontologyUniqueIdentifier);
        return propertyParam;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? new ArrayList<>() : list;
    }

    private static boolean isOne(Integer value) {
        return value != null && value == 1;
    }

    private static OntologySpaceCanvasCreateVO.CanvasSaveSummary zeroSummary() {
        return OntologySpaceCanvasCreateVO.CanvasSaveSummary.builder().build();
    }

    private static void addStructuralConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
                                              String type, String uid, String apiName, String displayName,
                                              String parentOntologyUid, String reason, String message) {
        addConflict(conflicts, type, uid, apiName, displayName, parentOntologyUid, reason, message);
    }

    private static void addFieldConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
                                         String type, String uid, String apiName, String displayName,
                                         String parentOntologyUid, String reason, String message) {
        addConflict(conflicts, type, uid, apiName, displayName, parentOntologyUid, reason, message);
    }

    private static void addConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
                                    String type, String uid, String apiName, String displayName,
                                    String parentOntologyUid, String reason, String message) {
        conflicts.add(OntologySpaceCanvasCreateVO.CanvasConflict.builder()
                .type(type)
                .uniqueIdentifier(uid)
                .apiName(apiName)
                .displayName(displayName)
                .parentOntologyUniqueIdentifier(parentOntologyUid)
                .reason(reason)
                .message(message)
                .build());
    }

    /**
     * 字段级三段合并：current == null 表示前端未修改；用户没改的字段一律保留数据库现值，
     * 双方都改且值不同才记冲突，冲突字段不写入。
     */
    private static void mergeField(CanvasFieldMerge merge, String fieldName,
                                   Object baseValue, Object currentValue, Object dbValue) {
        if (currentValue == null) {
            return;
        }
        boolean userChanged = !Objects.equals(currentValue, baseValue);
        boolean otherChanged = !Objects.equals(dbValue, baseValue);
        if (!userChanged) {
            return;
        }
        if (!otherChanged) {
            merge.writes.put(fieldName, currentValue);
            return;
        }
        if (Objects.equals(currentValue, dbValue)) {
            return;
        }
        merge.conflicts.add(OntologySpaceCanvasCreateVO.FieldConflict.builder()
                .field(fieldName)
                .baseValue(baseValue)
                .currentValue(currentValue)
                .dbValue(dbValue)
                .build());
    }

    private static CanvasFieldMerge mergeOntology(OntologySpaceCanvasCreateParam.CanvasOntology base,
                                                  OntologySpaceCanvasCreateParam.CanvasOntology current,
                                                  OntologyMeta db) {
        var merge = new CanvasFieldMerge();
        mergeField(merge, "displayName",
                base == null ? null : base.getDisplayName(), current.getDisplayName(), db.getDisplayName());
        mergeField(merge, "description",
                base == null ? null : base.getDescription(), current.getDescription(), db.getDescription());
        mergeField(merge, "iconUrl",
                base == null ? null : base.getIconUrl(), current.getIconUrl(), db.getIcon());
        return merge;
    }

    private static CanvasFieldMerge mergeProperty(OntologySpaceCanvasCreateParam.CanvasProperty base,
                                                  OntologySpaceCanvasCreateParam.CanvasProperty current,
                                                  OntologyProperty db) {
        var merge = new CanvasFieldMerge();
        mergeField(merge, "displayName", base.getDisplayName(), current.getDisplayName(), db.getDisplayName());
        mergeField(merge, "apiName", base.getApiName(), current.getApiName(), db.getApiName());
        mergeField(merge, "dataType", base.getDataType(), current.getDataType(), db.getPropertyType());
        mergeField(merge, "storageGroup", base.getStorageGroup(), current.getStorageGroup(), db.getStorageGroup());
        mergeField(merge, "description", base.getDescription(), current.getDescription(), db.getDescription());
        mergeField(merge, "isPrimaryKey", base.getIsPrimaryKey(), current.getIsPrimaryKey(), isOne(db.getIsPrimaryKey()));
        mergeField(merge, "isTitleKey", base.getIsTitleKey(), current.getIsTitleKey(), isOne(db.getIsTitleKey()));
        mergeField(merge, "defaultValue", base.getDefaultValue(), current.getDefaultValue(), db.getDefaultValue());
        return merge;
    }

    private static CanvasFieldMerge mergeLink(OntologySpaceCanvasCreateParam.CanvasLink base,
                                              OntologySpaceCanvasCreateParam.CanvasLink current,
                                              OntologyLinkGroup db) {
        var merge = new CanvasFieldMerge();
        mergeField(merge, "name", base.getName(), current.getName(), db.getName());
        mergeField(merge, "apiName", base.getApiName(), current.getApiName(), db.getApiName());
        mergeField(merge, "description", base.getDescription(), current.getDescription(), db.getDescription());
        return merge;
    }

    private static boolean userChanged(Object currentValue, Object baseValue) {
        return currentValue != null && !Objects.equals(currentValue, baseValue);
    }

    private static boolean ontologyUserEdited(OntologySpaceCanvasCreateParam.CanvasOntology current,
                                              OntologySpaceCanvasCreateParam.CanvasOntology base) {
        if (base == null) {
            return true;
        }
        return userChanged(current.getDisplayName(), base.getDisplayName())
                || userChanged(current.getDescription(), base.getDescription())
                || userChanged(current.getIconUrl(), base.getIconUrl());
    }

    private static boolean ontologyDbChanged(OntologyMeta db, OntologySpaceCanvasCreateParam.CanvasOntology base) {
        return !Objects.equals(db.getDisplayName(), base.getDisplayName())
                || !Objects.equals(db.getDescription(), base.getDescription())
                || !Objects.equals(db.getIcon(), base.getIconUrl());
    }

    private static boolean propertyUserEdited(OntologySpaceCanvasCreateParam.CanvasProperty current,
                                              OntologySpaceCanvasCreateParam.CanvasProperty base) {
        if (base == null) {
            return true;
        }
        return userChanged(current.getDisplayName(), base.getDisplayName())
                || userChanged(current.getApiName(), base.getApiName())
                || userChanged(current.getDataType(), base.getDataType())
                || userChanged(current.getStorageGroup(), base.getStorageGroup())
                || userChanged(current.getDescription(), base.getDescription())
                || userChanged(current.getIsPrimaryKey(), base.getIsPrimaryKey())
                || userChanged(current.getIsTitleKey(), base.getIsTitleKey())
                || userChanged(current.getDefaultValue(), base.getDefaultValue());
    }

    private static boolean propertyDbChanged(OntologyProperty db,
                                             OntologySpaceCanvasCreateParam.CanvasProperty base) {
        return !Objects.equals(db.getDisplayName(), base.getDisplayName())
                || !Objects.equals(db.getApiName(), base.getApiName())
                || !Objects.equals(db.getPropertyType(), base.getDataType())
                || !Objects.equals(db.getStorageGroup(), base.getStorageGroup())
                || !Objects.equals(db.getDescription(), base.getDescription())
                || !Objects.equals(isOne(db.getIsPrimaryKey()), base.getIsPrimaryKey())
                || !Objects.equals(isOne(db.getIsTitleKey()), base.getIsTitleKey())
                || !Objects.equals(db.getDefaultValue(), base.getDefaultValue());
    }

    private static boolean linkUserEdited(OntologySpaceCanvasCreateParam.CanvasLink current,
                                          OntologySpaceCanvasCreateParam.CanvasLink base) {
        if (base == null) {
            return true;
        }
        return userChanged(current.getName(), base.getName())
                || userChanged(current.getApiName(), base.getApiName())
                || userChanged(current.getDescription(), base.getDescription())
                || userChanged(current.getFromOntologyApiName(), base.getFromOntologyApiName())
                || userChanged(current.getToOntologyApiName(), base.getToOntologyApiName());
    }

    private static boolean linkDbChanged(OntologyLinkGroup db,
                                         OntologySpaceCanvasCreateParam.CanvasLink base) {
        return !Objects.equals(db.getName(), base.getName())
                || !Objects.equals(db.getApiName(), base.getApiName())
                || !Objects.equals(db.getDescription(), base.getDescription());
    }

    /**
     * 把前端给的对象标识解析成最终存活对象的 apiName：先按 apiName 匹配，再按显示名称匹配。
     */
    private static String resolveFinalApiName(String apiNameOrDisplayName,
                                              Set<String> finalApiNames,
                                              Map<String, String> displayNameToFinalApiName) {
        if (StringUtils.isBlank(apiNameOrDisplayName)) {
            return null;
        }
        if (finalApiNames.contains(apiNameOrDisplayName)) {
            return apiNameOrDisplayName;
        }
        return displayNameToFinalApiName.get(apiNameOrDisplayName);
    }

    /**
     * 合并后该对象是否还有属性承担主键/标题键：前端没传的开关按 base 值算。
     */
    private static boolean hasFinalKey(String ownerUid,
                                       List<OntologySpaceCanvasCreateParam.CanvasProperty> currentProperties,
                                       Map<String, CanvasPropertyRef> basePropertyByUid,
                                       boolean primaryKey) {
        for (var property : safeList(currentProperties)) {
            Boolean value = primaryKey ? property.getIsPrimaryKey() : property.getIsTitleKey();
            if (value == null) {
                String uid = property.getUniqueIdentifier();
                var baseRef = uid == null ? null : basePropertyByUid.get(uid);
                if (baseRef == null || !Objects.equals(baseRef.ownerOntologyUid, ownerUid)) {
                    continue;
                }
                value = primaryKey ? baseRef.property.getIsPrimaryKey() : baseRef.property.getIsTitleKey();
            }
            if (Boolean.TRUE.equals(value)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 删除主键/标题键属性前先把标记清掉：deleteProperty 以数据库现值为准拒绝删除，
     * 而“换主键时删旧属性”需要这一步让位。
     */
    private void clearPropertyKeysBeforeDelete(OntologyProperty property) {
        if (property == null) {
            return;
        }
        boolean clearPrimaryKey = isOne(property.getIsPrimaryKey());
        boolean clearTitleKey = isOne(property.getIsTitleKey());
        if (!clearPrimaryKey && !clearTitleKey) {
            return;
        }
        var wrapper = new LambdaUpdateWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, property.getUniqueIdentifier())
                .set(OntologyProperty::getUpdateTime, new Date());
        if (clearPrimaryKey) {
            wrapper.set(OntologyProperty::getIsPrimaryKey, 0);
        }
        if (clearTitleKey) {
            wrapper.set(OntologyProperty::getIsTitleKey, 0);
        }
        propertyMapper.update(null, wrapper);
    }

    private void applyCanvasPropertyUpdate(CanvasPropertyUpdate update) {
        var param = new OntologyPropertyUpdateParam()
                .setDisplayName(update.finalDisplayName())
                .setDataType(update.finalDataType())
                .setDescription(update.finalDescription())
                .setIsTitleKey(update.finalTitleKey())
                .setIsPrimaryKey(update.finalPrimaryKey())
                .setDefaultValue(update.finalDefaultValue())
                .setStorageGroup(update.finalStorageGroup());
        param.setUniqueIdentifier(update.uid);
        ontologyPropertyService.updateProperty(param);
        // updateProperty 不支持改 apiName，这里补一次直接更新；只对未绑定数据源的属性放开
        if (update.writes.containsKey("apiName")) {
            var renameWrapper = new LambdaUpdateWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getUniqueIdentifier, update.uid)
                    .set(OntologyProperty::getApiName, update.writes.get("apiName"))
                    .set(OntologyProperty::getUpdateTime, new Date());
            propertyMapper.update(null, renameWrapper);
        }
    }

    /** 属性是否已绑定数据源列：绑定后 apiName 参与列映射，不能再改。 */
    private static boolean isDatasourceBound(OntologyProperty property) {
        return StringUtils.isNotBlank(property.getDatasourceId())
                || StringUtils.isNotBlank(property.getDatasourceColumnName());
    }

    /** base/current 中的属性及其所属对象，用于校验“属性不能挪到别的对象下”。 */
    private static class CanvasPropertyRef {

        private final String ownerOntologyUid;

        private final OntologySpaceCanvasCreateParam.CanvasProperty property;

        private CanvasPropertyRef(String ownerOntologyUid,
                                  OntologySpaceCanvasCreateParam.CanvasProperty property) {
            this.ownerOntologyUid = ownerOntologyUid;
            this.property = property;
        }
    }

    /** 待新建的属性；所属对象是新建对象时此时还没有 uid。 */
    private static class CanvasPropertyCreate {

        private final String ownerOntologyUid;

        private final OntologySpaceCanvasCreateParam.CanvasOntology ownerOntology;

        private final OntologySpaceCanvasCreateParam.CanvasProperty property;

        private CanvasPropertyCreate(String ownerOntologyUid,
                                     OntologySpaceCanvasCreateParam.CanvasOntology ownerOntology,
                                     OntologySpaceCanvasCreateParam.CanvasProperty property) {
            this.ownerOntologyUid = ownerOntologyUid;
            this.ownerOntology = ownerOntology;
            this.property = property;
        }
    }

    private static class CanvasOntologyUpdate {

        private final String uid;

        private final Map<String, Object> writes;

        private CanvasOntologyUpdate(String uid, Map<String, Object> writes) {
            this.uid = uid;
            this.writes = writes;
        }
    }

    private static class CanvasPropertyUpdate {

        private final String uid;

        private final OntologyProperty db;

        private final Map<String, Object> writes;

        private CanvasPropertyUpdate(String uid, OntologyProperty db, Map<String, Object> writes) {
            this.uid = uid;
            this.db = db;
            this.writes = writes;
        }

        private String finalDisplayName() {
            return (String) writes.getOrDefault("displayName", db.getDisplayName());
        }

        private OntologyDataTypeEnum finalDataType() {
            return (OntologyDataTypeEnum) writes.getOrDefault("dataType", db.getPropertyType());
        }

        private String finalStorageGroup() {
            return (String) writes.getOrDefault("storageGroup", db.getStorageGroup());
        }

        private String finalDescription() {
            return (String) writes.getOrDefault("description", db.getDescription());
        }

        private String finalDefaultValue() {
            return (String) writes.getOrDefault("defaultValue", db.getDefaultValue());
        }

        private Boolean finalPrimaryKey() {
            return (Boolean) writes.getOrDefault("isPrimaryKey", isOne(db.getIsPrimaryKey()));
        }

        private Boolean finalTitleKey() {
            return (Boolean) writes.getOrDefault("isTitleKey", isOne(db.getIsTitleKey()));
        }

        private boolean needsKeyClear() {
            return (isOne(db.getIsPrimaryKey()) && !finalPrimaryKey())
                    || (isOne(db.getIsTitleKey()) && !finalTitleKey());
        }
    }

    private static class CanvasLinkUpdate {

        private final String uid;

        private final Map<String, Object> writes;

        private CanvasLinkUpdate(String uid, Map<String, Object> writes) {
            this.uid = uid;
            this.writes = writes;
        }
    }

    private static class CanvasLinkCreate {

        private final OntologySpaceCanvasCreateParam.CanvasLink link;

        private final String fromApiName;

        private final String toApiName;

        private CanvasLinkCreate(OntologySpaceCanvasCreateParam.CanvasLink link,
                                 String fromApiName, String toApiName) {
            this.link = link;
            this.fromApiName = fromApiName;
            this.toApiName = toApiName;
        }
    }

    private static class CanvasFieldMerge {

        private final Map<String, Object> writes = new LinkedHashMap<>();

        private final List<OntologySpaceCanvasCreateVO.FieldConflict> conflicts = new ArrayList<>();

        private OntologySpaceCanvasCreateVO.CanvasConflict toConflict(String type, String uid, String apiName,
                                                                      String displayName,
                                                                      String parentOntologyUid) {
            String fieldNames = conflicts.stream()
                    .map(OntologySpaceCanvasCreateVO.FieldConflict::getField)
                    .collect(Collectors.joining(", "));
            return OntologySpaceCanvasCreateVO.CanvasConflict.builder()
                    .type(type)
                    .uniqueIdentifier(uid)
                    .apiName(apiName)
                    .displayName(displayName)
                    .parentOntologyUniqueIdentifier(parentOntologyUid)
                    .reason(REASON_FIELD_CONFLICT)
                    .fields(conflicts)
                    .message(fieldNames + " 已被他人修改，本次未覆盖")
                    .build();
        }
    }

    /**
     * 创建（或复用）空间的关系分类树根节点，让画布导入的关系都能挂到分类下。
     */
    private Integer createDefaultLinkCategoryRoot(Integer spaceId) {
        var existingRoot = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
                .eq(OntologyLinkCategory::getParentId, 0));
        if (existingRoot != null) {
            return existingRoot.getId();
        }
        var categoryParam = new OntologyLinkCategoryCreateParam()
                .setParentId(0)
                .setName("全部");
        categoryParam.setSpaceId(spaceId);
        ontologyLinkCategoryService.createCategory(categoryParam);
        var created = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
                .eq(OntologyLinkCategory::getParentId, 0)
                .orderByDesc(OntologyLinkCategory::getId));
        PreconditionUtils.checkNotNull(created, "创建关系分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
        return created.getId();
    }

    /**
     * 创建（或复用）空间的对象分类树全部，让画布导入的对象都能挂到分类下。
     */
    private Integer createDefaultOntologyCategoryRoot(Integer spaceId) {
        var existingRoot = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
                .eq(OntologyCategory::getOntologySpaceId, spaceId)
                .eq(OntologyCategory::getParentId, 0));
        if (existingRoot != null) {
            return existingRoot.getId();
        }
        var categoryParam = new OntologyCategoryCreateParam()
                .setParentId(0)
                .setName("全部");
        categoryParam.setSpaceId(spaceId);
        categoryService.createCategory(categoryParam);
        var created = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
                .eq(OntologyCategory::getOntologySpaceId, spaceId)
                .eq(OntologyCategory::getParentId, 0)
                .orderByDesc(OntologyCategory::getId));
        PreconditionUtils.checkNotNull(created, "创建对象分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
        return created.getId();
    }

    /**
     * 创建（或复用）空间的行为分类树根节点。
     */
    private Integer createDefaultActionCategoryRoot(Integer spaceId) {
        var existingRoot = actionCategoryService.getOne(new LambdaQueryWrapper<ActionCategory>()
                .eq(ActionCategory::getOntologySpaceId, spaceId)
                .eq(ActionCategory::getParentId, 0));
        if (existingRoot != null) {
            return existingRoot.getId();
        }
        var categoryParam = new ActionCategoryCreateParam()
                .setParentId(0)
                .setName("全部");
        categoryParam.setSpaceId(spaceId);
        actionCategoryService.createActionCategory(categoryParam);
        var created = actionCategoryService.getOne(new LambdaQueryWrapper<ActionCategory>()
                .eq(ActionCategory::getOntologySpaceId, spaceId)
                .eq(ActionCategory::getParentId, 0)
                .orderByDesc(ActionCategory::getId));
        PreconditionUtils.checkNotNull(created, "创建行为分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
        return created.getId();
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void updateSpace(OntologySpaceUpdateParam param) {
        //check param
        var space = spaceMapper.selectById(param.getSpaceId());
        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
        //update space by id
        spaceMapper.updateById(space.setDisplayName(param.getDisplayName())
                .setDescription(param.getDescription())
                .setIcon(param.getIconUrl()));
    }

    @Override
    public List<OntologySpaceVO> querySpace(Integer type) {
        var userContext = UserContextHolder.get();
        List<OntologySpace> spaces;
        if (SpaceTypeEnum.TOPIC.getValue().equals(SpaceTypeEnum.normalize(type))) {
            spaces = listAuthorizedTopics();
        } else {
            // 空间：当前用户配置了绑定空间时仅返回该空间，未配置则返回全部空间
            var bindSpaceId = userContext == null ? null : userContext.getSpaceId();
            spaces = list(new LambdaQueryWrapper<OntologySpace>()
                    .eq(OntologySpace::getType, SpaceTypeEnum.SPACE.getValue())
                    .eq(bindSpaceId != null, OntologySpace::getId, bindSpaceId));
        }
        if (CollectionUtils.isEmpty(spaces)) {
            return Lists.newArrayList();
        }
        var spaceMap = spaces.stream().collect(Collectors.toMap(v -> v.getId(), v -> v));
        // 获取对象meta map（按照空间id分组）
        var metaMap = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .in(OntologyMeta::getOntologySpaceId, spaceMap.keySet()))
                .stream().collect(Collectors.groupingBy(OntologyMeta::getOntologySpaceId));

        // 获取对象action map（key为ontology uniqueIdentifier, value为action 数量）
        Map<String, Integer> actionMap = actionMapper.countGroupByOntology().stream()
                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
        // 获取对象property map（key为ontology uniqueIdentifier, value为property 数量）
        Map<String, Integer> propertyMap = propertyMapper.countGroupByOntology().stream()
                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
        // 获取对象link map（key为ontology spaceId, value为link 数量）
        Map<Integer, Integer> linkMap = linkMapper.countGroupByOntologySpace().stream()
                .collect(Collectors.toMap(SpaceStatisticsCountView::getOntologySpaceId, SpaceStatisticsCountView::getCnt));

        //build OntologySpaceVO list
        var res = spaceMap.values().stream()
                .<OntologySpaceVO>map(space -> {
                    int ontologyCnt = 0, actionCnt = 0, propertyCnt = 0, linkCnt = 0, entityCnt = 0;
                    var metaList = metaMap.get(space.getId());
                    if (CollectionUtils.isNotEmpty(metaList)) {
                        ontologyCnt = metaList.size();
                        for (OntologyMeta meta : metaList) {
                            var ontologyId = meta.getUniqueIdentifier();
                            propertyCnt += propertyMap.getOrDefault(ontologyId, 0);
                            actionCnt += actionMap.getOrDefault(ontologyId, 0);
                        }
                        linkCnt = linkMap.getOrDefault(space.getId(), 0);
                        entityCnt = countSpaceEntities(
                                metaList.stream().map(OntologyMeta::getUniqueIdentifier).collect(Collectors.toList()),
                                space.getApiName(), space.getId());
                    }

                    String iconUrl = space.getIcon();
                    if (iconUrl == null) {
                        iconUrl = "";
                    }
                    
                    OntologySpaceVO vo = new OntologySpaceVO();
                    vo.setIconUrl(iconUrl);
                    vo.setApiName(space.getApiName());
                    vo.setSpaceId(space.getId());
                    vo.setType(space.getType());
                    vo.setUsername(space.getUsername());
                    vo.setDisplayName(space.getDisplayName());
                    vo.setDescription(space.getDescription());
                    vo.setOntologyCount(ontologyCnt);
                    vo.setActionCount(actionCnt);
                    vo.setPropertyCount(propertyCnt);
                    vo.setLinkCount(linkCnt);
                    vo.setEntityCount(entityCnt);
                    vo.setCreateTime(space.getCreateTime());
                    vo.setUpdateTime(space.getUpdateTime());
                    return vo;
                })
                .collect(Collectors.toList());

        return res;
    }

    @Override
    public List<OntologySpaceVO> querySpaceByName(String name) {
        if (StringUtils.isEmpty(name)) {
            return Lists.newArrayList();
        }
        var spaces = list(new LambdaQueryWrapper<OntologySpace>()
                .eq(OntologySpace::getApiName, name)
                .or().eq(OntologySpace::getDisplayName, name));
        if (CollectionUtils.isEmpty(spaces)) {
            return Lists.newArrayList();
        }
        var spaceMap = spaces.stream().collect(Collectors.toMap(OntologySpace::getId, v -> v));
        var metaMap = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .in(OntologyMeta::getOntologySpaceId, spaceMap.keySet()))
                .stream().collect(Collectors.groupingBy(OntologyMeta::getOntologySpaceId));
        Map<String, Integer> actionMap = actionMapper.countGroupByOntology().stream()
                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
        Map<String, Integer> propertyMap = propertyMapper.countGroupByOntology().stream()
                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
        Map<Integer, Integer> linkMap = linkMapper.countGroupByOntologySpace().stream()
                .collect(Collectors.toMap(SpaceStatisticsCountView::getOntologySpaceId, SpaceStatisticsCountView::getCnt));

        return spaceMap.values().stream()
                .<OntologySpaceVO>map(space -> {
                    int ontologyCnt = 0, actionCnt = 0, propertyCnt = 0, linkCnt = 0;
                    var metaList = metaMap.get(space.getId());
                    if (CollectionUtils.isNotEmpty(metaList)) {
                        ontologyCnt = metaList.size();
                        for (OntologyMeta meta : metaList) {
                            var ontologyId = meta.getUniqueIdentifier();
                            propertyCnt += propertyMap.getOrDefault(ontologyId, 0);
                            actionCnt += actionMap.getOrDefault(ontologyId, 0);
                        }
                        linkCnt = linkMap.getOrDefault(space.getId(), 0);
                    }
                    return OntologySpaceVO.builder()
                            .iconUrl(space.getIcon())
                            .apiName(space.getApiName())
                            .spaceId(space.getId())
                            .displayName(space.getDisplayName())
                            .description(space.getDescription())
                            .ontologyCount(ontologyCnt)
                            .actionCount(actionCnt)
                            .propertyCount(propertyCnt)
                            .linkCount(linkCnt)
                            .createTime(space.getCreateTime())
                            .updateTime(space.getUpdateTime())
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Override
    public OntologySpaceStatisticVO getStatistic(Integer spaceId) {
        //check space
        var space = spaceMapper.selectById(spaceId);
        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
        return buildStatistic(space);
    }

    /**
     * 当前用户可见的主题。
     *
     * <p>主题即 ontology_space 中 type=TOPIC 的行，可见性口径为"创建人=当前用户"，
     * admin/admin1 不限创建人。GET /space?type=1 与主题统计接口共用此方法，避免两处口径漂移。</p>
     */
    private List<OntologySpace> listAuthorizedTopics() {
        var userContext = UserContextHolder.get();
        var username = userContext == null ? null : userContext.getUsername();
        var skipUserFilter = username != null && TOPIC_ADMIN_USERNAMES.contains(username);
        return list(new LambdaQueryWrapper<OntologySpace>()
                .eq(OntologySpace::getType, SpaceTypeEnum.TOPIC.getValue())
                .eq(!skipUserFilter, OntologySpace::getUsername, username)
                .orderByDesc(OntologySpace::getId));
    }

    @Override
    public OntologyTopicStatisticVO getTopicStatistic() {
        var topics = listAuthorizedTopics();
        if (CollectionUtils.isEmpty(topics)) {
            // 无可访问主题时不查库，直接返回空列表与零值合计
            return OntologyTopicStatisticVO.builder()
                    .topics(Lists.newArrayList())
                    .overall(OntologySpaceStatisticVO.builder()
                            .ontologyCount(0).linkCount(0).functionCount(0).actionCount(0)
                            .actionSchedulingCount(0).entityCount(0).datasourceSizeBytes(0L)
                            .build())
                    .build();
        }
        var items = topics.stream().map(this::buildStatistic).collect(Collectors.toList());
        var topicIds = topics.stream().map(OntologySpace::getId).collect(Collectors.toList());
        // 合计：对象/关系/行为/调度/实例/存储量按主题归属互不共享，直接相加；
        // 函数数按 api 跨主题去重，同一 api 出现在多个主题下只计一次
        var overall = OntologySpaceStatisticVO.builder()
                .ontologyCount(items.stream().mapToInt(OntologySpaceStatisticVO::getOntologyCount).sum())
                .linkCount(items.stream().mapToInt(OntologySpaceStatisticVO::getLinkCount).sum())
                .functionCount(Math.toIntExact(functionMapper.countDistinctApi(topicIds)))
                .actionCount(items.stream().mapToInt(OntologySpaceStatisticVO::getActionCount).sum())
                .actionSchedulingCount(items.stream().mapToInt(OntologySpaceStatisticVO::getActionSchedulingCount).sum())
                .entityCount(items.stream().mapToInt(OntologySpaceStatisticVO::getEntityCount).sum())
                .datasourceSizeBytes(items.stream().mapToLong(OntologySpaceStatisticVO::getDatasourceSizeBytes).sum())
                .build();
        return OntologyTopicStatisticVO.builder().topics(items).overall(overall).build();
    }

    /**
     * 单个空间/主题的资源统计，口径与 GET /space/statistic 完全一致。
     *
     * <p>入参用已加载的 {@link OntologySpace} 而非 id：实例数量与存储量要用 apiName 定位数据湖 schema，
     * 主题统计已在外层批量拿到空间列表，不必逐个主题再回查一次 ontology_space。</p>
     */
    private OntologySpaceStatisticVO buildStatistic(OntologySpace space) {
        var spaceId = space.getId();
        // 对象数量
        var ontologyCount = metaMapper.selectCount(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId));
        // 关系数量
        var linkCount = linkMapper.selectCount(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId));
        // 函数算子数量：function 表按 api+version 存多版本行，按 api 去重才与函数列表页一致
        var functionCount = functionMapper.countDistinctApi(List.of(spaceId));
        // 行为数量（行为树单独统计口径，不计入；类别为空的历史行为要保留，所以只排 TREE）
        var actionCount = actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .and(w -> w.isNull(OntologyAction::getActionKind)
                        .or().ne(OntologyAction::getActionKind, ActionKindEnum.TREE)));
        // 行为调度数量（调度规则 + 调度任务）
        var actionSchedulingCount = ruleMapper.selectCount(new LambdaQueryWrapper<ActionHandleRule>()
                .eq(ActionHandleRule::getOntologySpaceId, spaceId))
                + taskMapper.selectCount(new LambdaQueryWrapper<ActionHandleTask>()
                .eq(ActionHandleTask::getOntologySpaceId, spaceId));
        // 实例数量与数据存储量取自数据湖，schema 名即空间 apiName
        var entityCount = countSpaceEntities(spaceId, space.getApiName());
        var datasourceSizeBytes = querySchemaSizeBytes(spaceId, space.getApiName());

        return OntologySpaceStatisticVO.builder()
                .spaceId(spaceId)
                .displayName(space.getDisplayName())
                .ontologyCount(Math.toIntExact(ontologyCount))
                .linkCount(Math.toIntExact(linkCount))
                .functionCount(Math.toIntExact(functionCount))
                .actionCount(Math.toIntExact(actionCount))
                .actionSchedulingCount(Math.toIntExact(actionSchedulingCount))
                .entityCount(entityCount)
                .datasourceSizeBytes(datasourceSizeBytes)
                .build();
    }

    /**
     * 空间实例数量 = 本空间对象的主键属性所绑实体主表的行数合计。
     *
     * <p>schema 固定取空间 apiName（属性的 datasource_schema 历史数据可能为空），主表名取属性的 datasource_id；
     * 一张主表被多个对象共用时只计一次；与对象详情页实例数同口径，不过滤 is_deleted 软删行。</p>
     *
     * <p>只统计 schema 里真实存在的表：对象删除后属性已删而实体表保留，反之属性也可能指向尚未建出的表。</p>
     *
     * <p>数据湖不可达时返回 0 并记 warn，不让整个空间统计接口失败。</p>
     */
    private int countSpaceEntities(Integer spaceId, String schemaName) {
        try {
            var ontologyIdentifiers = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                            .select(OntologyMeta::getUniqueIdentifier)
                            .eq(OntologyMeta::getOntologySpaceId, spaceId))
                    .stream()
                    // 单列投影下整行取值全空时 MyBatis 给的是 null 元素，不挡掉就在 map 里 NPE
                    .filter(Objects::nonNull)
                    .map(OntologyMeta::getUniqueIdentifier)
                    .filter(StringUtils::isNotEmpty)
                    .collect(Collectors.toList());
            return countSpaceEntities(ontologyIdentifiers, schemaName, spaceId);
        } catch (Exception e) {
            log.warn("空间 {} 实例数量取数失败，schema={}", spaceId, schemaName, e);
            return 0;
        }
    }

    /** 已加载对象列表时复用其唯一标识，避免空间列表接口逐空间重复查询 ontology_meta。 */
    private int countSpaceEntities(List<String> ontologyIdentifiers, String schemaName, Integer spaceId) {
        try {
            if (CollectionUtils.isEmpty(ontologyIdentifiers)) {
                return 0;
            }
            var existingTables = new HashSet<>(tableMetadataService.listTableNames(schemaName));
            var mainTables = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                            .select(OntologyProperty::getDatasourceId)
                            .eq(OntologyProperty::getIsPrimaryKey, 1)
                            .in(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifiers))
                    .stream()
                    .filter(Objects::nonNull)
                    .map(OntologyProperty::getDatasourceId)
                    .filter(StringUtils::isNotEmpty)
                    // 表名以 ${} 拼进 count SQL，含双引号会把标识符的引号配错，这类异常表名不计入
                    .filter(tableName -> tableName.indexOf('"') < 0)
                    .filter(existingTables::contains)
                    .distinct()
                    .collect(Collectors.toList());
            return Math.toIntExact(entityService.countEntities(schemaName, mainTables));
        } catch (Exception e) {
            log.warn("空间 {} 实例数量取数失败，schema={}", spaceId, schemaName, e);
            return 0;
        }
    }

    /**
     * 空间数据存储量 = 数据湖中该空间 schema 占用的磁盘字节数（含索引与 TOAST）。
     *
     * <p>按 schema 整体取数，因此已删对象残留的实体表也计入，与实例数量的口径不完全对称。</p>
     *
     * <p>数据湖不可达时返回 0 并记 warn，不让整个空间统计接口失败。</p>
     */
    private long querySchemaSizeBytes(Integer spaceId, String schemaName) {
        try {
            return tableMetadataService.getSchemaSizeBytes(schemaName);
        } catch (Exception e) {
            log.warn("空间 {} 数据存储量取数失败，schema={}", spaceId, schemaName, e);
            return 0L;
        }
    }

    /**
     * 当空间对象数量为0时才可删除，删除对象空间不会删除db下的schema
     *
     * @param spaceId
     */
    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    public void deleteSpace(Integer spaceId) {
        //check param
        var space = spaceMapper.selectById(spaceId);
        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
        var metaList = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getOntologySpaceId, spaceId));
        PreconditionUtils.checkArgument(CollectionUtils.isEmpty(metaList), "该空间下存在对象，不能删除", HttpStatus.BAD_REQUEST);
        //delete ontology category
        categoryMapper.delete(new LambdaQueryWrapper<OntologyCategory>().eq(OntologyCategory::getOntologySpaceId, spaceId));
        //delete links and link categories：不清理会留下指向已删空间的孤儿关系，使全局概览数大于各空间之和
        linkMapper.delete(new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getOntologySpaceId, spaceId));
        ontologyLinkCategoryMapper.delete(new LambdaQueryWrapper<OntologyLinkCategory>().eq(OntologyLinkCategory::getOntologySpaceId, spaceId));
        //delete space
        removeById(spaceId);
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    @SneakyThrows
    public List<String> importOntologySpace(MultipartFile file) {
        InputStream inputStream = file.getInputStream();
        var spaceCreateDTO = jsonMapper.readValue(inputStream, new TypeReference<OntologySpaceCreateDTO>() {
        });
        //create ontology space
        var ontologySpace = spaceCreateDTO.getOntologySpace();
        if (ontologySpace == null) {
            return Lists.newArrayList();
        }
        var spaceId = proxy.createSpace(OntologySpaceCreateParam.builder()
                .apiName(ontologySpace.getApiName())
                .description(ontologySpace.getDescription())
                .displayName(ontologySpace.getDisplayName())
                .build());
        //create ontology category：挂到 createSpace 已默认创建的根分类"全部"下（用根 id 作 parentId），避免与其争用 parentId=0 而报"无效的parentId"
        var category = spaceCreateDTO.getOntologyCategory();
        if (category != null) {
            var rootId = getOntologyCategoryRoot(spaceId);
            // 如果导入的分类树顶层名为"全部"（与自动创建的根重名），跳过它，直接导入其子节点，避免嵌套成"全部/全部/..."
            if ("全部".equals(category.getName()) && CollectionUtils.isNotEmpty(category.getChildren())) {
                for (var child : category.getChildren()) {
                    var childParam = OntologyCategoryCreateParam.builder()
                            .name(child.getName())
                            .children(child.getChildren())
                            .parentId(rootId)
                            .build();
                    childParam.setSpaceId(spaceId);
                    categoryService.createCategory(childParam);
                }
            } else {
                category.setParentId(rootId);
                category.setSpaceId(spaceId);
                categoryService.createCategory(category);
            }
        }
        //import link category：关系分类同样挂到默认根分类"全部"下
        var linkCategory = spaceCreateDTO.getLinkCategory();
        if (linkCategory != null) {
            var linkRootId = getLinkCategoryRoot(spaceId);
            if ("全部".equals(linkCategory.getName())) {
                // 导出文件的顶层就是自动创建的"全部"根，跳过它自身，只导入子节点，避免嵌套出"全部/全部"
                if (CollectionUtils.isNotEmpty(linkCategory.getChildren())) {
                    for (var child : linkCategory.getChildren()) {
                        var childParam = new OntologyLinkCategoryCreateParam()
                                .setName(child.getName())
                                .setChildren(child.getChildren())
                                .setParentId(linkRootId);
                        childParam.setSpaceId(spaceId);
                        ontologyLinkCategoryService.createCategory(childParam);
                    }
                }
            } else {
                linkCategory.setParentId(linkRootId);
                linkCategory.setSpaceId(spaceId);
                ontologyLinkCategoryService.createCategory(linkCategory);
            }
        }
        //import ontologies
        List<String> failedOntology = Lists.newArrayList();
        //对象显示名称 -> 实例「导出主键 → 新主键」映射，实例关系边落位时据此还原到正确的实例对
        Map<String, Map<String, Object>> pkMappingByOntologyName = new HashMap<>();
        if (CollectionUtils.isNotEmpty(spaceCreateDTO.getOntologies())) {
            spaceCreateDTO.getOntologies().forEach(dto -> {
                try {
                    var pkMapping = ontologyMetaService.importOntology(dto, spaceId);
                    if (pkMapping != null) {
                        pkMappingByOntologyName.put(dto.getMetadata().getDisplayName(), pkMapping);
                    }
                } catch (Exception e) {
                    log.error("对象 {} 导入失败", dto.getMetadata().getDisplayName(), e);
                    failedOntology.add(dto.getMetadata().getDisplayName());
                }
            });
        }
        //处理继承关系：所有对象导入完成后，根据 parentOntologyDisplayName 设置 parentUniqueIdentifier
        importInheritanceRelations(spaceId, spaceCreateDTO.getOntologies());
        //import links：关系端点按对象显示名称解析为新对象id，必须在全部对象导入完成后创建
        importOntologyLinks(spaceId, spaceCreateDTO.getLinks(), pkMappingByOntologyName);
        //import functions / action categories / actions：行为按名称引用对象、属性、关系与函数，须最后导入
        importSpaceFunctions(spaceId, spaceCreateDTO.getFunctions());
        importActionCategories(spaceId, spaceCreateDTO.getActionCategory());
        importSpaceActions(spaceId, spaceCreateDTO.getActions());
        return failedOntology;
    }

    @Transactional(transactionManager = "mainTransactionManager")
    @Override
    @SneakyThrows
    public List<String> importOntologySpaceToTarget(Integer targetSpaceId, MultipartFile file) {
        InputStream inputStream = file.getInputStream();
        var spaceCreateDTO = jsonMapper.readValue(inputStream, new TypeReference<OntologySpaceCreateDTO>() {
        });
        
        // 验证目标空间存在
        var targetSpace = spaceMapper.selectById(targetSpaceId);
        if (targetSpace == null) {
            throw new BusinessException("目标空间不存在：" + targetSpaceId, HttpStatus.BAD_REQUEST);
        }
        
        // 导入分类树（替换目标空间的分类结构）
        var category = spaceCreateDTO.getOntologyCategory();
        if (category != null) {
            // 先删除目标空间的所有分类
            var existingCategories = categoryService.list(new LambdaQueryWrapper<OntologyCategory>()
                    .eq(OntologyCategory::getOntologySpaceId, targetSpaceId));
            if (CollectionUtils.isNotEmpty(existingCategories)) {
                categoryService.removeByIds(existingCategories.stream().map(OntologyCategory::getId).collect(Collectors.toList()));
            }
            // 用导出文件的分类树重新创建
            category.setParentId(0);
            category.setSpaceId(targetSpaceId);
            categoryService.createCategory(category);
        }
        
        // 导入关系分类树（替换目标空间的关系分类结构）
        var linkCategory = spaceCreateDTO.getLinkCategory();
        if (linkCategory != null) {
            // 先删除目标空间的所有关系分类
            var existingLinkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
                    .eq(OntologyLinkCategory::getOntologySpaceId, targetSpaceId));
            if (CollectionUtils.isNotEmpty(existingLinkCategories)) {
                ontologyLinkCategoryService.removeByIds(existingLinkCategories.stream().map(OntologyLinkCategory::getId).collect(Collectors.toList()));
            }
            // 用导出文件的关系分类树重新创建
            linkCategory.setParentId(0);
            linkCategory.setSpaceId(targetSpaceId);
            ontologyLinkCategoryService.createCategory(linkCategory);
        }
        
        // 导入对象（先删除冲突对象）
        List<String> failedOntology = Lists.newArrayList();
        Map<String, Map<String, Object>> pkMappingByOntologyName = new HashMap<>();
        
        if (CollectionUtils.isNotEmpty(spaceCreateDTO.getOntologies())) {
            // 系统表对象列表，这些对象不应该被导入
            Set<String> systemTables = Set.of("table_field_mapping");
            
            spaceCreateDTO.getOntologies().forEach(dto -> {
                try {
                    var metaData = dto.getMetadata();
                    if (metaData == null) {
                        return;
                    }
                    // 跳过系统表对象
                    if (systemTables.contains(metaData.getApiName()) || systemTables.contains(metaData.getDisplayName())) {
                        log.info("跳过系统表对象：{}", metaData.getDisplayName());
                        return;
                    }
                    // 删除目标空间中冲突的对象（按 displayName 或 apiName 匹配）
                    deleteConflictingOntologyInSpace(targetSpaceId, metaData.getDisplayName(), metaData.getApiName());
                    
                    var pkMapping = ontologyMetaService.importOntology(dto, targetSpaceId);
                    if (pkMapping != null) {
                        pkMappingByOntologyName.put(metaData.getDisplayName(), pkMapping);
                    }
                } catch (Exception e) {
                    log.error("对象 {} 导入失败", dto.getMetadata().getDisplayName(), e);
                    failedOntology.add(dto.getMetadata().getDisplayName());
                }
            });
        }
        
        // 处理继承关系
        importInheritanceRelations(targetSpaceId, spaceCreateDTO.getOntologies());
        
        // 导入关系
        importOntologyLinks(targetSpaceId, spaceCreateDTO.getLinks(), pkMappingByOntologyName);
        // 导入函数、行为分类与行为：行为按名称引用对象、属性、关系与函数，须最后导入
        importSpaceFunctions(targetSpaceId, spaceCreateDTO.getFunctions());
        importActionCategories(targetSpaceId, spaceCreateDTO.getActionCategory());
        importSpaceActions(targetSpaceId, spaceCreateDTO.getActions());

        return failedOntology;
    }

    /**
     * 删除目标空间中冲突的对象（按 displayName 或 apiName 匹配）
     */
    private void deleteConflictingOntologyInSpace(Integer spaceId, String displayName, String apiName) {
        // 按 displayName 查找冲突对象
        var conflictByDisplayName = ontologyMetaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getDisplayName, displayName));
        if (conflictByDisplayName != null) {
            log.info("删除冲突对象（displayName匹配）：{} ({})", displayName, conflictByDisplayName.getUniqueIdentifier());
            ontologyMetaService.deleteOntology(conflictByDisplayName.getUniqueIdentifier());
            return;
        }
        // 按 apiName 查找冲突对象
        var conflictByApiName = ontologyMetaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getApiName, apiName));
        if (conflictByApiName != null) {
            log.info("删除冲突对象（apiName匹配）：{} ({})", apiName, conflictByApiName.getUniqueIdentifier());
            ontologyMetaService.deleteOntology(conflictByApiName.getUniqueIdentifier());
        }
    }

    /**
     * 导入对象继承关系：根据导出时的 parentOntologyDisplayName 解析新空间中的父对象 uniqueIdentifier 并更新
     */
    private void importInheritanceRelations(Integer spaceId, List<OntologyCreateDTO> ontologies) {
        if (CollectionUtils.isEmpty(ontologies)) {
            return;
        }
        // 收集有父对象的对象信息
        var ontologiesWithParent = ontologies.stream()
                .filter(dto -> dto.getMetadata() != null
                        && org.apache.commons.lang3.StringUtils.isNotEmpty(dto.getMetadata().getParentOntologyDisplayName()))
                .collect(Collectors.toList());
        if (ontologiesWithParent.isEmpty()) {
            return;
        }
        // 查询新空间中所有对象的 displayName -> uniqueIdentifier 映射
        var displayNameToUid = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getOntologySpaceId, spaceId)
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
                .stream().collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
        // 逐个更新父对象关系
        for (var dto : ontologiesWithParent) {
            var childDisplayName = dto.getMetadata().getDisplayName();
            var parentDisplayName = dto.getMetadata().getParentOntologyDisplayName();
            var childUid = displayNameToUid.get(childDisplayName);
            var parentUid = displayNameToUid.get(parentDisplayName);
            if (childUid == null) {
                log.warn("继承关系导入跳过：子对象 {} 在新空间不存在", childDisplayName);
                continue;
            }
            if (parentUid == null) {
                log.warn("继承关系导入跳过：父对象 {} 在新空间不存在", parentDisplayName);
                continue;
            }
            // 更新 parentUniqueIdentifier
            metaMapper.update(null, new LambdaUpdateWrapper<OntologyMeta>()
                    .eq(OntologyMeta::getUniqueIdentifier, childUid)
                    .set(OntologyMeta::getParentUniqueIdentifier, parentUid));
            log.info("继承关系导入成功：{} -> {}", childDisplayName, parentDisplayName);
        }
    }

    @Override
    public OntologySpaceCreateDTO exportOntologySpace(Integer spaceId, OntologyExportTypeEnum exportType) {
        var space = getById(spaceId);
        PreconditionUtils.checkNotNull(space, "对象空间不存在:" + spaceId);

        var ontologySpace = OntologySpaceDTO.builder()
                .apiName(space.getApiName())
                .displayName(space.getDisplayName())
                .description(space.getDescription())
                .build();

        var categories = categoryService.list(new LambdaQueryWrapper<OntologyCategory>()
                .eq(OntologyCategory::getOntologySpaceId, space.getId()));
        var ontologyCategory = buildOntologyCategoryTree(categories);

        //一次装配空间下全部对象
        var ontologies = ontologyMetaService.exportOntologies(space, exportType);

        //空间下的对象关系：端点以对象显示名称表达，导入时据此解析新生成的对象id
        var enabledMetas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, space.getId())
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        var uidToDisplayName = enabledMetas.stream()
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getDisplayName, (a, b) -> a));
        var linkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
                .eq(OntologyLinkCategory::getOntologySpaceId, space.getId()));

        //行为里的对象、属性引用同样改成名称：对象用显示名称，属性用「对象api.属性api」，导入时按新空间重解析
        var uidToApiName = enabledMetas.stream()
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));
        var propertyRefByUid = new HashMap<String, OntologyActionExportDTO.PropertyRef>();
        var propertyPathByUid = new HashMap<String, String>();
        if (!enabledMetas.isEmpty()) {
            var enabledProperties = ontologyPropertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                    .in(OntologyProperty::getOntologyUniqueIdentifier, uidToDisplayName.keySet())
                    .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
            for (var property : enabledProperties) {
                var objectApiName = uidToApiName.get(property.getOntologyUniqueIdentifier());
                if (StringUtils.isBlank(objectApiName) || StringUtils.isBlank(property.getApiName())) {
                    continue;
                }
                propertyRefByUid.put(property.getUniqueIdentifier(), OntologyActionExportDTO.PropertyRef.builder()
                        .ontologyName(uidToDisplayName.get(property.getOntologyUniqueIdentifier()))
                        .propertyName(property.getApiName())
                        .build());
                propertyPathByUid.put(property.getUniqueIdentifier(), objectApiName + "." + property.getApiName());
            }
        }
        var actionCategories = actionCategoryService.getCategoryList(space.getId());
        var functions = exportFunctions(space.getId());

        return OntologySpaceCreateDTO.builder()
                .ontologySpace(ontologySpace)
                .ontologyCategory(ontologyCategory)
                .linkCategory(buildLinkCategoryTree(linkCategories))
                .links(exportOntologyLinks(space, linkCategories, uidToDisplayName, exportType))
                .actionCategory(buildActionCategoryTree(actionCategories))
                .functions(functions)
                .actions(exportActions(space, actionCategories, uidToDisplayName, functions,
                        propertyPathByUid, propertyRefByUid))
                .ontologies(ontologies)
                .build();
    }

    /**
     * 导出空间内的函数：容器算子不导出（依赖镜像与容器配置，不能随空间带走）。每个 api 只带最新版本，
     * 与行为绑定函数的取值口径一致。
     */
    private List<OntologyFunctionDTO> exportFunctions(Integer spaceId) {
        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, spaceId)
                .orderByAsc(Function::getId));
        Map<String, Function> latestByApi = new LinkedHashMap<>();
        for (var function : functions) {
            if (function.getType() == FunctionTypeEnum.CONTAINER) {
                continue;
            }
            if (function.getStatus() != null && function.getStatus() == Status.DELETE.getValue()) {
                continue;
            }
            var current = latestByApi.get(function.getApi());
            if (current == null || isNewerFunction(function, current)) {
                latestByApi.put(function.getApi(), function);
            }
        }
        if (latestByApi.isEmpty()) {
            return Lists.newArrayList();
        }
        var functionIds = latestByApi.values().stream().map(Function::getId).collect(Collectors.toList());
        var paramsByFunction = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
                        .in(FunctionParamPO::getFunctionId, functionIds))
                .stream().collect(Collectors.groupingBy(FunctionParamPO::getFunctionId));

        var result = Lists.<OntologyFunctionDTO>newArrayList();
        for (var function : latestByApi.values()) {
            var paramDefs = paramsByFunction.getOrDefault(function.getId(), Lists.newArrayList()).stream()
                    .sorted(java.util.Comparator.comparing(
                            p -> p.getParamOrder() == null ? Integer.MAX_VALUE : p.getParamOrder()))
                    .map(p -> OntologyFunctionDTO.ParamDef.builder()
                            .paramName(p.getParamName())
                            .paramType(p.getParamType())
                            .paramSchema(p.getParamSchema())
                            .paramOrder(p.getParamOrder())
                            .description(p.getDescription())
                            .typeReferenceName(p.getTypeReferenceName())
                            .typeText(p.getTypeText())
                            .category(p.getCategory())
                            .fields(p.getFields())
                            .build())
                    .collect(Collectors.toList());
            // 旧版导入兼容：入参位置按 paramType 取
            var legacyInputs = paramDefs.stream()
                    .filter(p -> p.getCategory() == FunctionParamCategoryEnum.INPUT)
                    .map(p -> OntologyFunctionDTO.InputParam.builder()
                            .paramName(p.getParamName())
                            .paramType(StringUtils.defaultIfBlank(p.getTypeText(), p.getParamType() == null ? null : p.getParamType().name()))
                            .build())
                    .collect(Collectors.toList());
            result.add(OntologyFunctionDTO.builder()
                    .functionApi(function.getApi())
                    .version(function.getVersion())
                    .displayName(function.getDisplayName())
                    .description(function.getDescription())
                    .model(function.getModel())
                    .type(function.getType())
                    .language(function.getLanguage())
                    .publish(function.getPublish())
                    .status(function.getStatus())
                    .code(function.getCode())
                    .referenceName(function.getReferenceName())
                    .rateLimitConfig(function.getRateLimitConfig())
                    .parameters(paramDefs)
                    .inputParams(legacyInputs)
                    .build());
        }
        return result;
    }

    /**
     * 导出空间内的行为与行为树。绑定了未导出函数（容器算子）的行为跳过，引用了被跳过行为的行为树整棵跳过，
     * 保证导出文件导入后引用都能解析。
     */
    private List<OntologyActionExportDTO> exportActions(OntologySpace space,
                                                        List<ActionCategory> actionCategories,
                                                        Map<String, String> uidToDisplayName,
                                                        List<OntologyFunctionDTO> functions,
                                                        Map<String, String> propertyPathByUid,
                                                        Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        var actions = actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, space.getId())
                .orderByAsc(OntologyAction::getId));
        if (CollectionUtils.isEmpty(actions)) {
            return Lists.newArrayList();
        }
        var exportedFunctionApis = functions.stream()
                .map(OntologyFunctionDTO::getFunctionApi)
                .collect(Collectors.toSet());
        var exportedApis = new HashSet<String>();
        var candidates = Lists.<OntologyAction>newArrayList();
        for (var action : actions) {
            if (StringUtils.isNotBlank(action.getFunctionApi())
                    && !exportedFunctionApis.contains(action.getFunctionApi())) {
                log.warn("行为 {} 不导出：绑定的函数 {} 未随空间导出（容器算子或已删除）",
                        action.getApi(), action.getFunctionApi());
                continue;
            }
            candidates.add(action);
            exportedApis.add(action.getApi());
        }

        var categoryPathById = actionCategories.stream()
                .collect(Collectors.toMap(ActionCategory::getId, ActionCategory::getPath, (a, b) -> a));
        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, space.getId())
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
        var linkApiByUid = links.stream()
                .filter(link -> StringUtils.isNotBlank(link.getApiName()))
                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, OntologyLinkGroup::getApiName, (a, b) -> a));
        var linkNameByUid = links.stream()
                .filter(link -> link.getName() != null)
                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, OntologyLinkGroup::getName, (a, b) -> a));

        // 导出顺序：普通行为在前，行为树在后，两类各自按 id 先后
        var result = Lists.<OntologyActionExportDTO>newArrayList();
        for (var action : candidates) {
            if (action.getActionKind() == ActionKindEnum.TREE) {
                continue;
            }
            result.add(buildActionExport(action, categoryPathById, uidToDisplayName,
                    linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid));
        }
        for (var action : candidates) {
            if (action.getActionKind() != ActionKindEnum.TREE) {
                continue;
            }
            var treeExport = buildTreeExport(action, exportedApis, categoryPathById, uidToDisplayName,
                    linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid);
            if (treeExport != null) {
                result.add(treeExport);
            }
        }
        return result;
    }

    /**
     * 行为树导出前校验其引用的行为都在导出范围内，缺任何一条就整棵不导出。
     */
    private OntologyActionExportDTO buildTreeExport(OntologyAction action,
                                                    Set<String> exportedApis,
                                                    Map<Integer, String> categoryPathById,
                                                    Map<String, String> uidToDisplayName,
                                                    Map<String, String> linkApiByUid,
                                                    Map<String, String> linkNameByUid,
                                                    Map<String, String> propertyPathByUid,
                                                    Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        if (StringUtils.isNotBlank(action.getDefinition())) {
            var boundApis = new LinkedHashSet<String>();
            try {
                collectTreeActionApis(action.getApi(), jsonMapper.readTree(action.getDefinition()).path("roots"), boundApis);
            } catch (Exception e) {
                log.warn("行为树 {} 不导出：定义无法解析", action.getApi(), e);
                return null;
            }
            var missing = boundApis.stream().filter(api -> !exportedApis.contains(api))
                    .collect(Collectors.toList());
            if (!missing.isEmpty()) {
                log.warn("行为树 {} 不导出：引用的行为未导出（{}）", action.getApi(), String.join("、", missing));
                return null;
            }
        }
        return buildActionExport(action, categoryPathById, uidToDisplayName,
                linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid);
    }

    private OntologyActionExportDTO buildActionExport(OntologyAction action,
                                                      Map<Integer, String> categoryPathById,
                                                      Map<String, String> uidToDisplayName,
                                                      Map<String, String> linkApiByUid,
                                                      Map<String, String> linkNameByUid,
                                                      Map<String, String> propertyPathByUid,
                                                      Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        var dto = OntologyActionExportDTO.builder()
                .actionApi(action.getApi())
                .displayName(action.getDisplayName())
                .description(action.getDescription())
                .icon(action.getIcon())
                .actionKind(action.getActionKind())
                .status(action.getStatus())
                .categoryPath(action.getActionCategoryId() == null ? null : categoryPathById.get(action.getActionCategoryId()))
                .functionApi(action.getFunctionApi())
                .subjectType(action.getSubjectType())
                .operation(action.getActionOperation())
                .storageGroup(action.getStorageGroup())
                .ontologyNames(action.getOntologyUniqueIdentifier() == null ? null
                        : action.getOntologyUniqueIdentifier().stream()
                        .map(uidToDisplayName::get).filter(Objects::nonNull).collect(Collectors.toList()))
                .propertyPaths(action.getPropertyUniqueIdentifier() == null ? null
                        : action.getPropertyUniqueIdentifier().stream()
                        .map(propertyPathByUid::get).filter(Objects::nonNull).collect(Collectors.toList()))
                .build();
        dto.setMappingIns(exportActionMappings(action, uidToDisplayName, propertyPathByUid, propertyRefByUid));

        var link = actionLinkMapper.selectOne(new LambdaQueryWrapper<OntologyActionLink>()
                .eq(OntologyActionLink::getOntologyActionId, action.getId()));
        if (link != null) {
            dto.setLinkMapping(exportLinkMapping(link, linkApiByUid, linkNameByUid));
        }
        if (action.getSubjectType() == ActionSubjectTypeEnum.BASIC_FUNCTION) {
            dto.setBasicFunction(exportBasicFunction(action, uidToDisplayName, propertyRefByUid));
        }
        if (action.getActionKind() == ActionKindEnum.TREE) {
            dto.setTreeDefinition(translateTreeDefinition(action.getDefinition(), uidToDisplayName, propertyPathByUid));
        }
        return dto;
    }

    private List<OntologyActionExportDTO.MappingRow> exportActionMappings(OntologyAction action,
                                                                          Map<String, String> uidToDisplayName,
                                                                          Map<String, String> propertyPathByUid,
                                                                          Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        var mappings = actionMappingInMapper.selectList(new LambdaQueryWrapper<OntologyActionMappingIn>()
                .eq(OntologyActionMappingIn::getOntologyActionId, action.getId())
                .orderByAsc(OntologyActionMappingIn::getId));
        if (CollectionUtils.isEmpty(mappings)) {
            return null;
        }
        // 函数参数按参数名跨空间对应，导出时把参数 id 换成参数名
        var functionParamIds = mappings.stream().map(OntologyActionMappingIn::getFunctionParamId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Long, String> paramNameById = new HashMap<>();
        if (!functionParamIds.isEmpty()) {
            paramNameById = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
                            .in(FunctionParamPO::getId, functionParamIds))
                    .stream().filter(p -> p.getId() != null && p.getParamName() != null)
                    .collect(Collectors.toMap(FunctionParamPO::getId, FunctionParamPO::getParamName, (a, b) -> a));
        }
        var rows = Lists.<OntologyActionExportDTO.MappingRow>newArrayList();
        for (var mapping : mappings) {
            var row = OntologyActionExportDTO.MappingRow.builder()
                    .functionParamName(mapping.getFunctionParamId() == null ? null
                            : paramNameById.get(mapping.getFunctionParamId()))
                    .functionParamExpression(mapping.getFunctionParamExpression())
                    .parameterName(mapping.getParameterName())
                    .sourceType(mapping.getSourceType())
                    .sourceConfig(mapping.getSourceConfig())
                    .paramPath(mapping.getParamPath())
                    .rowLimit(mapping.getRowLimit())
                    .outputMode(mapping.getOutputMode())
                    .ontologyName(mapping.getOntologyUniqueIdentifier() == null ? null
                            : uidToDisplayName.get(mapping.getOntologyUniqueIdentifier()))
                    .property(propertyRefByUid.get(mapping.getPropertyUniqueIdentifier()))
                    .build();
            // List 取值来源是一组属性唯一标识，换成属性引用；解析不了就保留原始配置
            if (mapping.getSourceType() == ActionParamSourceEnum.LIST && StringUtils.isNotBlank(mapping.getSourceConfig())) {
                var refs = exportListSourceProperties(mapping.getSourceConfig(), propertyRefByUid);
                if (refs != null) {
                    row.setSourceConfig(null);
                    row.setSourceProperties(refs);
                }
            }
            rows.add(row);
        }
        return rows;
    }

    private List<OntologyActionExportDTO.PropertyRef> exportListSourceProperties(
            String sourceConfig, Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        List<String> propertyIds;
        try {
            propertyIds = jsonMapper.readValue(sourceConfig, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            log.warn("List 取值来源无法解析，按原始配置导出", e);
            return null;
        }
        var refs = Lists.<OntologyActionExportDTO.PropertyRef>newArrayList();
        for (var propertyId : propertyIds) {
            var ref = propertyRefByUid.get(propertyId);
            if (ref == null) {
                return null;
            }
            refs.add(ref);
        }
        return refs;
    }

    private OntologyActionExportDTO.LinkMapping exportLinkMapping(OntologyActionLink link,
                                                                  Map<String, String> linkApiByUid,
                                                                  Map<String, String> linkNameByUid) {
        List<VisibilityWindow> windows = null;
        if (StringUtils.isNotBlank(link.getTimeWindows())) {
            try {
                windows = jsonMapper.readValue(link.getTimeWindows(), new TypeReference<List<VisibilityWindow>>() {
                });
            } catch (Exception e) {
                log.warn("行为关联关系的持续时段无法解析：{}", link.getOntologyLinkUniqueIdentifier(), e);
            }
        }
        return OntologyActionExportDTO.LinkMapping.builder()
                .ontologyLinkApiName(linkApiByUid.get(link.getOntologyLinkUniqueIdentifier()))
                .ontologyLinkName(linkNameByUid.get(link.getOntologyLinkUniqueIdentifier()))
                .ontologyLinkParamExpression(link.getOntologyLinkParamExpression())
                .targetStatus(link.getTargetStatus())
                .visibilityWindows(windows)
                .build();
    }

    private OntologyActionExportDTO.BasicFunction exportBasicFunction(
            OntologyAction action,
            Map<String, String> uidToDisplayName,
            Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
        if (StringUtils.isBlank(action.getBasicFunctionConfig())) {
            return null;
        }
        ActionBasicFunctionConfig config;
        try {
            config = jsonMapper.readValue(action.getBasicFunctionConfig(), ActionBasicFunctionConfig.class);
        } catch (Exception e) {
            log.warn("行为 {} 的基础函数配置无法解析，按空配置导出", action.getApi(), e);
            return null;
        }
        var builder = OntologyActionExportDTO.BasicFunction.builder()
                .ontologyNames(config.getOntologyIdentifiers() == null ? null
                        : config.getOntologyIdentifiers().stream().map(uidToDisplayName::get)
                        .filter(Objects::nonNull).collect(Collectors.toList()))
                .mode(config.getMode())
                .aggFunc(config.getAggFunc())
                .targetField(config.getTargetField())
                .selectFields(config.getSelectFields())
                .pageNum(config.getPageNum())
                .pageSize(config.getPageSize())
                .filters(config.getFilters());
        var writeBack = config.getWriteBack();
        if (writeBack != null) {
            var bindings = Lists.<OntologyActionExportDTO.FieldBinding>newArrayList();
            if (writeBack.getBindings() != null) {
                for (var binding : writeBack.getBindings()) {
                    var propertyRef = propertyRefByUid.get(binding.getTargetPropertyIdentifier());
                    if (propertyRef == null) {
                        log.warn("行为 {} 的基础函数写回属性 {} 不存在，跳过该列", action.getApi(),
                                binding.getTargetPropertyIdentifier());
                        continue;
                    }
                    bindings.add(OntologyActionExportDTO.FieldBinding.builder()
                            .sourceField(binding.getSourceField())
                            .targetPropertyName(propertyRef.getPropertyName())
                            .build());
                }
            }
            builder.writeBack(OntologyActionExportDTO.WriteBack.builder()
                    .targetOntologyName(writeBack.getTargetOntologyIdentifier() == null ? null
                            : uidToDisplayName.get(writeBack.getTargetOntologyIdentifier()))
                    .targetStorageGroup(writeBack.getTargetStorageGroup())
                    .bindings(bindings)
                    .build());
        }
        return builder.build();
    }

    /**
     * 行为树定义里的对象/属性引用换成名称（导出）或换回唯一标识（导入）。
     * 只翻译已知位置：黑板的对象/属性绑定，行为节点出参回传的键与入参取上游出参的值；
     * 其余键（kind、config 等结构键）不在映射表里，原样保留。
     */
    private String translateTreeDefinition(String definition,
                                           Map<String, String> objectRefs,
                                           Map<String, String> propertyRefs) {
        if (StringUtils.isBlank(definition)) {
            return definition;
        }
        JsonNode root;
        try {
            root = jsonMapper.readTree(definition);
        } catch (Exception e) {
            log.warn("行为树定义无法解析，按原文导出", e);
            return definition;
        }
        if (root == null || !root.isObject()) {
            return definition;
        }
        var blackboard = root.path("blackboard");
        if (blackboard.isArray()) {
            for (var item : blackboard) {
                if (!item.isObject()) {
                    continue;
                }
                translateTextField((ObjectNode) item, "bindObjectIdentifier", objectRefs);
                translateTextField((ObjectNode) item, "bindPropertyUniqueIdentifier", propertyRefs);
            }
        }
        translateTreeNodeBindings(root.path("roots"), propertyRefs);
        try {
            return jsonMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.warn("行为树定义无法重新序列化，按原文导出", e);
            return definition;
        }
    }

    private void translateTextField(ObjectNode object, String field, Map<String, String> refs) {
        var value = object.get(field);
        if (value == null || !value.isTextual()) {
            return;
        }
        var mapped = refs.get(value.asText());
        if (mapped != null && !mapped.equals(value.asText())) {
            object.put(field, mapped);
        }
    }

    private void translateTreeNodeBindings(JsonNode nodes, Map<String, String> propertyRefs) {
        if (nodes == null || !nodes.isArray()) {
            return;
        }
        for (var node : nodes) {
            if (!node.isObject()) {
                continue;
            }
            var config = node.get("config");
            if (config != null && config.isObject()) {
                translateTreeActionBindings((ObjectNode) config, propertyRefs);
            }
            translateTreeNodeBindings(node.get("children"), propertyRefs);
        }
    }

    private void translateTreeActionBindings(ObjectNode config, Map<String, String> propertyRefs) {
        var outputBindings = config.get("outputBindings");
        if (outputBindings != null && outputBindings.isObject()) {
            var bindings = (ObjectNode) outputBindings;
            var keys = new ArrayList<String>();
            bindings.fieldNames().forEachRemaining(keys::add);
            for (var key : keys) {
                var mapped = propertyRefs.get(key);
                if (mapped != null && !mapped.equals(key)) {
                    var value = bindings.get(key);
                    bindings.remove(key);
                    bindings.set(mapped, value);
                }
            }
        }
        var inputBindings = config.get("inputBindings");
        if (inputBindings != null && inputBindings.isObject()) {
            inputBindings.fields().forEachRemaining(entry -> {
                var binding = entry.getValue();
                if (binding != null && binding.isObject()) {
                    translateTextField((ObjectNode) binding, "output", propertyRefs);
                }
            });
        }
    }

    private ActionCategoryCreateParam buildActionCategoryTree(List<ActionCategory> categories) {
        if (CollectionUtils.isEmpty(categories)) {
            return null;
        }
        var root = categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
                .findFirst().orElse(null);
        if (root == null) {
            return null;
        }
        return ActionCategoryCreateParam.builder()
                .parentId(root.getParentId())
                .name(root.getName())
                .children(buildActionCategoryChildren(root.getId(), categories))
                .build();
    }

    private List<CategoryNode> buildActionCategoryChildren(Integer parentId, List<ActionCategory> categories) {
        return categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
                .sorted(java.util.Comparator.comparing(ActionCategory::getId))
                .map(c -> CategoryNode.builder()
                        .name(c.getName())
                        .children(buildActionCategoryChildren(c.getId(), categories))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 导出空间内启用对象之间的关系（含关系分类路径与实例关系边）。
     *
     * <p>端点对象已停用/已删除的关系不导出，否则导入后无法还原。
     * 实例关系边仅在 INSTANCE 导出模式下采集，SCHEMA 模式不查图库。</p>
     */
    private List<OntologyLinkDTO> exportOntologyLinks(OntologySpace space,
                                                      List<OntologyLinkCategory> linkCategories,
                                                      Map<String, String> uidToDisplayName,
                                                      OntologyExportTypeEnum exportType) {
        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, space.getId())
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
        if (CollectionUtils.isEmpty(links)) {
            return Lists.newArrayList();
        }
        var categoryPathMap = linkCategories.stream()
                .collect(Collectors.toMap(OntologyLinkCategory::getId, OntologyLinkCategory::getPath, (a, b) -> a));
        var withInstances = exportType == OntologyExportTypeEnum.INSTANCE;
        return links.stream()
                .filter(link -> uidToDisplayName.containsKey(link.getOntologyUniqueIdentifierFrom())
                        && uidToDisplayName.containsKey(link.getOntologyUniqueIdentifierTo()))
                .map(link -> OntologyLinkDTO.builder()
                        .name(link.getName())
                        .apiName(link.getApiName())
                        .description(link.getDescription())
                        .type(link.getType())
                        .ontologyNameFrom(uidToDisplayName.get(link.getOntologyUniqueIdentifierFrom()))
                        .ontologyNameTo(uidToDisplayName.get(link.getOntologyUniqueIdentifierTo()))
                        .categoryPath(link.getCategoryId() == null ? null : categoryPathMap.get(link.getCategoryId()))
                        .entityRelations(withInstances
                                ? entityService.exportEntityRelations(link.getUniqueIdentifier()) : null)
                        .build())
                .collect(Collectors.toList());
    }

    private OntologyLinkCategoryCreateParam buildLinkCategoryTree(List<OntologyLinkCategory> categories) {
        if (CollectionUtils.isEmpty(categories)) {
            return null;
        }
        var root = categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
                .findFirst().orElse(null);
        if (root == null) {
            return null;
        }
        return OntologyLinkCategoryCreateParam.builder()
                .parentId(root.getParentId())
                .name(root.getName())
                .children(buildLinkCategoryChildren(root.getId(), categories))
                .build();
    }

    private List<CategoryNode> buildLinkCategoryChildren(Integer parentId, List<OntologyLinkCategory> categories) {
        return categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
                .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
                .map(c -> CategoryNode.builder()
                        .name(c.getName())
                        .children(buildLinkCategoryChildren(c.getId(), categories))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 导入空间下的对象关系：端点对象显示名称与关系分类路径均需在导入完成后才存在，故由导入流程最后调用。
     *
     * <p>先同步两端对象的图节点，实例关系边需要有节点才能落位；导出文件带了实例关系边时，
     * 按「导出主键 → 新主键」映射把这些边原样写到新关系上（状态与时间窗不变），未点亮的实例对不建边。</p>
     */
    private void importOntologyLinks(Integer spaceId,
                                     List<OntologyLinkDTO> links,
                                     Map<String, Map<String, Object>> pkMappingByOntologyName) {
        if (CollectionUtils.isEmpty(links)) {
            return;
        }
        var uidByDisplayName = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getOntologySpaceId, spaceId)
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
                .stream().collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
        var linkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId));
        var categoryIdByPath = linkCategories.stream()
                .collect(Collectors.toMap(OntologyLinkCategory::getPath, OntologyLinkCategory::getId, (a, b) -> a));
        //取关系根分类的id，路径找不到时兜底挂到根下
        Integer linkRootCategoryId = linkCategories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
                .map(OntologyLinkCategory::getId)
                .findFirst().orElse(null);
        // 实例关系边以两端节点为端点，同一对象的节点只同步一次
        Set<String> nodeSynced = new HashSet<>();
        for (var link : links) {
            var fromUid = uidByDisplayName.get(link.getOntologyNameFrom());
            var toUid = uidByDisplayName.get(link.getOntologyNameTo());
            if (fromUid == null || toUid == null) {
                log.warn("关系 {} 导入跳过：端点对象不存在，from={}, to={}", link.getName(), link.getOntologyNameFrom(), link.getOntologyNameTo());
                continue;
            }
            //无论导入文件是否带实例关系边都同步节点：后续行为函数与手动激活落边都要有节点可做端点
            Stream.of(fromUid, toUid).filter(nodeSynced::add).forEach(entityService::createEntityNodes);
            var entityRelations = link.getEntityRelations();
            var withEntityRelations = CollectionUtils.isNotEmpty(entityRelations);
            Integer linkCategoryId = null;
            if (StringUtils.isNotBlank(link.getCategoryPath())) {
                linkCategoryId = categoryIdByPath.get(link.getCategoryPath());
                if (linkCategoryId == null) {
                    log.warn("关系 {} 导入：分类路径 {} 在目标空间不存在，兜底挂到根分类下",
                            link.getName(), link.getCategoryPath());
                    linkCategoryId = linkRootCategoryId;
                }
            }
            var linkUid = ontologyLinkGroupService.createLink(new OntologyLinkCreateParam()
                    .setName(link.getName())
                    .setApiName(StringUtils.defaultIfBlank(link.getApiName(), "relation_" + IdGenerator.generateUUID()))
                    .setDescription(link.getDescription())
                    .setType(link.getType() == null ? OntologyLinkTypeEnum.OTHER : link.getType())
                    .setOntologyUniqueIdentifierFrom(fromUid)
                    .setOntologyUniqueIdentifierTo(toUid)
                    .setCategoryId(linkCategoryId)
                    .setSpaceId(spaceId));
            if (withEntityRelations) {
                entityService.importEntityRelations(linkUid, entityRelations,
                        pkMappingByOntologyName.get(link.getOntologyNameFrom()),
                        pkMappingByOntologyName.get(link.getOntologyNameTo()));
            }
        }
    }

    /**
     * 导入空间函数：容器算子不导入（导出侧已排除，这里再挡一次），api+version 已存在则跳过。
     */
    private void importSpaceFunctions(Integer spaceId, List<OntologyFunctionDTO> functions) {
        if (CollectionUtils.isEmpty(functions)) {
            return;
        }
        for (var source : functions) {
            try {
                importOneFunction(spaceId, source);
            } catch (Exception e) {
                log.warn("函数 {} 导入失败：{}", source == null ? null : source.getFunctionApi(), e.getMessage(), e);
            }
        }
    }

    private void importOneFunction(Integer spaceId, OntologyFunctionDTO source) {
        if (source == null || StringUtils.isBlank(source.getFunctionApi()) || source.getType() == null) {
            return;
        }
        if (source.getType() == FunctionTypeEnum.CONTAINER) {
            log.warn("函数 {} 导入跳过：容器算子不随空间导入", source.getFunctionApi());
            return;
        }
        var version = StringUtils.defaultIfBlank(source.getVersion(), "1.0.0");
        var exists = functionMapper.selectCount(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, spaceId)
                .eq(Function::getApi, source.getFunctionApi())
                .eq(Function::getVersion, version));
        if (exists > 0) {
            log.info("函数 {} {} 已存在，跳过导入", source.getFunctionApi(), version);
            return;
        }
        var function = Function.builder()
                .api(source.getFunctionApi())
                .version(version)
                .displayName(StringUtils.defaultIfBlank(source.getDisplayName(), source.getFunctionApi()))
                .description(source.getDescription())
                .type(source.getType())
                .model(source.getModel())
                .language(source.getType() == FunctionTypeEnum.CUSTOMIZE ? source.getLanguage() : null)
                .code(source.getCode())
                .referenceName(source.getReferenceName())
                .rateLimitConfig(source.getRateLimitConfig())
                .publish(source.getPublish() == null ? FunctionConstant.PUBLISH_UNPUBLISHED : source.getPublish())
                .status(source.getStatus() == null ? Status.ENABLE.getValue() : source.getStatus())
                .ontologySpaceId(spaceId)
                .build();
        functionMapper.insert(function);
        if (CollectionUtils.isEmpty(source.getParameters())) {
            return;
        }
        for (var param : source.getParameters()) {
            functionParamMapper.insert(FunctionParamPO.builder()
                    .functionId(function.getId())
                    .paramName(param.getParamName())
                    .paramType(param.getParamType())
                    .paramSchema(param.getParamSchema())
                    .paramOrder(param.getParamOrder())
                    .description(param.getDescription())
                    .typeReferenceName(param.getTypeReferenceName())
                    .typeText(param.getTypeText())
                    .category(param.getCategory())
                    .fields(param.getFields())
                    .build());
        }
    }

    /**
     * 导入行为分类树：按路径幂等合并到空间的行为分类根"全部"下，已存在的同路径节点直接复用。
     */
    private void importActionCategories(Integer spaceId, ActionCategoryCreateParam tree) {
        if (tree == null || StringUtils.isBlank(tree.getName())) {
            return;
        }
        var rootId = createDefaultActionCategoryRoot(spaceId);
        var existing = new ArrayList<>(actionCategoryService.getCategoryList(spaceId));
        var rootPath = existing.stream()
                .filter(c -> rootId.equals(c.getId()))
                .map(ActionCategory::getPath)
                .findFirst().orElse("全部");
        // 顶层是自动创建的根"全部"时只导入子节点，避免嵌套出"全部/全部"
        List<CategoryNode> topNodes;
        if ("全部".equals(tree.getName())) {
            topNodes = tree.getChildren() == null ? Lists.newArrayList() : tree.getChildren();
        } else {
            topNodes = Lists.newArrayList(CategoryNode.builder()
                    .name(tree.getName())
                    .children(tree.getChildren())
                    .build());
        }
        for (var node : topNodes) {
            ensureActionCategory(spaceId, rootId, rootPath, node, existing);
        }
    }

    private void ensureActionCategory(Integer spaceId, Integer parentId, String parentPath,
                                      CategoryNode node, List<ActionCategory> existing) {
        if (node == null || StringUtils.isBlank(node.getName())) {
            return;
        }
        var path = parentPath + "/" + node.getName();
        var current = existing.stream().filter(c -> path.equals(c.getPath())).findFirst().orElse(null);
        if (current == null) {
            current = ActionCategory.builder()
                    .ontologySpaceId(spaceId)
                    .name(node.getName())
                    .parentId(parentId)
                    .path(path)
                    .build();
            actionCategoryService.save(current);
            existing.add(current);
        }
        if (node.getChildren() != null) {
            for (var child : node.getChildren()) {
                ensureActionCategory(spaceId, current.getId(), path, child, existing);
            }
        }
    }

    /**
     * 导入空间行为与行为树：对象、属性、关系、函数参数都按名称在目标空间重新解析。
     * 行为 api 在空间内唯一，已存在则跳过；普通行为先导入，行为树随后导入。
     */
    private void importSpaceActions(Integer spaceId, List<OntologyActionExportDTO> actions) {
        if (CollectionUtils.isEmpty(actions)) {
            return;
        }
        var metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, spaceId)
                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        var objectUidByName = metas.stream()
                .filter(m -> m.getDisplayName() != null)
                .collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
        var objectApiByUid = metas.stream()
                .filter(m -> m.getApiName() != null)
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));

        Map<String, String> propertyUidByRef = new HashMap<>();
        Map<String, String> propertyUidByPath = new HashMap<>();
        if (!metas.isEmpty()) {
            var properties = ontologyPropertyService.list(new LambdaQueryWrapper<OntologyProperty>()
                    .in(OntologyProperty::getOntologyUniqueIdentifier, objectApiByUid.keySet())
                    .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
            for (var property : properties) {
                if (StringUtils.isBlank(property.getApiName())) {
                    continue;
                }
                propertyUidByRef.put(propertyRefKey(property.getOntologyUniqueIdentifier(), property.getApiName()),
                        property.getUniqueIdentifier());
                var objectApiName = objectApiByUid.get(property.getOntologyUniqueIdentifier());
                if (StringUtils.isNotBlank(objectApiName)) {
                    propertyUidByPath.put(objectApiName + "." + property.getApiName(), property.getUniqueIdentifier());
                }
            }
        }

        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
        var linkUidByApi = new HashMap<String, String>();
        var linkUidByName = new HashMap<String, String>();
        for (var link : links) {
            if (StringUtils.isNotBlank(link.getApiName())) {
                linkUidByApi.put(link.getApiName(), link.getUniqueIdentifier());
            }
            if (StringUtils.isNotBlank(link.getName())) {
                linkUidByName.putIfAbsent(link.getName(), link.getUniqueIdentifier());
            }
        }

        var rootCategoryId = createDefaultActionCategoryRoot(spaceId);
        var categoryIdByPath = actionCategoryService.getCategoryList(spaceId).stream()
                .collect(Collectors.toMap(ActionCategory::getPath, ActionCategory::getId, (a, b) -> a));
        var functionParamsByApi = loadFunctionParamsByApi(spaceId);

        var ordered = Lists.<OntologyActionExportDTO>newArrayList();
        actions.stream().filter(a -> a != null && a.getActionKind() != ActionKindEnum.TREE).forEach(ordered::add);
        actions.stream().filter(a -> a != null && a.getActionKind() == ActionKindEnum.TREE).forEach(ordered::add);
        for (var dto : ordered) {
            try {
                importOneAction(spaceId, dto, objectUidByName, propertyUidByRef, propertyUidByPath,
                        linkUidByApi, linkUidByName, rootCategoryId, categoryIdByPath, functionParamsByApi);
            } catch (Exception e) {
                log.warn("行为 {} 导入失败：{}", dto.getActionApi(), e.getMessage(), e);
            }
        }
    }

    private String propertyRefKey(String ontologyUid, String propertyApiName) {
        return (ontologyUid == null ? "" : ontologyUid) + "\u0000" + propertyApiName;
    }

    /**
     * 取目标空间内每个函数 api 最新版本的参数行，行为入参/出参按参数名重新对应到新参数 id。
     */
    private Map<String, List<FunctionParamPO>> loadFunctionParamsByApi(Integer spaceId) {
        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, spaceId));
        Map<String, Function> latestByApi = new HashMap<>();
        for (var function : functions) {
            var current = latestByApi.get(function.getApi());
            if (current == null || isNewerFunction(function, current)) {
                latestByApi.put(function.getApi(), function);
            }
        }
        var result = new HashMap<String, List<FunctionParamPO>>();
        if (latestByApi.isEmpty()) {
            return result;
        }
        var functionIds = latestByApi.values().stream().map(Function::getId).collect(Collectors.toList());
        var paramsByFunction = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
                        .in(FunctionParamPO::getFunctionId, functionIds))
                .stream().collect(Collectors.groupingBy(FunctionParamPO::getFunctionId));
        latestByApi.forEach((api, function) ->
                result.put(api, paramsByFunction.getOrDefault(function.getId(), Lists.newArrayList())));
        return result;
    }

    private void importOneAction(Integer spaceId, OntologyActionExportDTO dto,
                                 Map<String, String> objectUidByName,
                                 Map<String, String> propertyUidByRef,
                                 Map<String, String> propertyUidByPath,
                                 Map<String, String> linkUidByApi,
                                 Map<String, String> linkUidByName,
                                 Integer rootCategoryId,
                                 Map<String, Integer> categoryIdByPath,
                                 Map<String, List<FunctionParamPO>> functionParamsByApi) {
        if (StringUtils.isBlank(dto.getActionApi()) || dto.getActionKind() == null) {
            return;
        }
        var exists = actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, spaceId)
                .eq(OntologyAction::getApi, dto.getActionApi()));
        if (exists > 0) {
            log.warn("行为 {} 导入跳过：目标空间已存在同 api 行为", dto.getActionApi());
            return;
        }
        var categoryId = StringUtils.isBlank(dto.getCategoryPath())
                ? rootCategoryId
                : categoryIdByPath.getOrDefault(dto.getCategoryPath(), rootCategoryId);

        var mountUids = new ArrayList<String>();
        if (dto.getOntologyNames() != null) {
            for (var name : dto.getOntologyNames()) {
                var uid = objectUidByName.get(name);
                if (uid != null) {
                    mountUids.add(uid);
                } else {
                    log.warn("行为 {} 挂载的对象 {} 在目标空间不存在，跳过该对象", dto.getActionApi(), name);
                }
            }
        }
        var propertyUids = new ArrayList<String>();
        if (dto.getPropertyPaths() != null) {
            for (var path : dto.getPropertyPaths()) {
                var uid = propertyUidByPath.get(path);
                if (uid != null) {
                    propertyUids.add(uid);
                }
            }
        }

        String definition = null;
        if (dto.getActionKind() == ActionKindEnum.TREE) {
            if (StringUtils.isBlank(dto.getTreeDefinition())) {
                log.warn("行为树 {} 导入跳过：导出文件缺少行为树定义", dto.getActionApi());
                return;
            }
            definition = translateTreeDefinition(dto.getTreeDefinition(), objectUidByName, propertyUidByPath);
            var boundApis = new LinkedHashSet<String>();
            try {
                collectTreeActionApis(dto.getActionApi(), jsonMapper.readTree(definition).path("roots"), boundApis);
            } catch (Exception e) {
                log.warn("行为树 {} 导入跳过：定义无法解析", dto.getActionApi(), e);
                return;
            }
            // 树节点按行为 api 引用，引用的行为没有落库时整棵树不导入，避免树上留下无法执行的节点
            var missingApis = boundApis.stream()
                    .filter(api -> actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
                            .eq(OntologyAction::getOntologySpaceId, spaceId)
                            .eq(OntologyAction::getApi, api)) == 0)
                    .collect(Collectors.toList());
            if (!missingApis.isEmpty()) {
                log.warn("行为树 {} 导入跳过：引用的行为在目标空间不存在（{}）",
                        dto.getActionApi(), String.join("、", missingApis));
                return;
            }
        }
        String basicFunctionConfig = null;
        ActionOutputModeEnum outputMode = null;
        if (dto.getSubjectType() == ActionSubjectTypeEnum.BASIC_FUNCTION) {
            basicFunctionConfig = buildBasicFunctionConfig(dto.getActionApi(), dto.getBasicFunction(),
                    objectUidByName, propertyUidByRef);
            var hasWriteBack = dto.getBasicFunction() != null && dto.getBasicFunction().getWriteBack() != null;
            outputMode = hasWriteBack ? ActionOutputModeEnum.WRITE_PROPERTY : ActionOutputModeEnum.RESULT_ONLY;
        }

        var action = OntologyAction.builder()
                .api(dto.getActionApi())
                .displayName(StringUtils.defaultIfBlank(dto.getDisplayName(), dto.getActionApi()))
                .description(dto.getDescription())
                .icon(dto.getIcon())
                .actionKind(dto.getActionKind())
                .actionOperation(dto.getOperation())
                .subjectType(dto.getSubjectType())
                .functionApi(dto.getFunctionApi())
                .storageGroup(dto.getStorageGroup())
                .outputMode(outputMode)
                .status(dto.getStatus() == null ? ActionStatusEnum.DRAFT.getValue() : dto.getStatus())
                .actionCategoryId(categoryId)
                .ontologySpaceId(spaceId)
                .ontologyUniqueIdentifier(mountUids)
                .propertyUniqueIdentifier(propertyUids)
                .definition(definition)
                .basicFunctionConfig(basicFunctionConfig)
                .build();
        actionMapper.insert(action);

        importActionMappings(action, dto, objectUidByName, propertyUidByRef, functionParamsByApi);
        if (dto.getLinkMapping() != null) {
            importActionLink(action, dto.getLinkMapping(), linkUidByApi, linkUidByName);
        }
    }

    private void importActionMappings(OntologyAction action, OntologyActionExportDTO dto,
                                      Map<String, String> objectUidByName,
                                      Map<String, String> propertyUidByRef,
                                      Map<String, List<FunctionParamPO>> functionParamsByApi) {
        if (CollectionUtils.isEmpty(dto.getMappingIns())) {
            return;
        }
        for (var row : dto.getMappingIns()) {
            if (row == null) {
                continue;
            }
            Long functionParamId = null;
            if (StringUtils.isNotBlank(row.getFunctionParamName())) {
                functionParamId = resolveFunctionParamId(
                        functionParamsByApi.get(dto.getFunctionApi()), row.getFunctionParamName(),
                        row.getOutputMode() != null);
                if (functionParamId == null) {
                    log.warn("行为 {} 的函数参数 {} 在目标空间找不到，跳过该绑定行",
                            dto.getActionApi(), row.getFunctionParamName());
                    continue;
                }
            }
            String propertyUid = null;
            if (row.getProperty() != null) {
                var objectUid = objectUidByName.get(row.getProperty().getOntologyName());
                propertyUid = propertyUidByRef.get(propertyRefKey(objectUid, row.getProperty().getPropertyName()));
                if (propertyUid == null) {
                    log.warn("行为 {} 绑定的属性 {}.{} 在目标空间不存在，按未绑定写入",
                            dto.getActionApi(), row.getProperty().getOntologyName(), row.getProperty().getPropertyName());
                }
            }
            String objectUid = null;
            if (StringUtils.isNotBlank(row.getOntologyName())) {
                objectUid = objectUidByName.get(row.getOntologyName());
            }
            var sourceConfig = row.getSourceConfig();
            if (row.getSourceType() == ActionParamSourceEnum.LIST && CollectionUtils.isNotEmpty(row.getSourceProperties())) {
                var propertyIds = new ArrayList<String>();
                for (var ref : row.getSourceProperties()) {
                    var uid = propertyUidByRef.get(propertyRefKey(
                            objectUidByName.get(ref.getOntologyName()), ref.getPropertyName()));
                    if (uid != null) {
                        propertyIds.add(uid);
                    }
                }
                sourceConfig = writeJson(propertyIds);
            }
            actionMappingInMapper.insert(OntologyActionMappingIn.builder()
                    .ontologyActionId(action.getId())
                    .functionParamId(functionParamId)
                    .functionParamExpression(row.getFunctionParamExpression())
                    .parameterName(row.getParameterName())
                    .propertyUniqueIdentifier(propertyUid)
                    .sourceType(row.getSourceType())
                    .sourceConfig(sourceConfig)
                    .paramPath(row.getParamPath())
                    .rowLimit(row.getRowLimit())
                    .outputMode(row.getOutputMode())
                    .ontologyUniqueIdentifier(objectUid)
                    .build());
        }
    }

    private Long resolveFunctionParamId(List<FunctionParamPO> params, String paramName, boolean output) {
        if (CollectionUtils.isEmpty(params)) {
            return null;
        }
        var candidates = params.stream()
                .filter(p -> paramName.equals(p.getParamName()))
                .collect(Collectors.toList());
        if (candidates.isEmpty()) {
            return null;
        }
        // 出参行落在出参参数上，入参行落在入参参数上；同名时按期望的方向优先
        var expected = output ? FunctionParamCategoryEnum.OUTPUT : FunctionParamCategoryEnum.INPUT;
        return candidates.stream()
                .filter(p -> p.getCategory() == expected)
                .findFirst()
                .orElse(candidates.get(0))
                .getId();
    }

    private void importActionLink(OntologyAction action, OntologyActionExportDTO.LinkMapping linkMapping,
                                  Map<String, String> linkUidByApi, Map<String, String> linkUidByName) {
        String linkUid = null;
        if (StringUtils.isNotBlank(linkMapping.getOntologyLinkApiName())) {
            linkUid = linkUidByApi.get(linkMapping.getOntologyLinkApiName());
        }
        if (linkUid == null && StringUtils.isNotBlank(linkMapping.getOntologyLinkName())) {
            linkUid = linkUidByName.get(linkMapping.getOntologyLinkName());
        }
        if (linkUid == null) {
            log.warn("行为 {} 关联的关系 {} 在目标空间不存在，跳过关系绑定",
                    action.getApi(), StringUtils.defaultIfBlank(linkMapping.getOntologyLinkName(),
                            linkMapping.getOntologyLinkApiName()));
            return;
        }
        String timeWindows = null;
        if (linkMapping.getVisibilityWindows() != null) {
            timeWindows = writeJson(linkMapping.getVisibilityWindows());
        }
        actionLinkMapper.insert(OntologyActionLink.builder()
                .ontologyActionId(action.getId())
                .ontologyLinkUniqueIdentifier(linkUid)
                .ontologyLinkParamExpression(linkMapping.getOntologyLinkParamExpression())
                .targetStatus(linkMapping.getTargetStatus())
                .timeWindows(timeWindows)
                .build());
    }

    private String buildBasicFunctionConfig(String actionApi, OntologyActionExportDTO.BasicFunction source,
                                            Map<String, String> objectUidByName,
                                            Map<String, String> propertyUidByRef) {
        if (source == null) {
            return null;
        }
        var configBuilder = ActionBasicFunctionConfig.builder()
                .mode(source.getMode())
                .aggFunc(source.getAggFunc())
                .targetField(source.getTargetField())
                .selectFields(source.getSelectFields())
                .filters(source.getFilters());
        // 分页缺省沿用配置类的默认值（1/10），不把导出时的 null 覆盖进去
        if (source.getPageNum() != null) {
            configBuilder.pageNum(source.getPageNum());
        }
        if (source.getPageSize() != null) {
            configBuilder.pageSize(source.getPageSize());
        }
        var config = configBuilder.build();
        if (source.getOntologyNames() != null) {
            var ontologyIds = new ArrayList<String>();
            for (var name : source.getOntologyNames()) {
                var uid = objectUidByName.get(name);
                if (uid != null) {
                    ontologyIds.add(uid);
                }
            }
            config.setOntologyIdentifiers(ontologyIds);
        }
        var writeBack = source.getWriteBack();
        if (writeBack != null) {
            var targetUid = writeBack.getTargetOntologyName() == null ? null
                    : objectUidByName.get(writeBack.getTargetOntologyName());
            if (targetUid == null) {
                log.warn("行为 {} 的基础函数回写目标对象 {} 在目标空间不存在，回写配置不导入",
                        actionApi, writeBack.getTargetOntologyName());
                return writeJson(config);
            }
            var bindings = new ArrayList<ActionBasicFunctionConfig.FieldBinding>();
            if (writeBack.getBindings() != null) {
                for (var binding : writeBack.getBindings()) {
                    var propertyUid = propertyUidByRef.get(propertyRefKey(targetUid, binding.getTargetPropertyName()));
                    if (propertyUid == null) {
                        log.warn("行为 {} 的基础函数回写属性 {} 在目标对象上不存在，跳过该列",
                                actionApi, binding.getTargetPropertyName());
                        continue;
                    }
                    bindings.add(ActionBasicFunctionConfig.FieldBinding.builder()
                            .sourceField(binding.getSourceField())
                            .targetPropertyIdentifier(propertyUid)
                            .build());
                }
            }
            config.setWriteBack(ActionBasicFunctionConfig.WriteBack.builder()
                    .targetOntologyIdentifier(targetUid)
                    .targetStorageGroup(writeBack.getTargetStorageGroup())
                    .bindings(bindings)
                    .build());
        }
        return writeJson(config);
    }

    private String writeJson(Object value) {
        try {
            return jsonMapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new BusinessException("行为配置序列化失败", HttpStatus.BAD_REQUEST);
        }
    }

    private OntologyCategoryCreateParam buildOntologyCategoryTree(List<OntologyCategory> categories) {
        if (CollectionUtils.isEmpty(categories)) {
            return null;
        }
        var root = categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
                .findFirst().orElse(null);
        if (root == null) {
            return null;
        }
        return OntologyCategoryCreateParam.builder()
                .parentId(root.getParentId())
                .name(root.getName())
                .children(buildOntologyCategoryChildren(root.getId(), categories))
                .build();
    }

    private List<CategoryNode> buildOntologyCategoryChildren(Integer parentId, List<OntologyCategory> categories) {
        return categories.stream()
                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
                .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
                .map(c -> CategoryNode.builder()
                        .name(c.getName())
                        .children(buildOntologyCategoryChildren(c.getId(), categories))
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 查询对象的属性分类树根节点（创建对象时已默认生成）。
     */
    private Integer getPropertyCategoryRoot(String ontologyUniqueIdentifier) {
        var root = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
                .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
                .eq(PropertyCategory::getParentId, 0));
        PreconditionUtils.checkNotNull(root, "属性分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
        return root.getId();
    }

    /**
     * 查询空间的关系分类树根节点（创建空间时已默认生成）。
     */
    private Integer getLinkCategoryRoot(Integer spaceId) {
        var root = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
                .eq(OntologyLinkCategory::getParentId, 0));

        PreconditionUtils.checkNotNull(root, "关系分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
        return root.getId();
    }

    /**
     * 查询空间的对象（本地对象）分类树根节点（创建空间时已默认生成）。
     */
    private Integer getOntologyCategoryRoot(Integer spaceId) {
        var root = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
                .eq(OntologyCategory::getOntologySpaceId, spaceId)
                .eq(OntologyCategory::getParentId, 0));
        PreconditionUtils.checkNotNull(root, "对象分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
        return root.getId();
    }

    // ===================== 子空间创建（原 OntologySubspaceServiceImpl 合并至此） =====================

    @Override
    @Transactional(transactionManager = "chainedTransactionManager", rollbackFor = Exception.class)
    public OntologySubspaceCreateVO createSubspace(OntologySubspaceCreateParam param) {
        // 1. 校验父空间
        var parentSpace = spaceMapper.selectById(param.getParentSpaceId());
        PreconditionUtils.checkNotNull(parentSpace, "父空间不存在", HttpStatus.BAD_REQUEST);

        // 2. 校验子空间名称/apiName 不重复
        checkSpaceNameConflict(param.getDisplayName(), param.getApiName());

        // 3. 预查并校验源对象
        var sourceOntologyIds = param.getSelectedOntologies().stream()
                .map(OntologySubspaceCreateParam.OntologySelection::getSourceOntologyUniqueIdentifier)
                .collect(Collectors.toList());
        var sourceMetas = metaMapper.selectList(
                new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getOntologySpaceId, param.getParentSpaceId())
                        .in(OntologyMeta::getUniqueIdentifier, sourceOntologyIds)
                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
        PreconditionUtils.checkArgument(sourceMetas.size() == sourceOntologyIds.size(),
                "选中的对象不存在或已停用", HttpStatus.BAD_REQUEST);
        var sourceMetaMap = sourceMetas.stream()
                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v));

        // 4. 创建子空间（type=主题/子空间，同时记录创建用户名）
        var spaceId = doCreateSpace(OntologySpaceCreateParam.builder()
                .displayName(param.getDisplayName())
                .apiName(param.getApiName())
                .description(param.getDescription())
                .iconUrl(param.getIconUrl())
                .build(), SpaceTypeEnum.TOPIC.getValue());

        // 4.1 拷贝父空间的对象分类树与关系分类树（含多级）到子空间，并记录  映射
        Integer newOntologyCatRoot = getOntologyCategoryRoot(spaceId);
        Integer newLinkCatRoot = getLinkCategoryRoot(spaceId);
        Map<Integer, Integer> ontologyCatMap = copyOntologyCategoryTree(param.getParentSpaceId(), spaceId);
        Map<Integer, Integer> linkCatMap = copyLinkCategoryTree(param.getParentSpaceId(), spaceId);

        // 5. 复制对象、属性、实例
        Map<String, String> ontologyMapping = new HashMap<>();
        Map<String, String> propertyMapping = new HashMap<>();
        //新对象唯一标识 -> 「导出主键 → 新主键」映射，第 6 步复制关系边时落位用
        Map<String, Map<String, Object>> pkMappingByNewOntologyUid = new HashMap<>();
        for (var ontologySelection : param.getSelectedOntologies()) {
            var sourceMeta = sourceMetaMap.get(ontologySelection.getSourceOntologyUniqueIdentifier());
            var targetOntCat = resolveCategory(ontologyCatMap, sourceMeta.getOntologyCategoryId(), newOntologyCatRoot);
            var newOntologyId = createOntologyInSubspace(spaceId, sourceMeta, targetOntCat);
            ontologyMapping.put(sourceMeta.getUniqueIdentifier(), newOntologyId);

            var sourceProps = propertyMapper.selectList(
                    new LambdaQueryWrapper<OntologyProperty>()
                            .eq(OntologyProperty::getOntologyUniqueIdentifier, sourceMeta.getUniqueIdentifier())
                            .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
            var sourcePropMap = sourceProps.stream()
                    .collect(Collectors.toMap(OntologyProperty::getUniqueIdentifier, v -> v));

            var selectedPropIds = ontologySelection.getSelectedProperties().stream()
                    .map(OntologySubspaceCreateParam.PropertySelection::getSourcePropertyUniqueIdentifier)
                    .collect(Collectors.toList());
            var absentPropIds = selectedPropIds.stream()
                    .filter(id -> !sourcePropMap.containsKey(id))
                    .collect(Collectors.toList());
            if (!absentPropIds.isEmpty()) {
                throw new BusinessException("选中的属性不存在：" + absentPropIds.stream()
                        .map(id -> propertyName(param.getParentSpaceId(), id))
                        .collect(Collectors.joining("、")), HttpStatus.BAD_REQUEST);
            }

            var newPropRoot = getPropertyCategoryRoot(newOntologyId);
            Map<Integer, Integer> propCatMap = copyPropertyCategoryTree(sourceMeta.getUniqueIdentifier(), newOntologyId);
            // 收集配置了筛选条件的属性（按源属性 apiName 匹配导出实例中的属性键值），用于导入实例时过滤
            var instanceFilters = new ArrayList<InstancePropertyFilter>();
            for (var propSelection : ontologySelection.getSelectedProperties()) {
                var sourceProp = sourcePropMap.get(propSelection.getSourcePropertyUniqueIdentifier());
                var targetPropCat = resolveCategory(propCatMap, sourceProp.getPropertyCategoryId(), newPropRoot);
                var newPropId = createPropertyInSubspace(newOntologyId, sourceProp, targetPropCat);
                propertyMapping.put(sourceProp.getUniqueIdentifier(), newPropId);
                savePropertyFilter(spaceId, newOntologyId, sourceProp.getUniqueIdentifier(), newPropId, propSelection.getFilter());
                if (propSelection.getFilter() != null && propSelection.getFilter().getOp() != null) {
                    instanceFilters.add(new InstancePropertyFilter(sourceProp.getApiName(), propSelection.getFilter()));
                }
            }

            // 自动绑定数据源并创建实体表
            var bindResult = ontologyPropertyService.autoBindDatasource(newOntologyId);
            if (bindResult != null && CollectionUtils.isNotEmpty(bindResult.getBlockedItems())) {
                // 未绑定数据源的属性不会建列，下一步 importInstances 会直接丢弃这些属性的实例值
                log.warn("子空间对象{}属性自动关联数据源部分跳过，未绑定属性的实例值不会写入实体表：{}", newOntologyId, bindResult.getMessage());
            }

            // 导入实例（先按显式勾选主键过滤，再按属性筛选条件过滤实例；筛选条件元数据仍由 savePropertyFilter 写入新表）
            pkMappingByNewOntologyUid.put(newOntologyId, importInstances(sourceMeta.getUniqueIdentifier(), newOntologyId,
                    ontologySelection.getSelectedInstancePrimaryKeys(), instanceFilters));

            // 同步导入的实例到 ArangoDB 图（node 集合）：本步补齐“实例数据”，
            // 第 6 步复制的实例关系边以两端节点为端点，后续行为函数与手动激活落边同样依赖节点存在。
            entityService.createEntityNodes(newOntologyId);

        }

        // 6. 复制关系
        Map<String, String> linkMapping = new HashMap<>();
        if (CollectionUtils.isNotEmpty(param.getSelectedLinks())) {
            var sourceLinkIds = param.getSelectedLinks().stream()
                    .map(OntologySubspaceCreateParam.LinkSelection::getSourceLinkUniqueIdentifier)
                    .collect(Collectors.toList());
            var sourceLinks = linkMapper.selectList(
                    new LambdaQueryWrapper<OntologyLinkGroup>()
                            .eq(OntologyLinkGroup::getOntologySpaceId, param.getParentSpaceId())
                            .in(OntologyLinkGroup::getUniqueIdentifier, sourceLinkIds)
                            .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
            PreconditionUtils.checkArgument(sourceLinks.size() == sourceLinkIds.size(),
                    "选中的关系不存在或已停用", HttpStatus.BAD_REQUEST);
            var sourceLinkMap = sourceLinks.stream()
                    .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, v -> v));

            for (var linkSelection : param.getSelectedLinks()) {
                var sourceLink = sourceLinkMap.get(linkSelection.getSourceLinkUniqueIdentifier());
                var newFromId = ontologyMapping.get(sourceLink.getOntologyUniqueIdentifierFrom());
                var newToId = ontologyMapping.get(sourceLink.getOntologyUniqueIdentifierTo());
                if (StringUtils.isBlank(newFromId) || StringUtils.isBlank(newToId)) {
                    throw new BusinessException("关系两端对象未被选中："
                            + linkName(param.getParentSpaceId(), sourceLink.getUniqueIdentifier()), HttpStatus.BAD_REQUEST);
                }

                var targetLinkCat = resolveCategory(linkCatMap, sourceLink.getCategoryId(), newLinkCatRoot);
                var newLinkId = createLinkInSubspace(spaceId, sourceLink, newFromId, newToId, linkSelection,
                        targetLinkCat, pkMappingByNewOntologyUid);
                linkMapping.put(sourceLink.getUniqueIdentifier(), newLinkId);
            }
        }

        // 7. 复制选中的函数，再复制选中的行为。行为参数要落到新函数的参数 id 上
        var functionParamMapping = copySelectedFunctions(param.getParentSpaceId(), spaceId, param.getSelectedFunctionApis());
        copySelectedActions(param.getParentSpaceId(), spaceId, param.getSelectedActionIds(),
                ontologyMapping, propertyMapping, linkMapping, functionParamMapping);

        return OntologySubspaceCreateVO.builder()
                .spaceId(spaceId)
                .ontologyMapping(ontologyMapping)
                .linkMapping(linkMapping)
                .build();
    }

    /**
     * 把父空间里选中的脚本函数、外部 API 函数复制到新主题。
     * 每个 api 只复制最新版本，并返回旧参数 id 到新参数 id 的映射，供行为入参改绑。
     */
    private Map<Long, Long> copySelectedFunctions(Integer parentSpaceId, Integer newSpaceId, List<String> selectedFunctionApis) {
        var apis = distinctSelectionIds(selectedFunctionApis);
        Map<Long, Long> paramMapping = new HashMap<>();
        if (apis.isEmpty()) {
            return paramMapping;
        }
        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
                .eq(Function::getOntologySpaceId, parentSpaceId)
                .in(Function::getApi, apis));
        Map<String, Function> latest = new HashMap<>();
        for (var function : functions) {
            var current = latest.get(function.getApi());
            if (current == null || isNewerFunction(function, current)) {
                latest.put(function.getApi(), function);
            }
        }
        var missing = apis.stream().filter(api -> !latest.containsKey(api)).collect(Collectors.toList());
        PreconditionUtils.checkArgument(missing.isEmpty(),
                "选中的函数不存在：" + String.join("、", missing), HttpStatus.BAD_REQUEST);
        for (var api : apis) {
            var source = latest.get(api);
            PreconditionUtils.checkArgument(source.getType() == FunctionTypeEnum.CUSTOMIZE
                            || source.getType() == FunctionTypeEnum.EXTERNAL,
                    "主题只能选择脚本函数或外部API函数：" + api, HttpStatus.BAD_REQUEST);
            var copy = new Function();
            BeanUtils.copyProperties(source, copy);
            copy.setId(null);
            copy.setCreateTime(null);
            copy.setUpdateTime(null);
            copy.setOntologySpaceId(newSpaceId);
            functionMapper.insert(copy);

            var params = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
                    .eq(FunctionParamPO::getFunctionId, source.getId()));
            for (var param : params) {
                var paramCopy = new FunctionParamPO();
                BeanUtils.copyProperties(param, paramCopy);
                var oldId = param.getId();
                paramCopy.setId(null);
                paramCopy.setCreateTime(null);
                paramCopy.setUpdateTime(null);
                paramCopy.setFunctionId(copy.getId());
                functionParamMapper.insert(paramCopy);
                paramMapping.put(oldId, paramCopy.getId());
            }
        }
        return paramMapping;
    }

    private boolean isNewerFunction(Function candidate, Function current) {
        int compared = FunctionServiceImpl.compareVersion(
                candidate.getVersion() == null ? "" : candidate.getVersion(),
                current.getVersion() == null ? "" : current.getVersion());
        if (compared != 0) {
            return compared > 0;
        }
        return candidate.getId() != null && (current.getId() == null || candidate.getId() > current.getId());
    }

    /**
     * 把父空间里选中的已发布行为复制到新主题，挂到新主题的行为分类根上。
     * 传入的是行为 id（ontology_action.id）。
     * 对象、属性、关系、函数参数都改绑到本次新建的副本，这样行为列表和分类树能直接看到它们。
     */
    private void copySelectedActions(Integer parentSpaceId, Integer newSpaceId, List<Long> selectedActionIds,
                                     Map<String, String> ontologyMapping, Map<String, String> propertyMapping,
                                     Map<String, String> linkMapping, Map<Long, Long> functionParamMapping) {
        if (CollectionUtils.isEmpty(selectedActionIds)) {
            return;
        }
        var ids = selectedActionIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        var actions = actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, parentSpaceId)
                .eq(OntologyAction::getStatus, ActionStatusEnum.PUBLISHED.getValue())
                .in(OntologyAction::getId, ids));
        Map<Long, OntologyAction> byId = new HashMap<>();
        for (var action : actions) {
            if (action.getId() != null) {
                byId.putIfAbsent(action.getId(), action);
            }
        }
        var missing = ids.stream().filter(id -> !byId.containsKey(id)).collect(Collectors.toList());
        if (!missing.isEmpty()) {
            throw new BusinessException("选中的行为不存在或未发布：" + missing.stream()
                    .map(id -> actionApi(parentSpaceId, id))
                    .collect(Collectors.joining("、")), HttpStatus.BAD_REQUEST);
        }
        var categoryId = createDefaultActionCategoryRoot(newSpaceId);
        // 行为树节点按行为 api 引用，先把行为复制完并收集行为 api，再校验并复制行为树
        var selectedActionApis = new HashSet<String>();
        for (var id : ids) {
            var action = byId.get(id);
            if (action.getActionKind() != ActionKindEnum.TREE) {
                copyOneAction(action, parentSpaceId, newSpaceId, categoryId,
                        ontologyMapping, propertyMapping, linkMapping, functionParamMapping);
                selectedActionApis.add(action.getApi());
            }
        }
        for (var id : ids) {
            var action = byId.get(id);
            if (action.getActionKind() == ActionKindEnum.TREE) {
                copyOneTree(action, parentSpaceId, newSpaceId, categoryId,
                        ontologyMapping, propertyMapping, selectedActionApis);
            }
        }
    }

    /**
     * 复制行为树：definition 原样保留节点与表达式，只做两件事——校验节点绑定的行为都已选中，
     * 把黑板里对象属性来源的绑定改到新对象/新属性上。
     */
    private void copyOneTree(OntologyAction source, Integer parentSpaceId, Integer newSpaceId, Integer categoryId,
                             Map<String, String> ontologyMapping, Map<String, String> propertyMapping,
                             Set<String> selectedActionApis) {
        var definition = remapTreeDefinition(source, parentSpaceId, ontologyMapping, propertyMapping, selectedActionApis);
        var copy = new OntologyAction();
        BeanUtils.copyProperties(source, copy);
        copy.setId(null);
        copy.setCreateTime(null);
        copy.setUpdateTime(null);
        copy.setOntologySpaceId(newSpaceId);
        copy.setActionCategoryId(categoryId);
        copy.setOntologyUniqueIdentifier(remapIdentifiers(source.getOntologyUniqueIdentifier(), ontologyMapping,
                "行为树 " + source.getApi() + " 挂载的对象未被选中：", id -> ontologyName(parentSpaceId, id)));
        copy.setPropertyUniqueIdentifier(remapIdentifiers(source.getPropertyUniqueIdentifier(), propertyMapping,
                "行为树 " + source.getApi() + " 引用的属性未被选中：", id -> propertyName(parentSpaceId, id)));
        copy.setDefinition(definition);
        actionMapper.insert(copy);
    }

    private String remapTreeDefinition(OntologyAction tree, Integer parentSpaceId, Map<String, String> ontologyMapping,
                                       Map<String, String> propertyMapping, Set<String> selectedActionApis) {
        PreconditionUtils.checkArgument(StringUtils.isNotBlank(tree.getDefinition()),
                "行为树定义为空：" + tree.getApi(), HttpStatus.BAD_REQUEST);
        JsonNode root;
        try {
            root = jsonMapper.readTree(tree.getDefinition());
        } catch (Exception e) {
            throw new BusinessException("行为树定义无法解析：" + tree.getApi(), HttpStatus.BAD_REQUEST);
        }
        PreconditionUtils.checkArgument(root != null && root.isObject(),
                "行为树定义无法解析：" + tree.getApi(), HttpStatus.BAD_REQUEST);

        var boundApis = new LinkedHashSet<String>();
        collectTreeActionApis(tree.getApi(), root.path("roots"), boundApis);
        var absent = boundApis.stream()
                .filter(api -> !selectedActionApis.contains(api))
                .sorted()
                .collect(Collectors.toList());
        PreconditionUtils.checkArgument(absent.isEmpty(),
                "行为树 " + tree.getApi() + " 引用的行为未被选中：" + String.join("、", absent), HttpStatus.BAD_REQUEST);

        var blackboard = root.path("blackboard");
        if (blackboard.isArray()) {
            for (var item : blackboard) {
                if (!item.isObject()) {
                    continue;
                }
                var objectId = textOrNull(item.get("bindObjectIdentifier"));
                var propertyId = textOrNull(item.get("bindPropertyUniqueIdentifier"));
                if (StringUtils.isBlank(objectId) && StringUtils.isBlank(propertyId)) {
                    continue;
                }
                var objectNode = (ObjectNode) item;
                if (StringUtils.isNotBlank(objectId)) {
                    objectNode.put("bindObjectIdentifier", requireMapped(ontologyMapping, objectId,
                            "行为树 " + tree.getApi() + " 黑板绑定的对象未被选中：", id -> ontologyName(parentSpaceId, id)));
                }
                if (StringUtils.isNotBlank(propertyId)) {
                    objectNode.put("bindPropertyUniqueIdentifier", requireMapped(propertyMapping, propertyId,
                            "行为树 " + tree.getApi() + " 黑板绑定的属性未被选中：", id -> propertyName(parentSpaceId, id)));
                }
            }
        }
        try {
            return jsonMapper.writeValueAsString(root);
        } catch (Exception e) {
            throw new BusinessException("行为树定义无法保存：" + tree.getApi(), HttpStatus.BAD_REQUEST);
        }
    }

    private void collectTreeActionApis(String treeApi, JsonNode nodes, Set<String> apis) {
        if (nodes == null || !nodes.isArray()) {
            return;
        }
        for (var node : nodes) {
            if (!node.isObject()) {
                continue;
            }
            if ("ACTION".equals(textOrNull(node.get("kind")))) {
                var boundApi = textOrNull(node.path("config").get("actionApi"));
                PreconditionUtils.checkArgument(StringUtils.isNotBlank(boundApi),
                        "行为树 " + treeApi + " 存在未绑定行为的行为节点", HttpStatus.BAD_REQUEST);
                apis.add(boundApi);
            }
            collectTreeActionApis(treeApi, node.path("children"), apis);
        }
    }

    private String textOrNull(JsonNode node) {
        return node == null || node.isNull() ? null : node.asText();
    }

    private void copyOneAction(OntologyAction source, Integer parentSpaceId, Integer newSpaceId, Integer categoryId,
                               Map<String, String> ontologyMapping, Map<String, String> propertyMapping,
                               Map<String, String> linkMapping, Map<Long, Long> functionParamMapping) {
        if (StringUtils.isNotBlank(source.getFunctionApi())) {
            var copiedFunction = functionMapper.selectCount(new LambdaQueryWrapper<Function>()
                    .eq(Function::getOntologySpaceId, newSpaceId)
                    .eq(Function::getApi, source.getFunctionApi()));
            PreconditionUtils.checkArgument(copiedFunction > 0,
                    "行为绑定的函数未选中：" + source.getFunctionApi(), HttpStatus.BAD_REQUEST);
        }
        var copy = new OntologyAction();
        BeanUtils.copyProperties(source, copy);
        copy.setId(null);
        copy.setCreateTime(null);
        copy.setUpdateTime(null);
        copy.setOntologySpaceId(newSpaceId);
        copy.setActionCategoryId(categoryId);
        copy.setOntologyUniqueIdentifier(remapIdentifiers(source.getOntologyUniqueIdentifier(), ontologyMapping,
                "行为 " + source.getApi() + " 挂载的对象未被选中：", id -> ontologyName(parentSpaceId, id)));
        // 属性引用也随绑定改到本节点的属性上，否则删源空间属性会被新主题的行为误拦
        copy.setPropertyUniqueIdentifier(remapIdentifiers(source.getPropertyUniqueIdentifier(), propertyMapping,
                "行为 " + source.getApi() + " 引用的属性未被选中：", id -> propertyName(parentSpaceId, id)));
        actionMapper.insert(copy);

        var mappings = actionMappingInMapper.selectList(new LambdaQueryWrapper<OntologyActionMappingIn>()
                .eq(OntologyActionMappingIn::getOntologyActionId, source.getId()));
        for (var mapping : mappings) {
            var mappingCopy = new OntologyActionMappingIn();
            BeanUtils.copyProperties(mapping, mappingCopy);
            mappingCopy.setId(null);
            mappingCopy.setCreateTime(null);
            mappingCopy.setUpdateTime(null);
            mappingCopy.setOntologyActionId(copy.getId());
            if (StringUtils.isNotBlank(mapping.getPropertyUniqueIdentifier())) {
                mappingCopy.setPropertyUniqueIdentifier(requireMapped(propertyMapping,
                        mapping.getPropertyUniqueIdentifier(),
                        "行为 " + source.getApi() + " 引用的属性未被选中：", id -> propertyName(parentSpaceId, id)));
            }
            if (StringUtils.isNotBlank(mapping.getOntologyUniqueIdentifier())) {
                mappingCopy.setOntologyUniqueIdentifier(requireMapped(ontologyMapping,
                        mapping.getOntologyUniqueIdentifier(),
                        "行为 " + source.getApi() + " 引用的对象未被选中：", id -> ontologyName(parentSpaceId, id)));
            }
            if (mapping.getFunctionParamId() != null) {
                var newParamId = functionParamMapping.get(mapping.getFunctionParamId());
                if (newParamId == null) {
                    throw new BusinessException("行为 " + source.getApi() + " 的函数参数无法对应到已选函数："
                            + functionParamName(mapping.getFunctionParamId()), HttpStatus.BAD_REQUEST);
                }
                mappingCopy.setFunctionParamId(newParamId);
            }
            if (mapping.getSourceType() == ActionParamSourceEnum.LIST) {
                mappingCopy.setSourceConfig(remapListSourceConfig(mapping.getSourceConfig(), propertyMapping,
                        parentSpaceId, source.getApi()));
            }
            actionMappingInMapper.insert(mappingCopy);
        }

        var link = actionLinkMapper.selectOne(new LambdaQueryWrapper<OntologyActionLink>()
                .eq(OntologyActionLink::getOntologyActionId, source.getId()));
        if (link != null) {
            var linkCopy = new OntologyActionLink();
            BeanUtils.copyProperties(link, linkCopy);
            linkCopy.setId(null);
            linkCopy.setCreateTime(null);
            linkCopy.setUpdateTime(null);
            linkCopy.setOntologyActionId(copy.getId());
            linkCopy.setOntologyLinkUniqueIdentifier(requireMapped(linkMapping,
                    link.getOntologyLinkUniqueIdentifier(),
                    "行为 " + source.getApi() + " 关联的关系未被选中：", id -> linkName(parentSpaceId, id)));
            actionLinkMapper.insert(linkCopy);
        }
    }

    private List<String> remapIdentifiers(List<String> sourceIds, Map<String, String> mapping, String missingMessage) {
        return remapIdentifiers(sourceIds, mapping, missingMessage, UnaryOperator.identity());
    }

    /**
     * 与上一个方法相同，但缺失项的报错里用 labeller 给出可读名称，不把唯一标识甩给用户。
     */
    private List<String> remapIdentifiers(List<String> sourceIds, Map<String, String> mapping,
                                          String missingMessage, UnaryOperator<String> labeller) {
        if (CollectionUtils.isEmpty(sourceIds)) {
            return new ArrayList<>();
        }
        var remapped = new ArrayList<String>();
        for (var id : sourceIds) {
            if (StringUtils.isBlank(id)) {
                continue;
            }
            remapped.add(requireMapped(mapping, id, missingMessage, labeller));
        }
        return remapped;
    }

    private String requireMapped(Map<String, String> mapping, String sourceId, String missingMessage) {
        return requireMapped(mapping, sourceId, missingMessage, UnaryOperator.identity());
    }

    private String requireMapped(Map<String, String> mapping, String sourceId, String missingMessage,
                                 UnaryOperator<String> labeller) {
        var target = mapping.get(sourceId);
        if (target == null) {
            throw new BusinessException(missingMessage + labeller.apply(sourceId), HttpStatus.BAD_REQUEST);
        }
        return target;
    }

    private String ontologyName(Integer parentSpaceId, String uniqueIdentifier) {
        var metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getOntologySpaceId, parentSpaceId)
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier));
        return metas.stream()
                .map(OntologyMeta::getDisplayName)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(uniqueIdentifier);
    }

    /**
     * 属性名在不同对象间可重复，报错里带上所属对象名称，形如「导弹.经度」。
     */
    private String propertyName(Integer parentSpaceId, String uniqueIdentifier) {
        var properties = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
                .eq(OntologyProperty::getUniqueIdentifier, uniqueIdentifier));
        return properties.stream()
                .map(property -> {
                    var name = StringUtils.isNotBlank(property.getDisplayName())
                            ? property.getDisplayName() : property.getApiName();
                    if (StringUtils.isBlank(name)) {
                        return null;
                    }
                    var ontologyName = ontologyName(parentSpaceId, property.getOntologyUniqueIdentifier());
                    return StringUtils.equals(ontologyName, property.getOntologyUniqueIdentifier())
                            ? name : ontologyName + "." + name;
                })
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(uniqueIdentifier);
    }

    private String linkName(Integer parentSpaceId, String uniqueIdentifier) {
        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getOntologySpaceId, parentSpaceId)
                .eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier));
        return links.stream()
                .map(OntologyLinkGroup::getName)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(uniqueIdentifier);
    }

    /**
     * 草稿或本空间内的行为按 api 报出，彻底查不到的才退回 id。
     */
    private String actionApi(Integer parentSpaceId, Long actionId) {
        var actions = actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
                .eq(OntologyAction::getOntologySpaceId, parentSpaceId)
                .eq(OntologyAction::getId, actionId));
        return actions.stream()
                .map(OntologyAction::getApi)
                .filter(StringUtils::isNotBlank)
                .findFirst()
                .orElse(String.valueOf(actionId));
    }

    /**
     * 函数参数名形如「函数api.参数名」，便于定位要补选的函数。
     */
    private String functionParamName(Long paramId) {
        var param = functionParamMapper.selectById(paramId);
        if (param == null) {
            return String.valueOf(paramId);
        }
        var function = param.getFunctionId() == null ? null : functionMapper.selectById(param.getFunctionId());
        var paramName = StringUtils.isNotBlank(param.getParamName()) ? param.getParamName() : param.getTypeReferenceName();
        var functionApi = function == null ? null : function.getApi();
        if (StringUtils.isBlank(functionApi)) {
            return StringUtils.isBlank(paramName) ? String.valueOf(paramId) : paramName;
        }
        return StringUtils.isBlank(paramName) ? functionApi : functionApi + "." + paramName;
    }

    private String remapListSourceConfig(String sourceConfig, Map<String, String> propertyMapping,
                                         Integer parentSpaceId, String actionApi) {
        if (StringUtils.isBlank(sourceConfig)) {
            return sourceConfig;
        }
        List<String> ids;
        try {
            ids = jsonMapper.readValue(sourceConfig, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            throw new BusinessException("行为 " + actionApi + " 的 List 入参无法解析", HttpStatus.BAD_REQUEST);
        }
        var remapped = new ArrayList<String>();
        for (var id : ids) {
            remapped.add(requireMapped(propertyMapping, id, "行为 " + actionApi + " 引用的属性未被选中：",
                    propertyId -> propertyName(parentSpaceId, propertyId)));
        }
        try {
            return jsonMapper.writeValueAsString(remapped);
        } catch (Exception e) {
            throw new BusinessException("行为 " + actionApi + " 的 List 入参无法保存", HttpStatus.BAD_REQUEST);
        }
    }

    private List<String> distinctSelectionIds(List<String> raw) {
        if (CollectionUtils.isEmpty(raw)) {
            return List.of();
        }
        var ids = new LinkedHashSet<String>();
        for (var item : raw) {
            if (StringUtils.isBlank(item)) {
                continue;
            }
            for (var part : item.split(",")) {
                if (StringUtils.isNotBlank(part)) {
                    ids.add(part.trim());
                }
            }
        }
        return new ArrayList<>(ids);
    }

    private void checkSpaceNameConflict(String displayName, String apiName) {
        var exist = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
                .eq(OntologySpace::getDisplayName, displayName)
                .or().eq(OntologySpace::getApiName, apiName));
        PreconditionUtils.checkArgument(exist == null, "空间显示名称或api名称已存在", HttpStatus.BAD_REQUEST);
    }

    private String createOntologyInSubspace(Integer spaceId, OntologyMeta sourceMeta, Integer targetCategoryId) {
        var metaParam = OntologyMetaCreateParam.builder()
                .displayName(sourceMeta.getDisplayName())
                .apiName(sourceMeta.getApiName())
                .description(sourceMeta.getDescription())
                .iconUrl(sourceMeta.getIcon())
                .categoryId(targetCategoryId)
                .spaceId(spaceId)
                .build();
        return ontologyMetaService.createOntology(metaParam, OntologySourceEnum.TOPIC_COPY);
    }

    private String createPropertyInSubspace(String ontologyIdentifier, OntologyProperty sourceProp, Integer categoryId) {
        var propertyParam = OntologyPropertyCreateParam.builder()
                .ontologyIdentifier(ontologyIdentifier)
                .displayName(sourceProp.getDisplayName())
                .apiName(sourceProp.getApiName())
                .description(sourceProp.getDescription())
                .dataType(sourceProp.getPropertyType())
                .isPrimaryKey(sourceProp.getIsPrimaryKey() != null && sourceProp.getIsPrimaryKey() == 1)
                .isTitleKey(sourceProp.getIsTitleKey() != null && sourceProp.getIsTitleKey() == 1)
                .defaultValue(sourceProp.getDefaultValue())
                .storageGroup(StringUtils.defaultString(sourceProp.getStorageGroup(), "main"))
                .categoryId(categoryId)
                .build();
        ontologyPropertyService.createProperty(propertyParam);

        var newProp = propertyMapper.selectOne(
                new LambdaQueryWrapper<OntologyProperty>()
                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier)
                        .eq(OntologyProperty::getApiName, sourceProp.getApiName()));
        PreconditionUtils.checkNotNull(newProp, "属性创建失败：" + sourceProp.getApiName(), HttpStatus.INTERNAL_SERVER_ERROR);
        return newProp.getUniqueIdentifier();
    }

    private void savePropertyFilter(Integer spaceId, String ontologyId, String sourcePropId,
                                    String newPropId, OntologySubspaceCreateParam.PropertyFilterConfig filter) {
        if (filter == null) {
            return;
        }
        var entity = SubspacePropertyFilter.builder()
                .spaceId(spaceId)
                .ontologyUniqueIdentifier(ontologyId)
                .propertyUniqueIdentifier(newPropId)
                .sourcePropertyUniqueIdentifier(sourcePropId)
                .filterOp(filter.getOp() != null ? filter.getOp().name() : null)
                .dataType(filter.getDataType() != null ? filter.getDataType().name() : null)
                .status(Status.ENABLE.getValue())
                .build();
        try {
            Object v = filter.getValue();
            if (v instanceof Collection || v instanceof Object[]) {
                // 多值 op（IN / BETWEEN 等）：前端把数组放进 value，按 JSON 数组存储，如 ["福特","通用"] 或 [10, 20]
                Collection<?> coll = (v instanceof Collection)
                        ? (Collection<?>) v
                        : Arrays.asList((Object[]) v);
                if (!coll.isEmpty()) {
                    entity.setFilterValue(jsonMapper.writeValueAsString(coll));
                }
            } else if (v != null) {
                // 单值 op（EQ / NEQ / LIKE / GT / GE / LT / LE）：直接存原始值，不做 JSON 字符串序列化，
                // 避免对单字符串多包一层双引号（LIKE "驱逐舰" 应存成 驱逐舰 而非 "驱逐舰"）
                entity.setFilterValue(String.valueOf(v));
            }
        } catch (Exception e) {
            throw new BusinessException("筛选条件序列化失败：" + e.getMessage(), HttpStatus.BAD_REQUEST);
        }
        subspacePropertyFilterMapper.insert(entity);
    }

    /**
     * 按勾选主键与属性筛选条件导入父空间实例。
     *
     * @return 导出主键到新主键的映射，供关系边落位；无实例导入时为空 map
     */
    private Map<String, Object> importInstances(String sourceOntologyId, String newOntologyId,
                                                List<Object> selectedPrimaryKeys,
                                                List<InstancePropertyFilter> propertyFilters) {
        var exported = entityService.exportInstances(sourceOntologyId);
        if (CollectionUtils.isEmpty(exported.getNodes())) {
            return new HashMap<>();
        }
        var nodes = exported.getNodes();


        if (CollectionUtils.isNotEmpty(selectedPrimaryKeys)) {
            var selectedPkSet = selectedPrimaryKeys.stream()
                    .filter(Objects::nonNull)
                    .map(String::valueOf)
                    .collect(Collectors.toSet());
            nodes = nodes.stream()
                    .filter(n -> n.getPrimaryKey() != null
                            && selectedPkSet.contains(String.valueOf(n.getPrimaryKey())))
                    .collect(Collectors.toList());
        }

        // 按属性筛选条件过滤实例：实例所有已配置的条件均命中才保留（多条件间为 AND）
        if (CollectionUtils.isNotEmpty(propertyFilters)) {
            nodes = nodes.stream()
                    .filter(n -> matchesFilters(n, propertyFilters))
                    .collect(Collectors.toList());
        }

        if (CollectionUtils.isEmpty(nodes)) {
            log.info("子空间实例导入：过滤后无匹配实例，sourceOntologyId={}", sourceOntologyId);
            return new HashMap<>();
        }

        var instances = OntologyInstancesExportDTO.builder().nodes(nodes).build();
        return entityService.importInstances(newOntologyId, instances);
    }

    private boolean matchesFilters(EntityNodeExportDTO node, List<InstancePropertyFilter> filters) {
        var properties = node.getProperties();
        for (var f : filters) {
            var value = properties == null ? null : properties.get(f.getApiName());
            if (!matchesFilter(value, f.getFilter())) {
                return false;
            }
        }
        return true;
    }

    /**
     * 判断单个实例属性值是否命中筛选条件。
     *
     * <p>一对多属性值为 List 时，任一元素命中即视为命中；值无法按筛选配置类型解析时视为不命中；
     * APPLY 为函数型表达式，仅作为元数据保存，不参与实例过滤。</p>
     */
    private boolean matchesFilter(Object value, OntologySubspaceCreateParam.PropertyFilterConfig filter) {
        QueryOpEnum op = filter.getOp();
        if (op == QueryOpEnum.IS_NULL) {
            return value == null;
        }
        if (op == QueryOpEnum.IS_NOT_NULL) {
            return value != null;
        }
        if (value == null) {
            return false;
        }
        if (op == QueryOpEnum.APPLY) {
            log.warn("属性筛选条件 op=APPLY 暂不参与实例过滤，默认放行：value={}", filter.getValue());
            return true;
        }
        if (value instanceof Collection) {
            Collection<?> values = (Collection<?>) value;
            if (CollectionUtils.isEmpty(values)) {
                return false;
            }
            return values.stream().anyMatch(v -> evaluateOp(op, v, filter));
        }
        return evaluateOp(op, value, filter);
    }

    private boolean evaluateOp(QueryOpEnum op, Object value,
                               OntologySubspaceCreateParam.PropertyFilterConfig filter) {
        OntologyDataTypeEnum dataType = filter.getDataType();
        Object raw = filter.getValue();
        List<?> operands;
        if (raw instanceof Collection) {
            operands = new ArrayList<>((Collection<?>) raw);
        } else if (raw instanceof Object[]) {
            operands = Arrays.asList((Object[]) raw);
        } else {
            operands = raw == null ? new ArrayList<>() : List.of(raw);
        }
        switch (op) {
            case EQ:
                return compareValue(dataType, value, operands.get(0)) == 0;
            case NE:
                return compareValue(dataType, value, operands.get(0)) != 0;
            case GT:
                return compareValue(dataType, value, operands.get(0)) > 0;
            case GE:
                return compareValue(dataType, value, operands.get(0)) >= 0;
            case LT:
                return compareValue(dataType, value, operands.get(0)) < 0;
            case LE:
                return compareValue(dataType, value, operands.get(0)) <= 0;
            case BETWEEN: {
                if (operands.size() < 2) {
                    throw new BusinessException("BETWEEN 筛选条件需要 [下限, 上限] 两个值", HttpStatus.BAD_REQUEST);
                }
                int lower = compareValue(dataType, value, operands.get(0));
                int upper = compareValue(dataType, value, operands.get(1));
                return lower >= 0 && upper <= 0;
            }
            case NOT_BETWEEN: {
                if (operands.size() < 2) {
                    throw new BusinessException("NOT_BETWEEN 筛选条件需要 [下限, 上限] 两个值", HttpStatus.BAD_REQUEST);
                }
                int lower = compareValue(dataType, value, operands.get(0));
                int upper = compareValue(dataType, value, operands.get(1));
                return lower < 0 || upper > 0;
            }
            case IN:
                return operands.stream().anyMatch(o -> compareValue(dataType, value, o) == 0);
            case NOT_IN:
                return operands.stream().noneMatch(o -> compareValue(dataType, value, o) == 0);
            case LIKE:
                return textOf(dataType, value).contains(textOf(dataType, operands.get(0)));
            case LIKE_LEFT:
                return textOf(dataType, value).startsWith(textOf(dataType, operands.get(0)));
            case LIKE_RIGHT:
                return textOf(dataType, value).endsWith(textOf(dataType, operands.get(0)));
            default:
                throw new BusinessException("不支持的筛选操作符：" + op, HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 按筛选配置的数据类型将实例属性值与筛选值归一后比较。
     */
    private int compareValue(OntologyDataTypeEnum dataType, Object value, Object filterVal) {
        if (dataType != null) {
            switch (dataType) {
                case Bool:
                    return Boolean.compare(toBoolean(value), toBoolean(filterVal));
                case Date:
                case Timestamp:
                    return Long.compare(toDate(value).getTime(), toDate(filterVal).getTime());
                default:
                    break;
            }
            if (isNumeric(dataType)) {
                return toDecimal(value).compareTo(toDecimal(filterVal));
            }
        }
        return String.valueOf(value).compareTo(String.valueOf(filterVal));
    }

    private String textOf(OntologyDataTypeEnum dataType, Object value) {
        if (dataType != null && isNumeric(dataType)) {
            return toDecimal(value).stripTrailingZeros().toPlainString();
        }
        return String.valueOf(value);
    }

    private boolean isNumeric(OntologyDataTypeEnum dataType) {
        switch (dataType) {
            case Byte:
            case Short:
            case Int:
            case Long:
            case Float:
            case Double:
            case Decimal:
                return true;
            default:
                return false;
        }
    }

    private java.math.BigDecimal toDecimal(Object value) {
        if (value instanceof java.math.BigDecimal) {
            return (java.math.BigDecimal) value;
        }
        if (value instanceof Number) {
            return java.math.BigDecimal.valueOf(((Number) value).doubleValue());
        }
        try {
            return new java.math.BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("实例属性值无法解析为数值：" + value, HttpStatus.BAD_REQUEST);
        }
    }

    private Boolean toBoolean(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(String.valueOf(value).trim());
    }

    private Date toDate(Object value) {
        if (value instanceof Date) {
            return (Date) value;
        }
        String text = String.valueOf(value).trim();
        // 兼容前端常见格式：2026-10-01 / 2026-10-01 08:00:00 / ISO8601（以 T 分隔）
        try {
            if (text.contains("T")) {
                return new Date(java.time.OffsetDateTime.parse(text).toInstant().toEpochMilli());
            }
            return java.sql.Timestamp.valueOf(text.contains(" ") ? text : text + " 00:00:00");
        } catch (Exception e) {
            throw new BusinessException("实例属性值无法解析为日期：" + value, HttpStatus.BAD_REQUEST);
        }
    }

    /**
     * 实例过滤条件：源属性 apiName（与导出实例 properties 的键一致）+ 筛选配置。
     */
    @Data
    @AllArgsConstructor
    private static class InstancePropertyFilter {

        private final String apiName;

        private final OntologySubspaceCreateParam.PropertyFilterConfig filter;
    }

    /**
     * 在子空间创建关系，并复制父关系下已成立的实例关系边。
     * <p>
     * 图库里未点亮的实例对没有边，父关系导出为空时新关系同样一条边都不建，
     * 后续由行为函数、手动激活或再次导入产生。
     *
     * @param pkMappingByNewOntologyUid 新对象唯一标识 -> 「导出主键 → 新主键」映射
     */
    private String createLinkInSubspace(Integer spaceId, OntologyLinkGroup sourceLink,
                                        String fromId, String toId,
                                        OntologySubspaceCreateParam.LinkSelection selection,
                                        Integer targetCategoryId,
                                        Map<String, Map<String, Object>> pkMappingByNewOntologyUid) {
        var linkApiName = StringUtils.defaultString(selection.getApiName(), "relation_" + IdGenerator.generateUUID());
        var linkParam = new OntologyLinkCreateParam()
                .setSpaceId(spaceId)
                .setOntologyUniqueIdentifierFrom(fromId)
                .setOntologyUniqueIdentifierTo(toId)
                .setName(StringUtils.defaultString(selection.getName(), sourceLink.getName()))
                .setApiName(linkApiName)
                .setType(selection.getType() != null ? selection.getType() : sourceLink.getType())
                .setDescription(StringUtils.defaultString(selection.getDescription(), sourceLink.getDescription()))
                .setCategoryId(targetCategoryId);
        ontologyLinkGroupService.createLink(linkParam);

        var newLink = linkMapper.selectOne(
                new LambdaQueryWrapper<OntologyLinkGroup>()
                        .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
                        .eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, fromId)
                        .eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, toId)
                        .eq(OntologyLinkGroup::getApiName, linkApiName));
        PreconditionUtils.checkNotNull(newLink, "关系创建失败", HttpStatus.INTERNAL_SERVER_ERROR);

        var sourceRelations = entityService.exportEntityRelations(sourceLink.getUniqueIdentifier());
        if (CollectionUtils.isNotEmpty(sourceRelations)) {
            entityService.importEntityRelations(newLink.getUniqueIdentifier(), sourceRelations,
                    pkMappingByNewOntologyUid.get(fromId), pkMappingByNewOntologyUid.get(toId));
        }
        return newLink.getUniqueIdentifier();
    }

    /**
     * 拷贝父空间的对象分类树（ontology_category，按 spaceId）到子空间。
     */
    private Map<Integer, Integer> copyOntologyCategoryTree(Integer parentSpaceId, Integer newSpaceId) {
        Integer newRootId = getOntologyCategoryRoot(newSpaceId);
        OntologyCategory newRoot = categoryService.getById(newRootId);
        List<OntologyCategory> sources = categoryService.list(
                new LambdaQueryWrapper<OntologyCategory>().eq(OntologyCategory::getOntologySpaceId, parentSpaceId));
        Map<Integer, Integer> map = new HashMap<>();
        OntologyCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
        if (parentRoot != null) {
            map.put(parentRoot.getId(), newRootId);
        }
        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
        String newRootPath = newRoot != null ? newRoot.getPath() : "";
        Map<Integer, List<OntologyCategory>> byParent = sources.stream()
                .filter(c -> c.getParentId() != 0)
                .collect(Collectors.groupingBy(OntologyCategory::getParentId));
        List<OntologyCategory> current = parentRoot != null
                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
                        .collect(Collectors.toList())
                : new ArrayList<>();
        while (CollectionUtils.isNotEmpty(current)) {
            List<OntologyCategory> next = new ArrayList<>();
            for (var node : current) {
                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
                OntologyCategory clone = OntologyCategory.builder()
                        .ontologySpaceId(newSpaceId)
                        .name(node.getName())
                        .parentId(newParentId)
                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
                        .build();
                categoryService.save(clone);
                map.put(node.getId(), clone.getId());
                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
                        .collect(Collectors.toList()));
            }
            current = next;
        }
        return map;
    }

    /**
     * 拷贝父空间的关系分类树（ontology_link_category，按 spaceId）到子空间，复用已生成的“全部”根节点。
     */
    private Map<Integer, Integer> copyLinkCategoryTree(Integer parentSpaceId, Integer newSpaceId) {
        Integer newRootId = getLinkCategoryRoot(newSpaceId);
        OntologyLinkCategory newRoot = ontologyLinkCategoryService.getById(newRootId);
        List<OntologyLinkCategory> sources = ontologyLinkCategoryService.list(
                new LambdaQueryWrapper<OntologyLinkCategory>().eq(OntologyLinkCategory::getOntologySpaceId, parentSpaceId));
        Map<Integer, Integer> map = new HashMap<>();
        OntologyLinkCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
        if (parentRoot != null) {
            map.put(parentRoot.getId(), newRootId);
        }
        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
        String newRootPath = newRoot != null ? newRoot.getPath() : "";
        Map<Integer, List<OntologyLinkCategory>> byParent = sources.stream()
                .filter(c -> c.getParentId() != 0)
                .collect(Collectors.groupingBy(OntologyLinkCategory::getParentId));
        List<OntologyLinkCategory> current = parentRoot != null
                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
                        .collect(Collectors.toList())
                : new ArrayList<>();
        while (CollectionUtils.isNotEmpty(current)) {
            List<OntologyLinkCategory> next = new ArrayList<>();
            for (var node : current) {
                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
                OntologyLinkCategory clone = OntologyLinkCategory.builder()
                        .ontologySpaceId(newSpaceId)
                        .name(node.getName())
                        .parentId(newParentId)
                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
                        .build();
                ontologyLinkCategoryService.save(clone);
                map.put(node.getId(), clone.getId());
                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
                        .collect(Collectors.toList()));
            }
            current = next;
        }
        return map;
    }

    /**
     * 拷贝源对象的属性分类树（property_category，按 ontology_unique_identifier）到新对象，复用已生成的“全部”根节点。
     */
    private Map<Integer, Integer> copyPropertyCategoryTree(String sourceOntologyUid, String newOntologyUid) {
        Integer newRootId = getPropertyCategoryRoot(newOntologyUid);
        PropertyCategory newRoot = propertyCategoryService.getById(newRootId);
        List<PropertyCategory> sources = propertyCategoryService.list(
                new LambdaQueryWrapper<PropertyCategory>().eq(PropertyCategory::getOntologyUniqueIdentifier, sourceOntologyUid));
        Map<Integer, Integer> map = new HashMap<>();
        PropertyCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
        if (parentRoot != null) {
            map.put(parentRoot.getId(), newRootId);
        }
        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
        String newRootPath = newRoot != null ? newRoot.getPath() : "";
        Map<Integer, List<PropertyCategory>> byParent = sources.stream()
                .filter(c -> c.getParentId() != 0)
                .collect(Collectors.groupingBy(PropertyCategory::getParentId));
        List<PropertyCategory> current = parentRoot != null
                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(PropertyCategory::getId))
                        .collect(Collectors.toList())
                : new ArrayList<>();
        while (CollectionUtils.isNotEmpty(current)) {
            List<PropertyCategory> next = new ArrayList<>();
            for (var node : current) {
                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
                PropertyCategory clone = PropertyCategory.builder()
                        .ontologyUniqueIdentifier(newOntologyUid)
                        .name(node.getName())
                        .parentId(newParentId)
                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
                        .build();
                propertyCategoryService.save(clone);
                map.put(node.getId(), clone.getId());
                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
                        .sorted(java.util.Comparator.comparing(PropertyCategory::getId))
                        .collect(Collectors.toList()));
            }
            current = next;
        }
        return map;
    }

    /**
     * 将源分类id映射到子空间的新分类id；源未分类或映射缺失时回落到对应分类树的根节点。
     */
    private Integer resolveCategory(Map<Integer, Integer> idMap, Integer sourceCategoryId, Integer defaultRootId) {
        if (sourceCategoryId == null) {
            return defaultRootId;
        }
        return idMap.getOrDefault(sourceCategoryId, defaultRootId);
    }

    /**
     * 将源分类节点路径重新挂载到子空间根节点之下，保持原有的多级结构。
     */
    private String rerootPath(String sourcePath, String parentRootPath, String newRootPath) {
        if (sourcePath == null) {
            return null;
        }
        if (StringUtils.isBlank(parentRootPath) || sourcePath.equals(parentRootPath)) {
            return newRootPath;
        }
        if (sourcePath.startsWith(parentRootPath + "/")) {
            return newRootPath + sourcePath.substring(parentRootPath.length());
        }
        return sourcePath;
    }
}

//package com.aircas.ptr.foundry.ontology.service.impl;
//
//import com.aircas.ptr.foundry.common.util.IdGenerator;
//import com.aircas.ptr.foundry.common.util.PreconditionUtils;
//import com.aircas.ptr.foundry.ontology.constant.FunctionConstant;
//import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
//import com.aircas.ptr.foundry.ontology.model.common.VisibilityWindow;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologyActionExportDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologyCreateDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologyFunctionDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceCreateDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologySpaceDTO;
//import com.aircas.ptr.foundry.ontology.model.enums.ActionKindEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.ActionOutputModeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.ActionParamSourceEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.ActionStatusEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.ActionSubjectTypeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.FunctionTypeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.OntologyExportTypeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.OntologyLinkTypeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.OntologySourceEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.SpaceTypeEnum;
//import com.aircas.ptr.foundry.ontology.model.enums.Status;
//import com.aircas.ptr.foundry.ontology.model.param.ActionBasicFunctionConfig;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyMetaCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyPropertyUpdateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceCanvasCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.CategoryNode;
//import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyCategoryCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologyLinkCategoryCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.ActionCategoryCreateParam;
//import com.aircas.ptr.foundry.ontology.model.param.OntologySpaceUpdateParam;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyCategory;
//import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
//import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
//import com.aircas.ptr.foundry.ontology.model.po.Function;
//import com.aircas.ptr.foundry.ontology.model.po.FunctionParamPO;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyActionLink;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyActionMappingIn;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyCategory;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkCategory;
//import com.aircas.ptr.foundry.ontology.model.po.ActionCategory;
//import com.aircas.ptr.foundry.ontology.model.po.PropertyCategory;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
//import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
//import com.aircas.ptr.foundry.ontology.model.view.OntologyStatisticsCountView;
//import com.aircas.ptr.foundry.ontology.model.view.SpaceStatisticsCountView;
//import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceCanvasCreateVO;
//import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceStatisticVO;
//import com.aircas.ptr.foundry.ontology.model.vo.OntologySpaceVO;
//import com.aircas.ptr.foundry.ontology.model.vo.OntologyTopicStatisticVO;
//import com.aircas.ptr.foundry.ontology.repository.mainMapper.*;
//import com.aircas.ptr.foundry.ontology.service.OntologyCategoryService;
//import com.aircas.ptr.foundry.ontology.service.ActionCategoryService;
//import com.aircas.ptr.foundry.ontology.service.OntologyLinkGroupService;
//import com.aircas.ptr.foundry.ontology.service.OntologyLinkCategoryService;
//import com.aircas.ptr.foundry.ontology.service.OntologyPropertyService;
//import com.aircas.ptr.foundry.ontology.service.PropertyCategoryService;
//import com.aircas.ptr.foundry.ontology.service.OntologySpaceService;
//import com.aircas.ptr.foundry.ontology.service.TableMetadataService;
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
//import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
//import com.fasterxml.jackson.core.type.TypeReference;
//import com.fasterxml.jackson.databind.DeserializationFeature;
//import com.fasterxml.jackson.databind.JsonNode;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import com.fasterxml.jackson.databind.node.ObjectNode;
//import com.google.common.collect.Lists;
//import lombok.AllArgsConstructor;
//import lombok.Data;
//import lombok.RequiredArgsConstructor;
//import lombok.SneakyThrows;
//import lombok.extern.slf4j.Slf4j;
//import org.apache.commons.collections4.CollectionUtils;
//import org.apache.commons.lang3.StringUtils;
//import org.springframework.beans.BeanUtils;
//import org.springframework.context.annotation.Lazy;
//import org.springframework.http.HttpStatus;
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//import org.springframework.web.multipart.MultipartFile;
//
//import jakarta.annotation.Resource;
//import java.io.InputStream;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//import com.aircas.ptr.foundry.common.constant.OntologyDataTypeEnum;
//import com.aircas.ptr.foundry.common.exception.BusinessException;
//import com.aircas.ptr.foundry.ontology.model.dto.EntityNodeExportDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologyInstancesExportDTO;
//import com.aircas.ptr.foundry.ontology.model.dto.OntologyLinkDTO;
//import com.aircas.ptr.foundry.ontology.model.enums.QueryOpEnum;
//import com.aircas.ptr.foundry.ontology.model.param.OntologySubspaceCreateParam;
//import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
//import com.aircas.ptr.foundry.ontology.model.po.SubspacePropertyFilter;
//import com.aircas.ptr.foundry.ontology.model.vo.OntologySubspaceCreateVO;
//import com.aircas.ptr.foundry.ontology.repository.mainMapper.SubspacePropertyFilterMapper;
//import com.aircas.ptr.foundry.ontology.service.EntityService;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.Collection;
//import java.util.Date;
//import java.util.HashSet;
//import java.util.IdentityHashMap;
//import java.util.LinkedHashMap;
//import java.util.LinkedHashSet;
//import java.util.Objects;
//import java.util.Set;
//import java.util.TreeSet;
//import java.util.function.UnaryOperator;
//import java.util.stream.Stream;
//
//
//@Service
//@RequiredArgsConstructor
//@Slf4j
//public class OntologySpaceServiceImpl extends ServiceImpl<OntologySpaceMapper, OntologySpace> implements OntologySpaceService {
//
//    // 管理员可查看全部主题，不按创建人过滤
//    private static final Set<String> TOPIC_ADMIN_USERNAMES = Set.of("admin", "admin1");
//
//    private static final String CONFLICT_TYPE_ONTOLOGY = "ONTOLOGY";
//    private static final String CONFLICT_TYPE_PROPERTY = "PROPERTY";
//    private static final String CONFLICT_TYPE_LINK = "LINK";
//    private static final String REASON_FIELD_CONFLICT = "FIELD_CONFLICT";
//    private static final String REASON_DELETED_BY_OTHERS = "DELETED_BY_OTHERS";
//    private static final String REASON_DELETE_CONFLICT = "DELETE_CONFLICT";
//    private static final String REASON_NAME_CONFLICT = "NAME_CONFLICT";
//    private static final String REASON_API_NAME_IMMUTABLE = "API_NAME_IMMUTABLE";
//    private static final String REASON_ENDPOINT_IMMUTABLE = "ENDPOINT_IMMUTABLE";
//    private static final String REASON_INVALID_BASE = "INVALID_BASE";
//    private static final String REASON_PROPERTY_DELETE_FORBIDDEN = "PROPERTY_DELETE_FORBIDDEN";
//    private static final String REASON_PARENT_DELETED = "PARENT_DELETED";
//
//    private final OntologyMetaMapper metaMapper;
//
//    private final OntologyActionMapper actionMapper;
//
//    private final OntologyPropertyMapper propertyMapper;
//
//    private final OntologyLinkGroupMapper linkMapper;
//
//    private final FunctionMapper functionMapper;
//
//    private final FunctionParamMapper functionParamMapper;
//
//    private final OntologyActionMappingInMapper actionMappingInMapper;
//
//    private final OntologyActionLinkMapper actionLinkMapper;
//
//    private final ActionHandleRuleMapper ruleMapper;
//
//    private final ActionHandleTaskMapper taskMapper;
//
//    private final OntologySpaceMapper spaceMapper;
//
//    private final OntologyCategoryMapper categoryMapper;
//
//    private final OntologyCategoryService categoryService;
//
//    private final TableMetadataService tableMetadataService;
//
//    private final OntologyMetaServiceImpl ontologyMetaService;
//
//    private final OntologyPropertyService ontologyPropertyService;
//
//    private final OntologyLinkGroupService ontologyLinkGroupService;
//
//    private final OntologyLinkCategoryMapper ontologyLinkCategoryMapper;
//
//    private final PropertyCategoryService propertyCategoryService;
//
//    private final OntologyLinkCategoryService ontologyLinkCategoryService;
//
//    private final ActionCategoryService actionCategoryService;
//
//    private final EntityService entityService;
//
//    private final SubspacePropertyFilterMapper subspacePropertyFilterMapper;
//
//    // 导入的是历史导出文件，字段会随版本增删，未知字段一律忽略
//    private final ObjectMapper jsonMapper = new ObjectMapper()
//            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
//
//    @Lazy
//    @Resource
//    private OntologySpaceServiceImpl proxy;
//
//
//    @Transactional(transactionManager = "chainedTransactionManager")
//    @Override
//    public Integer createSpace(OntologySpaceCreateParam param) {
//        return doCreateSpace(param, SpaceTypeEnum.SPACE.getValue());
//    }
//
//    /**
//     * 创建空间/子空间公共流程：根据 type 写入类型（0=空间，1=主题/子空间），并记录创建用户名。
//     */
//    private Integer doCreateSpace(OntologySpaceCreateParam param, Integer type) {
//        //check param
//        var space = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
//                .eq(OntologySpace::getDisplayName, param.getDisplayName())
//                .or().eq(OntologySpace::getApiName, param.getApiName()));
//        PreconditionUtils.checkArgument(space == null, "空间显示名称或api名称已存在", HttpStatus.BAD_REQUEST);
//        //create space
//        var userContext = UserContextHolder.get();
//        var ontologySpace = OntologySpace.builder()
//                .description(param.getDescription())
//                .icon(param.getIconUrl())
//                .displayName(param.getDisplayName())
//                .apiName(param.getApiName())
//                .username(userContext == null ? null : userContext.getUsername())
//                .type(type)
//                .build();
//        spaceMapper.insert(ontologySpace);
//        //create new schema &  table_filed_mapping table
//        tableMetadataService.initSpaceSchema(param.getApiName());
//        // 默认创建对象（本地对象）分类树根节点
//        createDefaultOntologyCategoryRoot(ontologySpace.getId());
//        // 默认创建关系分类树根节点
//        createDefaultLinkCategoryRoot(ontologySpace.getId());
//        // 默认创建行为分类树根节点：行为分类是创建行为的必填项，没有根节点则本空间无法创建任何行为
//        createDefaultActionCategoryRoot(ontologySpace.getId());
//        return ontologySpace.getId();
//    }
//
//    @Transactional(transactionManager = "chainedTransactionManager", rollbackFor = Exception.class)
//    @Override
//    public OntologySpaceCanvasCreateVO createSpaceWithCanvasContent(OntologySpaceCanvasCreateParam param) {
//        Integer spaceId = param.getSpaceId();
//        PreconditionUtils.checkNotNull(spaceId, "spaceId is empty", HttpStatus.BAD_REQUEST);
//        // 锁空间行，让同一空间的画布保存串行执行，避免两个请求同时基于旧快照互相覆盖
//        var space = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
//                .eq(OntologySpace::getId, spaceId)
//                .last("FOR UPDATE"));
//        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
//
//        // ===== 数据库现状 =====
//        var dbMetas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyMeta::getId));
//        Map<String, OntologyMeta> dbMetaByUid = dbMetas.stream()
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v, (a, b) -> a));
//        List<OntologyProperty> dbProperties = dbMetas.isEmpty() ? Lists.newArrayList()
//                : propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
//                .in(OntologyProperty::getOntologyUniqueIdentifier, dbMetaByUid.keySet())
//                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyProperty::getId));
//        Map<String, OntologyProperty> dbPropertyByUid = dbProperties.stream()
//                .collect(Collectors.toMap(OntologyProperty::getUniqueIdentifier, v -> v, (a, b) -> a));
//        var dbLinks = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyLinkGroup::getId));
//        Map<String, OntologyLinkGroup> dbLinkByUid = dbLinks.stream()
//                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, v -> v, (a, b) -> a));
//
//        var structuralConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
//        var fieldConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
//        var base = param.getBase();
//        boolean createOnly = base == null;
//        // base 模式下 current 列表是"完整画布"，缺字段会被误判成全删，直接当结构错误拒绝
//        if (!createOnly && (param.getOntologies() == null || param.getLinks() == null)) {
//            addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, null, null, null,
//                    REASON_INVALID_BASE, "带 base 保存时必须同时传完整的 ontologies 和 links 列表");
//        }
//
//        // ===== base / current 结构校验 =====
//        Map<String, OntologySpaceCanvasCreateParam.CanvasOntology> baseOntologyByUid = new LinkedHashMap<>();
//        Map<String, CanvasPropertyRef> basePropertyByUid = new LinkedHashMap<>();
//        Map<String, OntologySpaceCanvasCreateParam.CanvasLink> baseLinkByUid = new LinkedHashMap<>();
//        if (base != null) {
//            for (var baseOntology : safeList(base.getOntologies())) {
//                String uid = baseOntology.getUniqueIdentifier();
//                if (StringUtils.isBlank(uid)) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null,
//                            baseOntology.getApiName(), baseOntology.getDisplayName(), null,
//                            REASON_INVALID_BASE, "base 中的对象缺少 uniqueIdentifier");
//                    continue;
//                }
//                if (baseOntologyByUid.put(uid, baseOntology) != null) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
//                            baseOntology.getApiName(), baseOntology.getDisplayName(), null,
//                            REASON_INVALID_BASE, "base 中对象 uniqueIdentifier 重复：" + uid);
//                }
//                for (var baseProperty : safeList(baseOntology.getProperties())) {
//                    String propertyUid = baseProperty.getUniqueIdentifier();
//                    if (StringUtils.isBlank(propertyUid)) {
//                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
//                                baseProperty.getApiName(), baseProperty.getDisplayName(), uid,
//                                REASON_INVALID_BASE, "base 中的属性缺少 uniqueIdentifier");
//                        continue;
//                    }
//                    if (basePropertyByUid.put(propertyUid, new CanvasPropertyRef(uid, baseProperty)) != null) {
//                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                                baseProperty.getApiName(), baseProperty.getDisplayName(), uid,
//                                REASON_INVALID_BASE, "base 中属性 uniqueIdentifier 重复：" + propertyUid);
//                    }
//                }
//            }
//            for (var baseLink : safeList(base.getLinks())) {
//                String uid = baseLink.getUniqueIdentifier();
//                if (StringUtils.isBlank(uid)) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, null,
//                            baseLink.getApiName(), baseLink.getName(), null,
//                            REASON_INVALID_BASE, "base 中的关系缺少 uniqueIdentifier");
//                    continue;
//                }
//                if (baseLinkByUid.put(uid, baseLink) != null) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
//                            baseLink.getApiName(), baseLink.getName(), null,
//                            REASON_INVALID_BASE, "base 中关系 uniqueIdentifier 重复：" + uid);
//                }
//            }
//        }
//
//        Map<String, OntologySpaceCanvasCreateParam.CanvasOntology> currentOntologyByUid = new LinkedHashMap<>();
//        Map<String, CanvasPropertyRef> currentPropertyByUid = new LinkedHashMap<>();
//        Map<String, OntologySpaceCanvasCreateParam.CanvasLink> currentLinkByUid = new LinkedHashMap<>();
//        var ontologyCreates = new ArrayList<OntologySpaceCanvasCreateParam.CanvasOntology>();
//        var propertyCreates = new ArrayList<CanvasPropertyCreate>();
//        var linkCreates = new ArrayList<OntologySpaceCanvasCreateParam.CanvasLink>();
//
//        for (var ontology : safeList(param.getOntologies())) {
//            String uid = ontology.getUniqueIdentifier();
//            if (StringUtils.isBlank(uid)) {
//                ontologyCreates.add(ontology);
//                // 空串同样是"新增"：统一成 null，后续按 ownerOntologyUid == null 判断归属
//                uid = null;
//            } else if (createOnly) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
//                        ontology.getApiName(), ontology.getDisplayName(), null,
//                        REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
//            } else if (!baseOntologyByUid.containsKey(uid)) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
//                        ontology.getApiName(), ontology.getDisplayName(), null,
//                        REASON_INVALID_BASE, "对象不在 base 中：" + uid);
//            } else if (currentOntologyByUid.put(uid, ontology) != null) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid,
//                        ontology.getApiName(), ontology.getDisplayName(), null,
//                        REASON_INVALID_BASE, "对象 uniqueIdentifier 重复：" + uid);
//            }
//            for (var property : safeList(ontology.getProperties())) {
//                String propertyUid = property.getUniqueIdentifier();
//                if (StringUtils.isBlank(propertyUid)) {
//                    propertyCreates.add(new CanvasPropertyCreate(uid, ontology, property));
//                    continue;
//                }
//                if (createOnly) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            property.getApiName(), property.getDisplayName(), uid,
//                            REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
//                    continue;
//                }
//                var baseRef = basePropertyByUid.get(propertyUid);
//                if (baseRef == null) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            property.getApiName(), property.getDisplayName(), uid,
//                            REASON_INVALID_BASE, "属性不在 base 中：" + propertyUid);
//                    continue;
//                }
//                if (uid == null || !Objects.equals(baseRef.ownerOntologyUid, uid)) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            property.getApiName(), property.getDisplayName(), uid,
//                            REASON_INVALID_BASE, "属性不能移动到其他对象下：" + propertyUid);
//                    continue;
//                }
//                if (currentPropertyByUid.put(propertyUid, new CanvasPropertyRef(uid, property)) != null) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            property.getApiName(), property.getDisplayName(), uid,
//                            REASON_INVALID_BASE, "属性 uniqueIdentifier 重复：" + propertyUid);
//                }
//            }
//        }
//
//        for (var link : safeList(param.getLinks())) {
//            String uid = link.getUniqueIdentifier();
//            if (StringUtils.isBlank(uid)) {
//                linkCreates.add(link);
//                continue;
//            }
//            if (createOnly) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
//                        link.getApiName(), link.getName(), null,
//                        REASON_INVALID_BASE, "不传 base 时不能带 uniqueIdentifier");
//                continue;
//            }
//            if (!baseLinkByUid.containsKey(uid)) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
//                        link.getApiName(), link.getName(), null,
//                        REASON_INVALID_BASE, "关系不在 base 中：" + uid);
//                continue;
//            }
//            if (currentLinkByUid.put(uid, link) != null) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid,
//                        link.getApiName(), link.getName(), null,
//                        REASON_INVALID_BASE, "关系 uniqueIdentifier 重复：" + uid);
//            }
//        }
//
//        // ===== 对象 diff =====
//        var ontologyUpdates = new ArrayList<CanvasOntologyUpdate>();
//        Map<String, CanvasOntologyUpdate> ontologyUpdateByUid = new LinkedHashMap<>();
//        var ontologyDeletes = new LinkedHashSet<String>();
//        for (var current : currentOntologyByUid.values()) {
//            String uid = current.getUniqueIdentifier();
//            var baseOntology = baseOntologyByUid.get(uid);
//            var db = dbMetaByUid.get(uid);
//            if (db == null) {
//                if (ontologyUserEdited(current, baseOntology)) {
//                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_ONTOLOGY, uid, current.getApiName(),
//                            current.getDisplayName(), null, REASON_DELETED_BY_OTHERS,
//                            "该对象已被他人删除，本次修改未保存");
//                }
//                continue;
//            }
//            if (!Objects.equals(current.getApiName(), db.getApiName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, current.getApiName(),
//                        current.getDisplayName(), null, REASON_API_NAME_IMMUTABLE,
//                        "对象 apiName 不允许修改，请删除后重建");
//                continue;
//            }
//            var merge = mergeOntology(baseOntology, current, db);
//            if (!merge.conflicts.isEmpty()) {
//                fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_ONTOLOGY, uid,
//                        current.getApiName(), current.getDisplayName(), null));
//            }
//            if (!merge.writes.isEmpty()) {
//                var update = new CanvasOntologyUpdate(uid, merge.writes);
//                ontologyUpdates.add(update);
//                ontologyUpdateByUid.put(uid, update);
//            }
//        }
//        for (var entry : baseOntologyByUid.entrySet()) {
//            String uid = entry.getKey();
//            if (currentOntologyByUid.containsKey(uid)) {
//                continue;
//            }
//            var db = dbMetaByUid.get(uid);
//            if (db == null) {
//                continue;
//            }
//            if (ontologyDbChanged(db, entry.getValue())) {
//                addFieldConflict(fieldConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
//                        db.getDisplayName(), null, REASON_DELETE_CONFLICT,
//                        "该对象在加载后已被他人修改，本次删除未执行");
//                continue;
//            }
//            ontologyDeletes.add(uid);
//        }
//
//        // ===== 属性 diff =====
//        var propertyDeletes = new LinkedHashSet<String>();
//        var propertyUpdates = new ArrayList<CanvasPropertyUpdate>();
//        Map<String, CanvasPropertyUpdate> propertyUpdateByUid = new LinkedHashMap<>();
//        Map<String, List<OntologySpaceCanvasCreateParam.CanvasProperty>> currentPropertiesByOwner = new HashMap<>();
//        for (var currentOntology : currentOntologyByUid.values()) {
//            currentPropertiesByOwner.put(currentOntology.getUniqueIdentifier(),
//                    safeList(currentOntology.getProperties()));
//        }
//        for (var currentOntology : safeList(param.getOntologies())) {
//            String ownerUid = currentOntology.getUniqueIdentifier();
//            var baseOntology = ownerUid == null ? null : baseOntologyByUid.get(ownerUid);
//            if (baseOntology == null) {
//                continue;
//            }
//            Set<String> currentPropertyUids = safeList(currentOntology.getProperties()).stream()
//                    .map(OntologySpaceCanvasCreateParam.CanvasProperty::getUniqueIdentifier)
//                    .filter(StringUtils::isNotBlank)
//                    .collect(Collectors.toSet());
//            for (var baseProperty : safeList(baseOntology.getProperties())) {
//                String propertyUid = baseProperty.getUniqueIdentifier();
//                if (StringUtils.isBlank(propertyUid) || currentPropertyUids.contains(propertyUid)) {
//                    continue;
//                }
//                var dbProperty = dbPropertyByUid.get(propertyUid);
//                if (dbProperty == null) {
//                    continue;
//                }
//                if (propertyDbChanged(dbProperty, baseProperty)) {
//                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            dbProperty.getApiName(), dbProperty.getDisplayName(), ownerUid,
//                            REASON_DELETE_CONFLICT, "该属性在加载后已被他人修改，本次删除未执行");
//                    continue;
//                }
//                // 同一保存里已有别的属性接手主键/标题键时允许删除（落库前先清旧标记再删）
//                var ownerProperties = currentPropertiesByOwner.get(ownerUid);
//                boolean primaryKeyLeftUncovered = isOne(dbProperty.getIsPrimaryKey())
//                        && !hasFinalKey(ownerUid, ownerProperties, basePropertyByUid, true);
//                boolean titleKeyLeftUncovered = isOne(dbProperty.getIsTitleKey())
//                        && !hasFinalKey(ownerUid, ownerProperties, basePropertyByUid, false);
//                if (primaryKeyLeftUncovered || titleKeyLeftUncovered) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            dbProperty.getApiName(), dbProperty.getDisplayName(), ownerUid,
//                            REASON_PROPERTY_DELETE_FORBIDDEN, "主键和标题键属性不能删除");
//                    continue;
//                }
//                propertyDeletes.add(propertyUid);
//            }
//        }
//
//        for (var currentOntology : safeList(param.getOntologies())) {
//            String ownerUid = StringUtils.isBlank(currentOntology.getUniqueIdentifier())
//                    ? null : currentOntology.getUniqueIdentifier();
//            boolean ownerIsNew = ownerUid == null;
//            boolean ownerDeletedByOthers = !ownerIsNew && !dbMetaByUid.containsKey(ownerUid);
//            for (var currentProperty : safeList(currentOntology.getProperties())) {
//                String propertyUid = currentProperty.getUniqueIdentifier();
//                if (StringUtils.isBlank(propertyUid)) {
//                    if (ownerDeletedByOthers) {
//                        addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
//                                currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
//                                REASON_PARENT_DELETED, "属性所属对象已被他人删除，本次新增未执行");
//                    }
//                    continue;
//                }
//                var baseRef = basePropertyByUid.get(propertyUid);
//                if (baseRef == null) {
//                    // 结构校验阶段已记录 INVALID_BASE
//                    continue;
//                }
//                var dbProperty = dbPropertyByUid.get(propertyUid);
//                if (dbProperty == null) {
//                    if (propertyUserEdited(currentProperty, baseRef.property)) {
//                        addFieldConflict(fieldConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                                currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
//                                REASON_DELETED_BY_OTHERS, "该属性已被他人删除，本次修改未保存");
//                    }
//                    continue;
//                }
//                // 未绑定数据源的属性可以改 apiName；已绑定数据源的属性列映射按 apiName 走，不允许改
//                if (!Objects.equals(currentProperty.getApiName(), dbProperty.getApiName())
//                        && isDatasourceBound(dbProperty)) {
//                    addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, propertyUid,
//                            currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid,
//                            REASON_API_NAME_IMMUTABLE, "属性已关联数据源，apiName 不允许修改，请先解除数据源绑定");
//                    continue;
//                }
//                var merge = mergeProperty(baseRef.property, currentProperty, dbProperty);
//                if (!merge.conflicts.isEmpty()) {
//                    fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_PROPERTY, propertyUid,
//                            currentProperty.getApiName(), currentProperty.getDisplayName(), ownerUid));
//                }
//                if (!merge.writes.isEmpty()) {
//                    var update = new CanvasPropertyUpdate(propertyUid, dbProperty, merge.writes);
//                    propertyUpdates.add(update);
//                    propertyUpdateByUid.put(propertyUid, update);
//                }
//            }
//        }
//
//        // ===== 最终存活集合的唯一性校验 =====
//        Set<String> finalApiNames = new LinkedHashSet<>();
//        Map<String, String> displayNameToFinalApiName = new LinkedHashMap<>();
//        Set<String> ontologyApiNames = new HashSet<>();
//        Set<String> ontologyDisplayNames = new HashSet<>();
//        for (var db : dbMetas) {
//            String uid = db.getUniqueIdentifier();
//            if (ontologyDeletes.contains(uid)) {
//                continue;
//            }
//            var update = ontologyUpdateByUid.get(uid);
//            String displayName = update != null && update.writes.containsKey("displayName")
//                    ? (String) update.writes.get("displayName") : db.getDisplayName();
//            finalApiNames.add(db.getApiName());
//            displayNameToFinalApiName.put(displayName, db.getApiName());
//            if (!ontologyApiNames.add(db.getApiName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
//                        displayName, null, REASON_NAME_CONFLICT, "对象 apiName 重复：" + db.getApiName());
//            }
//            if (!ontologyDisplayNames.add(displayName)) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, uid, db.getApiName(),
//                        displayName, null, REASON_NAME_CONFLICT, "对象名称重复：" + displayName);
//            }
//        }
//        for (var create : ontologyCreates) {
//            finalApiNames.add(create.getApiName());
//            displayNameToFinalApiName.put(create.getDisplayName(), create.getApiName());
//            if (!ontologyApiNames.add(create.getApiName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, create.getApiName(),
//                        create.getDisplayName(), null, REASON_NAME_CONFLICT,
//                        "对象 apiName 重复：" + create.getApiName());
//            }
//            if (!ontologyDisplayNames.add(create.getDisplayName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_ONTOLOGY, null, create.getApiName(),
//                        create.getDisplayName(), null, REASON_NAME_CONFLICT,
//                        "对象名称重复：" + create.getDisplayName());
//            }
//        }
//
//        Map<OntologySpaceCanvasCreateParam.CanvasOntology, String> newOntologyKeys = new IdentityHashMap<>();
//        for (int i = 0; i < ontologyCreates.size(); i++) {
//            newOntologyKeys.put(ontologyCreates.get(i), "new#" + i);
//        }
//        Map<String, Set<String>> propertyApiNames = new HashMap<>();
//        Map<String, Set<String>> propertyDisplayNames = new HashMap<>();
//        for (var dbProperty : dbProperties) {
//            String ownerUid = dbProperty.getOntologyUniqueIdentifier();
//            if (ontologyDeletes.contains(ownerUid) || propertyDeletes.contains(dbProperty.getUniqueIdentifier())) {
//                continue;
//            }
//            var update = propertyUpdateByUid.get(dbProperty.getUniqueIdentifier());
//            String displayName = update != null && update.writes.containsKey("displayName")
//                    ? (String) update.writes.get("displayName") : dbProperty.getDisplayName();
//            String apiName = update != null && update.writes.containsKey("apiName")
//                    ? (String) update.writes.get("apiName") : dbProperty.getApiName();
//            if (!propertyApiNames.computeIfAbsent(ownerUid, k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(apiName)) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, dbProperty.getUniqueIdentifier(),
//                        apiName, displayName, ownerUid, REASON_NAME_CONFLICT,
//                        "属性 apiName 重复：" + apiName);
//            }
//            if (!propertyDisplayNames.computeIfAbsent(ownerUid, k -> new HashSet<>()).add(displayName)) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, dbProperty.getUniqueIdentifier(),
//                        dbProperty.getApiName(), displayName, ownerUid, REASON_NAME_CONFLICT,
//                        "属性名称重复：" + displayName);
//            }
//        }
//        for (var create : propertyCreates) {
//            String ownerKey = create.ownerOntologyUid != null
//                    ? create.ownerOntologyUid : newOntologyKeys.get(create.ownerOntology);
//            if (!propertyApiNames.computeIfAbsent(ownerKey, k -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)).add(create.property.getApiName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
//                        create.property.getApiName(), create.property.getDisplayName(),
//                        create.ownerOntologyUid, REASON_NAME_CONFLICT,
//                        "属性 apiName 重复：" + create.property.getApiName());
//            }
//            if (!propertyDisplayNames.computeIfAbsent(ownerKey, k -> new HashSet<>())
//                    .add(create.property.getDisplayName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_PROPERTY, null,
//                        create.property.getApiName(), create.property.getDisplayName(),
//                        create.ownerOntologyUid, REASON_NAME_CONFLICT,
//                        "属性名称重复：" + create.property.getDisplayName());
//            }
//        }
//
//        // ===== 关系 diff =====
//        var linkDeletes = new LinkedHashSet<String>();
//        var linkUpdates = new ArrayList<CanvasLinkUpdate>();
//        var newLinkCreates = new ArrayList<CanvasLinkCreate>();
//        for (var current : currentLinkByUid.values()) {
//            String uid = current.getUniqueIdentifier();
//            var baseLink = baseLinkByUid.get(uid);
//            var dbLink = dbLinkByUid.get(uid);
//            if (dbLink == null) {
//                if (linkUserEdited(current, baseLink)) {
//                    addFieldConflict(fieldConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
//                            current.getName(), null, REASON_DELETED_BY_OTHERS,
//                            "该关系已被他人删除，本次修改未保存");
//                }
//                continue;
//            }
//            if (ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierFrom())
//                    || ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierTo())) {
//                continue;
//            }
//            String fromApiName = resolveFinalApiName(current.getFromOntologyApiName(),
//                    finalApiNames, displayNameToFinalApiName);
//            String toApiName = resolveFinalApiName(current.getToOntologyApiName(),
//                    finalApiNames, displayNameToFinalApiName);
//            if (fromApiName == null || toApiName == null) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
//                        current.getName(), null, REASON_PARENT_DELETED, "关系端点对象不存在或已被删除");
//                continue;
//            }
//            var dbFrom = dbMetaByUid.get(dbLink.getOntologyUniqueIdentifierFrom());
//            var dbTo = dbMetaByUid.get(dbLink.getOntologyUniqueIdentifierTo());
//            if (!Objects.equals(fromApiName, dbFrom == null ? null : dbFrom.getApiName())
//                    || !Objects.equals(toApiName, dbTo == null ? null : dbTo.getApiName())) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, uid, current.getApiName(),
//                        current.getName(), null, REASON_ENDPOINT_IMMUTABLE,
//                        "关系两端对象不允许修改，请删除后重建");
//                continue;
//            }
//            var merge = mergeLink(baseLink, current, dbLink);
//            if (!merge.conflicts.isEmpty()) {
//                fieldConflicts.add(merge.toConflict(CONFLICT_TYPE_LINK, uid,
//                        current.getApiName(), current.getName(), null));
//            }
//            if (!merge.writes.isEmpty()) {
//                linkUpdates.add(new CanvasLinkUpdate(uid, merge.writes));
//            }
//        }
//        for (var entry : baseLinkByUid.entrySet()) {
//            String uid = entry.getKey();
//            if (currentLinkByUid.containsKey(uid)) {
//                continue;
//            }
//            var dbLink = dbLinkByUid.get(uid);
//            if (dbLink == null) {
//                continue;
//            }
//            if (ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierFrom())
//                    || ontologyDeletes.contains(dbLink.getOntologyUniqueIdentifierTo())) {
//                continue;
//            }
//            if (linkDbChanged(dbLink, entry.getValue())) {
//                addFieldConflict(fieldConflicts, CONFLICT_TYPE_LINK, uid, dbLink.getApiName(),
//                        dbLink.getName(), null, REASON_DELETE_CONFLICT,
//                        "该关系在加载后已被他人修改，本次删除未执行");
//                continue;
//            }
//            linkDeletes.add(uid);
//        }
//        for (var create : linkCreates) {
//            String fromApiName = resolveFinalApiName(create.getFromOntologyApiName(),
//                    finalApiNames, displayNameToFinalApiName);
//            String toApiName = resolveFinalApiName(create.getToOntologyApiName(),
//                    finalApiNames, displayNameToFinalApiName);
//            if (fromApiName == null || toApiName == null) {
//                addStructuralConflict(structuralConflicts, CONFLICT_TYPE_LINK, null, create.getApiName(),
//                        create.getName(), null, REASON_PARENT_DELETED, "关系端点对象不存在或已被删除");
//                continue;
//            }
//            newLinkCreates.add(new CanvasLinkCreate(create, fromApiName, toApiName));
//        }
//
//        // ===== 结构性冲突：整单不写 =====
//        var allConflicts = new ArrayList<OntologySpaceCanvasCreateVO.CanvasConflict>();
//        allConflicts.addAll(structuralConflicts);
//        allConflicts.addAll(fieldConflicts);
//        if (!structuralConflicts.isEmpty()) {
//            return OntologySpaceCanvasCreateVO.builder()
//                    .spaceId(spaceId)
//                    .committed(false)
//                    .saved(zeroSummary())
//                    .conflicts(allConflicts)
//                    .canvas(getSpaceCanvasContent(spaceId))
//                    .build();
//        }
//
//        // ===== 落库：先删后建，最后建关系 =====
//        // deleteOntology 会级联删属性/关系，这里把它们也算进本次删除数量
//        var summary = zeroSummary()
//                .setDeletedPropertyCount((int) dbProperties.stream()
//                        .filter(p -> ontologyDeletes.contains(p.getOntologyUniqueIdentifier())).count())
//                .setDeletedLinkCount((int) dbLinks.stream()
//                        .filter(l -> ontologyDeletes.contains(l.getOntologyUniqueIdentifierFrom())
//                                || ontologyDeletes.contains(l.getOntologyUniqueIdentifierTo())).count());
//        for (String uid : linkDeletes) {
//            ontologyLinkGroupService.deleteLinkByLinkUniqueIdentifier(uid);
//            summary.setDeletedLinkCount(summary.getDeletedLinkCount() + 1);
//        }
//        for (String uid : propertyDeletes) {
//            clearPropertyKeysBeforeDelete(dbPropertyByUid.get(uid));
//            ontologyPropertyService.deleteProperty(uid);
//            summary.setDeletedPropertyCount(summary.getDeletedPropertyCount() + 1);
//        }
//        for (String uid : ontologyDeletes) {
//            ontologyMetaService.deleteOntology(uid);
//            summary.setDeletedOntologyCount(summary.getDeletedOntologyCount() + 1);
//        }
//        // 对象改名放在创建之前，避免"把 A 改名释放名称、再新建同名对象"被唯一索引拦下
//        for (var update : ontologyUpdates) {
//            var wrapper = new LambdaUpdateWrapper<OntologyMeta>()
//                    .eq(OntologyMeta::getUniqueIdentifier, update.uid)
//                    .set(OntologyMeta::getUpdateTime, new Date());
//            if (update.writes.containsKey("displayName")) {
//                wrapper.set(OntologyMeta::getDisplayName, update.writes.get("displayName"));
//            }
//            if (update.writes.containsKey("description")) {
//                wrapper.set(OntologyMeta::getDescription, update.writes.get("description"));
//            }
//            if (update.writes.containsKey("iconUrl")) {
//                wrapper.set(OntologyMeta::getIcon, update.writes.get("iconUrl"));
//            }
//            metaMapper.update(null, wrapper);
//            summary.setUpdatedOntologyCount(summary.getUpdatedOntologyCount() + 1);
//        }
//
//        Integer defaultOntologyCategoryId = ontologyCreates.isEmpty() ? null : getOntologyCategoryRoot(spaceId);
//        Map<OntologySpaceCanvasCreateParam.CanvasOntology, String> createdOntologyUid = new IdentityHashMap<>();
//        Map<String, String> uidByFinalApiName = new HashMap<>();
//        for (var db : dbMetas) {
//            if (!ontologyDeletes.contains(db.getUniqueIdentifier())) {
//                uidByFinalApiName.put(db.getApiName(), db.getUniqueIdentifier());
//            }
//        }
//        for (var create : ontologyCreates) {
//            var metaParam = new OntologyMetaCreateParam()
//                    .setDisplayName(create.getDisplayName())
//                    .setApiName(create.getApiName())
//                    .setDescription(create.getDescription())
//                    .setIconUrl(create.getIconUrl())
//                    .setCategoryId(defaultOntologyCategoryId);
//            metaParam.setSpaceId(spaceId);
//            String uid = ontologyMetaService.createOntology(metaParam, OntologySourceEnum.CANVAS);
//            createdOntologyUid.put(create, uid);
//            uidByFinalApiName.put(create.getApiName(), uid);
//            summary.setCreatedOntologyCount(summary.getCreatedOntologyCount() + 1);
//        }
//
//        // 先降后升：主键/标题键切换（含两个属性互换）时，先把所有要清掉的旧标记清掉，
//        // 否则 updateProperty/createProperty 的"主键已存在/标题键已存在"校验会中途报错
//        for (var update : propertyUpdates) {
//            if (!update.needsKeyClear()) {
//                continue;
//            }
//            var keyClearWrapper = new LambdaUpdateWrapper<OntologyProperty>()
//                    .eq(OntologyProperty::getUniqueIdentifier, update.uid)
//                    .set(OntologyProperty::getUpdateTime, new Date());
//            if (isOne(update.db.getIsPrimaryKey())) {
//                keyClearWrapper.set(OntologyProperty::getIsPrimaryKey, 0);
//            }
//            if (isOne(update.db.getIsTitleKey())) {
//                keyClearWrapper.set(OntologyProperty::getIsTitleKey, 0);
//            }
//            propertyMapper.update(null, keyClearWrapper);
//        }
//        for (var update : propertyUpdates) {
//            applyCanvasPropertyUpdate(update);
//            summary.setUpdatedPropertyCount(summary.getUpdatedPropertyCount() + 1);
//        }
//
//        Map<String, Integer> propertyCategoryRootByOwner = new HashMap<>();
//        for (var create : propertyCreates) {
//            String ownerUid = create.ownerOntologyUid != null
//                    ? create.ownerOntologyUid : createdOntologyUid.get(create.ownerOntology);
//            if (ownerUid == null) {
//                continue;
//            }
//            Integer categoryId = propertyCategoryRootByOwner
//                    .computeIfAbsent(ownerUid, this::getPropertyCategoryRoot);
//            var propertyParam = buildPropertyCreateParam(ownerUid, create.property, categoryId);
//            if (propertyParam.getDataType() == null) {
//                propertyParam.setDataType(OntologyDataTypeEnum.String);
//            }
//            ontologyPropertyService.createProperty(propertyParam);
//            summary.setCreatedPropertyCount(summary.getCreatedPropertyCount() + 1);
//        }
//
//        Integer defaultLinkCategoryId = newLinkCreates.isEmpty() ? null : getLinkCategoryRoot(spaceId);
//        for (var create : newLinkCreates) {
//            var linkApiName = StringUtils.isNotBlank(create.link.getApiName())
//                    ? create.link.getApiName()
//                    : ("relation_" + IdGenerator.generateUUID());
//            var linkParam = new OntologyLinkCreateParam()
//                    .setName(create.link.getName())
//                    .setApiName(linkApiName)
//                    .setDescription(create.link.getDescription())
//                    .setOntologyUniqueIdentifierFrom(uidByFinalApiName.get(create.fromApiName))
//                    .setOntologyUniqueIdentifierTo(uidByFinalApiName.get(create.toApiName))
//                    .setType(OntologyLinkTypeEnum.OTHER)
//                    .setSpaceId(spaceId)
//                    .setCategoryId(defaultLinkCategoryId);
//            ontologyLinkGroupService.createLink(linkParam);
//            summary.setCreatedLinkCount(summary.getCreatedLinkCount() + 1);
//        }
//        for (var update : linkUpdates) {
//            var wrapper = new LambdaUpdateWrapper<OntologyLinkGroup>()
//                    .eq(OntologyLinkGroup::getUniqueIdentifier, update.uid)
//                    .set(OntologyLinkGroup::getUpdateTime, new Date());
//            if (update.writes.containsKey("name")) {
//                wrapper.set(OntologyLinkGroup::getName, update.writes.get("name"));
//            }
//            if (update.writes.containsKey("apiName")) {
//                wrapper.set(OntologyLinkGroup::getApiName, update.writes.get("apiName"));
//            }
//            if (update.writes.containsKey("description")) {
//                wrapper.set(OntologyLinkGroup::getDescription, update.writes.get("description"));
//            }
//            linkMapper.update(null, wrapper);
//            summary.setUpdatedLinkCount(summary.getUpdatedLinkCount() + 1);
//        }
//
//        return OntologySpaceCanvasCreateVO.builder()
//                .spaceId(spaceId)
//                .committed(true)
//                .saved(summary)
//                .conflicts(allConflicts)
//                .canvas(getSpaceCanvasContent(spaceId))
//                .build();
//    }
//
//    @Override
//    public OntologySpaceCanvasCreateParam getSpaceCanvasContent(Integer spaceId) {
//        var space = spaceMapper.selectById(spaceId);
//        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
//
//        var canvas = new OntologySpaceCanvasCreateParam()
//                .setSpaceId(spaceId)
//                .setOntologies(Lists.newArrayList())
//                .setLinks(Lists.newArrayList());
//
//        var metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyMeta::getId));
//        if (CollectionUtils.isEmpty(metas)) {
//            return canvas;
//        }
//
//        var properties = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
//                .in(OntologyProperty::getOntologyUniqueIdentifier,
//                        metas.stream().map(OntologyMeta::getUniqueIdentifier).collect(Collectors.toList()))
//                .eq(OntologyProperty::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyProperty::getId));
//        var propertiesByOntology = properties.stream()
//                .collect(Collectors.groupingBy(OntologyProperty::getOntologyUniqueIdentifier));
//
//        // 关系端点以对象 apiName 表达，与创建时 fromOntologyApiName/toOntologyApiName 的解析口径一致
//        var apiNameByUid = metas.stream()
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));
//        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue())
//                .orderByAsc(OntologyLinkGroup::getId));
//
//        canvas.setOntologies(metas.stream()
//                .map(meta -> new OntologySpaceCanvasCreateParam.CanvasOntology()
//                        .setUniqueIdentifier(meta.getUniqueIdentifier())
//                        .setDisplayName(meta.getDisplayName())
//                        .setApiName(meta.getApiName())
//                        .setDescription(meta.getDescription())
//                        .setIconUrl(meta.getIcon())
//                        .setProperties(propertiesByOntology.getOrDefault(meta.getUniqueIdentifier(), Lists.newArrayList())
//                                .stream().map(this::buildCanvasProperty).collect(Collectors.toList())))
//                .collect(Collectors.toList()));
//        //端点对象已停用/已删除的关系在画布上连不出线，不返回
//        canvas.setLinks(links.stream()
//                .filter(link -> apiNameByUid.containsKey(link.getOntologyUniqueIdentifierFrom())
//                        && apiNameByUid.containsKey(link.getOntologyUniqueIdentifierTo()))
//                .map(link -> new OntologySpaceCanvasCreateParam.CanvasLink()
//                        .setUniqueIdentifier(link.getUniqueIdentifier())
//                        .setName(link.getName())
//                        .setApiName(link.getApiName())
//                        .setDescription(link.getDescription())
//                        .setFromOntologyApiName(apiNameByUid.get(link.getOntologyUniqueIdentifierFrom()))
//                        .setToOntologyApiName(apiNameByUid.get(link.getOntologyUniqueIdentifierTo())))
//                .collect(Collectors.toList()));
//        return canvas;
//    }
//
//    private OntologySpaceCanvasCreateParam.CanvasProperty buildCanvasProperty(OntologyProperty property) {
//        return new OntologySpaceCanvasCreateParam.CanvasProperty()
//                .setUniqueIdentifier(property.getUniqueIdentifier())
//                .setDisplayName(property.getDisplayName())
//                .setApiName(property.getApiName())
//                .setDataType(property.getPropertyType())
//                .setStorageGroup(property.getStorageGroup())
//                .setDescription(property.getDescription())
//                .setIsPrimaryKey(property.getIsPrimaryKey() != null && property.getIsPrimaryKey() == 1)
//                .setIsTitleKey(property.getIsTitleKey() != null && property.getIsTitleKey() == 1)
//                .setDefaultValue(property.getDefaultValue());
//    }
//
//    private OntologyPropertyCreateParam buildPropertyCreateParam(String ontologyUniqueIdentifier,
//                                                                 OntologySpaceCanvasCreateParam.CanvasProperty canvasProperty,
//                                                                 Integer propertyCategoryId) {
//        var propertyParam = new OntologyPropertyCreateParam()
//                .setDisplayName(canvasProperty.getDisplayName())
//                .setApiName(canvasProperty.getApiName())
//                .setDataType(canvasProperty.getDataType())
//                .setDescription(canvasProperty.getDescription())
//                .setIsPrimaryKey(Boolean.TRUE.equals(canvasProperty.getIsPrimaryKey()))
//                .setIsTitleKey(Boolean.TRUE.equals(canvasProperty.getIsTitleKey()))
//                .setDefaultValue(canvasProperty.getDefaultValue())
//                .setStorageGroup(canvasProperty.getStorageGroup())
//                .setCategoryId(propertyCategoryId);
//        propertyParam.setOntologyIdentifier(ontologyUniqueIdentifier);
//        return propertyParam;
//    }
//
//    private static <T> List<T> safeList(List<T> list) {
//        return list == null ? new ArrayList<>() : list;
//    }
//
//    private static boolean isOne(Integer value) {
//        return value != null && value == 1;
//    }
//
//    private static OntologySpaceCanvasCreateVO.CanvasSaveSummary zeroSummary() {
//        return OntologySpaceCanvasCreateVO.CanvasSaveSummary.builder().build();
//    }
//
//    private static void addStructuralConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
//                                              String type, String uid, String apiName, String displayName,
//                                              String parentOntologyUid, String reason, String message) {
//        addConflict(conflicts, type, uid, apiName, displayName, parentOntologyUid, reason, message);
//    }
//
//    private static void addFieldConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
//                                         String type, String uid, String apiName, String displayName,
//                                         String parentOntologyUid, String reason, String message) {
//        addConflict(conflicts, type, uid, apiName, displayName, parentOntologyUid, reason, message);
//    }
//
//    private static void addConflict(List<OntologySpaceCanvasCreateVO.CanvasConflict> conflicts,
//                                    String type, String uid, String apiName, String displayName,
//                                    String parentOntologyUid, String reason, String message) {
//        conflicts.add(OntologySpaceCanvasCreateVO.CanvasConflict.builder()
//                .type(type)
//                .uniqueIdentifier(uid)
//                .apiName(apiName)
//                .displayName(displayName)
//                .parentOntologyUniqueIdentifier(parentOntologyUid)
//                .reason(reason)
//                .message(message)
//                .build());
//    }
//
//    /**
//     * 字段级三段合并：current == null 表示前端未修改；用户没改的字段一律保留数据库现值，
//     * 双方都改且值不同才记冲突，冲突字段不写入。
//     */
//    private static void mergeField(CanvasFieldMerge merge, String fieldName,
//                                   Object baseValue, Object currentValue, Object dbValue) {
//        if (currentValue == null) {
//            return;
//        }
//        boolean userChanged = !Objects.equals(currentValue, baseValue);
//        boolean otherChanged = !Objects.equals(dbValue, baseValue);
//        if (!userChanged) {
//            return;
//        }
//        if (!otherChanged) {
//            merge.writes.put(fieldName, currentValue);
//            return;
//        }
//        if (Objects.equals(currentValue, dbValue)) {
//            return;
//        }
//        merge.conflicts.add(OntologySpaceCanvasCreateVO.FieldConflict.builder()
//                .field(fieldName)
//                .baseValue(baseValue)
//                .currentValue(currentValue)
//                .dbValue(dbValue)
//                .build());
//    }
//
//    private static CanvasFieldMerge mergeOntology(OntologySpaceCanvasCreateParam.CanvasOntology base,
//                                                  OntologySpaceCanvasCreateParam.CanvasOntology current,
//                                                  OntologyMeta db) {
//        var merge = new CanvasFieldMerge();
//        mergeField(merge, "displayName",
//                base == null ? null : base.getDisplayName(), current.getDisplayName(), db.getDisplayName());
//        mergeField(merge, "description",
//                base == null ? null : base.getDescription(), current.getDescription(), db.getDescription());
//        mergeField(merge, "iconUrl",
//                base == null ? null : base.getIconUrl(), current.getIconUrl(), db.getIcon());
//        return merge;
//    }
//
//    private static CanvasFieldMerge mergeProperty(OntologySpaceCanvasCreateParam.CanvasProperty base,
//                                                  OntologySpaceCanvasCreateParam.CanvasProperty current,
//                                                  OntologyProperty db) {
//        var merge = new CanvasFieldMerge();
//        mergeField(merge, "displayName", base.getDisplayName(), current.getDisplayName(), db.getDisplayName());
//        mergeField(merge, "apiName", base.getApiName(), current.getApiName(), db.getApiName());
//        mergeField(merge, "dataType", base.getDataType(), current.getDataType(), db.getPropertyType());
//        mergeField(merge, "storageGroup", base.getStorageGroup(), current.getStorageGroup(), db.getStorageGroup());
//        mergeField(merge, "description", base.getDescription(), current.getDescription(), db.getDescription());
//        mergeField(merge, "isPrimaryKey", base.getIsPrimaryKey(), current.getIsPrimaryKey(), isOne(db.getIsPrimaryKey()));
//        mergeField(merge, "isTitleKey", base.getIsTitleKey(), current.getIsTitleKey(), isOne(db.getIsTitleKey()));
//        mergeField(merge, "defaultValue", base.getDefaultValue(), current.getDefaultValue(), db.getDefaultValue());
//        return merge;
//    }
//
//    private static CanvasFieldMerge mergeLink(OntologySpaceCanvasCreateParam.CanvasLink base,
//                                              OntologySpaceCanvasCreateParam.CanvasLink current,
//                                              OntologyLinkGroup db) {
//        var merge = new CanvasFieldMerge();
//        mergeField(merge, "name", base.getName(), current.getName(), db.getName());
//        mergeField(merge, "apiName", base.getApiName(), current.getApiName(), db.getApiName());
//        mergeField(merge, "description", base.getDescription(), current.getDescription(), db.getDescription());
//        return merge;
//    }
//
//    private static boolean userChanged(Object currentValue, Object baseValue) {
//        return currentValue != null && !Objects.equals(currentValue, baseValue);
//    }
//
//    private static boolean ontologyUserEdited(OntologySpaceCanvasCreateParam.CanvasOntology current,
//                                              OntologySpaceCanvasCreateParam.CanvasOntology base) {
//        if (base == null) {
//            return true;
//        }
//        return userChanged(current.getDisplayName(), base.getDisplayName())
//                || userChanged(current.getDescription(), base.getDescription())
//                || userChanged(current.getIconUrl(), base.getIconUrl());
//    }
//
//    private static boolean ontologyDbChanged(OntologyMeta db, OntologySpaceCanvasCreateParam.CanvasOntology base) {
//        return !Objects.equals(db.getDisplayName(), base.getDisplayName())
//                || !Objects.equals(db.getDescription(), base.getDescription())
//                || !Objects.equals(db.getIcon(), base.getIconUrl());
//    }
//
//    private static boolean propertyUserEdited(OntologySpaceCanvasCreateParam.CanvasProperty current,
//                                              OntologySpaceCanvasCreateParam.CanvasProperty base) {
//        if (base == null) {
//            return true;
//        }
//        return userChanged(current.getDisplayName(), base.getDisplayName())
//                || userChanged(current.getApiName(), base.getApiName())
//                || userChanged(current.getDataType(), base.getDataType())
//                || userChanged(current.getStorageGroup(), base.getStorageGroup())
//                || userChanged(current.getDescription(), base.getDescription())
//                || userChanged(current.getIsPrimaryKey(), base.getIsPrimaryKey())
//                || userChanged(current.getIsTitleKey(), base.getIsTitleKey())
//                || userChanged(current.getDefaultValue(), base.getDefaultValue());
//    }
//
//    private static boolean propertyDbChanged(OntologyProperty db,
//                                             OntologySpaceCanvasCreateParam.CanvasProperty base) {
//        return !Objects.equals(db.getDisplayName(), base.getDisplayName())
//                || !Objects.equals(db.getApiName(), base.getApiName())
//                || !Objects.equals(db.getPropertyType(), base.getDataType())
//                || !Objects.equals(db.getStorageGroup(), base.getStorageGroup())
//                || !Objects.equals(db.getDescription(), base.getDescription())
//                || !Objects.equals(isOne(db.getIsPrimaryKey()), base.getIsPrimaryKey())
//                || !Objects.equals(isOne(db.getIsTitleKey()), base.getIsTitleKey())
//                || !Objects.equals(db.getDefaultValue(), base.getDefaultValue());
//    }
//
//    private static boolean linkUserEdited(OntologySpaceCanvasCreateParam.CanvasLink current,
//                                          OntologySpaceCanvasCreateParam.CanvasLink base) {
//        if (base == null) {
//            return true;
//        }
//        return userChanged(current.getName(), base.getName())
//                || userChanged(current.getApiName(), base.getApiName())
//                || userChanged(current.getDescription(), base.getDescription())
//                || userChanged(current.getFromOntologyApiName(), base.getFromOntologyApiName())
//                || userChanged(current.getToOntologyApiName(), base.getToOntologyApiName());
//    }
//
//    private static boolean linkDbChanged(OntologyLinkGroup db,
//                                         OntologySpaceCanvasCreateParam.CanvasLink base) {
//        return !Objects.equals(db.getName(), base.getName())
//                || !Objects.equals(db.getApiName(), base.getApiName())
//                || !Objects.equals(db.getDescription(), base.getDescription());
//    }
//
//    /**
//     * 把前端给的对象标识解析成最终存活对象的 apiName：先按 apiName 匹配，再按显示名称匹配。
//     */
//    private static String resolveFinalApiName(String apiNameOrDisplayName,
//                                              Set<String> finalApiNames,
//                                              Map<String, String> displayNameToFinalApiName) {
//        if (StringUtils.isBlank(apiNameOrDisplayName)) {
//            return null;
//        }
//        if (finalApiNames.contains(apiNameOrDisplayName)) {
//            return apiNameOrDisplayName;
//        }
//        return displayNameToFinalApiName.get(apiNameOrDisplayName);
//    }
//
//    /**
//     * 合并后该对象是否还有属性承担主键/标题键：前端没传的开关按 base 值算。
//     */
//    private static boolean hasFinalKey(String ownerUid,
//                                       List<OntologySpaceCanvasCreateParam.CanvasProperty> currentProperties,
//                                       Map<String, CanvasPropertyRef> basePropertyByUid,
//                                       boolean primaryKey) {
//        for (var property : safeList(currentProperties)) {
//            Boolean value = primaryKey ? property.getIsPrimaryKey() : property.getIsTitleKey();
//            if (value == null) {
//                String uid = property.getUniqueIdentifier();
//                var baseRef = uid == null ? null : basePropertyByUid.get(uid);
//                if (baseRef == null || !Objects.equals(baseRef.ownerOntologyUid, ownerUid)) {
//                    continue;
//                }
//                value = primaryKey ? baseRef.property.getIsPrimaryKey() : baseRef.property.getIsTitleKey();
//            }
//            if (Boolean.TRUE.equals(value)) {
//                return true;
//            }
//        }
//        return false;
//    }
//
//    /**
//     * 删除主键/标题键属性前先把标记清掉：deleteProperty 以数据库现值为准拒绝删除，
//     * 而“换主键时删旧属性”需要这一步让位。
//     */
//    private void clearPropertyKeysBeforeDelete(OntologyProperty property) {
//        if (property == null) {
//            return;
//        }
//        boolean clearPrimaryKey = isOne(property.getIsPrimaryKey());
//        boolean clearTitleKey = isOne(property.getIsTitleKey());
//        if (!clearPrimaryKey && !clearTitleKey) {
//            return;
//        }
//        var wrapper = new LambdaUpdateWrapper<OntologyProperty>()
//                .eq(OntologyProperty::getUniqueIdentifier, property.getUniqueIdentifier())
//                .set(OntologyProperty::getUpdateTime, new Date());
//        if (clearPrimaryKey) {
//            wrapper.set(OntologyProperty::getIsPrimaryKey, 0);
//        }
//        if (clearTitleKey) {
//            wrapper.set(OntologyProperty::getIsTitleKey, 0);
//        }
//        propertyMapper.update(null, wrapper);
//    }
//
//    private void applyCanvasPropertyUpdate(CanvasPropertyUpdate update) {
//        var param = new OntologyPropertyUpdateParam()
//                .setDisplayName(update.finalDisplayName())
//                .setDataType(update.finalDataType())
//                .setDescription(update.finalDescription())
//                .setIsTitleKey(update.finalTitleKey())
//                .setIsPrimaryKey(update.finalPrimaryKey())
//                .setDefaultValue(update.finalDefaultValue())
//                .setStorageGroup(update.finalStorageGroup());
//        param.setUniqueIdentifier(update.uid);
//        ontologyPropertyService.updateProperty(param);
//        // updateProperty 不支持改 apiName，这里补一次直接更新；只对未绑定数据源的属性放开
//        if (update.writes.containsKey("apiName")) {
//            var renameWrapper = new LambdaUpdateWrapper<OntologyProperty>()
//                    .eq(OntologyProperty::getUniqueIdentifier, update.uid)
//                    .set(OntologyProperty::getApiName, update.writes.get("apiName"))
//                    .set(OntologyProperty::getUpdateTime, new Date());
//            propertyMapper.update(null, renameWrapper);
//        }
//    }
//
//    /** 属性是否已绑定数据源列：绑定后 apiName 参与列映射，不能再改。 */
//    private static boolean isDatasourceBound(OntologyProperty property) {
//        return StringUtils.isNotBlank(property.getDatasourceId())
//                || StringUtils.isNotBlank(property.getDatasourceColumnName());
//    }
//
//    /** base/current 中的属性及其所属对象，用于校验“属性不能挪到别的对象下”。 */
//    private static class CanvasPropertyRef {
//
//        private final String ownerOntologyUid;
//
//        private final OntologySpaceCanvasCreateParam.CanvasProperty property;
//
//        private CanvasPropertyRef(String ownerOntologyUid,
//                                  OntologySpaceCanvasCreateParam.CanvasProperty property) {
//            this.ownerOntologyUid = ownerOntologyUid;
//            this.property = property;
//        }
//    }
//
//    /** 待新建的属性；所属对象是新建对象时此时还没有 uid。 */
//    private static class CanvasPropertyCreate {
//
//        private final String ownerOntologyUid;
//
//        private final OntologySpaceCanvasCreateParam.CanvasOntology ownerOntology;
//
//        private final OntologySpaceCanvasCreateParam.CanvasProperty property;
//
//        private CanvasPropertyCreate(String ownerOntologyUid,
//                                     OntologySpaceCanvasCreateParam.CanvasOntology ownerOntology,
//                                     OntologySpaceCanvasCreateParam.CanvasProperty property) {
//            this.ownerOntologyUid = ownerOntologyUid;
//            this.ownerOntology = ownerOntology;
//            this.property = property;
//        }
//    }
//
//    private static class CanvasOntologyUpdate {
//
//        private final String uid;
//
//        private final Map<String, Object> writes;
//
//        private CanvasOntologyUpdate(String uid, Map<String, Object> writes) {
//            this.uid = uid;
//            this.writes = writes;
//        }
//    }
//
//    private static class CanvasPropertyUpdate {
//
//        private final String uid;
//
//        private final OntologyProperty db;
//
//        private final Map<String, Object> writes;
//
//        private CanvasPropertyUpdate(String uid, OntologyProperty db, Map<String, Object> writes) {
//            this.uid = uid;
//            this.db = db;
//            this.writes = writes;
//        }
//
//        private String finalDisplayName() {
//            return (String) writes.getOrDefault("displayName", db.getDisplayName());
//        }
//
//        private OntologyDataTypeEnum finalDataType() {
//            return (OntologyDataTypeEnum) writes.getOrDefault("dataType", db.getPropertyType());
//        }
//
//        private String finalStorageGroup() {
//            return (String) writes.getOrDefault("storageGroup", db.getStorageGroup());
//        }
//
//        private String finalDescription() {
//            return (String) writes.getOrDefault("description", db.getDescription());
//        }
//
//        private String finalDefaultValue() {
//            return (String) writes.getOrDefault("defaultValue", db.getDefaultValue());
//        }
//
//        private Boolean finalPrimaryKey() {
//            return (Boolean) writes.getOrDefault("isPrimaryKey", isOne(db.getIsPrimaryKey()));
//        }
//
//        private Boolean finalTitleKey() {
//            return (Boolean) writes.getOrDefault("isTitleKey", isOne(db.getIsTitleKey()));
//        }
//
//        private boolean needsKeyClear() {
//            return (isOne(db.getIsPrimaryKey()) && !finalPrimaryKey())
//                    || (isOne(db.getIsTitleKey()) && !finalTitleKey());
//        }
//    }
//
//    private static class CanvasLinkUpdate {
//
//        private final String uid;
//
//        private final Map<String, Object> writes;
//
//        private CanvasLinkUpdate(String uid, Map<String, Object> writes) {
//            this.uid = uid;
//            this.writes = writes;
//        }
//    }
//
//    private static class CanvasLinkCreate {
//
//        private final OntologySpaceCanvasCreateParam.CanvasLink link;
//
//        private final String fromApiName;
//
//        private final String toApiName;
//
//        private CanvasLinkCreate(OntologySpaceCanvasCreateParam.CanvasLink link,
//                                 String fromApiName, String toApiName) {
//            this.link = link;
//            this.fromApiName = fromApiName;
//            this.toApiName = toApiName;
//        }
//    }
//
//    private static class CanvasFieldMerge {
//
//        private final Map<String, Object> writes = new LinkedHashMap<>();
//
//        private final List<OntologySpaceCanvasCreateVO.FieldConflict> conflicts = new ArrayList<>();
//
//        private OntologySpaceCanvasCreateVO.CanvasConflict toConflict(String type, String uid, String apiName,
//                                                                      String displayName,
//                                                                      String parentOntologyUid) {
//            String fieldNames = conflicts.stream()
//                    .map(OntologySpaceCanvasCreateVO.FieldConflict::getField)
//                    .collect(Collectors.joining(", "));
//            return OntologySpaceCanvasCreateVO.CanvasConflict.builder()
//                    .type(type)
//                    .uniqueIdentifier(uid)
//                    .apiName(apiName)
//                    .displayName(displayName)
//                    .parentOntologyUniqueIdentifier(parentOntologyUid)
//                    .reason(REASON_FIELD_CONFLICT)
//                    .fields(conflicts)
//                    .message(fieldNames + " 已被他人修改，本次未覆盖")
//                    .build();
//        }
//    }
//
//    /**
//     * 创建（或复用）空间的关系分类树根节点，让画布导入的关系都能挂到分类下。
//     */
//    private Integer createDefaultLinkCategoryRoot(Integer spaceId) {
//        var existingRoot = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
//                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkCategory::getParentId, 0));
//        if (existingRoot != null) {
//            return existingRoot.getId();
//        }
//        var categoryParam = new OntologyLinkCategoryCreateParam()
//                .setParentId(0)
//                .setName("全部");
//        categoryParam.setSpaceId(spaceId);
//        ontologyLinkCategoryService.createCategory(categoryParam);
//        var created = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
//                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkCategory::getParentId, 0)
//                .orderByDesc(OntologyLinkCategory::getId));
//        PreconditionUtils.checkNotNull(created, "创建关系分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
//        return created.getId();
//    }
//
//    /**
//     * 创建（或复用）空间的对象分类树全部，让画布导入的对象都能挂到分类下。
//     */
//    private Integer createDefaultOntologyCategoryRoot(Integer spaceId) {
//        var existingRoot = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
//                .eq(OntologyCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyCategory::getParentId, 0));
//        if (existingRoot != null) {
//            return existingRoot.getId();
//        }
//        var categoryParam = new OntologyCategoryCreateParam()
//                .setParentId(0)
//                .setName("全部");
//        categoryParam.setSpaceId(spaceId);
//        categoryService.createCategory(categoryParam);
//        var created = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
//                .eq(OntologyCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyCategory::getParentId, 0)
//                .orderByDesc(OntologyCategory::getId));
//        PreconditionUtils.checkNotNull(created, "创建对象分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
//        return created.getId();
//    }
//
//    /**
//     * 创建（或复用）空间的行为分类树根节点。
//     */
//    private Integer createDefaultActionCategoryRoot(Integer spaceId) {
//        var existingRoot = actionCategoryService.getOne(new LambdaQueryWrapper<ActionCategory>()
//                .eq(ActionCategory::getOntologySpaceId, spaceId)
//                .eq(ActionCategory::getParentId, 0));
//        if (existingRoot != null) {
//            return existingRoot.getId();
//        }
//        var categoryParam = new ActionCategoryCreateParam()
//                .setParentId(0)
//                .setName("全部");
//        categoryParam.setSpaceId(spaceId);
//        actionCategoryService.createActionCategory(categoryParam);
//        var created = actionCategoryService.getOne(new LambdaQueryWrapper<ActionCategory>()
//                .eq(ActionCategory::getOntologySpaceId, spaceId)
//                .eq(ActionCategory::getParentId, 0)
//                .orderByDesc(ActionCategory::getId));
//        PreconditionUtils.checkNotNull(created, "创建行为分类失败", HttpStatus.INTERNAL_SERVER_ERROR);
//        return created.getId();
//    }
//
//    @Transactional(transactionManager = "mainTransactionManager")
//    @Override
//    public void updateSpace(OntologySpaceUpdateParam param) {
//        //check param
//        var space = spaceMapper.selectById(param.getSpaceId());
//        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
//        //update space by id
//        spaceMapper.updateById(space.setDisplayName(param.getDisplayName())
//                .setDescription(param.getDescription())
//                .setIcon(param.getIconUrl()));
//    }
//
//    @Override
//    public List<OntologySpaceVO> querySpace(Integer type) {
//        var userContext = UserContextHolder.get();
//        List<OntologySpace> spaces;
//        if (SpaceTypeEnum.TOPIC.getValue().equals(SpaceTypeEnum.normalize(type))) {
//            spaces = listAuthorizedTopics();
//        } else {
//            // 空间：当前用户配置了绑定空间时仅返回该空间，未配置则返回全部空间
//            var bindSpaceId = userContext == null ? null : userContext.getSpaceId();
//            spaces = list(new LambdaQueryWrapper<OntologySpace>()
//                    .eq(OntologySpace::getType, SpaceTypeEnum.SPACE.getValue())
//                    .eq(bindSpaceId != null, OntologySpace::getId, bindSpaceId));
//        }
//        if (CollectionUtils.isEmpty(spaces)) {
//            return Lists.newArrayList();
//        }
//        var spaceMap = spaces.stream().collect(Collectors.toMap(v -> v.getId(), v -> v));
//        // 获取对象meta map（按照空间id分组）
//        var metaMap = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                        .in(OntologyMeta::getOntologySpaceId, spaceMap.keySet()))
//                .stream().collect(Collectors.groupingBy(OntologyMeta::getOntologySpaceId));
//
//        // 获取对象action map（key为ontology uniqueIdentifier, value为action 数量）
//        Map<String, Integer> actionMap = actionMapper.countGroupByOntology().stream()
//                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
//        // 获取对象property map（key为ontology uniqueIdentifier, value为property 数量）
//        Map<String, Integer> propertyMap = propertyMapper.countGroupByOntology().stream()
//                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
//        // 获取对象link map（key为ontology spaceId, value为link 数量）
//        Map<Integer, Integer> linkMap = linkMapper.countGroupByOntologySpace().stream()
//                .collect(Collectors.toMap(SpaceStatisticsCountView::getOntologySpaceId, SpaceStatisticsCountView::getCnt));
//
//        //build OntologySpaceVO list
//        var res = spaceMap.values().stream()
//                .<OntologySpaceVO>map(space -> {
//                    int ontologyCnt = 0, actionCnt = 0, propertyCnt = 0, linkCnt = 0, entityCnt = 0;
//                    var metaList = metaMap.get(space.getId());
//                    if (CollectionUtils.isNotEmpty(metaList)) {
//                        ontologyCnt = metaList.size();
//                        for (OntologyMeta meta : metaList) {
//                            var ontologyId = meta.getUniqueIdentifier();
//                            propertyCnt += propertyMap.getOrDefault(ontologyId, 0);
//                            actionCnt += actionMap.getOrDefault(ontologyId, 0);
//                        }
//                        linkCnt = linkMap.getOrDefault(space.getId(), 0);
//                        entityCnt = countSpaceEntities(
//                                metaList.stream().map(OntologyMeta::getUniqueIdentifier).collect(Collectors.toList()),
//                                space.getApiName(), space.getId());
//                    }
//
//                    String iconUrl = space.getIcon();
//                    if (iconUrl == null) {
//                        iconUrl = "";
//                    }
//
//                    OntologySpaceVO vo = new OntologySpaceVO();
//                    vo.setIconUrl(iconUrl);
//                    vo.setApiName(space.getApiName());
//                    vo.setSpaceId(space.getId());
//                    vo.setType(space.getType());
//                    vo.setUsername(space.getUsername());
//                    vo.setDisplayName(space.getDisplayName());
//                    vo.setDescription(space.getDescription());
//                    vo.setOntologyCount(ontologyCnt);
//                    vo.setActionCount(actionCnt);
//                    vo.setPropertyCount(propertyCnt);
//                    vo.setLinkCount(linkCnt);
//                    vo.setEntityCount(entityCnt);
//                    vo.setCreateTime(space.getCreateTime());
//                    vo.setUpdateTime(space.getUpdateTime());
//                    return vo;
//                })
//                .collect(Collectors.toList());
//
//        return res;
//    }
//
//    @Override
//    public List<OntologySpaceVO> querySpaceByName(String name) {
//        if (StringUtils.isEmpty(name)) {
//            return Lists.newArrayList();
//        }
//        var spaces = list(new LambdaQueryWrapper<OntologySpace>()
//                .eq(OntologySpace::getApiName, name)
//                .or().eq(OntologySpace::getDisplayName, name));
//        if (CollectionUtils.isEmpty(spaces)) {
//            return Lists.newArrayList();
//        }
//        var spaceMap = spaces.stream().collect(Collectors.toMap(OntologySpace::getId, v -> v));
//        var metaMap = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                        .in(OntologyMeta::getOntologySpaceId, spaceMap.keySet()))
//                .stream().collect(Collectors.groupingBy(OntologyMeta::getOntologySpaceId));
//        Map<String, Integer> actionMap = actionMapper.countGroupByOntology().stream()
//                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
//        Map<String, Integer> propertyMap = propertyMapper.countGroupByOntology().stream()
//                .collect(Collectors.toMap(OntologyStatisticsCountView::getOntologyUniqueIdentifier, OntologyStatisticsCountView::getCnt));
//        Map<Integer, Integer> linkMap = linkMapper.countGroupByOntologySpace().stream()
//                .collect(Collectors.toMap(SpaceStatisticsCountView::getOntologySpaceId, SpaceStatisticsCountView::getCnt));
//
//        return spaceMap.values().stream()
//                .<OntologySpaceVO>map(space -> {
//                    int ontologyCnt = 0, actionCnt = 0, propertyCnt = 0, linkCnt = 0;
//                    var metaList = metaMap.get(space.getId());
//                    if (CollectionUtils.isNotEmpty(metaList)) {
//                        ontologyCnt = metaList.size();
//                        for (OntologyMeta meta : metaList) {
//                            var ontologyId = meta.getUniqueIdentifier();
//                            propertyCnt += propertyMap.getOrDefault(ontologyId, 0);
//                            actionCnt += actionMap.getOrDefault(ontologyId, 0);
//                        }
//                        linkCnt = linkMap.getOrDefault(space.getId(), 0);
//                    }
//                    return OntologySpaceVO.builder()
//                            .iconUrl(space.getIcon())
//                            .apiName(space.getApiName())
//                            .spaceId(space.getId())
//                            .displayName(space.getDisplayName())
//                            .description(space.getDescription())
//                            .ontologyCount(ontologyCnt)
//                            .actionCount(actionCnt)
//                            .propertyCount(propertyCnt)
//                            .linkCount(linkCnt)
//                            .createTime(space.getCreateTime())
//                            .updateTime(space.getUpdateTime())
//                            .build();
//                })
//                .collect(Collectors.toList());
//    }
//
//    @Override
//    public OntologySpaceStatisticVO getStatistic(Integer spaceId) {
//        //check space
//        var space = spaceMapper.selectById(spaceId);
//        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
//        return buildStatistic(space);
//    }
//
//    /**
//     * 当前用户可见的主题。
//     *
//     * <p>主题即 ontology_space 中 type=TOPIC 的行，可见性口径为"创建人=当前用户"，
//     * admin/admin1 不限创建人。GET /space?type=1 与主题统计接口共用此方法，避免两处口径漂移。</p>
//     */
//    private List<OntologySpace> listAuthorizedTopics() {
//        var userContext = UserContextHolder.get();
//        var username = userContext == null ? null : userContext.getUsername();
//        var skipUserFilter = username != null && TOPIC_ADMIN_USERNAMES.contains(username);
//        return list(new LambdaQueryWrapper<OntologySpace>()
//                .eq(OntologySpace::getType, SpaceTypeEnum.TOPIC.getValue())
//                .eq(!skipUserFilter, OntologySpace::getUsername, username)
//                .orderByDesc(OntologySpace::getId));
//    }
//
//    @Override
//    public OntologyTopicStatisticVO getTopicStatistic() {
//        var topics = listAuthorizedTopics();
//        if (CollectionUtils.isEmpty(topics)) {
//            // 无可访问主题时不查库，直接返回空列表与零值合计
//            return OntologyTopicStatisticVO.builder()
//                    .topics(Lists.newArrayList())
//                    .overall(OntologySpaceStatisticVO.builder()
//                            .ontologyCount(0).linkCount(0).functionCount(0).actionCount(0)
//                            .actionSchedulingCount(0).entityCount(0).datasourceSizeBytes(0L)
//                            .build())
//                    .build();
//        }
//        var items = topics.stream().map(this::buildStatistic).collect(Collectors.toList());
//        var topicIds = topics.stream().map(OntologySpace::getId).collect(Collectors.toList());
//        // 合计：对象/关系/行为/调度/实例/存储量按主题归属互不共享，直接相加；
//        // 函数数按 api 跨主题去重，同一 api 出现在多个主题下只计一次
//        var overall = OntologySpaceStatisticVO.builder()
//                .ontologyCount(items.stream().mapToInt(OntologySpaceStatisticVO::getOntologyCount).sum())
//                .linkCount(items.stream().mapToInt(OntologySpaceStatisticVO::getLinkCount).sum())
//                .functionCount(Math.toIntExact(functionMapper.countDistinctApi(topicIds)))
//                .actionCount(items.stream().mapToInt(OntologySpaceStatisticVO::getActionCount).sum())
//                .actionSchedulingCount(items.stream().mapToInt(OntologySpaceStatisticVO::getActionSchedulingCount).sum())
//                .entityCount(items.stream().mapToInt(OntologySpaceStatisticVO::getEntityCount).sum())
//                .datasourceSizeBytes(items.stream().mapToLong(OntologySpaceStatisticVO::getDatasourceSizeBytes).sum())
//                .build();
//        return OntologyTopicStatisticVO.builder().topics(items).overall(overall).build();
//    }
//
//    /**
//     * 单个空间/主题的资源统计，口径与 GET /space/statistic 完全一致。
//     *
//     * <p>入参用已加载的 {@link OntologySpace} 而非 id：实例数量与存储量要用 apiName 定位数据湖 schema，
//     * 主题统计已在外层批量拿到空间列表，不必逐个主题再回查一次 ontology_space。</p>
//     */
//    private OntologySpaceStatisticVO buildStatistic(OntologySpace space) {
//        var spaceId = space.getId();
//        // 对象数量
//        var ontologyCount = metaMapper.selectCount(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId));
//        // 关系数量
//        var linkCount = linkMapper.selectCount(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId));
//        // 函数算子数量：function 表按 api+version 存多版本行，按 api 去重才与函数列表页一致
//        var functionCount = functionMapper.countDistinctApi(List.of(spaceId));
//        // 行为数量（行为树单独统计口径，不计入；类别为空的历史行为要保留，所以只排 TREE）
//        var actionCount = actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
//                .eq(OntologyAction::getOntologySpaceId, spaceId)
//                .and(w -> w.isNull(OntologyAction::getActionKind)
//                        .or().ne(OntologyAction::getActionKind, ActionKindEnum.TREE)));
//        // 行为调度数量（调度规则 + 调度任务）
//        var actionSchedulingCount = ruleMapper.selectCount(new LambdaQueryWrapper<ActionHandleRule>()
//                .eq(ActionHandleRule::getOntologySpaceId, spaceId))
//                + taskMapper.selectCount(new LambdaQueryWrapper<ActionHandleTask>()
//                .eq(ActionHandleTask::getOntologySpaceId, spaceId));
//        // 实例数量与数据存储量取自数据湖，schema 名即空间 apiName
//        var entityCount = countSpaceEntities(spaceId, space.getApiName());
//        var datasourceSizeBytes = querySchemaSizeBytes(spaceId, space.getApiName());
//
//        return OntologySpaceStatisticVO.builder()
//                .spaceId(spaceId)
//                .displayName(space.getDisplayName())
//                .ontologyCount(Math.toIntExact(ontologyCount))
//                .linkCount(Math.toIntExact(linkCount))
//                .functionCount(Math.toIntExact(functionCount))
//                .actionCount(Math.toIntExact(actionCount))
//                .actionSchedulingCount(Math.toIntExact(actionSchedulingCount))
//                .entityCount(entityCount)
//                .datasourceSizeBytes(datasourceSizeBytes)
//                .build();
//    }
//
//    /**
//     * 空间实例数量 = 本空间对象的主键属性所绑实体主表的行数合计。
//     *
//     * <p>schema 固定取空间 apiName（属性的 datasource_schema 历史数据可能为空），主表名取属性的 datasource_id；
//     * 一张主表被多个对象共用时只计一次；与对象详情页实例数同口径，不过滤 is_deleted 软删行。</p>
//     *
//     * <p>只统计 schema 里真实存在的表：对象删除后属性已删而实体表保留，反之属性也可能指向尚未建出的表。</p>
//     *
//     * <p>数据湖不可达时返回 0 并记 warn，不让整个空间统计接口失败。</p>
//     */
//    private int countSpaceEntities(Integer spaceId, String schemaName) {
//        try {
//            var ontologyIdentifiers = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                            .select(OntologyMeta::getUniqueIdentifier)
//                            .eq(OntologyMeta::getOntologySpaceId, spaceId))
//                    .stream()
//                    // 单列投影下整行取值全空时 MyBatis 给的是 null 元素，不挡掉就在 map 里 NPE
//                    .filter(Objects::nonNull)
//                    .map(OntologyMeta::getUniqueIdentifier)
//                    .filter(StringUtils::isNotEmpty)
//                    .collect(Collectors.toList());
//            return countSpaceEntities(ontologyIdentifiers, schemaName, spaceId);
//        } catch (Exception e) {
//            log.warn("空间 {} 实例数量取数失败，schema={}", spaceId, schemaName, e);
//            return 0;
//        }
//    }
//
//    /** 已加载对象列表时复用其唯一标识，避免空间列表接口逐空间重复查询 ontology_meta。 */
//    private int countSpaceEntities(List<String> ontologyIdentifiers, String schemaName, Integer spaceId) {
//        try {
//            if (CollectionUtils.isEmpty(ontologyIdentifiers)) {
//                return 0;
//            }
//            var existingTables = new HashSet<>(tableMetadataService.listTableNames(schemaName));
//            var mainTables = propertyMapper.selectList(new LambdaQueryWrapper<OntologyProperty>()
//                            .select(OntologyProperty::getDatasourceId)
//                            .eq(OntologyProperty::getIsPrimaryKey, 1)
//                            .in(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifiers))
//                    .stream()
//                    .filter(Objects::nonNull)
//                    .map(OntologyProperty::getDatasourceId)
//                    .filter(StringUtils::isNotEmpty)
//                    // 表名以 ${} 拼进 count SQL，含双引号会把标识符的引号配错，这类异常表名不计入
//                    .filter(tableName -> tableName.indexOf('"') < 0)
//                    .filter(existingTables::contains)
//                    .distinct()
//                    .collect(Collectors.toList());
//            return Math.toIntExact(entityService.countEntities(schemaName, mainTables));
//        } catch (Exception e) {
//            log.warn("空间 {} 实例数量取数失败，schema={}", spaceId, schemaName, e);
//            return 0;
//        }
//    }
//
//    /**
//     * 空间数据存储量 = 数据湖中该空间 schema 占用的磁盘字节数（含索引与 TOAST）。
//     *
//     * <p>按 schema 整体取数，因此已删对象残留的实体表也计入，与实例数量的口径不完全对称。</p>
//     *
//     * <p>数据湖不可达时返回 0 并记 warn，不让整个空间统计接口失败。</p>
//     */
//    private long querySchemaSizeBytes(Integer spaceId, String schemaName) {
//        try {
//            return tableMetadataService.getSchemaSizeBytes(schemaName);
//        } catch (Exception e) {
//            log.warn("空间 {} 数据存储量取数失败，schema={}", spaceId, schemaName, e);
//            return 0L;
//        }
//    }
//
//                .build();
//    }
//
//    /**
//     * 当空间对象数量为0时才可删除，删除对象空间不会删除db下的schema
//     *
//     * @param spaceId
//     */
//    @Transactional(transactionManager = "mainTransactionManager")
//    @Override
//    public void deleteSpace(Integer spaceId) {
//        //check param
//        var space = spaceMapper.selectById(spaceId);
//        PreconditionUtils.checkNotNull(space, "空间id不存在", HttpStatus.BAD_REQUEST);
//        var metaList = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>().eq(OntologyMeta::getOntologySpaceId, spaceId));
//        PreconditionUtils.checkArgument(CollectionUtils.isEmpty(metaList), "该空间下存在对象，不能删除", HttpStatus.BAD_REQUEST);
//        //delete ontology category
//        categoryMapper.delete(new LambdaQueryWrapper<OntologyCategory>().eq(OntologyCategory::getOntologySpaceId, spaceId));
//        //delete links and link categories：不清理会留下指向已删空间的孤儿关系，使全局概览数大于各空间之和
//        linkMapper.delete(new LambdaQueryWrapper<OntologyLinkGroup>().eq(OntologyLinkGroup::getOntologySpaceId, spaceId));
//        ontologyLinkCategoryMapper.delete(new LambdaQueryWrapper<OntologyLinkCategory>().eq(OntologyLinkCategory::getOntologySpaceId, spaceId));
//        //delete space
//        removeById(spaceId);
//    }
//
//    @Transactional(transactionManager = "mainTransactionManager")
//    @Override
//    @SneakyThrows
//    public List<String> importOntologySpace(MultipartFile file) {
//        InputStream inputStream = file.getInputStream();
//        var spaceCreateDTO = jsonMapper.readValue(inputStream, new TypeReference<OntologySpaceCreateDTO>() {
//        });
//        //create ontology space
//        var ontologySpace = spaceCreateDTO.getOntologySpace();
//        if (ontologySpace == null) {
//            return Lists.newArrayList();
//        }
//        var spaceId = proxy.createSpace(OntologySpaceCreateParam.builder()
//                .apiName(ontologySpace.getApiName())
//                .description(ontologySpace.getDescription())
//                .displayName(ontologySpace.getDisplayName())
//                .build());
//        //create ontology category：挂到 createSpace 已默认创建的根分类"全部"下（用根 id 作 parentId），避免与其争用 parentId=0 而报"无效的parentId"
//        var category = spaceCreateDTO.getOntologyCategory();
//        if (category != null) {
//            var rootId = getOntologyCategoryRoot(spaceId);
//            // 如果导入的分类树顶层名为"全部"（与自动创建的根重名），跳过它，直接导入其子节点，避免嵌套成"全部/全部/..."
//            if ("全部".equals(category.getName()) && CollectionUtils.isNotEmpty(category.getChildren())) {
//                for (var child : category.getChildren()) {
//                    var childParam = OntologyCategoryCreateParam.builder()
//                            .name(child.getName())
//                            .children(child.getChildren())
//                            .parentId(rootId)
//                            .build();
//                    childParam.setSpaceId(spaceId);
//                    categoryService.createCategory(childParam);
//                }
//            } else {
//                category.setParentId(rootId);
//                category.setSpaceId(spaceId);
//                categoryService.createCategory(category);
//            }
//        }
//        //import link category：关系分类同样挂到默认根分类"全部"下
//        var linkCategory = spaceCreateDTO.getLinkCategory();
//        if (linkCategory != null) {
//            var linkRootId = getLinkCategoryRoot(spaceId);
//            if ("全部".equals(linkCategory.getName())) {
//                // 导出文件的顶层就是自动创建的"全部"根，跳过它自身，只导入子节点，避免嵌套出"全部/全部"
//                if (CollectionUtils.isNotEmpty(linkCategory.getChildren())) {
//                    for (var child : linkCategory.getChildren()) {
//                        var childParam = new OntologyLinkCategoryCreateParam()
//                                .setName(child.getName())
//                                .setChildren(child.getChildren())
//                                .setParentId(linkRootId);
//                        childParam.setSpaceId(spaceId);
//                        ontologyLinkCategoryService.createCategory(childParam);
//                    }
//                }
//            } else {
//                linkCategory.setParentId(linkRootId);
//                linkCategory.setSpaceId(spaceId);
//                ontologyLinkCategoryService.createCategory(linkCategory);
//            }
//        }
//        //import ontologies
//        List<String> failedOntology = Lists.newArrayList();
//        //对象显示名称 -> 实例「导出主键 → 新主键」映射，实例关系边落位时据此还原到正确的实例对
//        Map<String, Map<String, Object>> pkMappingByOntologyName = new HashMap<>();
//        if (CollectionUtils.isNotEmpty(spaceCreateDTO.getOntologies())) {
//            spaceCreateDTO.getOntologies().forEach(dto -> {
//                try {
//                    var pkMapping = ontologyMetaService.importOntology(dto, spaceId);
//                    if (pkMapping != null) {
//                        pkMappingByOntologyName.put(dto.getMetadata().getDisplayName(), pkMapping);
//                    }
//                } catch (Exception e) {
//                    log.error("对象 {} 导入失败", dto.getMetadata().getDisplayName(), e);
//                    failedOntology.add(dto.getMetadata().getDisplayName());
//                }
//            });
//        }
//        //处理继承关系：所有对象导入完成后，根据 parentOntologyDisplayName 设置 parentUniqueIdentifier
//        importInheritanceRelations(spaceId, spaceCreateDTO.getOntologies());
//        //import links：关系端点按对象显示名称解析为新对象id，必须在全部对象导入完成后创建
//        importOntologyLinks(spaceId, spaceCreateDTO.getLinks(), pkMappingByOntologyName);
//        //import functions / action categories / actions：行为按名称引用对象、属性、关系与函数，须最后导入
//        importSpaceFunctions(spaceId, spaceCreateDTO.getFunctions());
//        importActionCategories(spaceId, spaceCreateDTO.getActionCategory());
//        importSpaceActions(spaceId, spaceCreateDTO.getActions());
//        return failedOntology;
//    }
//
//    @Transactional(transactionManager = "mainTransactionManager")
//    @Override
//    @SneakyThrows
//    public List<String> importOntologySpaceToTarget(Integer targetSpaceId, MultipartFile file) {
//        InputStream inputStream = file.getInputStream();
//        var spaceCreateDTO = jsonMapper.readValue(inputStream, new TypeReference<OntologySpaceCreateDTO>() {
//        });
//
//        // 验证目标空间存在
//        var targetSpace = spaceMapper.selectById(targetSpaceId);
//        if (targetSpace == null) {
//            throw new BusinessException("目标空间不存在：" + targetSpaceId, HttpStatus.BAD_REQUEST);
//        }
//
//        // 导入分类树（替换目标空间的分类结构）
//        var category = spaceCreateDTO.getOntologyCategory();
//        if (category != null) {
//            // 先删除目标空间的所有分类
//            var existingCategories = categoryService.list(new LambdaQueryWrapper<OntologyCategory>()
//                    .eq(OntologyCategory::getOntologySpaceId, targetSpaceId));
//            if (CollectionUtils.isNotEmpty(existingCategories)) {
//                categoryService.removeByIds(existingCategories.stream().map(OntologyCategory::getId).collect(Collectors.toList()));
//            }
//            // 用导出文件的分类树重新创建
//            category.setParentId(0);
//            category.setSpaceId(targetSpaceId);
//            categoryService.createCategory(category);
//        }
//
//        // 导入关系分类树（替换目标空间的关系分类结构）
//        var linkCategory = spaceCreateDTO.getLinkCategory();
//        if (linkCategory != null) {
//            // 先删除目标空间的所有关系分类
//            var existingLinkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
//                    .eq(OntologyLinkCategory::getOntologySpaceId, targetSpaceId));
//            if (CollectionUtils.isNotEmpty(existingLinkCategories)) {
//                ontologyLinkCategoryService.removeByIds(existingLinkCategories.stream().map(OntologyLinkCategory::getId).collect(Collectors.toList()));
//            }
//            // 用导出文件的关系分类树重新创建
//            linkCategory.setParentId(0);
//            linkCategory.setSpaceId(targetSpaceId);
//            ontologyLinkCategoryService.createCategory(linkCategory);
//        }
//
//        // 导入对象（先删除冲突对象）
//        List<String> failedOntology = Lists.newArrayList();
//        Map<String, Map<String, Object>> pkMappingByOntologyName = new HashMap<>();
//
//        if (CollectionUtils.isNotEmpty(spaceCreateDTO.getOntologies())) {
//            // 系统表对象列表，这些对象不应该被导入
//            Set<String> systemTables = Set.of("table_field_mapping");
//
//            spaceCreateDTO.getOntologies().forEach(dto -> {
//                try {
//                    var metaData = dto.getMetadata();
//                    if (metaData == null) {
//                        return;
//                    }
//                    // 跳过系统表对象
//                    if (systemTables.contains(metaData.getApiName()) || systemTables.contains(metaData.getDisplayName())) {
//                        log.info("跳过系统表对象：{}", metaData.getDisplayName());
//                        return;
//                    }
//                    // 删除目标空间中冲突的对象（按 displayName 或 apiName 匹配）
//                    deleteConflictingOntologyInSpace(targetSpaceId, metaData.getDisplayName(), metaData.getApiName());
//
//                    var pkMapping = ontologyMetaService.importOntology(dto, targetSpaceId);
//                    if (pkMapping != null) {
//                        pkMappingByOntologyName.put(metaData.getDisplayName(), pkMapping);
//                    }
//                } catch (Exception e) {
//                    log.error("对象 {} 导入失败", dto.getMetadata().getDisplayName(), e);
//                    failedOntology.add(dto.getMetadata().getDisplayName());
//                }
//            });
//        }
//
//        // 处理继承关系
//        importInheritanceRelations(targetSpaceId, spaceCreateDTO.getOntologies());
//
//        // 导入关系
//        importOntologyLinks(targetSpaceId, spaceCreateDTO.getLinks(), pkMappingByOntologyName);
//        // 导入函数、行为分类与行为：行为按名称引用对象、属性、关系与函数，须最后导入
//        importSpaceFunctions(targetSpaceId, spaceCreateDTO.getFunctions());
//        importActionCategories(targetSpaceId, spaceCreateDTO.getActionCategory());
//        importSpaceActions(targetSpaceId, spaceCreateDTO.getActions());
//
//        return failedOntology;
//    }
//
//    /**
//     * 删除目标空间中冲突的对象（按 displayName 或 apiName 匹配）
//     */
//    private void deleteConflictingOntologyInSpace(Integer spaceId, String displayName, String apiName) {
//        // 按 displayName 查找冲突对象
//        var conflictByDisplayName = ontologyMetaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                .eq(OntologyMeta::getDisplayName, displayName));
//        if (conflictByDisplayName != null) {
//            log.info("删除冲突对象（displayName匹配）：{} ({})", displayName, conflictByDisplayName.getUniqueIdentifier());
//            ontologyMetaService.deleteOntology(conflictByDisplayName.getUniqueIdentifier());
//            return;
//        }
//        // 按 apiName 查找冲突对象
//        var conflictByApiName = ontologyMetaService.getOne(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                .eq(OntologyMeta::getApiName, apiName));
//        if (conflictByApiName != null) {
//            log.info("删除冲突对象（apiName匹配）：{} ({})", apiName, conflictByApiName.getUniqueIdentifier());
//            ontologyMetaService.deleteOntology(conflictByApiName.getUniqueIdentifier());
//        }
//    }
//
//    /**
//     * 导入对象继承关系：根据导出时的 parentOntologyDisplayName 解析新空间中的父对象 uniqueIdentifier 并更新
//     */
//    private void importInheritanceRelations(Integer spaceId, List<OntologyCreateDTO> ontologies) {
//        if (CollectionUtils.isEmpty(ontologies)) {
//            return;
//        }
//        // 收集有父对象的对象信息
//        var ontologiesWithParent = ontologies.stream()
//                .filter(dto -> dto.getMetadata() != null
//                        && org.apache.commons.lang3.StringUtils.isNotEmpty(dto.getMetadata().getParentOntologyDisplayName()))
//                .collect(Collectors.toList());
//        if (ontologiesWithParent.isEmpty()) {
//            return;
//        }
//        // 查询新空间中所有对象的 displayName -> uniqueIdentifier 映射
//        var displayNameToUid = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                        .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
//                .stream().collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
//        // 逐个更新父对象关系
//        for (var dto : ontologiesWithParent) {
//            var childDisplayName = dto.getMetadata().getDisplayName();
//            var parentDisplayName = dto.getMetadata().getParentOntologyDisplayName();
//            var childUid = displayNameToUid.get(childDisplayName);
//            var parentUid = displayNameToUid.get(parentDisplayName);
//            if (childUid == null) {
//                log.warn("继承关系导入跳过：子对象 {} 在新空间不存在", childDisplayName);
//                continue;
//            }
//            if (parentUid == null) {
//                log.warn("继承关系导入跳过：父对象 {} 在新空间不存在", parentDisplayName);
//                continue;
//            }
//            // 更新 parentUniqueIdentifier
//            metaMapper.update(null, new LambdaUpdateWrapper<OntologyMeta>()
//                    .eq(OntologyMeta::getUniqueIdentifier, childUid)
//                    .set(OntologyMeta::getParentUniqueIdentifier, parentUid));
//            log.info("继承关系导入成功：{} -> {}", childDisplayName, parentDisplayName);
//        }
//    }
//
//    @Override
//    public OntologySpaceCreateDTO exportOntologySpace(Integer spaceId, OntologyExportTypeEnum exportType) {
//        var space = getById(spaceId);
//        PreconditionUtils.checkNotNull(space, "对象空间不存在:" + spaceId);
//
//        var ontologySpace = OntologySpaceDTO.builder()
//                .apiName(space.getApiName())
//                .displayName(space.getDisplayName())
//                .description(space.getDescription())
//                .build();
//
//        var categories = categoryService.list(new LambdaQueryWrapper<OntologyCategory>()
//                .eq(OntologyCategory::getOntologySpaceId, space.getId()));
//        var ontologyCategory = buildOntologyCategoryTree(categories);
//
//        //一次装配空间下全部对象
//        var ontologies = ontologyMetaService.exportOntologies(space, exportType);
//
//        //空间下的对象关系：端点以对象显示名称表达，导入时据此解析新生成的对象id
//        var enabledMetas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, space.getId())
//                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
//        var uidToDisplayName = enabledMetas.stream()
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getDisplayName, (a, b) -> a));
//        var linkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
//                .eq(OntologyLinkCategory::getOntologySpaceId, space.getId()));
//
//        //行为里的对象、属性引用同样改成名称：对象用显示名称，属性用「对象api.属性api」，导入时按新空间重解析
//        var uidToApiName = enabledMetas.stream()
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));
//        var propertyRefByUid = new HashMap<String, OntologyActionExportDTO.PropertyRef>();
//        var propertyPathByUid = new HashMap<String, String>();
//        if (!enabledMetas.isEmpty()) {
//            var enabledProperties = ontologyPropertyService.list(new LambdaQueryWrapper<OntologyProperty>()
//                    .in(OntologyProperty::getOntologyUniqueIdentifier, uidToDisplayName.keySet())
//                    .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
//            for (var property : enabledProperties) {
//                var objectApiName = uidToApiName.get(property.getOntologyUniqueIdentifier());
//                if (StringUtils.isBlank(objectApiName) || StringUtils.isBlank(property.getApiName())) {
//                    continue;
//                }
//                propertyRefByUid.put(property.getUniqueIdentifier(), OntologyActionExportDTO.PropertyRef.builder()
//                        .ontologyName(uidToDisplayName.get(property.getOntologyUniqueIdentifier()))
//                        .propertyName(property.getApiName())
//                        .build());
//                propertyPathByUid.put(property.getUniqueIdentifier(), objectApiName + "." + property.getApiName());
//            }
//        }
//        var actionCategories = actionCategoryService.getCategoryList(space.getId());
//        var functions = exportFunctions(space.getId());
//
//        return OntologySpaceCreateDTO.builder()
//                .ontologySpace(ontologySpace)
//                .ontologyCategory(ontologyCategory)
//                .linkCategory(buildLinkCategoryTree(linkCategories))
//                .links(exportOntologyLinks(space, linkCategories, uidToDisplayName, exportType))
//                .actionCategory(buildActionCategoryTree(actionCategories))
//                .functions(functions)
//                .actions(exportActions(space, actionCategories, uidToDisplayName, functions,
//                        propertyPathByUid, propertyRefByUid))
//                .ontologies(ontologies)
//                .build();
//    }
//
//    /**
//     * 导出空间内的函数：容器算子不导出（依赖镜像与容器配置，不能随空间带走）。每个 api 只带最新版本，
//     * 与行为绑定函数的取值口径一致。
//     */
//    private List<OntologyFunctionDTO> exportFunctions(Integer spaceId) {
//        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
//                .eq(Function::getOntologySpaceId, spaceId)
//                .orderByAsc(Function::getId));
//        Map<String, Function> latestByApi = new LinkedHashMap<>();
//        for (var function : functions) {
//            if (function.getType() == FunctionTypeEnum.CONTAINER) {
//                continue;
//            }
//            if (function.getStatus() != null && function.getStatus() == Status.DELETE.getValue()) {
//                continue;
//            }
//            var current = latestByApi.get(function.getApi());
//            if (current == null || isNewerFunction(function, current)) {
//                latestByApi.put(function.getApi(), function);
//            }
//        }
//        if (latestByApi.isEmpty()) {
//            return Lists.newArrayList();
//        }
//        var functionIds = latestByApi.values().stream().map(Function::getId).collect(Collectors.toList());
//        var paramsByFunction = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
//                        .in(FunctionParamPO::getFunctionId, functionIds))
//                .stream().collect(Collectors.groupingBy(FunctionParamPO::getFunctionId));
//
//        var result = Lists.<OntologyFunctionDTO>newArrayList();
//        for (var function : latestByApi.values()) {
//            var paramDefs = paramsByFunction.getOrDefault(function.getId(), Lists.newArrayList()).stream()
//                    .sorted(java.util.Comparator.comparing(
//                            p -> p.getParamOrder() == null ? Integer.MAX_VALUE : p.getParamOrder()))
//                    .map(p -> OntologyFunctionDTO.ParamDef.builder()
//                            .paramName(p.getParamName())
//                            .paramType(p.getParamType())
//                            .paramSchema(p.getParamSchema())
//                            .paramOrder(p.getParamOrder())
//                            .description(p.getDescription())
//                            .typeReferenceName(p.getTypeReferenceName())
//                            .typeText(p.getTypeText())
//                            .category(p.getCategory())
//                            .fields(p.getFields())
//                            .build())
//                    .collect(Collectors.toList());
//            // 旧版导入兼容：入参位置按 paramType 取
//            var legacyInputs = paramDefs.stream()
//                    .filter(p -> p.getCategory() == FunctionParamCategoryEnum.INPUT)
//                    .map(p -> OntologyFunctionDTO.InputParam.builder()
//                            .paramName(p.getParamName())
//                            .paramType(StringUtils.defaultIfBlank(p.getTypeText(), p.getParamType() == null ? null : p.getParamType().name()))
//                            .build())
//                    .collect(Collectors.toList());
//            result.add(OntologyFunctionDTO.builder()
//                    .functionApi(function.getApi())
//                    .version(function.getVersion())
//                    .displayName(function.getDisplayName())
//                    .description(function.getDescription())
//                    .model(function.getModel())
//                    .type(function.getType())
//                    .language(function.getLanguage())
//                    .publish(function.getPublish())
//                    .status(function.getStatus())
//                    .code(function.getCode())
//                    .referenceName(function.getReferenceName())
//                    .rateLimitConfig(function.getRateLimitConfig())
//                    .parameters(paramDefs)
//                    .inputParams(legacyInputs)
//                    .build());
//        }
//        return result;
//    }
//
//    /**
//     * 导出空间内的行为与行为树。绑定了未导出函数（容器算子）的行为跳过，引用了被跳过行为的行为树整棵跳过，
//     * 保证导出文件导入后引用都能解析。
//     */
//    private List<OntologyActionExportDTO> exportActions(OntologySpace space,
//                                                        List<ActionCategory> actionCategories,
//                                                        Map<String, String> uidToDisplayName,
//                                                        List<OntologyFunctionDTO> functions,
//                                                        Map<String, String> propertyPathByUid,
//                                                        Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        var actions = actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
//                .eq(OntologyAction::getOntologySpaceId, space.getId())
//                .orderByAsc(OntologyAction::getId));
//        if (CollectionUtils.isEmpty(actions)) {
//            return Lists.newArrayList();
//        }
//        var exportedFunctionApis = functions.stream()
//                .map(OntologyFunctionDTO::getFunctionApi)
//                .collect(Collectors.toSet());
//        var exportedApis = new HashSet<String>();
//        var candidates = Lists.<OntologyAction>newArrayList();
//        for (var action : actions) {
//            if (StringUtils.isNotBlank(action.getFunctionApi())
//                    && !exportedFunctionApis.contains(action.getFunctionApi())) {
//                log.warn("行为 {} 不导出：绑定的函数 {} 未随空间导出（容器算子或已删除）",
//                        action.getApi(), action.getFunctionApi());
//                continue;
//            }
//            candidates.add(action);
//            exportedApis.add(action.getApi());
//        }
//
//        var categoryPathById = actionCategories.stream()
//                .collect(Collectors.toMap(ActionCategory::getId, ActionCategory::getPath, (a, b) -> a));
//        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, space.getId())
//                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
//        var linkApiByUid = links.stream()
//                .filter(link -> StringUtils.isNotBlank(link.getApiName()))
//                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, OntologyLinkGroup::getApiName, (a, b) -> a));
//        var linkNameByUid = links.stream()
//                .filter(link -> link.getName() != null)
//                .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, OntologyLinkGroup::getName, (a, b) -> a));
//
//        // 导出顺序：普通行为在前，行为树在后，两类各自按 id 先后
//        var result = Lists.<OntologyActionExportDTO>newArrayList();
//        for (var action : candidates) {
//            if (action.getActionKind() == ActionKindEnum.TREE) {
//                continue;
//            }
//            result.add(buildActionExport(action, categoryPathById, uidToDisplayName,
//                    linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid));
//        }
//        for (var action : candidates) {
//            if (action.getActionKind() != ActionKindEnum.TREE) {
//                continue;
//            }
//            var treeExport = buildTreeExport(action, exportedApis, categoryPathById, uidToDisplayName,
//                    linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid);
//            if (treeExport != null) {
//                result.add(treeExport);
//            }
//        }
//        return result;
//    }
//
//    /**
//     * 行为树导出前校验其引用的行为都在导出范围内，缺任何一条就整棵不导出。
//     */
//    private OntologyActionExportDTO buildTreeExport(OntologyAction action,
//                                                    Set<String> exportedApis,
//                                                    Map<Integer, String> categoryPathById,
//                                                    Map<String, String> uidToDisplayName,
//                                                    Map<String, String> linkApiByUid,
//                                                    Map<String, String> linkNameByUid,
//                                                    Map<String, String> propertyPathByUid,
//                                                    Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        if (StringUtils.isNotBlank(action.getDefinition())) {
//            var boundApis = new LinkedHashSet<String>();
//            try {
//                collectTreeActionApis(action.getApi(), jsonMapper.readTree(action.getDefinition()).path("roots"), boundApis);
//            } catch (Exception e) {
//                log.warn("行为树 {} 不导出：定义无法解析", action.getApi(), e);
//                return null;
//            }
//            var missing = boundApis.stream().filter(api -> !exportedApis.contains(api))
//                    .collect(Collectors.toList());
//            if (!missing.isEmpty()) {
//                log.warn("行为树 {} 不导出：引用的行为未导出（{}）", action.getApi(), String.join("、", missing));
//                return null;
//            }
//        }
//        return buildActionExport(action, categoryPathById, uidToDisplayName,
//                linkApiByUid, linkNameByUid, propertyPathByUid, propertyRefByUid);
//    }
//
//    private OntologyActionExportDTO buildActionExport(OntologyAction action,
//                                                      Map<Integer, String> categoryPathById,
//                                                      Map<String, String> uidToDisplayName,
//                                                      Map<String, String> linkApiByUid,
//                                                      Map<String, String> linkNameByUid,
//                                                      Map<String, String> propertyPathByUid,
//                                                      Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        var dto = OntologyActionExportDTO.builder()
//                .actionApi(action.getApi())
//                .displayName(action.getDisplayName())
//                .description(action.getDescription())
//                .icon(action.getIcon())
//                .actionKind(action.getActionKind())
//                .status(action.getStatus())
//                .categoryPath(action.getActionCategoryId() == null ? null : categoryPathById.get(action.getActionCategoryId()))
//                .functionApi(action.getFunctionApi())
//                .subjectType(action.getSubjectType())
//                .operation(action.getActionOperation())
//                .storageGroup(action.getStorageGroup())
//                .ontologyNames(action.getOntologyUniqueIdentifier() == null ? null
//                        : action.getOntologyUniqueIdentifier().stream()
//                        .map(uidToDisplayName::get).filter(Objects::nonNull).collect(Collectors.toList()))
//                .propertyPaths(action.getPropertyUniqueIdentifier() == null ? null
//                        : action.getPropertyUniqueIdentifier().stream()
//                        .map(propertyPathByUid::get).filter(Objects::nonNull).collect(Collectors.toList()))
//                .build();
//        dto.setMappingIns(exportActionMappings(action, uidToDisplayName, propertyPathByUid, propertyRefByUid));
//
//        var link = actionLinkMapper.selectOne(new LambdaQueryWrapper<OntologyActionLink>()
//                .eq(OntologyActionLink::getOntologyActionId, action.getId()));
//        if (link != null) {
//            dto.setLinkMapping(exportLinkMapping(link, linkApiByUid, linkNameByUid));
//        }
//        if (action.getSubjectType() == ActionSubjectTypeEnum.BASIC_FUNCTION) {
//            dto.setBasicFunction(exportBasicFunction(action, uidToDisplayName, propertyRefByUid));
//        }
//        if (action.getActionKind() == ActionKindEnum.TREE) {
//            dto.setTreeDefinition(translateTreeDefinition(action.getDefinition(), uidToDisplayName, propertyPathByUid));
//        }
//        return dto;
//    }
//
//    private List<OntologyActionExportDTO.MappingRow> exportActionMappings(OntologyAction action,
//                                                                          Map<String, String> uidToDisplayName,
//                                                                          Map<String, String> propertyPathByUid,
//                                                                          Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        var mappings = actionMappingInMapper.selectList(new LambdaQueryWrapper<OntologyActionMappingIn>()
//                .eq(OntologyActionMappingIn::getOntologyActionId, action.getId())
//                .orderByAsc(OntologyActionMappingIn::getId));
//        if (CollectionUtils.isEmpty(mappings)) {
//            return null;
//        }
//        // 函数参数按参数名跨空间对应，导出时把参数 id 换成参数名
//        var functionParamIds = mappings.stream().map(OntologyActionMappingIn::getFunctionParamId)
//                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
//        Map<Long, String> paramNameById = new HashMap<>();
//        if (!functionParamIds.isEmpty()) {
//            paramNameById = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
//                            .in(FunctionParamPO::getId, functionParamIds))
//                    .stream().filter(p -> p.getId() != null && p.getParamName() != null)
//                    .collect(Collectors.toMap(FunctionParamPO::getId, FunctionParamPO::getParamName, (a, b) -> a));
//        }
//        var rows = Lists.<OntologyActionExportDTO.MappingRow>newArrayList();
//        for (var mapping : mappings) {
//            var row = OntologyActionExportDTO.MappingRow.builder()
//                    .functionParamName(mapping.getFunctionParamId() == null ? null
//                            : paramNameById.get(mapping.getFunctionParamId()))
//                    .functionParamExpression(mapping.getFunctionParamExpression())
//                    .parameterName(mapping.getParameterName())
//                    .sourceType(mapping.getSourceType())
//                    .sourceConfig(mapping.getSourceConfig())
//                    .paramPath(mapping.getParamPath())
//                    .rowLimit(mapping.getRowLimit())
//                    .outputMode(mapping.getOutputMode())
//                    .ontologyName(mapping.getOntologyUniqueIdentifier() == null ? null
//                            : uidToDisplayName.get(mapping.getOntologyUniqueIdentifier()))
//                    .property(propertyRefByUid.get(mapping.getPropertyUniqueIdentifier()))
//                    .build();
//            // List 取值来源是一组属性唯一标识，换成属性引用；解析不了就保留原始配置
//            if (mapping.getSourceType() == ActionParamSourceEnum.LIST && StringUtils.isNotBlank(mapping.getSourceConfig())) {
//                var refs = exportListSourceProperties(mapping.getSourceConfig(), propertyRefByUid);
//                if (refs != null) {
//                    row.setSourceConfig(null);
//                    row.setSourceProperties(refs);
//                }
//            }
//            rows.add(row);
//        }
//        return rows;
//    }
//
//    private List<OntologyActionExportDTO.PropertyRef> exportListSourceProperties(
//            String sourceConfig, Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        List<String> propertyIds;
//        try {
//            propertyIds = jsonMapper.readValue(sourceConfig, new TypeReference<List<String>>() {
//            });
//        } catch (Exception e) {
//            log.warn("List 取值来源无法解析，按原始配置导出", e);
//            return null;
//        }
//        var refs = Lists.<OntologyActionExportDTO.PropertyRef>newArrayList();
//        for (var propertyId : propertyIds) {
//            var ref = propertyRefByUid.get(propertyId);
//            if (ref == null) {
//                return null;
//            }
//            refs.add(ref);
//        }
//        return refs;
//    }
//
//    private OntologyActionExportDTO.LinkMapping exportLinkMapping(OntologyActionLink link,
//                                                                  Map<String, String> linkApiByUid,
//                                                                  Map<String, String> linkNameByUid) {
//        List<VisibilityWindow> windows = null;
//        if (StringUtils.isNotBlank(link.getTimeWindows())) {
//            try {
//                windows = jsonMapper.readValue(link.getTimeWindows(), new TypeReference<List<VisibilityWindow>>() {
//                });
//            } catch (Exception e) {
//                log.warn("行为关联关系的持续时段无法解析：{}", link.getOntologyLinkUniqueIdentifier(), e);
//            }
//        }
//        return OntologyActionExportDTO.LinkMapping.builder()
//                .ontologyLinkApiName(linkApiByUid.get(link.getOntologyLinkUniqueIdentifier()))
//                .ontologyLinkName(linkNameByUid.get(link.getOntologyLinkUniqueIdentifier()))
//                .ontologyLinkParamExpression(link.getOntologyLinkParamExpression())
//                .targetStatus(link.getTargetStatus())
//                .visibilityWindows(windows)
//                .build();
//    }
//
//    private OntologyActionExportDTO.BasicFunction exportBasicFunction(
//            OntologyAction action,
//            Map<String, String> uidToDisplayName,
//            Map<String, OntologyActionExportDTO.PropertyRef> propertyRefByUid) {
//        if (StringUtils.isBlank(action.getBasicFunctionConfig())) {
//            return null;
//        }
//        ActionBasicFunctionConfig config;
//        try {
//            config = jsonMapper.readValue(action.getBasicFunctionConfig(), ActionBasicFunctionConfig.class);
//        } catch (Exception e) {
//            log.warn("行为 {} 的基础函数配置无法解析，按空配置导出", action.getApi(), e);
//            return null;
//        }
//        var builder = OntologyActionExportDTO.BasicFunction.builder()
//                .ontologyNames(config.getOntologyIdentifiers() == null ? null
//                        : config.getOntologyIdentifiers().stream().map(uidToDisplayName::get)
//                        .filter(Objects::nonNull).collect(Collectors.toList()))
//                .mode(config.getMode())
//                .aggFunc(config.getAggFunc())
//                .targetField(config.getTargetField())
//                .selectFields(config.getSelectFields())
//                .pageNum(config.getPageNum())
//                .pageSize(config.getPageSize())
//                .filters(config.getFilters());
//        var writeBack = config.getWriteBack();
//        if (writeBack != null) {
//            var bindings = Lists.<OntologyActionExportDTO.FieldBinding>newArrayList();
//            if (writeBack.getBindings() != null) {
//                for (var binding : writeBack.getBindings()) {
//                    var propertyRef = propertyRefByUid.get(binding.getTargetPropertyIdentifier());
//                    if (propertyRef == null) {
//                        log.warn("行为 {} 的基础函数写回属性 {} 不存在，跳过该列", action.getApi(),
//                                binding.getTargetPropertyIdentifier());
//                        continue;
//                    }
//                    bindings.add(OntologyActionExportDTO.FieldBinding.builder()
//                            .sourceField(binding.getSourceField())
//                            .targetPropertyName(propertyRef.getPropertyName())
//                            .build());
//                }
//            }
//            builder.writeBack(OntologyActionExportDTO.WriteBack.builder()
//                    .targetOntologyName(writeBack.getTargetOntologyIdentifier() == null ? null
//                            : uidToDisplayName.get(writeBack.getTargetOntologyIdentifier()))
//                    .targetStorageGroup(writeBack.getTargetStorageGroup())
//                    .bindings(bindings)
//                    .build());
//        }
//        return builder.build();
//    }
//
//    /**
//     * 行为树定义里的对象/属性引用换成名称（导出）或换回唯一标识（导入）。
//     * 只翻译已知位置：黑板的对象/属性绑定，行为节点出参回传的键与入参取上游出参的值；
//     * 其余键（kind、config 等结构键）不在映射表里，原样保留。
//     */
//    private String translateTreeDefinition(String definition,
//                                           Map<String, String> objectRefs,
//                                           Map<String, String> propertyRefs) {
//        if (StringUtils.isBlank(definition)) {
//            return definition;
//        }
//        JsonNode root;
//        try {
//            root = jsonMapper.readTree(definition);
//        } catch (Exception e) {
//            log.warn("行为树定义无法解析，按原文导出", e);
//            return definition;
//        }
//        if (root == null || !root.isObject()) {
//            return definition;
//        }
//        var blackboard = root.path("blackboard");
//        if (blackboard.isArray()) {
//            for (var item : blackboard) {
//                if (!item.isObject()) {
//                    continue;
//                }
//                translateTextField((ObjectNode) item, "bindObjectIdentifier", objectRefs);
//                translateTextField((ObjectNode) item, "bindPropertyUniqueIdentifier", propertyRefs);
//            }
//        }
//        translateTreeNodeBindings(root.path("roots"), propertyRefs);
//        try {
//            return jsonMapper.writeValueAsString(root);
//        } catch (Exception e) {
//            log.warn("行为树定义无法重新序列化，按原文导出", e);
//            return definition;
//        }
//    }
//
//    private void translateTextField(ObjectNode object, String field, Map<String, String> refs) {
//        var value = object.get(field);
//        if (value == null || !value.isTextual()) {
//            return;
//        }
//        var mapped = refs.get(value.asText());
//        if (mapped != null && !mapped.equals(value.asText())) {
//            object.put(field, mapped);
//        }
//    }
//
//    private void translateTreeNodeBindings(JsonNode nodes, Map<String, String> propertyRefs) {
//        if (nodes == null || !nodes.isArray()) {
//            return;
//        }
//        for (var node : nodes) {
//            if (!node.isObject()) {
//                continue;
//            }
//            var config = node.get("config");
//            if (config != null && config.isObject()) {
//                translateTreeActionBindings((ObjectNode) config, propertyRefs);
//            }
//            translateTreeNodeBindings(node.get("children"), propertyRefs);
//        }
//    }
//
//    private void translateTreeActionBindings(ObjectNode config, Map<String, String> propertyRefs) {
//        var outputBindings = config.get("outputBindings");
//        if (outputBindings != null && outputBindings.isObject()) {
//            var bindings = (ObjectNode) outputBindings;
//            var keys = new ArrayList<String>();
//            bindings.fieldNames().forEachRemaining(keys::add);
//            for (var key : keys) {
//                var mapped = propertyRefs.get(key);
//                if (mapped != null && !mapped.equals(key)) {
//                    var value = bindings.get(key);
//                    bindings.remove(key);
//                    bindings.set(mapped, value);
//                }
//            }
//        }
//        var inputBindings = config.get("inputBindings");
//        if (inputBindings != null && inputBindings.isObject()) {
//            inputBindings.fields().forEachRemaining(entry -> {
//                var binding = entry.getValue();
//                if (binding != null && binding.isObject()) {
//                    translateTextField((ObjectNode) binding, "output", propertyRefs);
//                }
//            });
//        }
//    }
//
//    private ActionCategoryCreateParam buildActionCategoryTree(List<ActionCategory> categories) {
//        if (CollectionUtils.isEmpty(categories)) {
//            return null;
//        }
//        var root = categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
//                .findFirst().orElse(null);
//        if (root == null) {
//            return null;
//        }
//        return ActionCategoryCreateParam.builder()
//                .parentId(root.getParentId())
//                .name(root.getName())
//                .children(buildActionCategoryChildren(root.getId(), categories))
//                .build();
//    }
//
//    private List<CategoryNode> buildActionCategoryChildren(Integer parentId, List<ActionCategory> categories) {
//        return categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
//                .sorted(java.util.Comparator.comparing(ActionCategory::getId))
//                .map(c -> CategoryNode.builder()
//                        .name(c.getName())
//                        .children(buildActionCategoryChildren(c.getId(), categories))
//                        .build())
//                .collect(Collectors.toList());
//    }
//
//    /**
//     * 导出空间内启用对象之间的关系（含关系分类路径与实例关系边）。
//     *
//     * <p>端点对象已停用/已删除的关系不导出，否则导入后无法还原。
//     * 实例关系边仅在 INSTANCE 导出模式下采集，SCHEMA 模式不查图库。</p>
//     */
//    private List<OntologyLinkDTO> exportOntologyLinks(OntologySpace space,
//                                                      List<OntologyLinkCategory> linkCategories,
//                                                      Map<String, String> uidToDisplayName,
//                                                      OntologyExportTypeEnum exportType) {
//        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, space.getId())
//                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
//        if (CollectionUtils.isEmpty(links)) {
//            return Lists.newArrayList();
//        }
//        var categoryPathMap = linkCategories.stream()
//                .collect(Collectors.toMap(OntologyLinkCategory::getId, OntologyLinkCategory::getPath, (a, b) -> a));
//        var withInstances = exportType == OntologyExportTypeEnum.INSTANCE;
//        return links.stream()
//                .filter(link -> uidToDisplayName.containsKey(link.getOntologyUniqueIdentifierFrom())
//                        && uidToDisplayName.containsKey(link.getOntologyUniqueIdentifierTo()))
//                .map(link -> OntologyLinkDTO.builder()
//                        .name(link.getName())
//                        .apiName(link.getApiName())
//                        .description(link.getDescription())
//                        .type(link.getType())
//                        .ontologyNameFrom(uidToDisplayName.get(link.getOntologyUniqueIdentifierFrom()))
//                        .ontologyNameTo(uidToDisplayName.get(link.getOntologyUniqueIdentifierTo()))
//                        .categoryPath(link.getCategoryId() == null ? null : categoryPathMap.get(link.getCategoryId()))
//                        .entityRelations(withInstances
//                                ? entityService.exportEntityRelations(link.getUniqueIdentifier()) : null)
//                        .build())
//                .collect(Collectors.toList());
//    }
//
//    private OntologyLinkCategoryCreateParam buildLinkCategoryTree(List<OntologyLinkCategory> categories) {
//        if (CollectionUtils.isEmpty(categories)) {
//            return null;
//        }
//        var root = categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
//                .findFirst().orElse(null);
//        if (root == null) {
//            return null;
//        }
//        return OntologyLinkCategoryCreateParam.builder()
//                .parentId(root.getParentId())
//                .name(root.getName())
//                .children(buildLinkCategoryChildren(root.getId(), categories))
//                .build();
//    }
//
//    private List<CategoryNode> buildLinkCategoryChildren(Integer parentId, List<OntologyLinkCategory> categories) {
//        return categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
//                .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
//                .map(c -> CategoryNode.builder()
//                        .name(c.getName())
//                        .children(buildLinkCategoryChildren(c.getId(), categories))
//                        .build())
//                .collect(Collectors.toList());
//    }
//
//    /**
//     * 导入空间下的对象关系：端点对象显示名称与关系分类路径均需在导入完成后才存在，故由导入流程最后调用。
//     *
//     * <p>先同步两端对象的图节点，实例关系边需要有节点才能落位；导出文件带了实例关系边时，
//     * 按「导出主键 → 新主键」映射把这些边原样写到新关系上（状态与时间窗不变），未点亮的实例对不建边。</p>
//     */
//    private void importOntologyLinks(Integer spaceId,
//                                     List<OntologyLinkDTO> links,
//                                     Map<String, Map<String, Object>> pkMappingByOntologyName) {
//        if (CollectionUtils.isEmpty(links)) {
//            return;
//        }
//        var uidByDisplayName = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                        .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()))
//                .stream().collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
//        var linkCategories = ontologyLinkCategoryService.list(new LambdaQueryWrapper<OntologyLinkCategory>()
//                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId));
//        var categoryIdByPath = linkCategories.stream()
//                .collect(Collectors.toMap(OntologyLinkCategory::getPath, OntologyLinkCategory::getId, (a, b) -> a));
//        //取关系根分类的id，路径找不到时兜底挂到根下
//        Integer linkRootCategoryId = linkCategories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
//                .map(OntologyLinkCategory::getId)
//                .findFirst().orElse(null);
//        // 实例关系边以两端节点为端点，同一对象的节点只同步一次
//        Set<String> nodeSynced = new HashSet<>();
//        for (var link : links) {
//            var fromUid = uidByDisplayName.get(link.getOntologyNameFrom());
//            var toUid = uidByDisplayName.get(link.getOntologyNameTo());
//            if (fromUid == null || toUid == null) {
//                log.warn("关系 {} 导入跳过：端点对象不存在，from={}, to={}", link.getName(), link.getOntologyNameFrom(), link.getOntologyNameTo());
//                continue;
//            }
//            //无论导入文件是否带实例关系边都同步节点：后续行为函数与手动激活落边都要有节点可做端点
//            Stream.of(fromUid, toUid).filter(nodeSynced::add).forEach(entityService::createEntityNodes);
//            var entityRelations = link.getEntityRelations();
//            var withEntityRelations = CollectionUtils.isNotEmpty(entityRelations);
//            Integer linkCategoryId = null;
//            if (StringUtils.isNotBlank(link.getCategoryPath())) {
//                linkCategoryId = categoryIdByPath.get(link.getCategoryPath());
//                if (linkCategoryId == null) {
//                    log.warn("关系 {} 导入：分类路径 {} 在目标空间不存在，兜底挂到根分类下",
//                            link.getName(), link.getCategoryPath());
//                    linkCategoryId = linkRootCategoryId;
//                }
//            }
//            var linkUid = ontologyLinkGroupService.createLink(new OntologyLinkCreateParam()
//                    .setName(link.getName())
//                    .setApiName(StringUtils.defaultIfBlank(link.getApiName(), "relation_" + IdGenerator.generateUUID()))
//                    .setDescription(link.getDescription())
//                    .setType(link.getType() == null ? OntologyLinkTypeEnum.OTHER : link.getType())
//                    .setOntologyUniqueIdentifierFrom(fromUid)
//                    .setOntologyUniqueIdentifierTo(toUid)
//                    .setCategoryId(linkCategoryId)
//                    .setSpaceId(spaceId));
//            if (withEntityRelations) {
//                entityService.importEntityRelations(linkUid, entityRelations,
//                        pkMappingByOntologyName.get(link.getOntologyNameFrom()),
//                        pkMappingByOntologyName.get(link.getOntologyNameTo()));
//            }
//        }
//    }
//
//    /**
//     * 导入空间函数：容器算子不导入（导出侧已排除，这里再挡一次），api+version 已存在则跳过。
//     */
//    private void importSpaceFunctions(Integer spaceId, List<OntologyFunctionDTO> functions) {
//        if (CollectionUtils.isEmpty(functions)) {
//            return;
//        }
//        for (var source : functions) {
//            try {
//                importOneFunction(spaceId, source);
//            } catch (Exception e) {
//                log.warn("函数 {} 导入失败：{}", source == null ? null : source.getFunctionApi(), e.getMessage(), e);
//            }
//        }
//    }
//
//    private void importOneFunction(Integer spaceId, OntologyFunctionDTO source) {
//        if (source == null || StringUtils.isBlank(source.getFunctionApi()) || source.getType() == null) {
//            return;
//        }
//        if (source.getType() == FunctionTypeEnum.CONTAINER) {
//            log.warn("函数 {} 导入跳过：容器算子不随空间导入", source.getFunctionApi());
//            return;
//        }
//        var version = StringUtils.defaultIfBlank(source.getVersion(), "1.0.0");
//        var exists = functionMapper.selectCount(new LambdaQueryWrapper<Function>()
//                .eq(Function::getOntologySpaceId, spaceId)
//                .eq(Function::getApi, source.getFunctionApi())
//                .eq(Function::getVersion, version));
//        if (exists > 0) {
//            log.info("函数 {} {} 已存在，跳过导入", source.getFunctionApi(), version);
//            return;
//        }
//        var function = Function.builder()
//                .api(source.getFunctionApi())
//                .version(version)
//                .displayName(StringUtils.defaultIfBlank(source.getDisplayName(), source.getFunctionApi()))
//                .description(source.getDescription())
//                .type(source.getType())
//                .model(source.getModel())
//                .language(source.getType() == FunctionTypeEnum.CUSTOMIZE ? source.getLanguage() : null)
//                .code(source.getCode())
//                .referenceName(source.getReferenceName())
//                .rateLimitConfig(source.getRateLimitConfig())
//                .publish(source.getPublish() == null ? FunctionConstant.PUBLISH_UNPUBLISHED : source.getPublish())
//                .status(source.getStatus() == null ? Status.ENABLE.getValue() : source.getStatus())
//                .ontologySpaceId(spaceId)
//                .build();
//        functionMapper.insert(function);
//        if (CollectionUtils.isEmpty(source.getParameters())) {
//            return;
//        }
//        for (var param : source.getParameters()) {
//            functionParamMapper.insert(FunctionParamPO.builder()
//                    .functionId(function.getId())
//                    .paramName(param.getParamName())
//                    .paramType(param.getParamType())
//                    .paramSchema(param.getParamSchema())
//                    .paramOrder(param.getParamOrder())
//                    .description(param.getDescription())
//                    .typeReferenceName(param.getTypeReferenceName())
//                    .typeText(param.getTypeText())
//                    .category(param.getCategory())
//                    .fields(param.getFields())
//                    .build());
//        }
//    }
//
//    /**
//     * 导入行为分类树：按路径幂等合并到空间的行为分类根"全部"下，已存在的同路径节点直接复用。
//     */
//    private void importActionCategories(Integer spaceId, ActionCategoryCreateParam tree) {
//        if (tree == null || StringUtils.isBlank(tree.getName())) {
//            return;
//        }
//        var rootId = createDefaultActionCategoryRoot(spaceId);
//        var existing = new ArrayList<>(actionCategoryService.getCategoryList(spaceId));
//        var rootPath = existing.stream()
//                .filter(c -> rootId.equals(c.getId()))
//                .map(ActionCategory::getPath)
//                .findFirst().orElse("全部");
//        // 顶层是自动创建的根"全部"时只导入子节点，避免嵌套出"全部/全部"
//        List<CategoryNode> topNodes;
//        if ("全部".equals(tree.getName())) {
//            topNodes = tree.getChildren() == null ? Lists.newArrayList() : tree.getChildren();
//        } else {
//            topNodes = Lists.newArrayList(CategoryNode.builder()
//                    .name(tree.getName())
//                    .children(tree.getChildren())
//                    .build());
//        }
//        for (var node : topNodes) {
//            ensureActionCategory(spaceId, rootId, rootPath, node, existing);
//        }
//    }
//
//    private void ensureActionCategory(Integer spaceId, Integer parentId, String parentPath,
//                                      CategoryNode node, List<ActionCategory> existing) {
//        if (node == null || StringUtils.isBlank(node.getName())) {
//            return;
//        }
//        var path = parentPath + "/" + node.getName();
//        var current = existing.stream().filter(c -> path.equals(c.getPath())).findFirst().orElse(null);
//        if (current == null) {
//            current = ActionCategory.builder()
//                    .ontologySpaceId(spaceId)
//                    .name(node.getName())
//                    .parentId(parentId)
//                    .path(path)
//                    .build();
//            actionCategoryService.save(current);
//            existing.add(current);
//        }
//        if (node.getChildren() != null) {
//            for (var child : node.getChildren()) {
//                ensureActionCategory(spaceId, current.getId(), path, child, existing);
//            }
//        }
//    }
//
//    /**
//     * 导入空间行为与行为树：对象、属性、关系、函数参数都按名称在目标空间重新解析。
//     * 行为 api 在空间内唯一，已存在则跳过；普通行为先导入，行为树随后导入。
//     */
//    private void importSpaceActions(Integer spaceId, List<OntologyActionExportDTO> actions) {
//        if (CollectionUtils.isEmpty(actions)) {
//            return;
//        }
//        var metas = metaMapper.selectList(new LambdaQueryWrapper<OntologyMeta>()
//                .eq(OntologyMeta::getOntologySpaceId, spaceId)
//                .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
//        var objectUidByName = metas.stream()
//                .filter(m -> m.getDisplayName() != null)
//                .collect(Collectors.toMap(OntologyMeta::getDisplayName, OntologyMeta::getUniqueIdentifier, (a, b) -> a));
//        var objectApiByUid = metas.stream()
//                .filter(m -> m.getApiName() != null)
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, OntologyMeta::getApiName, (a, b) -> a));
//
//        Map<String, String> propertyUidByRef = new HashMap<>();
//        Map<String, String> propertyUidByPath = new HashMap<>();
//        if (!metas.isEmpty()) {
//            var properties = ontologyPropertyService.list(new LambdaQueryWrapper<OntologyProperty>()
//                    .in(OntologyProperty::getOntologyUniqueIdentifier, objectApiByUid.keySet())
//                    .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
//            for (var property : properties) {
//                if (StringUtils.isBlank(property.getApiName())) {
//                    continue;
//                }
//                propertyUidByRef.put(propertyRefKey(property.getOntologyUniqueIdentifier(), property.getApiName()),
//                        property.getUniqueIdentifier());
//                var objectApiName = objectApiByUid.get(property.getOntologyUniqueIdentifier());
//                if (StringUtils.isNotBlank(objectApiName)) {
//                    propertyUidByPath.put(objectApiName + "." + property.getApiName(), property.getUniqueIdentifier());
//                }
//            }
//        }
//
//        var links = linkMapper.selectList(new LambdaQueryWrapper<OntologyLinkGroup>()
//                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
//        var linkUidByApi = new HashMap<String, String>();
//        var linkUidByName = new HashMap<String, String>();
//        for (var link : links) {
//            if (StringUtils.isNotBlank(link.getApiName())) {
//                linkUidByApi.put(link.getApiName(), link.getUniqueIdentifier());
//            }
//            if (StringUtils.isNotBlank(link.getName())) {
//                linkUidByName.putIfAbsent(link.getName(), link.getUniqueIdentifier());
//            }
//        }
//
//        var rootCategoryId = createDefaultActionCategoryRoot(spaceId);
//        var categoryIdByPath = actionCategoryService.getCategoryList(spaceId).stream()
//                .collect(Collectors.toMap(ActionCategory::getPath, ActionCategory::getId, (a, b) -> a));
//        var functionParamsByApi = loadFunctionParamsByApi(spaceId);
//
//        var ordered = Lists.<OntologyActionExportDTO>newArrayList();
//        actions.stream().filter(a -> a != null && a.getActionKind() != ActionKindEnum.TREE).forEach(ordered::add);
//        actions.stream().filter(a -> a != null && a.getActionKind() == ActionKindEnum.TREE).forEach(ordered::add);
//        for (var dto : ordered) {
//            try {
//                importOneAction(spaceId, dto, objectUidByName, propertyUidByRef, propertyUidByPath,
//                        linkUidByApi, linkUidByName, rootCategoryId, categoryIdByPath, functionParamsByApi);
//            } catch (Exception e) {
//                log.warn("行为 {} 导入失败：{}", dto.getActionApi(), e.getMessage(), e);
//            }
//        }
//    }
//
//    private String propertyRefKey(String ontologyUid, String propertyApiName) {
//        return (ontologyUid == null ? "" : ontologyUid) + "\u0000" + propertyApiName;
//    }
//
//    /**
//     * 取目标空间内每个函数 api 最新版本的参数行，行为入参/出参按参数名重新对应到新参数 id。
//     */
//    private Map<String, List<FunctionParamPO>> loadFunctionParamsByApi(Integer spaceId) {
//        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
//                .eq(Function::getOntologySpaceId, spaceId));
//        Map<String, Function> latestByApi = new HashMap<>();
//        for (var function : functions) {
//            var current = latestByApi.get(function.getApi());
//            if (current == null || isNewerFunction(function, current)) {
//                latestByApi.put(function.getApi(), function);
//            }
//        }
//        var result = new HashMap<String, List<FunctionParamPO>>();
//        if (latestByApi.isEmpty()) {
//            return result;
//        }
//        var functionIds = latestByApi.values().stream().map(Function::getId).collect(Collectors.toList());
//        var paramsByFunction = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
//                        .in(FunctionParamPO::getFunctionId, functionIds))
//                .stream().collect(Collectors.groupingBy(FunctionParamPO::getFunctionId));
//        latestByApi.forEach((api, function) ->
//                result.put(api, paramsByFunction.getOrDefault(function.getId(), Lists.newArrayList())));
//        return result;
//    }
//
//    private void importOneAction(Integer spaceId, OntologyActionExportDTO dto,
//                                 Map<String, String> objectUidByName,
//                                 Map<String, String> propertyUidByRef,
//                                 Map<String, String> propertyUidByPath,
//                                 Map<String, String> linkUidByApi,
//                                 Map<String, String> linkUidByName,
//                                 Integer rootCategoryId,
//                                 Map<String, Integer> categoryIdByPath,
//                                 Map<String, List<FunctionParamPO>> functionParamsByApi) {
//        if (StringUtils.isBlank(dto.getActionApi()) || dto.getActionKind() == null) {
//            return;
//        }
//        var exists = actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
//                .eq(OntologyAction::getOntologySpaceId, spaceId)
//                .eq(OntologyAction::getApi, dto.getActionApi()));
//        if (exists > 0) {
//            log.warn("行为 {} 导入跳过：目标空间已存在同 api 行为", dto.getActionApi());
//            return;
//        }
//        var categoryId = StringUtils.isBlank(dto.getCategoryPath())
//                ? rootCategoryId
//                : categoryIdByPath.getOrDefault(dto.getCategoryPath(), rootCategoryId);
//
//        var mountUids = new ArrayList<String>();
//        if (dto.getOntologyNames() != null) {
//            for (var name : dto.getOntologyNames()) {
//                var uid = objectUidByName.get(name);
//                if (uid != null) {
//                    mountUids.add(uid);
//                } else {
//                    log.warn("行为 {} 挂载的对象 {} 在目标空间不存在，跳过该对象", dto.getActionApi(), name);
//                }
//            }
//        }
//        var propertyUids = new ArrayList<String>();
//        if (dto.getPropertyPaths() != null) {
//            for (var path : dto.getPropertyPaths()) {
//                var uid = propertyUidByPath.get(path);
//                if (uid != null) {
//                    propertyUids.add(uid);
//                }
//            }
//        }
//
//        String definition = null;
//        if (dto.getActionKind() == ActionKindEnum.TREE) {
//            if (StringUtils.isBlank(dto.getTreeDefinition())) {
//                log.warn("行为树 {} 导入跳过：导出文件缺少行为树定义", dto.getActionApi());
//                return;
//            }
//            definition = translateTreeDefinition(dto.getTreeDefinition(), objectUidByName, propertyUidByPath);
//            var boundApis = new LinkedHashSet<String>();
//            try {
//                collectTreeActionApis(dto.getActionApi(), jsonMapper.readTree(definition).path("roots"), boundApis);
//            } catch (Exception e) {
//                log.warn("行为树 {} 导入跳过：定义无法解析", dto.getActionApi(), e);
//                return;
//            }
//            // 树节点按行为 api 引用，引用的行为没有落库时整棵树不导入，避免树上留下无法执行的节点
//            var missingApis = boundApis.stream()
//                    .filter(api -> actionMapper.selectCount(new LambdaQueryWrapper<OntologyAction>()
//                            .eq(OntologyAction::getOntologySpaceId, spaceId)
//                            .eq(OntologyAction::getApi, api)) == 0)
//                    .collect(Collectors.toList());
//            if (!missingApis.isEmpty()) {
//                log.warn("行为树 {} 导入跳过：引用的行为在目标空间不存在（{}）",
//                        dto.getActionApi(), String.join("、", missingApis));
//                return;
//            }
//        }
//        String basicFunctionConfig = null;
//        ActionOutputModeEnum outputMode = null;
//        if (dto.getSubjectType() == ActionSubjectTypeEnum.BASIC_FUNCTION) {
//            basicFunctionConfig = buildBasicFunctionConfig(dto.getActionApi(), dto.getBasicFunction(),
//                    objectUidByName, propertyUidByRef);
//            var hasWriteBack = dto.getBasicFunction() != null && dto.getBasicFunction().getWriteBack() != null;
//            outputMode = hasWriteBack ? ActionOutputModeEnum.WRITE_PROPERTY : ActionOutputModeEnum.RESULT_ONLY;
//        }
//
//        var action = OntologyAction.builder()
//                .api(dto.getActionApi())
//                .displayName(StringUtils.defaultIfBlank(dto.getDisplayName(), dto.getActionApi()))
//                .description(dto.getDescription())
//                .icon(dto.getIcon())
//                .actionKind(dto.getActionKind())
//                .actionOperation(dto.getOperation())
//                .subjectType(dto.getSubjectType())
//                .functionApi(dto.getFunctionApi())
//                .storageGroup(dto.getStorageGroup())
//                .outputMode(outputMode)
//                .status(dto.getStatus() == null ? ActionStatusEnum.DRAFT.getValue() : dto.getStatus())
//                .actionCategoryId(categoryId)
//                .ontologySpaceId(spaceId)
//                .ontologyUniqueIdentifier(mountUids)
//                .propertyUniqueIdentifier(propertyUids)
//                .definition(definition)
//                .basicFunctionConfig(basicFunctionConfig)
//                .build();
//        actionMapper.insert(action);
//
//        importActionMappings(action, dto, objectUidByName, propertyUidByRef, functionParamsByApi);
//        if (dto.getLinkMapping() != null) {
//            importActionLink(action, dto.getLinkMapping(), linkUidByApi, linkUidByName);
//        }
//    }
//
//    private void importActionMappings(OntologyAction action, OntologyActionExportDTO dto,
//                                      Map<String, String> objectUidByName,
//                                      Map<String, String> propertyUidByRef,
//                                      Map<String, List<FunctionParamPO>> functionParamsByApi) {
//        if (CollectionUtils.isEmpty(dto.getMappingIns())) {
//            return;
//        }
//        for (var row : dto.getMappingIns()) {
//            if (row == null) {
//                continue;
//            }
//            Long functionParamId = null;
//            if (StringUtils.isNotBlank(row.getFunctionParamName())) {
//                functionParamId = resolveFunctionParamId(
//                        functionParamsByApi.get(dto.getFunctionApi()), row.getFunctionParamName(),
//                        row.getOutputMode() != null);
//                if (functionParamId == null) {
//                    log.warn("行为 {} 的函数参数 {} 在目标空间找不到，跳过该绑定行",
//                            dto.getActionApi(), row.getFunctionParamName());
//                    continue;
//                }
//            }
//            String propertyUid = null;
//            if (row.getProperty() != null) {
//                var objectUid = objectUidByName.get(row.getProperty().getOntologyName());
//                propertyUid = propertyUidByRef.get(propertyRefKey(objectUid, row.getProperty().getPropertyName()));
//                if (propertyUid == null) {
//                    log.warn("行为 {} 绑定的属性 {}.{} 在目标空间不存在，按未绑定写入",
//                            dto.getActionApi(), row.getProperty().getOntologyName(), row.getProperty().getPropertyName());
//                }
//            }
//            String objectUid = null;
//            if (StringUtils.isNotBlank(row.getOntologyName())) {
//                objectUid = objectUidByName.get(row.getOntologyName());
//            }
//            var sourceConfig = row.getSourceConfig();
//            if (row.getSourceType() == ActionParamSourceEnum.LIST && CollectionUtils.isNotEmpty(row.getSourceProperties())) {
//                var propertyIds = new ArrayList<String>();
//                for (var ref : row.getSourceProperties()) {
//                    var uid = propertyUidByRef.get(propertyRefKey(
//                            objectUidByName.get(ref.getOntologyName()), ref.getPropertyName()));
//                    if (uid != null) {
//                        propertyIds.add(uid);
//                    }
//                }
//                sourceConfig = writeJson(propertyIds);
//            }
//            actionMappingInMapper.insert(OntologyActionMappingIn.builder()
//                    .ontologyActionId(action.getId())
//                    .functionParamId(functionParamId)
//                    .functionParamExpression(row.getFunctionParamExpression())
//                    .parameterName(row.getParameterName())
//                    .propertyUniqueIdentifier(propertyUid)
//                    .sourceType(row.getSourceType())
//                    .sourceConfig(sourceConfig)
//                    .paramPath(row.getParamPath())
//                    .rowLimit(row.getRowLimit())
//                    .outputMode(row.getOutputMode())
//                    .ontologyUniqueIdentifier(objectUid)
//                    .build());
//        }
//    }
//
//    private Long resolveFunctionParamId(List<FunctionParamPO> params, String paramName, boolean output) {
//        if (CollectionUtils.isEmpty(params)) {
//            return null;
//        }
//        var candidates = params.stream()
//                .filter(p -> paramName.equals(p.getParamName()))
//                .collect(Collectors.toList());
//        if (candidates.isEmpty()) {
//            return null;
//        }
//        // 出参行落在出参参数上，入参行落在入参参数上；同名时按期望的方向优先
//        var expected = output ? FunctionParamCategoryEnum.OUTPUT : FunctionParamCategoryEnum.INPUT;
//        return candidates.stream()
//                .filter(p -> p.getCategory() == expected)
//                .findFirst()
//                .orElse(candidates.get(0))
//                .getId();
//    }
//
//    private void importActionLink(OntologyAction action, OntologyActionExportDTO.LinkMapping linkMapping,
//                                  Map<String, String> linkUidByApi, Map<String, String> linkUidByName) {
//        String linkUid = null;
//        if (StringUtils.isNotBlank(linkMapping.getOntologyLinkApiName())) {
//            linkUid = linkUidByApi.get(linkMapping.getOntologyLinkApiName());
//        }
//        if (linkUid == null && StringUtils.isNotBlank(linkMapping.getOntologyLinkName())) {
//            linkUid = linkUidByName.get(linkMapping.getOntologyLinkName());
//        }
//        if (linkUid == null) {
//            log.warn("行为 {} 关联的关系 {} 在目标空间不存在，跳过关系绑定",
//                    action.getApi(), StringUtils.defaultIfBlank(linkMapping.getOntologyLinkName(),
//                            linkMapping.getOntologyLinkApiName()));
//            return;
//        }
//        String timeWindows = null;
//        if (linkMapping.getVisibilityWindows() != null) {
//            timeWindows = writeJson(linkMapping.getVisibilityWindows());
//        }
//        actionLinkMapper.insert(OntologyActionLink.builder()
//                .ontologyActionId(action.getId())
//                .ontologyLinkUniqueIdentifier(linkUid)
//                .ontologyLinkParamExpression(linkMapping.getOntologyLinkParamExpression())
//                .targetStatus(linkMapping.getTargetStatus())
//                .timeWindows(timeWindows)
//                .build());
//    }
//
//    private String buildBasicFunctionConfig(String actionApi, OntologyActionExportDTO.BasicFunction source,
//                                            Map<String, String> objectUidByName,
//                                            Map<String, String> propertyUidByRef) {
//        if (source == null) {
//            return null;
//        }
//        var configBuilder = ActionBasicFunctionConfig.builder()
//                .mode(source.getMode())
//                .aggFunc(source.getAggFunc())
//                .targetField(source.getTargetField())
//                .selectFields(source.getSelectFields())
//                .filters(source.getFilters());
//        // 分页缺省沿用配置类的默认值（1/10），不把导出时的 null 覆盖进去
//        if (source.getPageNum() != null) {
//            configBuilder.pageNum(source.getPageNum());
//        }
//        if (source.getPageSize() != null) {
//            configBuilder.pageSize(source.getPageSize());
//        }
//        var config = configBuilder.build();
//        if (source.getOntologyNames() != null) {
//            var ontologyIds = new ArrayList<String>();
//            for (var name : source.getOntologyNames()) {
//                var uid = objectUidByName.get(name);
//                if (uid != null) {
//                    ontologyIds.add(uid);
//                }
//            }
//            config.setOntologyIdentifiers(ontologyIds);
//        }
//        var writeBack = source.getWriteBack();
//        if (writeBack != null) {
//            var targetUid = writeBack.getTargetOntologyName() == null ? null
//                    : objectUidByName.get(writeBack.getTargetOntologyName());
//            if (targetUid == null) {
//                log.warn("行为 {} 的基础函数回写目标对象 {} 在目标空间不存在，回写配置不导入",
//                        actionApi, writeBack.getTargetOntologyName());
//                return writeJson(config);
//            }
//            var bindings = new ArrayList<ActionBasicFunctionConfig.FieldBinding>();
//            if (writeBack.getBindings() != null) {
//                for (var binding : writeBack.getBindings()) {
//                    var propertyUid = propertyUidByRef.get(propertyRefKey(targetUid, binding.getTargetPropertyName()));
//                    if (propertyUid == null) {
//                        log.warn("行为 {} 的基础函数回写属性 {} 在目标对象上不存在，跳过该列",
//                                actionApi, binding.getTargetPropertyName());
//                        continue;
//                    }
//                    bindings.add(ActionBasicFunctionConfig.FieldBinding.builder()
//                            .sourceField(binding.getSourceField())
//                            .targetPropertyIdentifier(propertyUid)
//                            .build());
//                }
//            }
//            config.setWriteBack(ActionBasicFunctionConfig.WriteBack.builder()
//                    .targetOntologyIdentifier(targetUid)
//                    .targetStorageGroup(writeBack.getTargetStorageGroup())
//                    .bindings(bindings)
//                    .build());
//        }
//        return writeJson(config);
//    }
//
//    private String writeJson(Object value) {
//        try {
//            return jsonMapper.writeValueAsString(value);
//        } catch (Exception e) {
//            throw new BusinessException("行为配置序列化失败", HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    private OntologyCategoryCreateParam buildOntologyCategoryTree(List<OntologyCategory> categories) {
//        if (CollectionUtils.isEmpty(categories)) {
//            return null;
//        }
//        var root = categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId() == 0)
//                .findFirst().orElse(null);
//        if (root == null) {
//            return null;
//        }
//        return OntologyCategoryCreateParam.builder()
//                .parentId(root.getParentId())
//                .name(root.getName())
//                .children(buildOntologyCategoryChildren(root.getId(), categories))
//                .build();
//    }
//
//    private List<CategoryNode> buildOntologyCategoryChildren(Integer parentId, List<OntologyCategory> categories) {
//        return categories.stream()
//                .filter(c -> c.getParentId() != null && c.getParentId().equals(parentId))
//                .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
//                .map(c -> CategoryNode.builder()
//                        .name(c.getName())
//                        .children(buildOntologyCategoryChildren(c.getId(), categories))
//                        .build())
//                .collect(Collectors.toList());
//    }
//
//    /**
//     * 查询对象的属性分类树根节点（创建对象时已默认生成）。
//     */
//    private Integer getPropertyCategoryRoot(String ontologyUniqueIdentifier) {
//        var root = propertyCategoryService.getOne(new LambdaQueryWrapper<PropertyCategory>()
//                .eq(PropertyCategory::getOntologyUniqueIdentifier, ontologyUniqueIdentifier)
//                .eq(PropertyCategory::getParentId, 0));
//        PreconditionUtils.checkNotNull(root, "属性分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
//        return root.getId();
//    }
//
//    /**
//     * 查询空间的关系分类树根节点（创建空间时已默认生成）。
//     */
//    private Integer getLinkCategoryRoot(Integer spaceId) {
//        var root = ontologyLinkCategoryService.getOne(new LambdaQueryWrapper<OntologyLinkCategory>()
//                .eq(OntologyLinkCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyLinkCategory::getParentId, 0));
//
//        PreconditionUtils.checkNotNull(root, "关系分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
//        return root.getId();
//    }
//
//    /**
//     * 查询空间的对象（本地对象）分类树根节点（创建空间时已默认生成）。
//     */
//    private Integer getOntologyCategoryRoot(Integer spaceId) {
//        var root = categoryService.getOne(new LambdaQueryWrapper<OntologyCategory>()
//                .eq(OntologyCategory::getOntologySpaceId, spaceId)
//                .eq(OntologyCategory::getParentId, 0));
//        PreconditionUtils.checkNotNull(root, "对象分类根节点不存在", HttpStatus.INTERNAL_SERVER_ERROR);
//        return root.getId();
//    }
//
//    // ===================== 子空间创建（原 OntologySubspaceServiceImpl 合并至此） =====================
//
//    @Override
//    @Transactional(transactionManager = "chainedTransactionManager", rollbackFor = Exception.class)
//    public OntologySubspaceCreateVO createSubspace(OntologySubspaceCreateParam param) {
//        // 1. 校验父空间
//        var parentSpace = spaceMapper.selectById(param.getParentSpaceId());
//        PreconditionUtils.checkNotNull(parentSpace, "父空间不存在", HttpStatus.BAD_REQUEST);
//
//        // 2. 校验子空间名称/apiName 不重复
//        checkSpaceNameConflict(param.getDisplayName(), param.getApiName());
//
//        // 3. 预查并校验源对象
//        var sourceOntologyIds = param.getSelectedOntologies().stream()
//                .map(OntologySubspaceCreateParam.OntologySelection::getSourceOntologyUniqueIdentifier)
//                .collect(Collectors.toList());
//        var sourceMetas = metaMapper.selectList(
//                new LambdaQueryWrapper<OntologyMeta>()
//                        .eq(OntologyMeta::getOntologySpaceId, param.getParentSpaceId())
//                        .in(OntologyMeta::getUniqueIdentifier, sourceOntologyIds)
//                        .eq(OntologyMeta::getStatus, Status.ENABLE.getValue()));
//        PreconditionUtils.checkArgument(sourceMetas.size() == sourceOntologyIds.size(),
//                "选中的对象不存在或已停用", HttpStatus.BAD_REQUEST);
//        var sourceMetaMap = sourceMetas.stream()
//                .collect(Collectors.toMap(OntologyMeta::getUniqueIdentifier, v -> v));
//
//        // 4. 创建子空间（type=主题/子空间，同时记录创建用户名）
//        var spaceId = doCreateSpace(OntologySpaceCreateParam.builder()
//                .displayName(param.getDisplayName())
//                .apiName(param.getApiName())
//                .description(param.getDescription())
//                .iconUrl(param.getIconUrl())
//                .build(), SpaceTypeEnum.TOPIC.getValue());
//
//        // 4.1 拷贝父空间的对象分类树与关系分类树（含多级）到子空间，并记录  映射
//        Integer newOntologyCatRoot = getOntologyCategoryRoot(spaceId);
//        Integer newLinkCatRoot = getLinkCategoryRoot(spaceId);
//        Map<Integer, Integer> ontologyCatMap = copyOntologyCategoryTree(param.getParentSpaceId(), spaceId);
//        Map<Integer, Integer> linkCatMap = copyLinkCategoryTree(param.getParentSpaceId(), spaceId);
//
//        // 5. 复制对象、属性、实例
//        Map<String, String> ontologyMapping = new HashMap<>();
//        Map<String, String> propertyMapping = new HashMap<>();
//        //新对象唯一标识 -> 「导出主键 → 新主键」映射，第 6 步复制关系边时落位用
//        Map<String, Map<String, Object>> pkMappingByNewOntologyUid = new HashMap<>();
//        for (var ontologySelection : param.getSelectedOntologies()) {
//            var sourceMeta = sourceMetaMap.get(ontologySelection.getSourceOntologyUniqueIdentifier());
//            var targetOntCat = resolveCategory(ontologyCatMap, sourceMeta.getOntologyCategoryId(), newOntologyCatRoot);
//            var newOntologyId = createOntologyInSubspace(spaceId, sourceMeta, targetOntCat);
//            ontologyMapping.put(sourceMeta.getUniqueIdentifier(), newOntologyId);
//
//            var sourceProps = propertyMapper.selectList(
//                    new LambdaQueryWrapper<OntologyProperty>()
//                            .eq(OntologyProperty::getOntologyUniqueIdentifier, sourceMeta.getUniqueIdentifier())
//                            .eq(OntologyProperty::getStatus, Status.ENABLE.getValue()));
//            var sourcePropMap = sourceProps.stream()
//                    .collect(Collectors.toMap(OntologyProperty::getUniqueIdentifier, v -> v));
//
//            var selectedPropIds = ontologySelection.getSelectedProperties().stream()
//                    .map(OntologySubspaceCreateParam.PropertySelection::getSourcePropertyUniqueIdentifier)
//                    .collect(Collectors.toList());
//            var absentPropIds = selectedPropIds.stream()
//                    .filter(id -> !sourcePropMap.containsKey(id))
//                    .collect(Collectors.toList());
//            if (!absentPropIds.isEmpty()) {
//                throw new BusinessException("选中的属性不存在：" + absentPropIds.stream()
//                        .map(id -> propertyName(param.getParentSpaceId(), id))
//                        .collect(Collectors.joining("、")), HttpStatus.BAD_REQUEST);
//            }
//
//            var newPropRoot = getPropertyCategoryRoot(newOntologyId);
//            Map<Integer, Integer> propCatMap = copyPropertyCategoryTree(sourceMeta.getUniqueIdentifier(), newOntologyId);
//            // 收集配置了筛选条件的属性（按源属性 apiName 匹配导出实例中的属性键值），用于导入实例时过滤
//            var instanceFilters = new ArrayList<InstancePropertyFilter>();
//            for (var propSelection : ontologySelection.getSelectedProperties()) {
//                var sourceProp = sourcePropMap.get(propSelection.getSourcePropertyUniqueIdentifier());
//                var targetPropCat = resolveCategory(propCatMap, sourceProp.getPropertyCategoryId(), newPropRoot);
//                var newPropId = createPropertyInSubspace(newOntologyId, sourceProp, targetPropCat);
//                propertyMapping.put(sourceProp.getUniqueIdentifier(), newPropId);
//                savePropertyFilter(spaceId, newOntologyId, sourceProp.getUniqueIdentifier(), newPropId, propSelection.getFilter());
//                if (propSelection.getFilter() != null && propSelection.getFilter().getOp() != null) {
//                    instanceFilters.add(new InstancePropertyFilter(sourceProp.getApiName(), propSelection.getFilter()));
//                }
//            }
//
//            // 自动绑定数据源并创建实体表
//            var bindResult = ontologyPropertyService.autoBindDatasource(newOntologyId);
//            if (bindResult != null && CollectionUtils.isNotEmpty(bindResult.getBlockedItems())) {
//                // 未绑定数据源的属性不会建列，下一步 importInstances 会直接丢弃这些属性的实例值
//                log.warn("子空间对象{}属性自动关联数据源部分跳过，未绑定属性的实例值不会写入实体表：{}", newOntologyId, bindResult.getMessage());
//            }
//
//            // 导入实例（先按显式勾选主键过滤，再按属性筛选条件过滤实例；筛选条件元数据仍由 savePropertyFilter 写入新表）
//            pkMappingByNewOntologyUid.put(newOntologyId, importInstances(sourceMeta.getUniqueIdentifier(), newOntologyId,
//                    ontologySelection.getSelectedInstancePrimaryKeys(), instanceFilters));
//
//            // 同步导入的实例到 ArangoDB 图（node 集合）：本步补齐“实例数据”，
//            // 第 6 步复制的实例关系边以两端节点为端点，后续行为函数与手动激活落边同样依赖节点存在。
//            entityService.createEntityNodes(newOntologyId);
//
//        }
//
//        // 6. 复制关系
//        Map<String, String> linkMapping = new HashMap<>();
//        if (CollectionUtils.isNotEmpty(param.getSelectedLinks())) {
//            var sourceLinkIds = param.getSelectedLinks().stream()
//                    .map(OntologySubspaceCreateParam.LinkSelection::getSourceLinkUniqueIdentifier)
//                    .collect(Collectors.toList());
//            var sourceLinks = linkMapper.selectList(
//                    new LambdaQueryWrapper<OntologyLinkGroup>()
//                            .eq(OntologyLinkGroup::getOntologySpaceId, param.getParentSpaceId())
//                            .in(OntologyLinkGroup::getUniqueIdentifier, sourceLinkIds)
//                            .eq(OntologyLinkGroup::getStatus, Status.ENABLE.getValue()));
//            PreconditionUtils.checkArgument(sourceLinks.size() == sourceLinkIds.size(),
//                    "选中的关系不存在或已停用", HttpStatus.BAD_REQUEST);
//            var sourceLinkMap = sourceLinks.stream()
//                    .collect(Collectors.toMap(OntologyLinkGroup::getUniqueIdentifier, v -> v));
//
//            for (var linkSelection : param.getSelectedLinks()) {
//                var sourceLink = sourceLinkMap.get(linkSelection.getSourceLinkUniqueIdentifier());
//                var newFromId = ontologyMapping.get(sourceLink.getOntologyUniqueIdentifierFrom());
//                var newToId = ontologyMapping.get(sourceLink.getOntologyUniqueIdentifierTo());
//                if (StringUtils.isBlank(newFromId) || StringUtils.isBlank(newToId)) {
//                    throw new BusinessException("关系两端对象未被选中："
//                            + linkName(param.getParentSpaceId(), sourceLink.getUniqueIdentifier()), HttpStatus.BAD_REQUEST);
//                }
//
//                var targetLinkCat = resolveCategory(linkCatMap, sourceLink.getCategoryId(), newLinkCatRoot);
//                var newLinkId = createLinkInSubspace(spaceId, sourceLink, newFromId, newToId, linkSelection,
//                        targetLinkCat, pkMappingByNewOntologyUid);
//                linkMapping.put(sourceLink.getUniqueIdentifier(), newLinkId);
//            }
//        }
//
//        // 7. 复制选中的函数，再复制选中的行为。行为参数要落到新函数的参数 id 上
//        var functionParamMapping = copySelectedFunctions(param.getParentSpaceId(), spaceId, param.getSelectedFunctionApis());
//        copySelectedActions(param.getParentSpaceId(), spaceId, param.getSelectedActionIds(),
//                ontologyMapping, propertyMapping, linkMapping, functionParamMapping);
//
//        return OntologySubspaceCreateVO.builder()
//                .spaceId(spaceId)
//                .ontologyMapping(ontologyMapping)
//                .linkMapping(linkMapping)
//                .build();
//    }
//
//    /**
//     * 把父空间里选中的脚本函数、外部 API 函数复制到新主题。
//     * 每个 api 只复制最新版本，并返回旧参数 id 到新参数 id 的映射，供行为入参改绑。
//     */
//    private Map<Long, Long> copySelectedFunctions(Integer parentSpaceId, Integer newSpaceId, List<String> selectedFunctionApis) {
//        var apis = distinctSelectionIds(selectedFunctionApis);
//        Map<Long, Long> paramMapping = new HashMap<>();
//        if (apis.isEmpty()) {
//            return paramMapping;
//        }
//        var functions = functionMapper.selectList(new LambdaQueryWrapper<Function>()
//                .eq(Function::getOntologySpaceId, parentSpaceId)
//                .in(Function::getApi, apis));
//        Map<String, Function> latest = new HashMap<>();
//        for (var function : functions) {
//            var current = latest.get(function.getApi());
//            if (current == null || isNewerFunction(function, current)) {
//                latest.put(function.getApi(), function);
//            }
//        }
//        var missing = apis.stream().filter(api -> !latest.containsKey(api)).collect(Collectors.toList());
//        PreconditionUtils.checkArgument(missing.isEmpty(),
//                "选中的函数不存在：" + String.join("、", missing), HttpStatus.BAD_REQUEST);
//        for (var api : apis) {
//            var source = latest.get(api);
//            PreconditionUtils.checkArgument(source.getType() == FunctionTypeEnum.CUSTOMIZE
//                            || source.getType() == FunctionTypeEnum.EXTERNAL,
//                    "主题只能选择脚本函数或外部API函数：" + api, HttpStatus.BAD_REQUEST);
//            var copy = new Function();
//            BeanUtils.copyProperties(source, copy);
//            copy.setId(null);
//            copy.setCreateTime(null);
//            copy.setUpdateTime(null);
//            copy.setOntologySpaceId(newSpaceId);
//            functionMapper.insert(copy);
//
//            var params = functionParamMapper.selectList(new LambdaQueryWrapper<FunctionParamPO>()
//                    .eq(FunctionParamPO::getFunctionId, source.getId()));
//            for (var param : params) {
//                var paramCopy = new FunctionParamPO();
//                BeanUtils.copyProperties(param, paramCopy);
//                var oldId = param.getId();
//                paramCopy.setId(null);
//                paramCopy.setCreateTime(null);
//                paramCopy.setUpdateTime(null);
//                paramCopy.setFunctionId(copy.getId());
//                functionParamMapper.insert(paramCopy);
//                paramMapping.put(oldId, paramCopy.getId());
//            }
//        }
//        return paramMapping;
//    }
//
//    private boolean isNewerFunction(Function candidate, Function current) {
//        int compared = FunctionServiceImpl.compareVersion(
//                candidate.getVersion() == null ? "" : candidate.getVersion(),
//                current.getVersion() == null ? "" : current.getVersion());
//        if (compared != 0) {
//            return compared > 0;
//        }
//        return candidate.getId() != null && (current.getId() == null || candidate.getId() > current.getId());
//    }
//
//    /**
//     * 把父空间里选中的已发布行为复制到新主题，挂到新主题的行为分类根上。
//     * 传入的是行为 id（ontology_action.id）。
//     * 对象、属性、关系、函数参数都改绑到本次新建的副本，这样行为列表和分类树能直接看到它们。
//     */
//    private void copySelectedActions(Integer parentSpaceId, Integer newSpaceId, List<Long> selectedActionIds,
//                                     Map<String, String> ontologyMapping, Map<String, String> propertyMapping,
//                                     Map<String, String> linkMapping, Map<Long, Long> functionParamMapping) {
//        if (CollectionUtils.isEmpty(selectedActionIds)) {
//            return;
//        }
//        var ids = selectedActionIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
//        if (ids.isEmpty()) {
//            return;
//        }
//        var actions = actionMapper.selectList(new LambdaQueryWrapper<OntologyAction>()
//                .eq(OntologyAction::getOntologySpaceId, parentSpaceId)
//                .eq(OntologyAction::getStatus, ActionStatusEnum.PUBLISHED.getValue())
//                .in(OntologyAction::getId, ids));
//        Map<Long, OntologyAction> byId = new HashMap<>();
//        for (var action : actions) {
//            if (action.getId() != null) {
//                byId.putIfAbsent(action.getId(), action);
//            }
//        }
//        var missing = ids.stream().filter(id -> !byId.containsKey(id)).collect(Collectors.toList());
//        if (!missing.isEmpty()) {
//            throw new BusinessException("选中的行为不存在或未发布：" + missing.stream()
//                    .map(id -> actionApi(parentSpaceId, id))
//                    .collect(Collectors.joining("、")), HttpStatus.BAD_REQUEST);
//        }
//        var categoryId = createDefaultActionCategoryRoot(newSpaceId);
//        // 行为树节点按行为 api 引用，先把行为复制完并收集行为 api，再校验并复制行为树
//        var selectedActionApis = new HashSet<String>();
//        for (var id : ids) {
//            copyOneAction(byId.get(id), newSpaceId, categoryId,
//                    ontologyMapping, propertyMapping, linkMapping, functionParamMapping);
//        }
//    }
//
//    private void copyOneAction(OntologyAction source, Integer newSpaceId, Integer categoryId,
//                               Map<String, String> ontologyMapping, Map<String, String> propertyMapping,
//                               Map<String, String> linkMapping, Map<Long, Long> functionParamMapping) {
//        PreconditionUtils.checkArgument(source.getActionKind() != ActionKindEnum.TREE,
//                "行为树不随主题复制：" + source.getApi(), HttpStatus.BAD_REQUEST);
//        if (StringUtils.isNotBlank(source.getFunctionApi())) {
//            var copiedFunction = functionMapper.selectCount(new LambdaQueryWrapper<Function>()
//                    .eq(Function::getOntologySpaceId, newSpaceId)
//                    .eq(Function::getApi, source.getFunctionApi()));
//            PreconditionUtils.checkArgument(copiedFunction > 0,
//                    "行为绑定的函数未选中：" + source.getFunctionApi(), HttpStatus.BAD_REQUEST);
//        }
//        var copy = new OntologyAction();
//        BeanUtils.copyProperties(source, copy);
//        copy.setId(null);
//        copy.setCreateTime(null);
//        copy.setUpdateTime(null);
//        copy.setOntologySpaceId(newSpaceId);
//        copy.setActionCategoryId(categoryId);
//        copy.setOntologyUniqueIdentifier(remapIdentifiers(source.getOntologyUniqueIdentifier(), ontologyMapping,
//                "行为 " + source.getApi() + " 挂载的对象未被选中："));
//        actionMapper.insert(copy);
//
//        var mappings = actionMappingInMapper.selectList(new LambdaQueryWrapper<OntologyActionMappingIn>()
//                .eq(OntologyActionMappingIn::getOntologyActionId, source.getId()));
//        for (var mapping : mappings) {
//            var mappingCopy = new OntologyActionMappingIn();
//            BeanUtils.copyProperties(mapping, mappingCopy);
//            mappingCopy.setId(null);
//            mappingCopy.setCreateTime(null);
//            mappingCopy.setUpdateTime(null);
//            mappingCopy.setOntologyActionId(copy.getId());
//            if (StringUtils.isNotBlank(mapping.getPropertyUniqueIdentifier())) {
//                mappingCopy.setPropertyUniqueIdentifier(requireMapped(propertyMapping,
//                        mapping.getPropertyUniqueIdentifier(),
//                        "行为 " + source.getApi() + " 引用的属性未被选中："));
//            }
//            if (StringUtils.isNotBlank(mapping.getOntologyUniqueIdentifier())) {
//                mappingCopy.setOntologyUniqueIdentifier(requireMapped(ontologyMapping,
//                        mapping.getOntologyUniqueIdentifier(),
//                        "行为 " + source.getApi() + " 引用的对象未被选中："));
//            }
//            if (mapping.getFunctionParamId() != null) {
//                var newParamId = functionParamMapping.get(mapping.getFunctionParamId());
//                PreconditionUtils.checkArgument(newParamId != null,
//                        "行为 " + source.getApi() + " 的函数参数无法对应到已选函数", HttpStatus.BAD_REQUEST);
//                mappingCopy.setFunctionParamId(newParamId);
//            }
//            if (mapping.getSourceType() == ActionParamSourceEnum.LIST) {
//                mappingCopy.setSourceConfig(remapListSourceConfig(mapping.getSourceConfig(), propertyMapping, source.getApi()));
//            }
//            actionMappingInMapper.insert(mappingCopy);
//        }
//
//        var link = actionLinkMapper.selectOne(new LambdaQueryWrapper<OntologyActionLink>()
//                .eq(OntologyActionLink::getOntologyActionId, source.getId()));
//        if (link != null) {
//            var linkCopy = new OntologyActionLink();
//            BeanUtils.copyProperties(link, linkCopy);
//            linkCopy.setId(null);
//            linkCopy.setCreateTime(null);
//            linkCopy.setUpdateTime(null);
//            linkCopy.setOntologyActionId(copy.getId());
//            linkCopy.setOntologyLinkUniqueIdentifier(requireMapped(linkMapping,
//                    link.getOntologyLinkUniqueIdentifier(),
//                    "行为 " + source.getApi() + " 关联的关系未被选中："));
//            actionLinkMapper.insert(linkCopy);
//        }
//    }
//
//    private List<String> remapIdentifiers(List<String> sourceIds, Map<String, String> mapping, String missingMessage) {
//        if (CollectionUtils.isEmpty(sourceIds)) {
//            return new ArrayList<>();
//        }
//        var remapped = new ArrayList<String>();
//        for (var id : sourceIds) {
//            if (StringUtils.isBlank(id)) {
//                continue;
//            }
//            remapped.add(requireMapped(mapping, id, missingMessage));
//        }
//        return remapped;
//    }
//
//    private String requireMapped(Map<String, String> mapping, String sourceId, String missingMessage) {
//        var target = mapping.get(sourceId);
//        PreconditionUtils.checkArgument(target != null, missingMessage + sourceId, HttpStatus.BAD_REQUEST);
//        return target;
//    }
//
//    private String remapListSourceConfig(String sourceConfig, Map<String, String> propertyMapping, String actionApi) {
//        if (StringUtils.isBlank(sourceConfig)) {
//            return sourceConfig;
//        }
//        List<String> ids;
//        try {
//            ids = jsonMapper.readValue(sourceConfig, new TypeReference<List<String>>() {
//            });
//        } catch (Exception e) {
//            throw new BusinessException("行为 " + actionApi + " 的 List 入参无法解析", HttpStatus.BAD_REQUEST);
//        }
//        var remapped = new ArrayList<String>();
//        for (var id : ids) {
//            remapped.add(requireMapped(propertyMapping, id, "行为 " + actionApi + " 引用的属性未被选中："));
//        }
//        try {
//            return jsonMapper.writeValueAsString(remapped);
//        } catch (Exception e) {
//            throw new BusinessException("行为 " + actionApi + " 的 List 入参无法保存", HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    private List<String> distinctSelectionIds(List<String> raw) {
//        if (CollectionUtils.isEmpty(raw)) {
//            return List.of();
//        }
//        var ids = new LinkedHashSet<String>();
//        for (var item : raw) {
//            if (StringUtils.isBlank(item)) {
//                continue;
//            }
//            for (var part : item.split(",")) {
//                if (StringUtils.isNotBlank(part)) {
//                    ids.add(part.trim());
//                }
//            }
//        }
//        return new ArrayList<>(ids);
//    }
//
//    private void checkSpaceNameConflict(String displayName, String apiName) {
//        var exist = spaceMapper.selectOne(new LambdaQueryWrapper<OntologySpace>()
//                .eq(OntologySpace::getDisplayName, displayName)
//                .or().eq(OntologySpace::getApiName, apiName));
//        PreconditionUtils.checkArgument(exist == null, "空间显示名称或api名称已存在", HttpStatus.BAD_REQUEST);
//    }
//
//    private String createOntologyInSubspace(Integer spaceId, OntologyMeta sourceMeta, Integer targetCategoryId) {
//        var metaParam = OntologyMetaCreateParam.builder()
//                .displayName(sourceMeta.getDisplayName())
//                .apiName(sourceMeta.getApiName())
//                .description(sourceMeta.getDescription())
//                .iconUrl(sourceMeta.getIcon())
//                .categoryId(targetCategoryId)
//                .spaceId(spaceId)
//                .build();
//        return ontologyMetaService.createOntology(metaParam);
//    }
//
//    private String createPropertyInSubspace(String ontologyIdentifier, OntologyProperty sourceProp, Integer categoryId) {
//        var propertyParam = OntologyPropertyCreateParam.builder()
//                .ontologyIdentifier(ontologyIdentifier)
//                .displayName(sourceProp.getDisplayName())
//                .apiName(sourceProp.getApiName())
//                .description(sourceProp.getDescription())
//                .dataType(sourceProp.getPropertyType())
//                .isPrimaryKey(sourceProp.getIsPrimaryKey() != null && sourceProp.getIsPrimaryKey() == 1)
//                .isTitleKey(sourceProp.getIsTitleKey() != null && sourceProp.getIsTitleKey() == 1)
//                .defaultValue(sourceProp.getDefaultValue())
//                .storageGroup(StringUtils.defaultString(sourceProp.getStorageGroup(), "main"))
//                .categoryId(categoryId)
//                .build();
//        ontologyPropertyService.createProperty(propertyParam);
//
//        var newProp = propertyMapper.selectOne(
//                new LambdaQueryWrapper<OntologyProperty>()
//                        .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyIdentifier)
//                        .eq(OntologyProperty::getApiName, sourceProp.getApiName()));
//        PreconditionUtils.checkNotNull(newProp, "属性创建失败：" + sourceProp.getApiName(), HttpStatus.INTERNAL_SERVER_ERROR);
//        return newProp.getUniqueIdentifier();
//    }
//
//    private void savePropertyFilter(Integer spaceId, String ontologyId, String sourcePropId,
//                                    String newPropId, OntologySubspaceCreateParam.PropertyFilterConfig filter) {
//        if (filter == null) {
//            return;
//        }
//        var entity = SubspacePropertyFilter.builder()
//                .spaceId(spaceId)
//                .ontologyUniqueIdentifier(ontologyId)
//                .propertyUniqueIdentifier(newPropId)
//                .sourcePropertyUniqueIdentifier(sourcePropId)
//                .filterOp(filter.getOp() != null ? filter.getOp().name() : null)
//                .dataType(filter.getDataType() != null ? filter.getDataType().name() : null)
//                .status(Status.ENABLE.getValue())
//                .build();
//        try {
//            Object v = filter.getValue();
//            if (v instanceof Collection || v instanceof Object[]) {
//                // 多值 op（IN / BETWEEN 等）：前端把数组放进 value，按 JSON 数组存储，如 ["福特","通用"] 或 [10, 20]
//                Collection<?> coll = (v instanceof Collection)
//                        ? (Collection<?>) v
//                        : Arrays.asList((Object[]) v);
//                if (!coll.isEmpty()) {
//                    entity.setFilterValue(jsonMapper.writeValueAsString(coll));
//                }
//            } else if (v != null) {
//                // 单值 op（EQ / NEQ / LIKE / GT / GE / LT / LE）：直接存原始值，不做 JSON 字符串序列化，
//                // 避免对单字符串多包一层双引号（LIKE "驱逐舰" 应存成 驱逐舰 而非 "驱逐舰"）
//                entity.setFilterValue(String.valueOf(v));
//            }
//        } catch (Exception e) {
//            throw new BusinessException("筛选条件序列化失败：" + e.getMessage(), HttpStatus.BAD_REQUEST);
//        }
//        subspacePropertyFilterMapper.insert(entity);
//    }
//
//    /**
//     * 按勾选主键与属性筛选条件导入父空间实例。
//     *
//     * @return 导出主键到新主键的映射，供关系边落位；无实例导入时为空 map
//     */
//    private Map<String, Object> importInstances(String sourceOntologyId, String newOntologyId,
//                                                List<Object> selectedPrimaryKeys,
//                                                List<InstancePropertyFilter> propertyFilters) {
//        var exported = entityService.exportInstances(sourceOntologyId);
//        if (CollectionUtils.isEmpty(exported.getNodes())) {
//            return new HashMap<>();
//        }
//        var nodes = exported.getNodes();
//
//
//        if (CollectionUtils.isNotEmpty(selectedPrimaryKeys)) {
//            var selectedPkSet = selectedPrimaryKeys.stream()
//                    .filter(Objects::nonNull)
//                    .map(String::valueOf)
//                    .collect(Collectors.toSet());
//            nodes = nodes.stream()
//                    .filter(n -> n.getPrimaryKey() != null
//                            && selectedPkSet.contains(String.valueOf(n.getPrimaryKey())))
//                    .collect(Collectors.toList());
//        }
//
//        // 按属性筛选条件过滤实例：实例所有已配置的条件均命中才保留（多条件间为 AND）
//        if (CollectionUtils.isNotEmpty(propertyFilters)) {
//            nodes = nodes.stream()
//                    .filter(n -> matchesFilters(n, propertyFilters))
//                    .collect(Collectors.toList());
//        }
//
//        if (CollectionUtils.isEmpty(nodes)) {
//            log.info("子空间实例导入：过滤后无匹配实例，sourceOntologyId={}", sourceOntologyId);
//            return new HashMap<>();
//        }
//
//        var instances = OntologyInstancesExportDTO.builder().nodes(nodes).build();
//        return entityService.importInstances(newOntologyId, instances);
//    }
//
//    private boolean matchesFilters(EntityNodeExportDTO node, List<InstancePropertyFilter> filters) {
//        var properties = node.getProperties();
//        for (var f : filters) {
//            var value = properties == null ? null : properties.get(f.getApiName());
//            if (!matchesFilter(value, f.getFilter())) {
//                return false;
//            }
//        }
//        return true;
//    }
//
//    /**
//     * 判断单个实例属性值是否命中筛选条件。
//     *
//     * <p>一对多属性值为 List 时，任一元素命中即视为命中；值无法按筛选配置类型解析时视为不命中；
//     * APPLY 为函数型表达式，仅作为元数据保存，不参与实例过滤。</p>
//     */
//    private boolean matchesFilter(Object value, OntologySubspaceCreateParam.PropertyFilterConfig filter) {
//        QueryOpEnum op = filter.getOp();
//        if (op == QueryOpEnum.IS_NULL) {
//            return value == null;
//        }
//        if (op == QueryOpEnum.IS_NOT_NULL) {
//            return value != null;
//        }
//        if (value == null) {
//            return false;
//        }
//        if (op == QueryOpEnum.APPLY) {
//            log.warn("属性筛选条件 op=APPLY 暂不参与实例过滤，默认放行：value={}", filter.getValue());
//            return true;
//        }
//        if (value instanceof Collection) {
//            Collection<?> values = (Collection<?>) value;
//            if (CollectionUtils.isEmpty(values)) {
//                return false;
//            }
//            return values.stream().anyMatch(v -> evaluateOp(op, v, filter));
//        }
//        return evaluateOp(op, value, filter);
//    }
//
//    private boolean evaluateOp(QueryOpEnum op, Object value,
//                               OntologySubspaceCreateParam.PropertyFilterConfig filter) {
//        OntologyDataTypeEnum dataType = filter.getDataType();
//        Object raw = filter.getValue();
//        List<?> operands;
//        if (raw instanceof Collection) {
//            operands = new ArrayList<>((Collection<?>) raw);
//        } else if (raw instanceof Object[]) {
//            operands = Arrays.asList((Object[]) raw);
//        } else {
//            operands = raw == null ? new ArrayList<>() : List.of(raw);
//        }
//        switch (op) {
//            case EQ:
//                return compareValue(dataType, value, operands.get(0)) == 0;
//            case NE:
//                return compareValue(dataType, value, operands.get(0)) != 0;
//            case GT:
//                return compareValue(dataType, value, operands.get(0)) > 0;
//            case GE:
//                return compareValue(dataType, value, operands.get(0)) >= 0;
//            case LT:
//                return compareValue(dataType, value, operands.get(0)) < 0;
//            case LE:
//                return compareValue(dataType, value, operands.get(0)) <= 0;
//            case BETWEEN: {
//                if (operands.size() < 2) {
//                    throw new BusinessException("BETWEEN 筛选条件需要 [下限, 上限] 两个值", HttpStatus.BAD_REQUEST);
//                }
//                int lower = compareValue(dataType, value, operands.get(0));
//                int upper = compareValue(dataType, value, operands.get(1));
//                return lower >= 0 && upper <= 0;
//            }
//            case NOT_BETWEEN: {
//                if (operands.size() < 2) {
//                    throw new BusinessException("NOT_BETWEEN 筛选条件需要 [下限, 上限] 两个值", HttpStatus.BAD_REQUEST);
//                }
//                int lower = compareValue(dataType, value, operands.get(0));
//                int upper = compareValue(dataType, value, operands.get(1));
//                return lower < 0 || upper > 0;
//            }
//            case IN:
//                return operands.stream().anyMatch(o -> compareValue(dataType, value, o) == 0);
//            case NOT_IN:
//                return operands.stream().noneMatch(o -> compareValue(dataType, value, o) == 0);
//            case LIKE:
//                return textOf(dataType, value).contains(textOf(dataType, operands.get(0)));
//            case LIKE_LEFT:
//                return textOf(dataType, value).startsWith(textOf(dataType, operands.get(0)));
//            case LIKE_RIGHT:
//                return textOf(dataType, value).endsWith(textOf(dataType, operands.get(0)));
//            default:
//                throw new BusinessException("不支持的筛选操作符：" + op, HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    /**
//     * 按筛选配置的数据类型将实例属性值与筛选值归一后比较。
//     */
//    private int compareValue(OntologyDataTypeEnum dataType, Object value, Object filterVal) {
//        if (dataType != null) {
//            switch (dataType) {
//                case Bool:
//                    return Boolean.compare(toBoolean(value), toBoolean(filterVal));
//                case Date:
//                case Timestamp:
//                    return Long.compare(toDate(value).getTime(), toDate(filterVal).getTime());
//                default:
//                    break;
//            }
//            if (isNumeric(dataType)) {
//                return toDecimal(value).compareTo(toDecimal(filterVal));
//            }
//        }
//        return String.valueOf(value).compareTo(String.valueOf(filterVal));
//    }
//
//    private String textOf(OntologyDataTypeEnum dataType, Object value) {
//        if (dataType != null && isNumeric(dataType)) {
//            return toDecimal(value).stripTrailingZeros().toPlainString();
//        }
//        return String.valueOf(value);
//    }
//
//    private boolean isNumeric(OntologyDataTypeEnum dataType) {
//        switch (dataType) {
//            case Byte:
//            case Short:
//            case Int:
//            case Long:
//            case Float:
//            case Double:
//            case Decimal:
//                return true;
//            default:
//                return false;
//        }
//    }
//
//    private java.math.BigDecimal toDecimal(Object value) {
//        if (value instanceof java.math.BigDecimal) {
//            return (java.math.BigDecimal) value;
//        }
//        if (value instanceof Number) {
//            return java.math.BigDecimal.valueOf(((Number) value).doubleValue());
//        }
//        try {
//            return new java.math.BigDecimal(String.valueOf(value).trim());
//        } catch (NumberFormatException e) {
//            throw new BusinessException("实例属性值无法解析为数值：" + value, HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    private Boolean toBoolean(Object value) {
//        if (value instanceof Boolean) {
//            return (Boolean) value;
//        }
//        return Boolean.parseBoolean(String.valueOf(value).trim());
//    }
//
//    private Date toDate(Object value) {
//        if (value instanceof Date) {
//            return (Date) value;
//        }
//        String text = String.valueOf(value).trim();
//        // 兼容前端常见格式：2026-10-01 / 2026-10-01 08:00:00 / ISO8601（以 T 分隔）
//        try {
//            if (text.contains("T")) {
//                return new Date(java.time.OffsetDateTime.parse(text).toInstant().toEpochMilli());
//            }
//            return java.sql.Timestamp.valueOf(text.contains(" ") ? text : text + " 00:00:00");
//        } catch (Exception e) {
//            throw new BusinessException("实例属性值无法解析为日期：" + value, HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    /**
//     * 实例过滤条件：源属性 apiName（与导出实例 properties 的键一致）+ 筛选配置。
//     */
//    @Data
//    @AllArgsConstructor
//    private static class InstancePropertyFilter {
//
//        private final String apiName;
//
//        private final OntologySubspaceCreateParam.PropertyFilterConfig filter;
//    }
//
//    /**
//     * 在子空间创建关系，并复制父关系下已成立的实例关系边。
//     * <p>
//     * 图库里未点亮的实例对没有边，父关系导出为空时新关系同样一条边都不建，
//     * 后续由行为函数、手动激活或再次导入产生。
//     *
//     * @param pkMappingByNewOntologyUid 新对象唯一标识 -> 「导出主键 → 新主键」映射
//     */
//    private String createLinkInSubspace(Integer spaceId, OntologyLinkGroup sourceLink,
//                                        String fromId, String toId,
//                                        OntologySubspaceCreateParam.LinkSelection selection,
//                                        Integer targetCategoryId,
//                                        Map<String, Map<String, Object>> pkMappingByNewOntologyUid) {
//        var linkApiName = StringUtils.defaultString(selection.getApiName(), "relation_" + IdGenerator.generateUUID());
//        var linkParam = new OntologyLinkCreateParam()
//                .setSpaceId(spaceId)
//                .setOntologyUniqueIdentifierFrom(fromId)
//                .setOntologyUniqueIdentifierTo(toId)
//                .setName(StringUtils.defaultString(selection.getName(), sourceLink.getName()))
//                .setApiName(linkApiName)
//                .setType(selection.getType() != null ? selection.getType() : sourceLink.getType())
//                .setDescription(StringUtils.defaultString(selection.getDescription(), sourceLink.getDescription()))
//                .setCategoryId(targetCategoryId);
//        ontologyLinkGroupService.createLink(linkParam);
//
//        var newLink = linkMapper.selectOne(
//                new LambdaQueryWrapper<OntologyLinkGroup>()
//                        .eq(OntologyLinkGroup::getOntologySpaceId, spaceId)
//                        .eq(OntologyLinkGroup::getOntologyUniqueIdentifierFrom, fromId)
//                        .eq(OntologyLinkGroup::getOntologyUniqueIdentifierTo, toId)
//                        .eq(OntologyLinkGroup::getApiName, linkApiName));
//        PreconditionUtils.checkNotNull(newLink, "关系创建失败", HttpStatus.INTERNAL_SERVER_ERROR);
//
//        var sourceRelations = entityService.exportEntityRelations(sourceLink.getUniqueIdentifier());
//        if (CollectionUtils.isNotEmpty(sourceRelations)) {
//            entityService.importEntityRelations(newLink.getUniqueIdentifier(), sourceRelations,
//                    pkMappingByNewOntologyUid.get(fromId), pkMappingByNewOntologyUid.get(toId));
//        }
//        return newLink.getUniqueIdentifier();
//    }
//
//    /**
//     * 拷贝父空间的对象分类树（ontology_category，按 spaceId）到子空间。
//     */
//    private Map<Integer, Integer> copyOntologyCategoryTree(Integer parentSpaceId, Integer newSpaceId) {
//        Integer newRootId = getOntologyCategoryRoot(newSpaceId);
//        OntologyCategory newRoot = categoryService.getById(newRootId);
//        List<OntologyCategory> sources = categoryService.list(
//                new LambdaQueryWrapper<OntologyCategory>().eq(OntologyCategory::getOntologySpaceId, parentSpaceId));
//        Map<Integer, Integer> map = new HashMap<>();
//        OntologyCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
//        if (parentRoot != null) {
//            map.put(parentRoot.getId(), newRootId);
//        }
//        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
//        String newRootPath = newRoot != null ? newRoot.getPath() : "";
//        Map<Integer, List<OntologyCategory>> byParent = sources.stream()
//                .filter(c -> c.getParentId() != 0)
//                .collect(Collectors.groupingBy(OntologyCategory::getParentId));
//        List<OntologyCategory> current = parentRoot != null
//                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
//                        .collect(Collectors.toList())
//                : new ArrayList<>();
//        while (CollectionUtils.isNotEmpty(current)) {
//            List<OntologyCategory> next = new ArrayList<>();
//            for (var node : current) {
//                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
//                OntologyCategory clone = OntologyCategory.builder()
//                        .ontologySpaceId(newSpaceId)
//                        .name(node.getName())
//                        .parentId(newParentId)
//                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
//                        .build();
//                categoryService.save(clone);
//                map.put(node.getId(), clone.getId());
//                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(OntologyCategory::getId))
//                        .collect(Collectors.toList()));
//            }
//            current = next;
//        }
//        return map;
//    }
//
//    /**
//     * 拷贝父空间的关系分类树（ontology_link_category，按 spaceId）到子空间，复用已生成的“全部”根节点。
//     */
//    private Map<Integer, Integer> copyLinkCategoryTree(Integer parentSpaceId, Integer newSpaceId) {
//        Integer newRootId = getLinkCategoryRoot(newSpaceId);
//        OntologyLinkCategory newRoot = ontologyLinkCategoryService.getById(newRootId);
//        List<OntologyLinkCategory> sources = ontologyLinkCategoryService.list(
//                new LambdaQueryWrapper<OntologyLinkCategory>().eq(OntologyLinkCategory::getOntologySpaceId, parentSpaceId));
//        Map<Integer, Integer> map = new HashMap<>();
//        OntologyLinkCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
//        if (parentRoot != null) {
//            map.put(parentRoot.getId(), newRootId);
//        }
//        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
//        String newRootPath = newRoot != null ? newRoot.getPath() : "";
//        Map<Integer, List<OntologyLinkCategory>> byParent = sources.stream()
//                .filter(c -> c.getParentId() != 0)
//                .collect(Collectors.groupingBy(OntologyLinkCategory::getParentId));
//        List<OntologyLinkCategory> current = parentRoot != null
//                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
//                        .collect(Collectors.toList())
//                : new ArrayList<>();
//        while (CollectionUtils.isNotEmpty(current)) {
//            List<OntologyLinkCategory> next = new ArrayList<>();
//            for (var node : current) {
//                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
//                OntologyLinkCategory clone = OntologyLinkCategory.builder()
//                        .ontologySpaceId(newSpaceId)
//                        .name(node.getName())
//                        .parentId(newParentId)
//                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
//                        .build();
//                ontologyLinkCategoryService.save(clone);
//                map.put(node.getId(), clone.getId());
//                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(OntologyLinkCategory::getId))
//                        .collect(Collectors.toList()));
//            }
//            current = next;
//        }
//        return map;
//    }
//
//    /**
//     * 拷贝源对象的属性分类树（property_category，按 ontology_unique_identifier）到新对象，复用已生成的“全部”根节点。
//     */
//    private Map<Integer, Integer> copyPropertyCategoryTree(String sourceOntologyUid, String newOntologyUid) {
//        Integer newRootId = getPropertyCategoryRoot(newOntologyUid);
//        PropertyCategory newRoot = propertyCategoryService.getById(newRootId);
//        List<PropertyCategory> sources = propertyCategoryService.list(
//                new LambdaQueryWrapper<PropertyCategory>().eq(PropertyCategory::getOntologyUniqueIdentifier, sourceOntologyUid));
//        Map<Integer, Integer> map = new HashMap<>();
//        PropertyCategory parentRoot = sources.stream().filter(c -> c.getParentId() == 0).findFirst().orElse(null);
//        if (parentRoot != null) {
//            map.put(parentRoot.getId(), newRootId);
//        }
//        String parentRootPath = parentRoot != null ? parentRoot.getPath() : "";
//        String newRootPath = newRoot != null ? newRoot.getPath() : "";
//        Map<Integer, List<PropertyCategory>> byParent = sources.stream()
//                .filter(c -> c.getParentId() != 0)
//                .collect(Collectors.groupingBy(PropertyCategory::getParentId));
//        List<PropertyCategory> current = parentRoot != null
//                ? byParent.getOrDefault(parentRoot.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(PropertyCategory::getId))
//                        .collect(Collectors.toList())
//                : new ArrayList<>();
//        while (CollectionUtils.isNotEmpty(current)) {
//            List<PropertyCategory> next = new ArrayList<>();
//            for (var node : current) {
//                Integer newParentId = map.getOrDefault(node.getParentId(), newRootId);
//                PropertyCategory clone = PropertyCategory.builder()
//                        .ontologyUniqueIdentifier(newOntologyUid)
//                        .name(node.getName())
//                        .parentId(newParentId)
//                        .path(rerootPath(node.getPath(), parentRootPath, newRootPath))
//                        .build();
//                propertyCategoryService.save(clone);
//                map.put(node.getId(), clone.getId());
//                next.addAll(byParent.getOrDefault(node.getId(), new ArrayList<>()).stream()
//                        .sorted(java.util.Comparator.comparing(PropertyCategory::getId))
//                        .collect(Collectors.toList()));
//            }
//            current = next;
//        }
//        return map;
//    }
//
//    /**
//     * 将源分类id映射到子空间的新分类id；源未分类或映射缺失时回落到对应分类树的根节点。
//     */
//    private Integer resolveCategory(Map<Integer, Integer> idMap, Integer sourceCategoryId, Integer defaultRootId) {
//        if (sourceCategoryId == null) {
//            return defaultRootId;
//        }
//        return idMap.getOrDefault(sourceCategoryId, defaultRootId);
//    }
//
//    /**
//     * 将源分类节点路径重新挂载到子空间根节点之下，保持原有的多级结构。
//     */
//    private String rerootPath(String sourcePath, String parentRootPath, String newRootPath) {
//        if (sourcePath == null) {
//            return null;
//        }
//        if (StringUtils.isBlank(parentRootPath) || sourcePath.equals(parentRootPath)) {
//            return newRootPath;
//        }
//        if (sourcePath.startsWith(parentRootPath + "/")) {
//            return newRootPath + sourcePath.substring(parentRootPath.length());
//        }
//        return sourcePath;
//    }
//}