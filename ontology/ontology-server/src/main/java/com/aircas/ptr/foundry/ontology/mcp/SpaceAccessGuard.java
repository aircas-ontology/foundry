package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleRule;
import com.aircas.ptr.foundry.ontology.model.po.ActionHandleTask;
import com.aircas.ptr.foundry.ontology.model.po.DatasourceConnection;
import com.aircas.ptr.foundry.ontology.model.po.FunctionContainerInstance;
import com.aircas.ptr.foundry.ontology.model.po.OntologyGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.ActionHandleRuleMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.ActionHandleTaskMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.DatasourceConnectionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.FunctionContainerInstanceMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyPropertyMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.service.AuthorizationService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** MCP 工具入口使用的空间归属校验器，可见空间按 user_space_role 权限模型确定。 */
@Component
@RequiredArgsConstructor
public class SpaceAccessGuard {

    private final OntologyMetaMapper metaMapper;
    private final OntologyLinkGroupMapper linkMapper;
    private final OntologyPropertyMapper propertyMapper;
    private final DatasourceConnectionMapper datasourceMapper;
    private final FunctionContainerInstanceMapper containerInstanceMapper;
    private final ActionHandleTaskMapper actionHandleTaskMapper;
    private final ActionHandleRuleMapper actionHandleRuleMapper;
    private final OntologyGroupMapper ontologyGroupMapper;
    private final OntologySpaceMapper ontologySpaceMapper;
    private final AuthorizationService authorizationService;

    /** 当前用户是否可访问全部空间（平台管理员）。未登录按 401 拒绝。 */
    public boolean unrestricted() {
        return allowedSpaceIdsOrNull() == null;
    }

    public void requireSpace(Integer requestedSpaceId) {
        if (requestedSpaceId == null) {
            return;
        }
        Set<Integer> visibleSpaceIds = allowedSpaceIdsOrNull();
        if (visibleSpaceIds != null && !visibleSpaceIds.contains(requestedSpaceId)) {
            deny();
        }
    }

