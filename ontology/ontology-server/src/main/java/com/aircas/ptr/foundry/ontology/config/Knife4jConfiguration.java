package com.aircas.ptr.foundry.ontology.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class Knife4jConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("对象服务")
                        .description("中国科学院空天信息创新研究院")
                        .version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes("X-API-Key", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-API-Key")
                                .description("OpenAPI 用户 Key，通过请求头 X-API-Key 传递")))
                .servers(List.of(new Server().url("/ontology").description("对象服务上下文路径")));
    }

    @Bean
    public GroupedOpenApi ontologyApi() {
        return GroupedOpenApi.builder()
                .group("ontology")
                .packagesToScan("com.aircas.ptr.foundry.ontology.controller")
                .pathsToExclude("/openapi/**")
                .build();
    }

    @Bean
    public GroupedOpenApi openApi() {
        return GroupedOpenApi.builder()
                .group("openapi")
                .packagesToScan("com.aircas.ptr.foundry.ontology.controller.openapi")
                .build();
    }
}
