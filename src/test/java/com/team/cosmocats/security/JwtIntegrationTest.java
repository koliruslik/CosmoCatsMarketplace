package com.team.cosmocats.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;
import com.team.cosmocats.PostgresTestSupport;
import com.team.cosmocats.service.CategoryService;
import com.team.cosmocats.service.ProductService;
import com.team.cosmocats.model.ProductDraft;
import java.math.BigDecimal;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "marketplace.security.api-key=integration-key")
@AutoConfigureMockMvc
class JwtIntegrationTest extends PostgresTestSupport {
    private static final RSAKey KEY;
    private static final HttpServer JWKS;
    private static final String ISSUER;
    static {
        try {
            KEY = new RSAKeyGenerator(2048).keyID("test-key").generate();
            JWKS = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            ISSUER = "http://127.0.0.1:" + JWKS.getAddress().getPort();
            JWKS.createContext("/jwks", exchange -> {
                byte[] body = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                try (var stream = exchange.getResponseBody()) { stream.write(body); }
            });
            JWKS.start();
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> ISSUER);
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> ISSUER + "/jwks");
    }

    @AfterAll
    static void stopJwks() { JWKS.stop(0); }

    @Autowired MockMvc mvc;
    @Autowired CategoryService categories;
    @Autowired ProductService products;

    private String token(RSAKey key, String issuer, String audience, Instant expires, String scope) throws Exception {
        var claims = new JWTClaimsSet.Builder().subject("space-cat").issuer(issuer).audience(audience)
                .issueTime(Date.from(Instant.now().minusSeconds(600))).expirationTime(Date.from(expires))
                .claim("scope", scope).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key").build(), claims);
        jwt.sign(new RSASSASigner(key));
        return jwt.serialize();
    }

    @Test
    void acceptsCorrectlySignedJwtAndEnforcesScopes() throws Exception {
        String readToken = token(KEY, ISSUER, "cosmocats-marketplace", Instant.now().plusSeconds(300), "marketplace:read");
        mvc.perform(get("/api/v1/categories").header("X-API-Key", "integration-key")
                        .header("Authorization", "Bearer " + readToken)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/categories").header("X-API-Key", "integration-key")
                        .header("Authorization", "Bearer " + readToken)
                        .contentType("application/json").content("{\"name\":\"Forbidden category\"}"))
                .andExpect(status().isForbidden());
        String writeToken = token(KEY, ISSUER, "cosmocats-marketplace", Instant.now().plusSeconds(300), "marketplace:write");
        var created = mvc.perform(post("/api/v1/categories").header("X-API-Key", "integration-key")
                        .header("Authorization", "Bearer " + writeToken)
                        .contentType("application/json").content("{\"name\":\"Secured category\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String location = created.getHeader("Location");
        mvc.perform(delete(location).header("X-API-Key", "integration-key")
                        .header("Authorization", "Bearer " + writeToken)).andExpect(status().isNoContent());
    }

    @Test
    void rejectsExpiredWrongIssuerWrongAudienceAndForgedTokens() throws Exception {
        var otherKey = new RSAKeyGenerator(2048).keyID("test-key").generate();
        String[] invalidTokens = {
                token(KEY, ISSUER, "cosmocats-marketplace", Instant.now().minusSeconds(300), "marketplace:read"),
                token(KEY, "https://wrong-issuer.invalid", "cosmocats-marketplace", Instant.now().plusSeconds(300), "marketplace:read"),
                token(KEY, ISSUER, "wrong-audience", Instant.now().plusSeconds(300), "marketplace:read"),
                token(otherKey, ISSUER, "cosmocats-marketplace", Instant.now().plusSeconds(300), "marketplace:read"),
                "malformed-token"
        };
        for (String invalid : invalidTokens) {
            mvc.perform(get("/api/v1/categories").header("X-API-Key", "integration-key")
                            .header("Authorization", "Bearer " + invalid)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    @WithMockUser(authorities = "SCOPE_marketplace:read")
    void methodSecurityRejectsDirectServiceWrites() {
        assertThatThrownBy(() -> categories.create("Direct forbidden write")).isInstanceOf(AccessDeniedException.class);
        var draft = new ProductDraft("Direct forbidden product", BigDecimal.ONE, 1L);
        assertThatThrownBy(() -> products.createProduct(draft)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> products.updateProduct(1L, draft)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> products.deleteProduct(1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(authorities = "SCOPE_marketplace:write")
    void methodSecurityAllowsDirectServiceWrites() {
        var category = categories.create("Direct secured write");
        var product = products.createProduct(new ProductDraft("Direct secured product", BigDecimal.ONE, category.id()));
        try {
            var updated = products.updateProduct(product.getId(), new ProductDraft("Secured update", BigDecimal.TEN, category.id()));
            assertThat(updated.getName()).isEqualTo("Secured update");
        } finally {
            products.deleteProduct(product.getId());
            categories.delete(category.id());
        }
    }
}
