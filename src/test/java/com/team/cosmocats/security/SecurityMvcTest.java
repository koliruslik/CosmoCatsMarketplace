package com.team.cosmocats.security;

import com.team.cosmocats.controller.ProductController;
import com.team.cosmocats.model.*;
import com.team.cosmocats.mapper.ProductMapperImpl;
import com.team.cosmocats.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProductController.class, properties = "marketplace.security.api-key=test-api-key")
@Import({SecurityConfiguration.class, ProductMapperImpl.class})
class SecurityMvcTest {
    @Autowired MockMvc mvc;
    @MockitoBean ProductService service;
    @MockitoBean JwtDecoder decoder;

    @Test
    void rejectsMissingApiKeyEvenWithJwt() throws Exception {
        mvc.perform(get("/api/v1/products").with(jwt())).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().string("WWW-Authenticate", "ApiKey realm=\"marketplace\""));
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "wrong-key"})
    void rejectsInvalidApiKeys(String key) throws Exception {
        mvc.perform(get("/api/v1/products").header("X-API-Key", key).with(jwt()))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void requiresBearerAuthenticationAfterApiKey() throws Exception {
        mvc.perform(get("/api/v1/products").header("X-API-Key", "test-api-key"))
                .andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", org.hamcrest.Matchers.startsWith("Bearer")));
        verifyNoInteractions(service);
    }

    @Test
    void readScopeCanReadButCannotWrite() throws Exception {
        when(service.getProducts(0, 20)).thenReturn(new ProductPage(List.of(), 0, 20, 0, 0));
        mvc.perform(get("/api/v1/products").header("X-API-Key", "test-api-key")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_marketplace:read"))))
                .andExpect(status().isOk()).andExpect(header().doesNotExist("Set-Cookie"));
        mvc.perform(post("/api/v1/products").header("X-API-Key", "test-api-key")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_marketplace:read")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Food\",\"price\":2,\"categoryId\":1}"))
                .andExpect(status().isForbidden());
        verify(service, never()).createProduct(any());
    }

    @Test
    void writeScopeCanWriteWithoutCsrfToken() throws Exception {
        when(service.createProduct(any())).thenReturn(new Product(1L, "Food", BigDecimal.valueOf(2), new Category(1L, "Food")));
        mvc.perform(post("/api/v1/products").header("X-API-Key", "test-api-key")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_marketplace:write")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Food\",\"price\":2,\"categoryId\":1}"))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PUT", "DELETE"})
    void deniesWritesWithoutWriteScope(String method) throws Exception {
        mvc.perform(request(org.springframework.http.HttpMethod.valueOf(method), "/api/v1/products/1")
                        .header("X-API-Key", "test-api-key")
                        .with(jwt().authorities(new SimpleGrantedAuthority("SCOPE_marketplace:read")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Food\",\"price\":2,\"categoryId\":1}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(authorities = "SCOPE_marketplace:read")
    void supportsMockUserAndDeniesUnmappedPaths() throws Exception {
        when(service.getProducts(0, 20)).thenReturn(new ProductPage(List.of(), 0, 20, 0, 0));
        mvc.perform(get("/api/v1/products").header("X-API-Key", "test-api-key")).andExpect(status().isOk());
        mvc.perform(get("/internal").header("X-API-Key", "test-api-key")).andExpect(status().isForbidden());
    }
}
