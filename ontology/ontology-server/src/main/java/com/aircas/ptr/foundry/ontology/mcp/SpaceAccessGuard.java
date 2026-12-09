package com.aircas.ptr.foundry.ontology.mcp;

import com.aircas.ptr.foundry.common.base.ResultCode;
import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.po.DatasourceConnection;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.DatasourceConnectionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** MCP 与 Service 共用的空间归属校验器。 */
@Component
@RequiredArgsConstructor
public class SpaceAccessGuard {

    private final OntologyMetaMapper metaMapper;
    private final OntologyLinkGroupMapper linkMapper;
    private final DatasourceConnectionMapper datasourceMapper;

    public void requireSpace(Integer requestedSpaceId) {
        Integer boundSpaceId = currentBoundSpaceId();
        if (boundSpaceId != null && requestedSpaceId != null && !boundSpaceId.equals(requestedSpaceId)) {
            deny();
        }
    }

    public void requireOntology(String uniqueIdentifier) {
        Integer boundSpaceId = currentBoundSpaceId();
        if (boundSpaceId == null || uniqueIdentifier == null || uniqueIdentifier.isBlank()) {
            return;
        }
        OntologyMeta meta = metaMapper.selectOne(new LambdaQueryWrapper<OntologyMeta>()
                .eq(OntologyMeta::getUniqueIdentifier, uniqueIdentifier));
        if (meta != null && !boundSpaceId.equals(meta.getOntologySpaceId())) {
            deny();
        }
    }

    public void requireLink(String uniqueIdentifier) {
        Integer boundSpaceId = currentBoundSpaceId();
        if (boundSpaceId == null || uniqueIdentifier == null || uniqueIdentifier.isBlank()) {
            return;
        }
        OntologyLinkGroup link = linkMapper.selectOne(new LambdaQueryWrapper<OntologyLinkGroup>()
                .eq(OntologyLinkGroup::getUniqueIdentifier, uniqueIdentifier));
        if (link != null && !boundSpaceId.equals(link.getOntologySpaceId())) {
            deny();
        }
    }

    public void requireDatasource(Integer datasourceId) {
        Integer boundSpaceId = currentBoundSpaceId();
        if (boundSpaceId == null || datasourceId == null) {
            return;
        }
        DatasourceConnection datasource = datasourceMapper.selectById(datasourceId);
        // 历史数据源可能尚未绑定空间；只对已有明确空间归属的数据执行隔离。
        if (datasource != null && datasource.getSpaceId() != null
                && !boundSpaceId.equals(datasource.getSpaceId())) {
            deny();
        }
    }

    private Integer currentBoundSpaceId() {
        var context = UserContextHolder.get();
        return context == null ? null : context.getSpaceId();
    }

    private void deny() {
        throw new BusinessException("无权访问指定对象空间",
                ResultCode.NO_PERMISSION, HttpStatus.FORBIDDEN);
    }
}
