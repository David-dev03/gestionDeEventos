package daw2a.gestioneventos.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dominio.Rol;
import daw2a.gestioneventos.dto.LoginRequestDTO;
import daw2a.gestioneventos.dto.RegisterRequestDTO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.yaml.snakeyaml.Yaml;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OpenApiContractMockMvcTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @SuppressWarnings("unchecked")
    void contratoOpenApiPublicadoYConformeConRespuestasMockMvc() throws Exception {
        MvcResult yamlRes = mockMvc.perform(get("/api-docs/gestioneventos-v1.yaml"))
                .andExpect(status().isOk())
                .andReturn();

        String yamlContent = yamlRes.getResponse().getContentAsString();
        Map<String, Object> spec = new Yaml().load(yamlContent);

        assertThat(spec.get("openapi")).isEqualTo("3.1.0");
        Map<String, Object> paths = (Map<String, Object>) spec.get("paths");
        assertThat(paths).containsKeys(
                "/auth/register",
                "/auth/login",
                "/auth/me",
                "/auth/logout",
                "/api/v1/eventos",
                "/api/v1/eventos/{id}",
                "/api/v1/eventos/id/{id}"
        );

        Map<String, Object> components = (Map<String, Object>) spec.get("components");
        Map<String, Object> securitySchemes = (Map<String, Object>) components.get("securitySchemes");
        assertThat(securitySchemes).containsKey("bearerAuth");

        Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
        List<String> requiredTokenFields = (List<String>) ((Map<String, Object>) schemas.get("TokenResponse")).get("required");
        List<String> requiredErrorFields = (List<String>) ((Map<String, Object>) schemas.get("ApiError")).get("required");

        // Contrastar flujo correcto (register + login) contra campos exigidos en el contrato OpenAPI
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequestDTO("laura_openapi", "laura@ejemplo.es", "secreto123", Rol.ORGANIZADOR))))
                .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequestDTO("laura_openapi", "secreto123"))))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode tokenJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        for (String field : requiredTokenFields) {
            assertThat(tokenJson.hasNonNull(field))
                    .as("TokenResponse debe incluir el campo requerido por OpenAPI: " + field)
                    .isTrue();
        }

        // Contrastar respuesta de error (400 Bad Request por @Valid) contra esquema ApiError del contrato
        String bearer = "Bearer " + tokenJson.get("token").asText();
        MvcResult errorResult = mockMvc.perform(post("/api/v1/eventos")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andReturn();

        JsonNode errorJson = objectMapper.readTree(errorResult.getResponse().getContentAsString());
        for (String field : requiredErrorFields) {
            assertThat(errorJson.hasNonNull(field))
                    .as("ApiError debe incluir el campo requerido por OpenAPI: " + field)
                    .isTrue();
        }
    }
}
