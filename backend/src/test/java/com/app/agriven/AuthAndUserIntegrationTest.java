package com.app.agriven;

import com.app.agriven.dto.request.LoginRequest;
import com.app.agriven.dto.request.RegisterRequest;
import com.app.agriven.dto.request.UpdateProfileRequest;
import com.app.agriven.entity.User;
import com.app.agriven.enums.UserRole;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.UserRepository;
import com.app.agriven.security.JwtUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthAndUserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void startupSeedsAdminAndSevenDefaultCategories() {
        assertThat(userRepository.existsByEmailIgnoreCase("admin@vayalhub.com")).isTrue();
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(7);
    }

    @Test
    void registerCustomerHashesPasswordAndPreventsDuplicateOrAdminSignup() throws Exception {
        RegisterRequest customerReq = new RegisterRequest();
        customerReq.setName("Ananya Rao");
        customerReq.setEmail("ananya@example.com");
        customerReq.setPassword("Secret123");
        customerReq.setRole(UserRole.CUSTOMER);
        customerReq.setPhone("9876543210");
        customerReq.setAddress("12 Market Road, Coimbatore");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.user.email").value("ananya@example.com"))
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"));

        User saved = userRepository.findByEmailIgnoreCase("ananya@example.com").orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("Secret123");
        assertThat(passwordEncoder.matches("Secret123", saved.getPassword())).isTrue();

        // Duplicate email rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        // Public ADMIN registration rejected
        RegisterRequest adminReq = new RegisterRequest();
        adminReq.setName("Rogue Admin");
        adminReq.setEmail("rogue@example.com");
        adminReq.setPassword("Secret123");
        adminReq.setRole(UserRole.ADMIN);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void loginAndProfileReadUpdateFlowWithJwt() throws Exception {
        // Unauthenticated request returns 401
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        // Register farmer
        RegisterRequest farmerReq = new RegisterRequest();
        farmerReq.setName("Karthik Farms");
        farmerReq.setEmail("karthik.farm@example.com");
        farmerReq.setPassword("FarmPass123");
        farmerReq.setRole(UserRole.FARMER);
        farmerReq.setFarmName("Green Valley Organics");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(farmerReq)))
                .andExpect(status().isCreated());

        // Invalid password returns 401
        LoginRequest badLogin = new LoginRequest();
        badLogin.setEmail("karthik.farm@example.com");
        badLogin.setPassword("WrongPass");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isUnauthorized());

        // Valid login returns JWT
        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail("karthik.farm@example.com");
        loginReq.setPassword("FarmPass123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String token = loginJson.path("data").path("token").asText();

        // Read profile
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("karthik.farm@example.com"))
                .andExpect(jsonPath("$.data.farmName").value("Green Valley Organics"));

        // Update profile
        UpdateProfileRequest updateReq = new UpdateProfileRequest();
        updateReq.setName("Karthik Sundaram");
        updateReq.setPhone("9123456780");
        updateReq.setAddress("Pollachi Main Road");
        updateReq.setFarmName("Vayal Green Organics");

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Karthik Sundaram"))
                .andExpect(jsonPath("$.data.phone").value("9123456780"))
                .andExpect(jsonPath("$.data.farmName").value("Vayal Green Organics"));
    }

    @Test
    void roleRestrictionsAndDeactivatedOrDeletedUserReturnProperStatusCodes() throws Exception {
        RegisterRequest customerReq = new RegisterRequest();
        customerReq.setName("Meera Customer");
        customerReq.setEmail("meera.role@example.com");
        customerReq.setPassword("Pass1234");
        customerReq.setRole(UserRole.CUSTOMER);

        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(customerReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String customerToken = objectMapper.readTree(regResult.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // Customer blocked from Farmer & Admin endpoints with 403
        mockMvc.perform(get("/api/farmer/products")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        // Deactivated user receives 401 with deactivated message
        User customer = userRepository.findByEmailIgnoreCase("meera.role@example.com").orElseThrow();
        customer.setActive(false);
        userRepository.save(customer);

        LoginRequest loginReq = new LoginRequest();
        loginReq.setEmail("meera.role@example.com");
        loginReq.setPassword("Pass1234");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("This account has been deactivated by an administrator"));

        // Stale/deleted-user JWT returns 401 instead of 500
        String ghostToken = jwtUtil.generateToken("deleted.user@example.com", "CUSTOMER");
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + ghostToken))
                .andExpect(status().isUnauthorized());
    }
}
