package com.greencampus.reward.service;

import com.greencampus.reward.config.RewardProperties;
import com.greencampus.reward.domain.Badge;
import com.greencampus.reward.domain.PointsHistory;
import com.greencampus.reward.domain.ProcessedEvent;
import com.greencampus.reward.domain.RewardAccount;
import com.greencampus.reward.messaging.TreePlantedEvent;
import com.greencampus.reward.repository.BadgeRepository;
import com.greencampus.reward.repository.PointsHistoryRepository;
import com.greencampus.reward.repository.ProcessedEventRepository;
import com.greencampus.reward.repository.RewardAccountRepository;
import com.greencampus.reward.web.dto.LeaderboardEntry;
import com.greencampus.reward.web.dto.RewardResponse;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests unitaires du coeur metier (sans Spring, sans Kafka, sans base reelle).
 */
class RewardServiceTest {

    private RewardAccountRepository accountRepository;
    private BadgeRepository badgeRepository;
    private PointsHistoryRepository pointsHistoryRepository;
    private ProcessedEventRepository processedEventRepository;
    private RewardProperties properties;
    private RewardService service;

    private final Map<Long, RewardAccount> accounts = new HashMap<>();
    private final Map<Long, List<Badge>> badges = new HashMap<>();
    private final Set<String> processedEvents = new HashSet<>();
    private final List<PointsHistory> history = new ArrayList<>();

    @BeforeEach
    void setUp() {
        accountRepository = mock(RewardAccountRepository.class);
        badgeRepository = mock(BadgeRepository.class);
        pointsHistoryRepository = mock(PointsHistoryRepository.class);
        processedEventRepository = mock(ProcessedEventRepository.class);

        properties = new RewardProperties();
        properties.setPointsPerTree(10);
        properties.setBadges(List.of(badgeRule("FOREST_STARTER", "Forest Starter", 20),
                badgeRule("GREEN_GUARDIAN", "Green Guardian", 100)));

        when(accountRepository.findByVolunteerIdForUpdate(anyLong()))
                .thenAnswer(inv -> Optional.ofNullable(accounts.get(inv.getArgument(0, Long.class))));
        when(accountRepository.findByVolunteerId(anyLong()))
                .thenAnswer(inv -> Optional.ofNullable(accounts.get(inv.getArgument(0, Long.class))));
        when(accountRepository.save(any(RewardAccount.class))).thenAnswer(inv -> {
            RewardAccount account = inv.getArgument(0);
            accounts.put(account.getVolunteerId(), account);
            return account;
        });
        when(accountRepository.findAllByOrderByTotalPointsDescTotalTreesDescVolunteerIdAsc(any(Pageable.class)))
                .thenAnswer(inv -> {
                    Pageable pageable = inv.getArgument(0);
                    return accounts.values().stream()
                            .sorted(Comparator.comparingLong(RewardAccount::getTotalPoints).reversed()
                                    .thenComparing(Comparator.comparingLong(RewardAccount::getTotalTrees).reversed())
                                    .thenComparing(RewardAccount::getVolunteerId))
                            .limit(pageable.getPageSize())
                            .toList();
                });

        when(badgeRepository.findByVolunteerIdOrderByAwardedAtAscCodeAsc(anyLong()))
                .thenAnswer(inv -> List.copyOf(badges.getOrDefault(inv.getArgument(0, Long.class), List.of())));
        when(badgeRepository.save(any(Badge.class))).thenAnswer(inv -> {
            Badge badge = inv.getArgument(0);
            badges.computeIfAbsent(badge.getVolunteerId(), k -> new ArrayList<>()).add(badge);
            return badge;
        });

        when(processedEventRepository.existsById(anyString()))
                .thenAnswer(inv -> processedEvents.contains(inv.getArgument(0, String.class)));
        when(processedEventRepository.save(any(ProcessedEvent.class))).thenAnswer(inv -> {
            ProcessedEvent event = inv.getArgument(0);
            processedEvents.add(event.getEventKey());
            return event;
        });

        when(pointsHistoryRepository.save(any(PointsHistory.class))).thenAnswer(inv -> {
            PointsHistory entry = inv.getArgument(0);
            history.add(entry);
            return entry;
        });

        service = new RewardService(accountRepository, badgeRepository, pointsHistoryRepository,
                processedEventRepository, properties, new SimpleMeterRegistry());
    }

