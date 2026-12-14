package daw2a.gestioneventos.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dto.LoginRequestDTO;
import daw2a.gestioneventos.dto.OrganizadorRequestDTO;
import daw2a.gestioneventos.dto.RegisterRequestDTO;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void flujoCompletoAuthRolesLogoutYCors() throws Exception {
        // 1. Peticion sin token a ruta protegida -> 401
        mockMvc.perform(get("/api/v1/eventos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Registro por defecto -> PARTICIPANTE (sin exponer password)
        RegisterRequestDTO regPart = new RegisterRequestDTO("ana_part", "ana@ejemplo.es", "claveSegura123", null);
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regPart)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("ana_part"))
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"))
                .andExpect(jsonPath("$.password").doesNotExist());

        // 3. Registro duplicado -> 409 Conflict
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regPart)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 4. Registro de ORGANIZADOR
        RegisterRequestDTO regOrg = new RegisterRequestDTO("carlos_org", "carlos@ejemplo.es", "claveOrg123", Rol.ORGANIZADOR);
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regOrg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("ORGANIZADOR"));

        // 5. Login fallido -> 401
        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("ana_part", "incorrecta"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 6. Login de PARTICIPANTE y verificacion de claims JWT (sub, roles, exp, jti)
        String tokenParticipante = loginAndGetToken("ana_part", "claveSegura123");
        Claims claimsPart = jwtService.parseClaims(tokenParticipante);
        assertThat(claimsPart.getSubject()).isEqualTo("ana_part");
        assertThat(claimsPart.getId()).isNotBlank();
        assertThat(claimsPart.getExpiration()).isNotNull();

        // 7. GET /auth/me devuelve perfil del usuario autenticado
        mockMvc.perform(get("/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenParticipante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana_part"))
                .andExpect(jsonPath("$.rol").value("PARTICIPANTE"));

        // 8. PARTICIPANTE puede consultar eventos (200), pero NO crear eventos (403)
        mockMvc.perform(get("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenParticipante))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenParticipante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Evento bloqueado\",\"descripcion\":\"Test\",\"organizadorId\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 9. ORGANIZADOR puede crear organizador y crear/eliminar evento
        String tokenOrganizador = loginAndGetToken("carlos_org", "claveOrg123");

        MvcResult orgResult = mockMvc.perform(post("/api/v1/organizadores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OrganizadorRequestDTO("Asociacion Tech"))))
                .andExpect(status().isCreated())
                .andReturn();
        long orgId = objectMapper.readTree(orgResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult evResult = mockMvc.perform(post("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOrganizador)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Congreso Spring\",\"descripcion\":\"API segura\",\"organizadorId\":" + orgId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Congreso Spring"))
                .andReturn();
        long eventoId = objectMapper.readTree(evResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/v1/eventos/" + eventoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenOrganizador))
                .andExpect(status().isNoContent());

        // 10. Logout revoca jti y el mismo token deja de funcionar (401)
        mockMvc.perform(post("/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenParticipante))
                .andExpect(status().isOk());

        mockMvc.perform(get("/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenParticipante))
                .andExpect(status().isUnauthorized());

        // 11. Preflight CORS desde cliente Angular (http://localhost:4200)
        mockMvc.perform(options("/api/v1/eventos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO(username, password))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
