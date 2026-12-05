package com.agendafacil.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.agendafacil.repository.ServiceOfferingRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.CannotCreateTransactionException;

class ErrorHandlingApiTest extends ApiIntegrationTest {

    @MockitoSpyBean
    ServiceOfferingRepository services;

    @Test
    void dataAccessFailureBecomes503WithoutDetails() throws Exception {
        doThrow(new DataAccessResourceFailureException("segredo interno")).when(services).findAll(any(Sort.class));

        fetch("/services").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(content().string(not(containsString("segredo"))));
    }

    @Test
    void unavailableDatabaseOnTransactionBecomes503() throws Exception {
        doThrow(new CannotCreateTransactionException("segredo interno")).when(services).findAll(any(Sort.class));

        fetch("/services").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));
    }

    @Test
    void unexpectedFailureBecomes500WithoutDetails() throws Exception {
        doThrow(new IllegalStateException("segredo interno")).when(services).findAll(any(Sort.class));

        fetch("/services").andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(content().string(not(containsString("segredo"))));
    }

    @Test
    void frameworkErrorsKeepTheirStatus() throws Exception {
        fetch("/nao-existe").andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(delete("/services")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
        mvc.perform(post("/appointments").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        assertThat(appointmentCount()).isZero();
    }

    @Test
    void publishesOpenApiDocument() throws Exception {
        fetch("/v3/api-docs").andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("AgendaFácil API"))
                .andExpect(jsonPath("$.paths['/appointments/availability']").exists());
    }
}
