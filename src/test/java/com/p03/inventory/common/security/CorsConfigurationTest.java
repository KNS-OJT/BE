package com.p03.inventory.common.security;

import com.p03.inventory.auth.AuthController;
import com.p03.inventory.auth.AuthService;
import com.p03.inventory.auth.dto.LoginRequest;
import com.p03.inventory.auth.dto.LoginResponse;
import com.p03.inventory.common.audit.SecurityEventLogger;
import com.p03.inventory.common.error.DbErrorTranslator;
import com.p03.inventory.common.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, DbErrorTranslator.class})
@TestPropertySource(properties = "app.cors.allowed-origins=https://p03-inventory-fe.vercel.app/")
class CorsConfigurationTest {

    private static final String ALLOWED_ORIGIN = "https://p03-inventory-fe.vercel.app";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuthService authService;
    @MockitoBean
    private SecurityEventLogger securityEventLogger;
    @MockitoBean
    private JwtService jwtService;
    @MockitoBean
    private PrincipalLoader principalLoader;
    @MockitoBean
    private RestAuthenticationEntryPoint entryPoint;
    @MockitoBean
    private RestAccessDeniedHandler accessDeniedHandler;

    @Test
    void preflight_fromAllowedOrigin_isAccepted() throws Exception {
        mvc.perform(options("/api/auth/login")
                        .header("Origin", ALLOWED_ORIGIN)
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,authorization,x-request-id"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN))
                .andExpect(header().string("Access-Control-Allow-Methods", "GET,POST,PUT,PATCH,DELETE,OPTIONS"))
                .andExpect(header().string("Access-Control-Allow-Headers", "content-type, authorization, x-request-id"))
                .andExpect(header().string("Access-Control-Max-Age", "3600"))
                .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
    }

    @Test
    void loginPost_fromAllowedOrigin_returnsCorsHeaders() throws Exception {
        when(authService.login(any(LoginRequest.class)))
                .thenReturn(new LoginResponse("token", "Bearer", 1800, Role.REQUESTER, 1L, "requester01", "Requester 01"));

        mvc.perform(post("/api/auth/login")
                        .header("Origin", ALLOWED_ORIGIN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"requester01\",\"password\":\"Demo@12345\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", ALLOWED_ORIGIN))
                .andExpect(header().string("Access-Control-Expose-Headers", "X-Request-Id, Retry-After"));
    }

    @Test
    void preflight_fromUnlistedOrigin_isRejected() throws Exception {
        mvc.perform(options("/api/auth/login")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,authorization"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
