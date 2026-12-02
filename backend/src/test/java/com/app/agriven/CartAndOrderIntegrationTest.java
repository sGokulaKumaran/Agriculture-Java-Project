package com.app.agriven;

import com.app.agriven.dto.request.*;
import com.app.agriven.entity.Product;
import com.app.agriven.enums.OrderStatus;
import com.app.agriven.enums.PaymentMethod;
import com.app.agriven.enums.UserRole;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.ProductRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CartAndOrderIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void multiFarmerCheckoutSplitsOrdersReducesStockAndSupportsLifecycle() throws Exception {
        Long vegId = categoryRepository.findByNameIgnoreCase("Vegetables").orElseThrow().getId();

        String farmer1Token = loginAndGetToken("farmer@vayalhub.com", "Farmer@123");
        String farmer2Token = registerAndGetToken("Priya Farms", "priya.order@example.com", UserRole.FARMER);
        String customerToken = registerAndGetToken("Arjun Buyer", "arjun.order@example.com", UserRole.CUSTOMER);

        Long p1Id = createProduct(farmer1Token, vegId, "Spinach Bundle", new BigDecimal("30.00"), 10);
        Long p2Id = createProduct(farmer2Token, vegId, "Sweet Corn", new BigDecimal("50.00"), 8);

        // Exceeding stock in cart fails with 400
        CartItemRequest overStock = new CartItemRequest();
        overStock.setProductId(p1Id);
        overStock.setQuantity(99);
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overStock)))
                .andExpect(status().isBadRequest());

        // Add items from two different farmers
        addToCart(customerToken, p1Id, 3);
        addToCart(customerToken, p2Id, 2);

        // Verify cart total = 3*30 + 2*50 = 190
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(5))
                .andExpect(jsonPath("$.data.totalAmount").value(190.0));

        // Checkout with ONLINE_SIMULATED splits into 2 orders
        OrderRequest checkoutReq = new OrderRequest();
        checkoutReq.setPaymentMethod(PaymentMethod.ONLINE_SIMULATED);
        checkoutReq.setShippingAddress("24 Gandhi Street, Madurai");
        checkoutReq.setContactPhone("9876543211");

        MvcResult checkoutResult = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].paymentStatus").value("PAID"))
                .andReturn();

        JsonNode ordersNode = objectMapper.readTree(checkoutResult.getResponse().getContentAsString()).path("data");
        assertThat(ordersNode.get(0).path("checkoutBatchId").asText())
                .isEqualTo(ordersNode.get(1).path("checkoutBatchId").asText());

        Long order1Id = ordersNode.get(0).path("id").asLong();
        Long order2Id = ordersNode.get(1).path("id").asLong();

        // Cart cleared and stock reduced
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(0));

        assertThat(productRepository.findById(p1Id).orElseThrow().getAvailableQuantity()).isEqualTo(7);
        assertThat(productRepository.findById(p2Id).orElseThrow().getAvailableQuantity()).isEqualTo(6);

        // Farmer 2 cannot update Farmer 1's order -> 403
        UpdateOrderStatusRequest confirmReq = new UpdateOrderStatusRequest();
        confirmReq.setStatus(OrderStatus.CONFIRMED);
        mockMvc.perform(patch("/api/farmer/orders/" + order1Id + "/status")
                        .header("Authorization", "Bearer " + farmer2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(confirmReq)))
                .andExpect(status().isForbidden());

        // Farmer 1 advances Order 1: PLACED -> CONFIRMED -> SHIPPED -> DELIVERED
        updateStatus(farmer1Token, order1Id, OrderStatus.CONFIRMED, 200);
        updateStatus(farmer1Token, order1Id, OrderStatus.SHIPPED, 200);
        updateStatus(farmer1Token, order1Id, OrderStatus.DELIVERED, 200);

        // Invalid backward transition returns 400
        updateStatus(farmer1Token, order1Id, OrderStatus.CONFIRMED, 400);

        // Customer cannot cancel an already DELIVERED order -> 400
        mockMvc.perform(patch("/api/orders/" + order1Id + "/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isBadRequest());

        // Customer and Farmer order listing & single order lookup
        mockMvc.perform(get("/api/orders/my")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));

        mockMvc.perform(get("/api/orders/" + order1Id)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));

        mockMvc.perform(get("/api/farmer/orders")
                        .header("Authorization", "Bearer " + farmer1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(order1Id));

        // Customer cancels Order 2 (PLACED) -> stock restored to 8
        mockMvc.perform(patch("/api/orders/" + order2Id + "/cancel")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        assertThat(productRepository.findById(p2Id).orElseThrow().getAvailableQuantity()).isEqualTo(8);
    }

    @Test
    void cartUpdateRemoveClearAndFarmerCancelFromConfirmedWork() throws Exception {
        Long vegId = categoryRepository.findByNameIgnoreCase("Vegetables").orElseThrow().getId();
        String farmerToken = loginAndGetToken("farmer@vayalhub.com", "Farmer@123");
        String customerToken = registerAndGetToken("Kavya Buyer", "kavya.cart@example.com", UserRole.CUSTOMER);

        Long p1Id = createProduct(farmerToken, vegId, "Carrot", new BigDecimal("45.00"), 10);
        Long p2Id = createProduct(farmerToken, vegId, "Beans", new BigDecimal("60.00"), 10);

        addToCart(customerToken, p1Id, 2);
        addToCart(customerToken, p2Id, 3);

        MvcResult cartRes = mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode items = objectMapper.readTree(cartRes.getResponse().getContentAsString()).path("data").path("items");
        Long item1Id = items.get(0).path("itemId").asLong();
        Long item2Id = items.get(1).path("itemId").asLong();

        // Update item 1 quantity to 4
        UpdateCartItemRequest updateReq = new UpdateCartItemRequest();
        updateReq.setQuantity(4);
        mockMvc.perform(put("/api/cart/items/" + item1Id)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(7));

        // Remove item 2
        mockMvc.perform(delete("/api/cart/items/" + item2Id)
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(4));

        // Even if stock drops below cart quantity (4 in cart, stock drops to 2), decrementing (3) succeeds while incrementing (5) fails
        Product p1Snapshot = productRepository.findById(p1Id).orElseThrow();
        p1Snapshot.setAvailableQuantity(2);
        productRepository.save(p1Snapshot);

        updateReq.setQuantity(3);
        mockMvc.perform(put("/api/cart/items/" + item1Id)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(3));

        updateReq.setQuantity(5);
        mockMvc.perform(put("/api/cart/items/" + item1Id)
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isBadRequest());

        p1Snapshot.setAvailableQuantity(10);
        productRepository.save(p1Snapshot);

        // Clear cart and re-add p1 to test farmer-initiated cancel from CONFIRMED
        mockMvc.perform(delete("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk());

        addToCart(customerToken, p1Id, 4);
        OrderRequest checkoutReq = new OrderRequest();
        checkoutReq.setPaymentMethod(PaymentMethod.COD);
        checkoutReq.setShippingAddress("10 Main Street");
        checkoutReq.setContactPhone("9000011111");

        MvcResult orderRes = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).path("data").get(0).path("id").asLong();

        updateStatus(farmerToken, orderId, OrderStatus.CONFIRMED, 200);
        updateStatus(farmerToken, orderId, OrderStatus.CANCELLED, 200);
        assertThat(productRepository.findById(p1Id).orElseThrow().getAvailableQuantity()).isEqualTo(10);
    }

    @Test
    void insufficientStockAtCheckoutRollsBackAtomically() throws Exception {
        Long vegId = categoryRepository.findByNameIgnoreCase("Vegetables").orElseThrow().getId();
        String farmerToken = loginAndGetToken("farmer@vayalhub.com", "Farmer@123");
        String customerToken = registerAndGetToken("Rollback Buyer", "rollback.order@example.com", UserRole.CUSTOMER);

        Long p1Id = createProduct(farmerToken, vegId, "Fresh Okra", new BigDecimal("40.00"), 10);
        Long p2Id = createProduct(farmerToken, vegId, "Drumstick", new BigDecimal("60.00"), 5);

        addToCart(customerToken, p1Id, 3);
        addToCart(customerToken, p2Id, 4);

        // Simulate concurrent stock drop on p2 before checkout
        Product p2 = productRepository.findById(p2Id).orElseThrow();
        p2.setAvailableQuantity(2);
        productRepository.save(p2);

        OrderRequest checkoutReq = new OrderRequest();
        checkoutReq.setPaymentMethod(PaymentMethod.COD);
        checkoutReq.setShippingAddress("88 Lake View, Trichy");
        checkoutReq.setContactPhone("9888877777");

        mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isBadRequest());

        // p1 stock untouched and cart not cleared
        assertThat(productRepository.findById(p1Id).orElseThrow().getAvailableQuantity()).isEqualTo(10);
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalItems").value(7));
    }

    private Long createProduct(String farmerToken, Long categoryId, String name, BigDecimal price, int qty) throws Exception {
        ProductRequest req = new ProductRequest();
        req.setName(name);
        req.setCategoryId(categoryId);
        req.setPrice(price);
        req.setUnit("kg");
        req.setAvailableQuantity(qty);
        MvcResult result = mockMvc.perform(post("/api/farmer/products")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("id").asLong();
    }

    private void addToCart(String customerToken, Long productId, int qty) throws Exception {
        CartItemRequest req = new CartItemRequest();
        req.setProductId(productId);
        req.setQuantity(qty);
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + customerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    private void updateStatus(String farmerToken, Long orderId, OrderStatus status, int expectedStatus) throws Exception {
        UpdateOrderStatusRequest req = new UpdateOrderStatusRequest();
        req.setStatus(status);
        mockMvc.perform(patch("/api/farmer/orders/" + orderId + "/status")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().is(expectedStatus));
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
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }

    private String registerAndGetToken(String name, String email, UserRole role) throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setName(name);
        req.setEmail(email);
        req.setPassword("Pass1234");
        req.setRole(role);
        req.setFarmName(role == UserRole.FARMER ? name : null);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("token").asText();
    }
}