    private static RewardProperties.BadgeRule badgeRule(String code, String name, int threshold) {
        RewardProperties.BadgeRule rule = new RewardProperties.BadgeRule();
        rule.setCode(code);
        rule.setName(name);
        rule.setThreshold(threshold);
        return rule;
    }

    private static TreePlantedEvent event(long volunteerId, long campaignId, int trees) {
        return new TreePlantedEvent(volunteerId, campaignId, trees, null);
    }

    @Test
    void premierEvenementCreeLeCompteEtAttribueLesPoints() {
        boolean applied = service.handleTreePlanted(event(1L, 3L, 4), "k1");

        assertThat(applied).isTrue();
        RewardResponse reward = service.getReward(1L);
        assertThat(reward.totalPoints()).isEqualTo(40);
        assertThat(reward.totalTrees()).isEqualTo(4);
        assertThat(reward.badges()).isEmpty();
        assertThat(history).hasSize(1);
        assertThat(history.getFirst().getPoints()).isEqualTo(40);
        assertThat(history.getFirst().getCampaignId()).isEqualTo(3L);
    }

    @Test
    void badgeAttribueAuFranchissementDuSeuilSansDoublon() {
        service.handleTreePlanted(event(1L, 3L, 15), "k1");
        assertThat(service.getBadges(1L)).isEmpty();

        service.handleTreePlanted(event(1L, 3L, 5), "k2");
        RewardResponse atThreshold = service.getReward(1L);
        assertThat(atThreshold.totalPoints()).isEqualTo(200);
        assertThat(atThreshold.totalTrees()).isEqualTo(20);
        assertThat(atThreshold.badges()).extracting("code").containsExactly("FOREST_STARTER");

        // Nouvelle plantation au-dessus du seuil : le badge n'est pas re-attribue.
        service.handleTreePlanted(event(1L, 4L, 10), "k3");
        RewardResponse after = service.getReward(1L);
        assertThat(after.totalPoints()).isEqualTo(300);
        assertThat(after.totalTrees()).isEqualTo(30);
        assertThat(after.badges()).hasSize(1);
        assertThat(badges.get(1L)).hasSize(1);
    }

    @Test
    void plusieursBadgesPeuventEtreAttribuesSurUnMemeEvenement() {
        service.handleTreePlanted(event(2L, 5L, 120), "k1");

        assertThat(service.getBadges(2L))
                .extracting("code")
                .containsExactly("FOREST_STARTER", "GREEN_GUARDIAN");
        assertThat(service.getReward(2L).totalPoints()).isEqualTo(1200);
    }

    @Test
    void evenementDejaTraiteEstIgnore() {
        boolean first = service.handleTreePlanted(event(1L, 3L, 5), "id:evt-1");
        boolean second = service.handleTreePlanted(event(1L, 3L, 5), "id:evt-1");

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(service.getReward(1L).totalPoints()).isEqualTo(50);
        assertThat(service.getReward(1L).totalTrees()).isEqualTo(5);
        assertThat(history).hasSize(1);
    }

    @Test
    void benevoleInconnuRenvoieUnEtatAZero() {
        RewardResponse reward = service.getReward(999L);

        assertThat(reward.volunteerId()).isEqualTo(999L);
        assertThat(reward.totalPoints()).isZero();
        assertThat(reward.totalTrees()).isZero();
        assertThat(reward.badges()).isEmpty();
        assertThat(service.getBadges(999L)).isEmpty();
    }

    @Test
    void classementTrieParPointsPuisArbresEtRespecteLaLimite() {
        service.handleTreePlanted(event(10L, 1L, 3), "k1");  // 30 pts, 3 arbres
        service.handleTreePlanted(event(20L, 1L, 5), "k2");  // 50 pts, 5 arbres
        service.handleTreePlanted(event(30L, 1L, 4), "k3");  // 40 pts, 4 arbres
        service.handleTreePlanted(event(40L, 1L, 5), "k4");  // 50 pts, 5 arbres

        List<LeaderboardEntry> top3 = service.getLeaderboard(3);

        assertThat(top3).hasSize(3);
        assertThat(top3).extracting(LeaderboardEntry::volunteerId).containsExactly(20L, 40L, 30L);
        assertThat(top3).extracting(LeaderboardEntry::rank).containsExactly(1, 2, 3);
        assertThat(top3.getFirst().totalPoints()).isEqualTo(50);
    }
}
