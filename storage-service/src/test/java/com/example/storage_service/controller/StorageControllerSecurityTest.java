package com.example.storage_service.controller;

import com.example.storage_service.config.SecurityConfig;
import com.example.storage_service.service.StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StorageController.class)
@Import(SecurityConfig.class)
class StorageControllerSecurityTest {

    private static final String VALID_BODY = """
            {"storageType":"STAGING","bucket":"staging-bucket","path":"/files"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StorageService storageService;

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/storages")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/storages").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/storages").param("id", "1")).andExpect(status().isUnauthorized());
    }

    @Test
    void userCanReadStorages() throws Exception {
        when(storageService.getAllStorages()).thenReturn(List.of());
        mockMvc.perform(get("/storages").with(jwt().authorities(authority("USER"))))
                .andExpect(status().isOk());
    }

    @Test
    void userCannotCreateStorage() throws Exception {
        mockMvc.perform(post("/storages").with(jwt().authorities(authority("USER")))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCannotDeleteStorage() throws Exception {
        mockMvc.perform(delete("/storages").param("id", "1").with(jwt().authorities(authority("USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanReadCreateAndDeleteStorages() throws Exception {
        when(storageService.getAllStorages()).thenReturn(List.of());
        when(storageService.createStorage(any())).thenReturn(3);
        when(storageService.deleteStorages(anyString())).thenReturn(List.of(3));

        mockMvc.perform(get("/storages").with(jwt().authorities(authority("ADMIN"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/storages").with(jwt().authorities(authority("ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/storages").param("id", "3").with(jwt().authorities(authority("ADMIN"))))
                .andExpect(status().isOk());
    }

    private static GrantedAuthority authority(String role) {
        return new SimpleGrantedAuthority("ROLE_" + role);
    }
}