    /** 严格校验资源标识（对象/关系/属性）属于指定空间；资源不存在时交由业务层报错。 */
    public void requireIdentifierInSpace(String rawIdentifier, Integer spaceId) {
        if (rawIdentifier == null || rawIdentifier.isBlank() || spaceId == null) {
            return;
        }
        for (String identifier : rawIdentifier.split(",")) {
            String value = identifier.trim();
            if (value.isEmpty()) {
                continue;
            }
            OntologyMeta meta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                    .eq(OntologyMeta::getUniqueIdentifier, value));
            if (meta != null) {
                requireSameSpace(meta.getOntologySpaceId(), spaceId);
                continue;
            }
            OntologyLinkGroup link = linkMapper.selectOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                    .eq(OntologyLinkGroup::getUniqueIdentifier, value));
            if (link != null) {
                requireSameSpace(link.getOntologySpaceId(), spaceId);
                continue;
            }
            OntologyProperty property = propertyMapper.selectOne(new LambdaQueryWrapper<OntologyProperty>()
                    .eq(OntologyProperty::getUniqueIdentifier, value));
            if (property != null) {
                OntologyMeta owner = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                        .eq(OntologyMeta::getUniqueIdentifier, property.getOntologyUniqueIdentifier()));
                if (owner != null) {
                    requireSameSpace(owner.getOntologySpaceId(), spaceId);
                }
            }
        }
    }

    /** 公用数据源工具仅能操作未绑定空间的记录。 */
    public void requirePublicDatasource(Integer datasourceId) {
        if (datasourceId == null) {
            return;
        }
        DatasourceConnection datasource = datasourceMapper.selectById(datasourceId);
        if (datasource != null && datasource.getSpaceId() != null) {
            deny();
        }
    }

    /** 空间有绑定时只能用绑定项；没有绑定时才能选公用数据源。 */
    public void requireAvailableDatasourceInSpace(Integer datasourceId, Integer spaceId) {
        if (datasourceId == null || spaceId == null) {
            deny();
        }
        DatasourceConnection datasource = datasourceMapper.selectById(datasourceId);
        if (datasource == null) {
            return;
        }
        boolean hasBoundDatasource = datasourceMapper.selectCount(new LambdaQueryWrapper<DatasourceConnection>()
                .eq(DatasourceConnection::getSpaceId, spaceId)) > 0;
        if (hasBoundDatasource ? !Objects.equals(datasource.getSpaceId(), spaceId)
                : datasource.getSpaceId() != null) {
            deny();
        }
    }

    public void requireContainerInSpace(String containerKey, Integer spaceId) {
        if (containerKey == null || containerKey.isBlank() || spaceId == null) {
            return;
        }
        FunctionContainerInstance instance = containerInstanceMapper.selectOne(
                new LambdaQueryWrapper<FunctionContainerInstance>()
                        .eq(FunctionContainerInstance::getContainerKey, containerKey));
        if (instance != null) {
            requireSameSpace(instance.getOntologySpaceId(), spaceId);
        }
    }

    public void requireScheduleInSpace(Long id, String type, Integer spaceId) {
        if (id == null || spaceId == null) {
            return;
        }
        String normalizedType = type == null ? "" : type.trim().toUpperCase();
        if (normalizedType.isEmpty() || "TASK".equals(normalizedType)) {
            ActionHandleTask task = actionHandleTaskMapper.selectById(id);
            if (task != null) {
                requireSameSpace(task.getOntologySpaceId(), spaceId);
            }
        }
        if (normalizedType.isEmpty() || "RULE".equals(normalizedType)) {
            ActionHandleRule rule = actionHandleRuleMapper.selectById(id);
            if (rule != null) {
                requireSameSpace(rule.getOntologySpaceId(), spaceId);
            }
        }
    }

    public void requireMetaIdInSpace(Long metaId, Integer spaceId) {
        if (metaId == null || spaceId == null) {
            return;
        }
        OntologyMeta meta = metaMapper.selectById(metaId);
        if (meta != null) {
            requireSameSpace(meta.getOntologySpaceId(), spaceId);
        }
    }

    public void requireSpaceApiName(String apiName, Integer spaceId) {
        if (apiName == null || apiName.isBlank() || spaceId == null) {
            return;
        }
        OntologySpace space = ontologySpaceMapper.selectById(spaceId);
        if (space == null || !apiName.equals(space.getApiName())) {
            deny();
        }
    }

    public void requireGroupInSpace(String groupId, Integer spaceId) {
        if (groupId == null || groupId.isBlank() || spaceId == null) {
            return;
        }
        OntologyGroup group = ontologyGroupMapper.selectOne(new LambdaQueryWrapper<OntologyGroup>()
                .eq(OntologyGroup::getGroupId, groupId));
        if (group != null) {
            requireSameSpace(group.getOntologySpaceId(), spaceId);
        }
    }

    private void requireSameSpace(Integer resourceSpaceId, Integer expectedSpaceId) {
        if (!Objects.equals(resourceSpaceId, expectedSpaceId)) {
            deny();
        }
    }

    public void requireOntology(String uniqueIdentifier) {
        if (uniqueIdentifier == null || uniqueIdentifier.isBlank()) {
            return;
        }
        Set<Integer> visibleSpaceIds = allowedSpaceIdsOrNull();
        if (visibleSpaceIds == null) {
            return;
        }
        OntologyMeta meta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier));
        if (meta != null && !visibleSpaceIds.contains(meta.getOntologySpaceId())) {
            deny();
        }
    }

    public void requireLink(String uniqueIdentifier) {
        if (uniqueIdentifier == null || uniqueIdentifier.isBlank()) {
            return;
        }
        Set<Integer> visibleSpaceIds = allowedSpaceIdsOrNull();
        if (visibleSpaceIds == null) {
            return;
        }
        OntologyLinkGroup link = linkMapper.selectOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier));
        if (link != null && !visibleSpaceIds.contains(link.getOntologySpaceId())) {
            deny();
        }
    }

    public void requireDatasource(Integer datasourceId) {
        if (datasourceId == null) {
            return;
        }
        Set<Integer> visibleSpaceIds = allowedSpaceIdsOrNull();
        if (visibleSpaceIds == null) {
            return;
        }
        DatasourceConnection datasource = datasourceMapper.selectById(datasourceId);
        // 历史数据源可能尚未绑定空间；只对已有明确空间归属的数据执行隔离。
        if (datasource != null && datasource.getSpaceId() != null
                && !visibleSpaceIds.contains(datasource.getSpaceId())) {
            deny();
        }
    }

    /** 平台管理员返回 null 表示不限；其余用户返回角色绑定的空间集合。 */
    private Set<Integer> allowedSpaceIdsOrNull() {
        var context = UserContextHolder.get();
        if (context == null || context.getUserId() == null) {
            throw new BusinessException("MCP 工具调用缺少用户身份",
                    ResultCode.UNAUTHORIZED, HttpStatus.UNAUTHORIZED);
        }
        List<Integer> visibleSpaceIds = authorizationService.readableSpaceIds(AuthorizationService.ResourceType.SPACE);
        return visibleSpaceIds == null ? null : new HashSet<>(visibleSpaceIds);
    }

    private void deny() {
        throw new BusinessException("无权访问指定对象空间",
                ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
    }
}
