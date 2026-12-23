package com.campusfind.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.BooleanSchema;
import io.swagger.v3.oas.models.media.DateTimeSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI campusFindOpenAPI() {
        Schema<?> errorEnvelope = new ObjectSchema()
                .addProperty("success", new BooleanSchema())
                .addProperty("message", new StringSchema())
                .addProperty("data", new Schema<>().nullable(true))
                .addProperty("timestamp", new DateTimeSchema());
        return new OpenAPI()
                .info(new Info()
                        .title("CampusFind API")
                        .version("1.0.0")
                        .description("University lost and found API. Protected operations require a bearer JWT. "
                                + "Request validation rules are generated from DTO constraints; errors use ApiResponse."))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the access token returned by POST /api/auth/login."))
                        .addSchemas("ApiErrorEnvelope", errorEnvelope));
    }

    @Bean
    public OperationCustomizer commonErrorResponses() {
        return (operation, handlerMethod) -> {
            addErrorResponse(operation, "400", "The request failed validation or contained invalid input.");
            addErrorResponse(operation, "401", "Authentication is required or the bearer token is invalid.");
            addErrorResponse(operation, "403", "The authenticated user is not authorized for this operation.");
            addErrorResponse(operation, "404", "The requested resource was not found.");
            addErrorResponse(operation, "409", "The operation conflicts with the current workflow state or a database constraint.");
            addErrorResponse(operation, "500", "An unexpected server error occurred.");
            return operation;
        };
    }

    private void addErrorResponse(io.swagger.v3.oas.models.Operation operation, String code, String description) {
        if (operation.getResponses() == null) {
            operation.setResponses(new io.swagger.v3.oas.models.responses.ApiResponses());
        }
        if (!operation.getResponses().containsKey(code)) {
            operation.getResponses().addApiResponse(code, new ApiResponse()
                    .description(description)
                    .content(new Content().addMediaType("application/json", new MediaType()
                            .schema(new Schema<>().$ref("#/components/schemas/ApiErrorEnvelope")))));
        }
    }
}
