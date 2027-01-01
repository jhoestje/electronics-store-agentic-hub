package com.store.electronics.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.store.electronics.dto.AuthRequest;
import com.store.electronics.dto.AuthResponse;
import com.store.electronics.dto.RegisterRequest;
import com.store.electronics.model.User;
import com.store.electronics.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("Successful registration creates user and returns message")
    void registerSuccess() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("john");
        req.setEmail("john@example.com");
        req.setPassword("thisisaverysecurepwd"); // 21 chars

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        AuthResponse resp = objectMapper.readValue(json, AuthResponse.class);
        assertThat(resp.getUser()).isNotNull();
        assertThat(resp.getUser().getUsername()).isEqualTo("john");
        assertThat(resp.getMessage()).isEqualTo("Congrats!! You Registered");
        assertThat(resp.getToken()).isEqualTo("dummy-token");

        // Verify user persisted
        User dbUser = userRepository.findByUsername("john").orElse(null);
        assertThat(dbUser).isNotNull();
        assertThat(passwordEncoder.matches("thisisaverysecurepwd", dbUser.getPassword())).isTrue();
    }

    @Test
    @DisplayName("Duplicate email registration is rejected")
    void registerDuplicateEmail() throws Exception {
        // First registration
        RegisterRequest first = new RegisterRequest();
        first.setUsername("alice");
        first.setEmail("alice@example.com");
        first.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isOk());

        // Second registration with same email
        RegisterRequest second = new RegisterRequest();
        second.setUsername("alice2");
        second.setEmail("alice@example.com");
        second.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(second)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("Missing username results in 400")
    void registerMissingUsername() throws Exception {
        RegisterRequest req = new RegisterRequest();
        // req.setUsername(null); // omitted
        req.setEmail("bob@example.com");
        req.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Invalid email results in 400")
    void registerInvalidEmail() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("charlie");
        req.setEmail("invalid-email");
        req.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Password too short results in 400")
    void registerShortPassword() throws Exception {
        RegisterRequest req = new RegisterRequest();
        req.setUsername("dave");
        req.setEmail("dave@example.com");
        req.setPassword("shortpwd"); // less than 15
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Login after registration succeeds")
    void loginAfterRegister() throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setUsername("eve");
        reg.setEmail("eve@example.com");
        reg.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isOk());

        AuthRequest loginReq = new AuthRequest();
        loginReq.setUsername("eve");
        loginReq.setPassword("thisisaverysecurepwd");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk());
    }
}
