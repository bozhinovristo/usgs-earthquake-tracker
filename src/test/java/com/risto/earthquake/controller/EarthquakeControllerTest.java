package com.risto.earthquake.controller;

import com.risto.earthquake.dto.EarthquakeResponse;
import com.risto.earthquake.exception.EarthquakeFetchException;
import com.risto.earthquake.exception.EarthquakeNotFoundException;
import com.risto.earthquake.service.EarthquakeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EarthquakeController.class)
class EarthquakeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private EarthquakeService service;

    @Test
    void getAll_returnsOkWithList() throws Exception {
        when(service.findAll()).thenReturn(List.of(
                new EarthquakeResponse(1L, "eq1", new BigDecimal("3.5"), "ml",
                        "Tokyo", "M 3.5", Instant.parse("2024-01-01T00:00:00Z"),
                        139.0, 35.0, 10.0)
        ));

        mockMvc.perform(get("/api/v1/earthquakes"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].externalId").value("eq1"))
                .andExpect(jsonPath("$[0].place").value("Tokyo"));
    }

    @Test
    void getAll_withAfterParam_callsFindAfter() throws Exception {
        when(service.findAfter(any())).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/earthquakes").param("after", "2024-01-01T00:00:00Z"))
                .andExpect(status().isOk());

        verify(service).findAfter(Instant.parse("2024-01-01T00:00:00Z"));
        verify(service, never()).findAll();
    }

    @Test
    void getAll_withInvalidAfterParam_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/earthquakes").param("after", "not-a-date"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void refresh_whenFetchFails_returns503() throws Exception {
        when(service.refreshEarthquakes()).thenThrow(new EarthquakeFetchException("USGS unavailable"));

        mockMvc.perform(post("/api/v1/earthquakes/refresh"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"));
    }

    @Test
    void getAll_whenUnexpectedFailure_returns500() throws Exception {
        when(service.findAll()).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(get("/api/v1/earthquakes"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal Server Error"));
    }

    @Test
    void delete_whenNotFound_returns404() throws Exception {
        doThrow(new EarthquakeNotFoundException(99L)).when(service).deleteById(99L);

        mockMvc.perform(delete("/api/v1/earthquakes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void delete_whenSuccessful_returns204() throws Exception {
        doNothing().when(service).deleteById(1L);

        mockMvc.perform(delete("/api/v1/earthquakes/1"))
                .andExpect(status().isNoContent());
    }
}
