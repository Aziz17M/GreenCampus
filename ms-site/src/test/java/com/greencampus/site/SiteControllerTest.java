package com.greencampus.site;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.greencampus.site.exception.ApiException;
import com.greencampus.site.exception.GlobalExceptionHandler;
import com.greencampus.site.model.Site;
import com.greencampus.site.model.SiteStatus;
import com.greencampus.site.service.SiteService;
import com.greencampus.site.web.SiteController;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(SiteController.class)
@Import(GlobalExceptionHandler.class)
class SiteControllerTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private SiteService service;

    @Test
    void creerUnSiteRenvoie201() throws Exception {
        Site site = new Site("Campus", 36.8, 10.1, 2000, 1000, "Limoneux");
        when(service.create(any())).thenReturn(site);
        mvc.perform(post("/sites").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Campus","latitude":36.8,"longitude":10.1,
                                 "areaSqm":2000,"capacity":1000,"soilType":"Limoneux"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.capacity").value(1000))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void listerLesSitesDisponiblesExclutLesSitesFermes() throws Exception {
        when(service.findAll(true)).thenReturn(
                List.of(new Site("Ouvert", 36.8, 10.1, 2000, 1000, "Limoneux")));
        mvc.perform(get("/sites?available=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));
    }

    @Test
    void siteIntrouvableRenvoie404() throws Exception {
        when(service.find(999L)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Site introuvable"));
        mvc.perform(get("/sites/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void changerLeStatut() throws Exception {
        Site site = new Site("Parc", 36.8, 10.1, 2000, 1000, "Argileux", SiteStatus.CLOSED);
        when(service.changeStatus(1L, SiteStatus.CLOSED)).thenReturn(site);
        mvc.perform(put("/sites/1/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void donneeInvalideRenvoie400() throws Exception {
        mvc.perform(post("/sites").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"capacity\":0}"))
                .andExpect(status().isBadRequest());
    }
}
