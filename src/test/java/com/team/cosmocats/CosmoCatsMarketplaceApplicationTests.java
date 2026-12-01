package com.team.cosmocats;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("no-auth")
@SpringBootTest
@AutoConfigureMockMvc
class CosmoCatsMarketplaceApplicationTests extends PostgresTestSupport {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void completesProductLifecycleThroughTheApplication() throws Exception {
        var created = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cosmic tuna\",\"price\":12.50,\"categoryId\":1}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.category.name").value("Food"))
                .andReturn().getResponse();
        JsonNode body = jsonMapper.readTree(created.getContentAsString());
        var location = "/api/v1/products/" + body.get("id").asLong();

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cosmic tuna"));
        mockMvc.perform(put(location).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Moon ball\",\"price\":4.25,\"categoryId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Moon ball"))
                .andExpect(jsonPath("$.category.name").value("Toys"));
        mockMvc.perform(get("/api/v1/products").param("page", "0").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(body.get("id").asLong()))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(delete(location))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        mockMvc.perform(get(location))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete(location))
                .andExpect(status().isNoContent());
    }

    @Test
    void completesCategoryAndOrderLifecycleAndReportsConflicts() throws Exception {
        var category = mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Expedition\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long categoryId = jsonMapper.readTree(category.getContentAsString()).get("id").asLong();
        mockMvc.perform(get("/api/v1/categories/" + categoryId)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/categories")).andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/categories/" + categoryId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Expedition supplies\"}")).andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Expedition supplies\"}")).andExpect(status().isConflict());
        var product = mockMvc.perform(post("/api/v1/products").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Helmet\",\"price\":5.25,\"categoryId\":" + categoryId + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long productId = jsonMapper.readTree(product.getContentAsString()).get("id").asLong();
        var order = mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"productId\":" + productId + ",\"quantity\":2}]}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.totalPrice").value(10.50))
                .andReturn().getResponse();
        long orderId = jsonMapper.readTree(order.getContentAsString()).get("id").asLong();
        mockMvc.perform(get("/api/v1/orders/" + orderId)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/orders")).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/products/" + productId)).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/categories/" + categoryId)).andExpect(status().isConflict());
        mockMvc.perform(put("/api/v1/orders/" + orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"PAID\"}")).andExpect(status().isOk());
        mockMvc.perform(put("/api/v1/orders/" + orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"CANCELLED\"}")).andExpect(status().isConflict());
        mockMvc.perform(delete("/api/v1/orders/" + orderId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/orders/" + orderId)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/products/" + productId)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/categories/" + categoryId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/categories/" + categoryId)).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/categories").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[]}")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/v1/orders").contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"productId\":1,\"quantity\":0}]}")).andExpect(status().isBadRequest());
    }

}
