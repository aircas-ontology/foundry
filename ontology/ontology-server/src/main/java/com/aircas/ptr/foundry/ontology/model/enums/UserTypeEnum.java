package com.aircas.ptr.foundry.ontology.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserTypeEnum {
    SYSTEM_USER("SYSTEM_USER"),
    OPENAPI_USER("OPENAPI_USER");

    private final String value;
}
