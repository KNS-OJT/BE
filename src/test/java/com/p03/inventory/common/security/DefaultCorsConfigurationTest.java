package com.p03.inventory.common.security;

import com.p03.inventory.auth.AuthController;
import com.p03.inventory.auth.AuthService;
import com.p03.inventory.common.audit.SecurityEventLogger;
import com.p03.inventory.common.error.DbErrorTranslator;
import com.p03.inventory.common.security.jwt.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, DbErrorTranslator.class})
class DefaultCorsConfigurationTest {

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
    void defaultOrigins_allowDeployedVercelFrontendAndLocalDev() throws Exception {
        for (String origin : new String[]{"https://p03-inventory-fe.vercel.app", "http://localhost:5173"}) {
            mvc.perform(options("/api/auth/login")
                            .header("Origin", origin)
                            .header("Access-Control-Request-Method", "POST")
                            .header("Access-Control-Request-Headers", "content-type,authorization"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", origin));
        }
    }

    @Test
    void defaultOrigins_rejectUnknownOrigin() throws Exception {
        mvc.perform(options("/api/auth/login")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
