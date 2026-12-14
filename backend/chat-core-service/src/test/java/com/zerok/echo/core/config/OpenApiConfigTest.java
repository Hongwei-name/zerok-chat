package com.zerok.echo.core.config;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.zerok.echo.api.HealthController;
import com.zerok.echo.core.controller.UserController;
import com.zerok.echo.core.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OpenApiConfigTest {
    private static final String API_DOCS_PATH = "/v3/api-docs";
    private static final String SWAGGER_UI_PATH = "/swagger-ui.html";
    private static final String SWAGGER_CONFIG_PATH = "/v3/api-docs/swagger-config";
    private static final String SWAGGER_INDEX_PATH = "/swagger-ui/index.html";

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withUserConfiguration(TestApplication.class);

    @ParameterizedTest
    @ValueSource(strings = {"dev", "test"})
    void publishesGlobalBearerSecurityForEveryCoreApi(String profile) {
        contextRunner.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
            assertThat(context.getStartupFailure()).isNull();
            MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
            mvc.perform(get(API_DOCS_PATH))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                    .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                    .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                    .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                    .andExpect(jsonPath("$.paths['/api/v1/health'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/v1/users/{userId}'].get").exists())
                    .andExpect(jsonPath("$.paths['/api/v1/health'].get.security").doesNotExist())
                    .andExpect(jsonPath("$.paths['/api/v1/users/{userId}'].get.security").doesNotExist())
                    .andExpect(jsonPath("$.paths['/error']").doesNotExist());
            mvc.perform(get(SWAGGER_UI_PATH)).andExpect(status().is3xxRedirection());
            mvc.perform(get(SWAGGER_INDEX_PATH)).andExpect(status().isOk());
            mvc.perform(get(SWAGGER_CONFIG_PATH)).andExpect(status().isOk());
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"default", "prod", "dev,prod", "prod,test"})
    void disablesJsonAndUiOutsideExplicitDevelopmentProfiles(String profile) {
        contextRunner.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
            assertThat(context.getStartupFailure()).isNull();
            assertDocumentationDisabled(MockMvcBuilders.webAppContextSetup(context).build());
        });
    }

    @Test
    void explicitSwitchesDisableJsonAndUiInDevelopment() {
        contextRunner.withPropertyValues("spring.profiles.active=dev", "springdoc.api-docs.enabled=false",
                "springdoc.swagger-ui.enabled=false").run(context -> {
                    assertThat(context.getStartupFailure()).isNull();
                    assertDocumentationDisabled(MockMvcBuilders.webAppContextSetup(context).build());
                });
    }

    private void assertDocumentationDisabled(MockMvc mvc) throws Exception {
        mvc.perform(get(API_DOCS_PATH)).andExpect(status().isNotFound());
        mvc.perform(get(API_DOCS_PATH + ".yaml")).andExpect(status().isNotFound());
        mvc.perform(get(SWAGGER_CONFIG_PATH)).andExpect(status().isNotFound());
        mvc.perform(get(SWAGGER_UI_PATH)).andExpect(status().isNotFound());
        mvc.perform(get(SWAGGER_INDEX_PATH)).andExpect(status().isNotFound());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration(exclude = {DataSourceAutoConfiguration.class, MybatisPlusAutoConfiguration.class})
    @Import({OpenApiConfig.class, HealthController.class, UserController.class})
    static class TestApplication {
        @Bean
        UserService userService() {
            return mock(UserService.class);
        }
    }
}
