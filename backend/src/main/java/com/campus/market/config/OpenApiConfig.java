package com.campus.market.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI campusMarketOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Campus Market REST API")
                        .description("校园闲置物品交易平台统一 REST API，包含认证、商品、订单、消息和管理端接口。")
                        .version("v1")
                        .contact(new Contact().name("Campus Market Engineering"))
                        .license(new License().name("Private Project")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .name("Authorization")
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("输入登录接口返回的 Access Token")));
    }
}
