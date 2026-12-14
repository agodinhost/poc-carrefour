package com.gec.demos.appconfig;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class ConfigControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesValuesBoundFromApplicationLocalYml() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeProfiles[0]").value("local"))
                .andExpect(jsonPath("$.greeting").value("Hello from application-local.yml"))
                .andExpect(jsonPath("$.retryCount").value(3))
                .andExpect(jsonPath("$.newUi").value(false))
                .andExpect(jsonPath("$.bannerText").value("Local banner"))
                .andExpect(jsonPath("$.greetingValueSource").value(Matchers.containsString("application-local")));
    }
}
