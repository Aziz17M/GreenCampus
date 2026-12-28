package com.greencampus.weather;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.greencampus.weather.client.PartnerGateway;
import com.greencampus.weather.client.RegistrationDto;
import com.greencampus.weather.exception.ApiException;
import com.greencampus.weather.model.*;
import com.greencampus.weather.repository.CampaignAdviceRepository;
import com.greencampus.weather.service.AdviceService;
import com.greencampus.weather.service.WeatherService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AdviceServiceTest {
    private final PartnerGateway partners = mock(PartnerGateway.class);
    private final CampaignAdviceRepository repository = mock(CampaignAdviceRepository.class);
    private final AdviceService service = new AdviceService(partners, mock(WeatherService.class), repository);

    private static ApiException error(HttpStatus status) { return new ApiException(status, "erreur"); }

    @Test
    void renvoieLeDernierConseilSiMsCampaignEstEnPanne() {
        when(partners.getCampaign(3L)).thenThrow(error(HttpStatus.SERVICE_UNAVAILABLE));
        when(repository.findById(3L)).thenReturn(Optional.of(new CampaignAdvice(3L, "Test",
                LocalDate.parse("2027-04-10"), 90, AdviceLevel.FAVORABLE, Risk.PLUIE, 30)));
        assertTrue(service.adviseCampaign(3L).fromHistory());
    }

    @Test
    void renvoie503SansConseilEnregistre() {
        when(partners.getCampaign(3L)).thenThrow(error(HttpStatus.SERVICE_UNAVAILABLE));
        when(repository.findById(3L)).thenReturn(Optional.empty());
        var e = assertThrows(ApiException.class, () -> service.adviseCampaign(3L));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, e.getStatus());
    }

    @Test
    void ignoreLesInscriptionsAnnulees() {
        when(partners.getRegistrations(1L)).thenReturn(List.of(
                new RegistrationDto(1L, 3L, "CANCELLED"), new RegistrationDto(2L, 4L, "ACTIVE")));
        when(partners.getCampaign(4L)).thenThrow(error(HttpStatus.NOT_FOUND));
        var items = service.adviseVolunteer(1L);
        assertEquals(1, items.size());
        assertEquals("erreur", items.getFirst().error());
    }
}
