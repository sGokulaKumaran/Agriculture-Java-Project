package com.app.agriven;

import com.app.agriven.dto.request.*;
import com.app.agriven.enums.OrderStatus;
import com.app.agriven.enums.PaymentMethod;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.UserRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void nonAdminsBlockedAndAdminCanManageCategoriesUsersProductsAndStats() throws Exception {
        String farmerToken = loginAndGetToken("farmer@vayalhub.com", "Farmer@123");
        String customerToken = loginAndGetToken("customer@vayalhub.com", "Customer@123");
        String adminToken = loginAndGetToken("admin@vayalhub.com", "Admin@123");

        // Non-admin blocked -> 403
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Category CRUD
        CategoryRequest catReq = new CategoryRequest();
        catReq.setName("Dairy & Ghee");
        catReq.setDescription("Fresh A2 milk and farm ghee");

        MvcResult catRes = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(catReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.name").value("Dairy & Ghee"))
                .andReturn();
        Long newCatId = objectMapper.readTree(catRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        catReq.setName("Organic Dairy");
        mockMvc.perform(put("/api/admin/categories/" + newCatId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(catReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Organic Dairy"));

        // Cannot delete category with products ("Vegetables") -> 400
        Long vegCatId = categoryRepository.findByNameIgnoreCase("Vegetables").orElseThrow().getId();
        mockMvc.perform(delete("/api/admin/categories/" + vegCatId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Empty category can be deleted -> 200
        mockMvc.perform(delete("/api/admin/categories/" + newCatId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Admin lists users and toggles a non-admin customer account
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(3)));

        Long customerId = userRepository.findByEmailIgnoreCase("customer@vayalhub.com").orElseThrow().getId();
        UpdateUserStatusRequest deactivateReq = new UpdateUserStatusRequest();
        deactivateReq.setActive(false);
        mockMvc.perform(patch("/api/admin/users/" + customerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deactivateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        UpdateUserStatusRequest activateReq = new UpdateUserStatusRequest();
        activateReq.setActive(true);
        mockMvc.perform(patch("/api/admin/users/" + customerId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(activateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(true));

        // Admin cannot deactivate another admin -> 400
        Long adminId = userRepository.findByEmailIgnoreCase("admin@vayalhub.com").orElseThrow().getId();
        mockMvc.perform(patch("/api/admin/users/" + adminId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(deactivateReq)))
                .andExpect(status().isBadRequest());

        // Admin can toggle product availability
        MvcResult productsRes = mockMvc.perform(get("/api/admin/products")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(1)))
                .andReturn();
        Long firstProductId = objectMapper.readTree(productsRes.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        UpdateProductAvailabilityRequest availReq = new UpdateProductAvailabilityRequest();
        availReq.setAvailable(false);
        mockMvc.perform(patch("/api/admin/products/" + firstProductId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(availReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(false));

        availReq.setAvailable(true);
        mockMvc.perform(patch("/api/admin/products/" + firstProductId + "/availability")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(availReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(true));

        // Place two orders: confirm & deliver first, cancel second -> totalSales excludes cancelled order
        MvcResult preStatsRes = mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        BigDecimal salesBefore = new BigDecimal(objectMapper.readTree(preStatsRes.getResponse().getContentAsString())
                .path("data").path("totalSales").asText());

        CartItemRequest cartReq = new CartItemRequest();
        cartReq.setProductId(firstProductId);
        cartReq.setQuantity(1);
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cartReq)))
                .andExpect(status().isOk());

        OrderRequest orderReq = new OrderRequest();
        orderReq.setPaymentMethod(PaymentMethod.ONLINE_SIMULATED);
        orderReq.setShippingAddress("Admin Verify Street");
        orderReq.setContactPhone("9999988888");
        MvcResult orderRes = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode order1Node = objectMapper.readTree(orderRes.getResponse().getContentAsString()).path("data").get(0);
        Long orderId = order1Node.path("id").asLong();
        BigDecimal order1Total = new BigDecimal(order1Node.path("totalAmount").asText());

        // Second order to be cancelled
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cartReq)))
                .andExpect(status().isOk());
        MvcResult cancelledOrderRes = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(orderReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long cancelledOrderId = objectMapper.readTree(cancelledOrderRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        // Deleting an ordered product is cleanly rejected with 400 (not 500)
        mockMvc.perform(delete("/api/admin/products/" + firstProductId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Creating and deleting an unreferenced product succeeds with 200
        ProductRequest tempProd = new ProductRequest();
        tempProd.setName("Temp Delete Crop");
        tempProd.setCategoryId(vegCatId);
        tempProd.setPrice(new BigDecimal("25.00"));
        tempProd.setUnit("kg");
        tempProd.setAvailableQuantity(10);
        MvcResult tempProdRes = mockMvc.perform(post("/api/farmer/products")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tempProd)))
                .andExpect(status().isCreated())
                .andReturn();
        Long tempProdId = objectMapper.readTree(tempProdRes.getResponse().getContentAsString()).path("data").path("id").asLong();

        mockMvc.perform(delete("/api/admin/products/" + tempProdId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Admin lists orders and updates status (rejects invalid backward transition)
        mockMvc.perform(get("/api/admin/orders")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(2)));

        UpdateOrderStatusRequest statusReq = new UpdateOrderStatusRequest();
        statusReq.setStatus(OrderStatus.CONFIRMED);
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        statusReq.setStatus(OrderStatus.PLACED);
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isBadRequest());

        statusReq.setStatus(OrderStatus.CANCELLED);
        mockMvc.perform(patch("/api/admin/orders/" + cancelledOrderId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        // Admin stats reflect totals and exclude cancelled order revenue
        MvcResult postStatsRes = mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalUsers").value(greaterThanOrEqualTo(3)))
                .andExpect(jsonPath("$.data.totalFarmers").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalCustomers").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.totalProducts").value(greaterThanOrEqualTo(8)))
                .andExpect(jsonPath("$.data.totalOrders").value(greaterThanOrEqualTo(2)))
                .andReturn();
        BigDecimal salesAfter = new BigDecimal(objectMapper.readTree(postStatsRes.getResponse().getContentAsString())
                .path("data").path("totalSales").asText());
        assertThat(salesAfter).isEqualByComparingTo(salesBefore.add(order1Total));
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
}
