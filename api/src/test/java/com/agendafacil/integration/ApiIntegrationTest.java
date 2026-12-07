package com.agendafacil.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Base dos testes HTTP: contexto real, H2 e relógio parado em 10/12/2026 10:00. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(ApiIntegrationTest.FixedClock.class)
public abstract class ApiIntegrationTest {

    protected static final String TODAY = "2026-12-10";
    protected static final String TOMORROW = "2026-12-11";

    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock testClock() {
            return Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    protected void cleanAppointments() {
        jdbc.update("DELETE FROM appointments");
    }

    protected ResultActions book(long serviceId, String startTime) throws Exception {
        return postAppointment("""
                {"customerName":"Maria Silva","customerContact":"maria@email.com","serviceId":%d,"startTime":"%s"}
                """.formatted(serviceId, startTime));
    }

    protected ResultActions postAppointment(String body) throws Exception {
        return mvc.perform(post("/appointments").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected long bookedId(long serviceId, String startTime) throws Exception {
        String json = book(serviceId, startTime).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.<Number>read(json, "$.id").longValue();
    }

    protected ResultActions cancel(long id) throws Exception {
        return mvc.perform(patch("/appointments/{id}/cancel", id));
    }

    protected ResultActions fetch(String url) throws Exception {
        return mvc.perform(get(url));
    }

    protected int appointmentCount() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM appointments", Integer.class);
    }
}
