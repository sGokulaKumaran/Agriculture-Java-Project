package com.app.agriven;

import com.app.agriven.dto.request.LoginRequest;
import com.app.agriven.dto.request.ProductRequest;
import com.app.agriven.dto.request.RegisterRequest;
import com.app.agriven.enums.UserRole;
import com.app.agriven.repository.CategoryRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogAndProductIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void publicCatalogSupportsCategoriesSearchAndCategoryFilter() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(7)));

        // Search seeded tomatoes without login
        mockMvc.perform(get("/api/products").param("search", "tomato"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].name").value(containsStringIgnoringCase("Tomato")));

        // Filter by Vegetables category
        Long vegCategoryId = categoryRepository.findByNameIgnoreCase("Vegetables").orElseThrow().getId();
        mockMvc.perform(get("/api/products").param("categoryId", vegCategoryId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].categoryName", everyItem(equalTo("Vegetables"))));

        // Filter by inStockOnly / availableOnly
        mockMvc.perform(get("/api/products").param("inStockOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].available", everyItem(equalTo(true))));

        // Unknown product returns 404
        mockMvc.perform(get("/api/products/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void farmerCrudAndOwnershipIsolationEnforced() throws Exception {
        Long grainsId = categoryRepository.findByNameIgnoreCase("Grains").orElseThrow().getId();

        // Login as seeded Farmer 1
        String farmer1Token = loginAndGetToken("farmer@vayalhub.com", "Farmer@123");

        // Create product as Farmer 1
        ProductRequest createReq = new ProductRequest();
        createReq.setName("Foxtail Millet");
        createReq.setCategoryId(grainsId);
        createReq.setPrice(new BigDecimal("95.00"));
        createReq.setUnit("kg");
        createReq.setAvailableQuantity(40);
        createReq.setDescription("Unpolished thinai millet");
        createReq.setImageUrl("https://images.unsplash.com/photo-1586201375761-83865001e31c");

        MvcResult createResult = mockMvc.perform(post("/api/farmer/products")
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Foxtail Millet"))
                .andExpect(jsonPath("$.data.available").value(true))
                .andReturn();

        Long createdId = objectMapper.readTree(createResult.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Farmer 1 lists own products
        mockMvc.perform(get("/api/farmer/products")
                        .header("Authorization", "Bearer " + farmer1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(createdId.intValue())));

        // Update own product
        createReq.setPrice(new BigDecimal("105.00"));
        createReq.setAvailableQuantity(25);
        mockMvc.perform(put("/api/farmer/products/" + createdId)
                        .header("Authorization", "Bearer " + farmer1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(105.0));

        // Register Farmer 2 and attempt to edit/delete Farmer 1's product -> 403
        String farmer2Token = registerAndGetToken("Farmer Two", "farmer2.iso@example.com", UserRole.FARMER);

        mockMvc.perform(put("/api/farmer/products/" + createdId)
                        .header("Authorization", "Bearer " + farmer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/farmer/products/" + createdId)
                        .header("Authorization", "Bearer " + farmer2Token))
                .andExpect(status().isForbidden());

        // Customer blocked from creating product -> 403
        String customerToken = loginAndGetToken("customer@vayalhub.com", "Customer@123");
        mockMvc.perform(post("/api/farmer/products")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isForbidden());

        // Farmer 1 deletes own product -> 200, then GET returns 404
        mockMvc.perform(delete("/api/farmer/products/" + createdId)
                        .header("Authorization", "Bearer " + farmer1Token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/products/" + createdId))
                .andExpect(status().isNotFound());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }

    private String registerAndGetToken(String name, String email, UserRole role) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName(name);
        req.setEmail(email);
        req.setPassword("Pass1234");
        req.setRole(role);
        req.setFarmName("Other Farm");
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("token").asText();
    }
}
