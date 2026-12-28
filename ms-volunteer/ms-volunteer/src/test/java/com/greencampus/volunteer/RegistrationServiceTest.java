package com.greencampus.volunteer;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.greencampus.volunteer.client.CampaignDto;
import com.greencampus.volunteer.client.CampaignGateway;
import com.greencampus.volunteer.exception.ApiException;
import com.greencampus.volunteer.repository.RegistrationRepository;
import com.greencampus.volunteer.service.RegistrationService;
import com.greencampus.volunteer.service.VolunteerService;
import org.junit.jupiter.api.Test;

class RegistrationServiceTest {
    private final RegistrationRepository repository = mock(RegistrationRepository.class);
    private final CampaignGateway campaigns = mock(CampaignGateway.class);
    private final RegistrationService service =
            new RegistrationService(repository, mock(VolunteerService.class), campaigns);

    @Test
    void refuseUneCampagneFermee() {
        when(campaigns.getCampaign(3L)).thenReturn(new CampaignDto(3L, "FERMEE", 10));
        assertThrows(ApiException.class, () -> service.register(1L, 3L));
        verify(repository, never()).save(any());
    }

    @Test
    void refuseUneCampagneComplete() {
        when(campaigns.getCampaign(3L)).thenReturn(new CampaignDto(3L, "OUVERTE", 1));
        when(repository.countByCampaignIdAndStatus(anyLong(), any())).thenReturn(1L);
        assertThrows(ApiException.class, () -> service.register(1L, 3L));
        verify(repository, never()).save(any());
    }
}
