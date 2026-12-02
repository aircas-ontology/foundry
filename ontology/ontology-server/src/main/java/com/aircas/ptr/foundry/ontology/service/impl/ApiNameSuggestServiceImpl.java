package com.aircas.ptr.foundry.ontology.service.impl;

import com.aircas.ptr.foundry.common.exception.BusinessException;
import com.aircas.ptr.foundry.common.util.PreconditionUtils;
import com.aircas.ptr.foundry.ontology.context.UserContextHolder;
import com.aircas.ptr.foundry.ontology.model.param.ApiNameSuggestParam;
import com.aircas.ptr.foundry.ontology.model.po.Function;
import com.aircas.ptr.foundry.ontology.model.po.OntologyAction;
import com.aircas.ptr.foundry.ontology.model.po.OntologyLinkGroup;
import com.aircas.ptr.foundry.ontology.model.po.OntologyMeta;
import com.aircas.ptr.foundry.ontology.model.po.OntologyProperty;
import com.aircas.ptr.foundry.ontology.model.po.OntologySpace;
import com.aircas.ptr.foundry.ontology.model.vo.ApiNameSuggestVO;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.FunctionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyActionMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyLinkGroupMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyMetaMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologyPropertyMapper;
import com.aircas.ptr.foundry.ontology.repository.mainMapper.OntologySpaceMapper;
import com.aircas.ptr.foundry.ontology.service.ApiNameSuggestService;
import com.aircas.ptr.foundry.ontology.utils.ApiNameLexicon;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 中文名称 → 英文 apiName：领域术语表最长匹配优先，CC-CEDICT 末尾兜底，最后拼驼峰并查重。
 * 结果只是编辑建议，不落库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ApiNameSuggestServiceImpl implements ApiNameSuggestService {

    private static final int MAX_API_NAME_LENGTH = 63;
    private static final String SOURCE_TERM = "TERM";
    private static final String SOURCE_DICT = "DICT";
    private static final String SOURCE_LITERAL = "LITERAL";
    private static final String SOURCE_UNKNOWN = "UNKNOWN";

    private final OntologySpaceMapper spaceMapper;
    private final OntologyMetaMapper metaMapper;
    private final OntologyPropertyMapper propertyMapper;
    private final OntologyLinkGroupMapper linkGroupMapper;
    private final FunctionMapper functionMapper;
    private final OntologyActionMapper actionMapper;

    private final ApiNameLexicon lexicon = ApiNameLexicon.getInstance();

    @Override
    public ApiNameSuggestVO suggest(ApiNameSuggestParam param) {
        var pieces = segment(param.getDisplayName());
        var apiName = buildApiName(pieces);
        boolean truncated = false;
        if (apiName.length() > MAX_API_NAME_LENGTH) {
            apiName = apiName.substring(0, MAX_API_NAME_LENGTH);
            truncated = true;
        }
        if (!apiName.isEmpty()) {
            apiName = resolveConflict(apiName, existingApiNames(param));
        }
        return ApiNameSuggestVO.builder()
                .apiName(apiName)
                .truncated(truncated)
                .segments(pieces.stream()
                        .map(p -> ApiNameSuggestVO.SegmentVO.builder()
                                .zh(p.zh())
                                .en(p.en())
                                .source(p.source())
                                .build())
                        .toList())
                .build();
    }

    private List<Piece> segment(String displayName) {
        var text = displayName == null ? "" : displayName.trim();
        var pieces = new ArrayList<Piece>();
        int i = 0;
        int len = text.length();
        while (i < len) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (isAsciiIdentifierChar(c)) {
                int j = i;
                while (j < len && isAsciiIdentifierChar(text.charAt(j))) {
                    j++;
                }
                var literal = text.substring(i, j);
                pieces.add(new Piece(literal, literal, SOURCE_LITERAL));
                i = j;
                continue;
            }
            if (!isCjk(c)) {
                i++;
                continue;
            }
            boolean matched = false;
            for (int l = Math.min(lexicon.maxWordLength(), len - i); l >= 1; l--) {
                var word = text.substring(i, i + l);
                if (lexicon.isStopword(word)) {
                    i += l;
                    matched = true;
                    break;
                }
                var en = lexicon.term(word);
                var source = SOURCE_TERM;
                if (en == null) {
                    en = lexicon.dictionary(word);
                    source = SOURCE_DICT;
                }
                if (en != null) {
                    pieces.add(new Piece(word, en, source));
                    i += l;
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                pieces.add(new Piece(String.valueOf(c), null, SOURCE_UNKNOWN));
                i++;
            }
        }
        return pieces;
    }

    private String buildApiName(List<Piece> pieces) {
        var sb = new StringBuilder();
        for (var piece : pieces) {
            if (piece.en() == null) {
                continue;
            }
            if (SOURCE_LITERAL.equals(piece.source())) {
                sb.append(piece.en());
                continue;
            }
            for (var token : piece.en().split("[^A-Za-z0-9]+")) {
                if (token.isEmpty()) {
                    continue;
                }
                sb.append(sb.length() == 0 ? lowerFirst(token) : upperFirst(token));
            }
        }
        var apiName = sb.toString().replaceAll("[^A-Za-z0-9_$]", "");
        if (apiName.isEmpty()) {
            return "";
        }
        char first = apiName.charAt(0);
        if (!Character.isLetter(first) && first != '_' && first != '$') {
            apiName = "n" + apiName;
        }
        return apiName;
    }

    private String resolveConflict(String apiName, Set<String> existing) {
        if (!existing.contains(apiName.toLowerCase(Locale.ROOT))) {
            return apiName;
        }
        for (int i = 2; i < 10_000; i++) {
            var suffix = String.valueOf(i);
            int maxBase = MAX_API_NAME_LENGTH - suffix.length();
            var base = apiName.length() > maxBase ? apiName.substring(0, maxBase) : apiName;
            var candidate = base + suffix;
            if (!existing.contains(candidate.toLowerCase(Locale.ROOT))) {
                return candidate;
            }
        }
        throw new BusinessException("无法生成不冲突的 apiName: " + apiName, HttpStatus.BAD_REQUEST);
    }

    private Set<String> existingApiNames(ApiNameSuggestParam param) {
        var names = switch (param.getKind()) {
            case SPACE -> loadSpaceNames();
            case META -> loadMetaNames(requireSpaceId(param));
            case PROPERTY -> loadPropertyNames(requireOntologyId(param));
            case LINK_GROUP -> loadLinkNames(requireSpaceId(param));
            case FUNCTION -> loadFunctionNames(requireSpaceId(param));
            case ACTION -> loadActionNames(requireSpaceId(param));
        };
        var result = new HashSet<String>(names.size() * 2);
        for (var name : names) {
            if (StringUtils.hasText(name)) {
                result.add(name.toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    private List<String> loadSpaceNames() {
        var userContext = UserContextHolder.get();
        var username = userContext == null ? null : userContext.getUsername();
        var wrapper = new LambdaQueryWrapper<OntologySpace>().select(OntologySpace::getApiName);
        if (StringUtils.hasText(username)) {
            wrapper.eq(OntologySpace::getUsername, username);
        } else {
            wrapper.isNull(OntologySpace::getUsername);
        }
        return spaceMapper.selectList(wrapper).stream().map(OntologySpace::getApiName).toList();
    }

    private List<String> loadMetaNames(Integer spaceId) {
        var wrapper = new LambdaQueryWrapper<OntologyMeta>()
                .select(OntologyMeta::getApiName)
                .eq(OntologyMeta::getOntologySpaceId, spaceId);
        return metaMapper.selectList(wrapper).stream().map(OntologyMeta::getApiName).toList();
    }

    private List<String> loadPropertyNames(String ontologyId) {
        var wrapper = new LambdaQueryWrapper<OntologyProperty>()
                .select(OntologyProperty::getApiName)
                .eq(OntologyProperty::getOntologyUniqueIdentifier, ontologyId);
        return propertyMapper.selectList(wrapper).stream().map(OntologyProperty::getApiName).toList();
    }

    private List<String> loadLinkNames(Integer spaceId) {
        var wrapper = new LambdaQueryWrapper<OntologyLinkGroup>()
                .select(OntologyLinkGroup::getApiName)
                .eq(OntologyLinkGroup::getOntologySpaceId, spaceId);
        return linkGroupMapper.selectList(wrapper).stream().map(OntologyLinkGroup::getApiName).toList();
    }

    private List<String> loadFunctionNames(Integer spaceId) {
        var wrapper = new LambdaQueryWrapper<Function>()
                .select(Function::getApi)
                .eq(Function::getOntologySpaceId, spaceId);
        return functionMapper.selectList(wrapper).stream().map(Function::getApi).toList();
    }

    private List<String> loadActionNames(Integer spaceId) {
        var wrapper = new LambdaQueryWrapper<OntologyAction>()
                .select(OntologyAction::getApi)
                .eq(OntologyAction::getOntologySpaceId, spaceId);
        return actionMapper.selectList(wrapper).stream().map(OntologyAction::getApi).toList();
    }

    private static Integer requireSpaceId(ApiNameSuggestParam param) {
        PreconditionUtils.checkNotNull(param.getSpaceId(),
                "kind=" + param.getKind() + " 时必须传 spaceId", HttpStatus.BAD_REQUEST);
        return param.getSpaceId();
    }

    private static String requireOntologyId(ApiNameSuggestParam param) {
        PreconditionUtils.checkArgument(StringUtils.hasText(param.getOntologyId()),
                "kind=" + param.getKind() + " 时必须传 ontologyId", HttpStatus.BAD_REQUEST);
        return param.getOntologyId();
    }

    private static boolean isCjk(char c) {
        return (c >= '\u4E00' && c <= '\u9FFF')
                || (c >= '\u3400' && c <= '\u4DBF')
                || (c >= '\uF900' && c <= '\uFAFF');
    }

    private static boolean isAsciiIdentifierChar(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9') || c == '_' || c == '$';
    }

    private static String lowerFirst(String token) {
        return token.isEmpty() ? token : Character.toLowerCase(token.charAt(0)) + token.substring(1);
    }

    private static String upperFirst(String token) {
        return token.isEmpty() ? token : Character.toUpperCase(token.charAt(0)) + token.substring(1);
    }

    private record Piece(String zh, String en, String source) {
    }
}
