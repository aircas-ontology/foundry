package com.aircas.ptr.foundry.ontology.model.param;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UserPasswordChangeParam {
    @NotBlank
    private String oldPassword;

    @NotBlank
    private String newPassword;
}
