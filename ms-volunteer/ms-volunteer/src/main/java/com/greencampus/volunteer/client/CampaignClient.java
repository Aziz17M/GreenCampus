package com.greencampus.volunteer.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-campaign", url = "${ms-campaign.url:}")
public interface CampaignClient {
    @GetMapping("/campaigns/{id}")
    CampaignDto getCampaign(@PathVariable("id") Long id);
}
