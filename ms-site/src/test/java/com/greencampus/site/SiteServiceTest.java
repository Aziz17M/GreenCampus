package com.greencampus.site;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.greencampus.site.dto.SiteRequest;
import com.greencampus.site.exception.ApiException;
import com.greencampus.site.model.Site;
import com.greencampus.site.model.SiteStatus;
import com.greencampus.site.repository.SiteRepository;
import com.greencampus.site.service.SiteService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SiteServiceTest {
    private final SiteRepository repository = mock(SiteRepository.class);
    private final SiteService service = new SiteService(repository);

    @Test
    void creeUnSiteDisponible() {
        when(repository.save(any(Site.class))).thenAnswer(inv -> inv.getArgument(0));
        Site site = service.create(new SiteRequest("Campus", 36.8, 10.1, 2000.0, 500, "Limoneux"));
        assertEquals("Campus", site.getName());
        assertEquals(500, site.getCapacity());
        assertEquals(SiteStatus.AVAILABLE, site.getStatus());
    }

    @Test
    void siteIntrouvableRenvoie404() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        ApiException ex = assertThrows(ApiException.class, () -> service.find(99L));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void listeLesSitesDisponiblesUniquement() {
        Site ouvert = new Site("Ouvert", 36.8, 10.1, 1000, 200, "Argileux", SiteStatus.AVAILABLE);
        when(repository.findByStatus(SiteStatus.AVAILABLE)).thenReturn(List.of(ouvert));
        assertEquals(List.of(ouvert), service.findAll(true));
        verify(repository).findByStatus(SiteStatus.AVAILABLE);
    }

    @Test
    void fermeUnSite() {
        Site site = new Site("Parc", 36.8, 10.1, 1000, 200, "Argileux", SiteStatus.AVAILABLE);
        when(repository.findById(1L)).thenReturn(Optional.of(site));
        when(repository.save(site)).thenReturn(site);
        assertEquals(SiteStatus.CLOSED, service.changeStatus(1L, SiteStatus.CLOSED).getStatus());
    }
}
