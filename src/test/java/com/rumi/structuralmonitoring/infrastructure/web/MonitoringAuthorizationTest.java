package com.rumi.structuralmonitoring.infrastructure.web;

import com.rumi.structuralmonitoring.application.StructuralMonitoringApplicationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * T11: the readings of a building only for its administrator (X-Building-Id). Each test was written against the code
 * before the fix and failed there: any administrator, or anyone without headers, read any building.
 */
@WebMvcTest(ReadingsController.class)
class MonitoringAuthorizationTest {

    private static final UUID OWN = UUID.fromString(OpenApiExamples.BUILDING_ID);
    private static final UUID OTHER = UUID.fromString("9f8e7d6c-5b4a-4392-8170-6f5e4d3c2b1a");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StructuralMonitoringApplicationService applicationService;

    @Test
    void withoutIdentityTheReadingsAnswerUnauthorized() throws Exception {
        for (MockHttpServletRequestBuilder request : readingsOf(OWN)) {
            mockMvc.perform(request).andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(applicationService);
    }

    @Test
    void anAdministratorCannotReadTheReadingsOfAnotherBuilding() throws Exception {
        for (MockHttpServletRequestBuilder request : readingsOf(OTHER)) {
            mockMvc.perform(as("ADMINISTRATOR", request)).andExpect(status().isForbidden());
        }
        verifyNoInteractions(applicationService);
    }

    @Test
    void aResidentOrAnotherRoleDoesNotReadReadings() throws Exception {
        for (String role : new String[] {"RESIDENT", "PLATFORM_ADMIN"}) {
            for (MockHttpServletRequestBuilder request : readingsOf(OWN)) {
                mockMvc.perform(as(role, request)).andExpect(status().isForbidden());
            }
        }
        verifyNoInteractions(applicationService);
    }

    private static MockHttpServletRequestBuilder[] readingsOf(UUID buildingId) {
        String building = buildingId.toString();
        return new MockHttpServletRequestBuilder[] {
                get("/api/v1/readings/latest").param("buildingId", building),
                get("/api/v1/readings").param("buildingId", building).param("zone", OpenApiExamples.ZONE),
                get("/api/v1/readings/history").param("buildingId", building)
                        .param("from", "2026-11-29T00:00:00Z").param("to", "2026-11-29T01:00:00Z")
        };
    }

    private static MockHttpServletRequestBuilder as(String role, MockHttpServletRequestBuilder request) {
        return request.header("X-User-Id", "c1d2e3f4-a5b6-4c7d-8e9f-0a1b2c3d4e5f").header("X-Role", role)
                .header("X-Building-Id", OWN.toString());
    }
}
