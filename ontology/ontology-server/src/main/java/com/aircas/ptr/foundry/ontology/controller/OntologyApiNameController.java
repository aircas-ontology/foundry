package com.aircas.ptr.foundry.ontology.controller;

import com.aircas.ptr.foundry.common.base.RestResult;
import com.aircas.ptr.foundry.ontology.model.param.ApiNameSuggestParam;
import com.aircas.ptr.foundry.ontology.model.vo.ApiNameSuggestVO;
import com.aircas.ptr.foundry.ontology.service.ApiNameSuggestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "apiName 自动生成")
@RestController
@RequestMapping("/api_name")
@RequiredArgsConstructor
@Validated
public class OntologyApiNameController {

    private final ApiNameSuggestService apiNameSuggestService;

    @PostMapping("/suggest")
    @Operation(summary = "根据中文名称建议英文 apiName（领域术语表 + 离线词典，仅供编辑参考）")
    public RestResult<ApiNameSuggestVO> suggest(@RequestBody @Valid ApiNameSuggestParam param) {
        return RestResult.ofData(apiNameSuggestService.suggest(param));
    }
}
