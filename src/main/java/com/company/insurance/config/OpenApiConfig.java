package com.company.insurance.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${app.openapi.server-url:http://localhost:8080}")
    private String serverUrl;

    @Bean
    public OpenAPI insurancePolicyOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Insurance Policy Management System")
                        .description(
                            "REST API documentation for the " +
                            "Insurance Policy Management System. " +
                            "This application manages customers, " +
                            "insurance products, policy applications " +
                            "and policies."
                        )
                        .version("1.0.0")
                        .license(new License()
                                .name("Internal Enterprise Application")
                        )
                )
                .servers(List.of(
                        new Server()
                                .url(serverUrl)
                                .description("Current deployment environment")
                ));
    }
}