package com.aircas.ptr.foundry.topic.service.support;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 按关系跳数逐层查询实体关联。下一跳使用上一跳的 entityPrimaryKeyTo 和 ontologyTo。
 * 与上一跳相同或方向相反的边不再拼进链路，保留已经形成的路径。只有新的下一跳才继续延伸。
 */
@Slf4j
@Component
public class ImplicitRelationPathCollector {

    private final OntologyEntityLinkClient ontologyEntityLinkClient;

    public ImplicitRelationPathCollector(OntologyEntityLinkClient ontologyEntityLinkClient) {
        this.ontologyEntityLinkClient = ontologyEntityLinkClient;
    }

    public List<RelationPath> collect(Object entityPrimaryKey, String ontologyUniqueIdentifier,
                                      String displayNameFrom, int hopCount) {
        List<RelationPath> paths = new ArrayList<>();
        if (hopCount <= 0) {
            return paths;
        }
        walk(entityPrimaryKey, ontologyUniqueIdentifier, displayNameFrom, hopCount, new ArrayList<>(), null, paths);
        return paths;
    }

    private void walk(Object entityPrimaryKey, String ontologyUniqueIdentifier, String displayNameFrom, int hopCount,
                      List<RelationHop> hops, LinkSignature previous, List<RelationPath> paths) {
        int layer = hops.size() + 1;
        log.info("调用实体关联接口，第{}层，entityPrimaryKey={}，ontologyUniqueIdentifier={}",
                layer, entityPrimaryKey, ontologyUniqueIdentifier);
        List<OntologyEntityLinkClient.EntityLink> links = ontologyEntityLinkClient.query(entityPrimaryKey, ontologyUniqueIdentifier);
        if (links.isEmpty()) {
            remember(displayNameFrom, hops, paths);
            return;
        }
        List<LinkSignature> signatures = new ArrayList<>();
        boolean hasNewEdge = false;
        for (OntologyEntityLinkClient.EntityLink link : links) {
            LinkSignature signature = signature(link);
            signatures.add(signature);
            log.info("实体关联返回，第{}层，displayNameTo={}，relationChain={}",
                    layer, signature.hop().displayNameTo(), relationChain(displayNameFrom, hops, signature.hop()));
            if (StringUtils.isNotBlank(signature.entityPrimaryKeyTo())
                    && (previous == null || !sameEdge(previous, signature))) {
                hasNewEdge = true;
            }
        }
        if (!hasNewEdge) {
            remember(displayNameFrom, hops, paths);
            return;
        }
        boolean remembered = false;
        for (LinkSignature signature : signatures) {
            if (StringUtils.isBlank(signature.entityPrimaryKeyTo())) {
                continue;
            }
            if (previous != null && sameEdge(previous, signature)) {
                log.info("回边不拼接，第{}层，displayNameTo={}", layer, signature.hop().displayNameTo());
                if (!remembered) {
                    remember(displayNameFrom, hops, paths);
                    remembered = true;
                }
                continue;
            }
            hops.add(signature.hop());
            if (layer >= hopCount) {
                remember(displayNameFrom, hops, paths);
            } else {
                walk(signature.entityPrimaryKeyToValue(), signature.hop().ontologyTo(),
                        displayNameFrom, hopCount, hops, signature, paths);
            }
            hops.remove(hops.size() - 1);
        }
    }

    public static String relationChain(String displayNameFrom, List<RelationHop> hops) {
        StringBuilder chain = new StringBuilder(StringUtils.defaultString(displayNameFrom));
        for (RelationHop hop : hops) {
            chain.append(',').append(StringUtils.defaultString(hop.displayNameTo()));
        }
        return chain.toString();
    }

    private String relationChain(String displayNameFrom, List<RelationHop> hops, RelationHop current) {
        StringBuilder chain = new StringBuilder(relationChain(displayNameFrom, hops));
        chain.append(',').append(StringUtils.defaultString(current.displayNameTo()));
        return chain.toString();
    }

    private void remember(String displayNameFrom, List<RelationHop> hops, List<RelationPath> paths) {
        if (hops.isEmpty()) {
            return;
        }
        RelationHop last = hops.get(hops.size() - 1);
        log.info("保存实体关联，displayNameTo={}，relationChain={}",
                last.displayNameTo(), relationChain(displayNameFrom, hops));
        paths.add(new RelationPath(List.copyOf(hops)));
    }

    private LinkSignature signature(OntologyEntityLinkClient.EntityLink link) {
        RelationHop hop = new RelationHop(
                StringUtils.trimToEmpty(link.getOntologyFrom()),
                StringUtils.trimToEmpty(link.getOntologyTo()),
                keyText(link.getEntityPrimaryKeyFrom()),
                keyText(link.getEntityPrimaryKeyTo()),
                StringUtils.defaultString(link.getDisplayNameFrom()),
                StringUtils.defaultString(link.getDisplayNameTo()));
        return new LinkSignature(hop.ontologyFrom(), hop.ontologyTo(), hop.entityPrimaryKeyFrom(), hop.entityPrimaryKeyTo(),
                hop, link.getEntityPrimaryKeyTo());
    }

    private boolean sameEdge(LinkSignature previous, LinkSignature current) {
        boolean sameDirection = previous.ontologyFrom().equals(current.ontologyFrom())
                && previous.ontologyTo().equals(current.ontologyTo())
                && previous.entityPrimaryKeyFrom().equals(current.entityPrimaryKeyFrom())
                && previous.entityPrimaryKeyTo().equals(current.entityPrimaryKeyTo());
        boolean reverse = previous.ontologyFrom().equals(current.ontologyTo())
                && previous.ontologyTo().equals(current.ontologyFrom())
                && previous.entityPrimaryKeyFrom().equals(current.entityPrimaryKeyTo())
                && previous.entityPrimaryKeyTo().equals(current.entityPrimaryKeyFrom());
        return sameDirection || reverse;
    }

    public static String keyText(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Number number) {
            long asLong = number.longValue();
            if (Double.compare(number.doubleValue(), asLong) == 0) {
                return Long.toString(asLong);
            }
        }
        return String.valueOf(value).trim();
    }

    public record RelationHop(String ontologyFrom, String ontologyTo, String entityPrimaryKeyFrom,
                              String entityPrimaryKeyTo, String displayNameFrom, String displayNameTo) {
    }

    public record RelationPath(List<RelationHop> hops) {
    }

    private record LinkSignature(String ontologyFrom, String ontologyTo, String entityPrimaryKeyFrom,
                                 String entityPrimaryKeyTo, RelationHop hop, Object entityPrimaryKeyToValue) {
    }
}
