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
import com.greencampus.reward.web.dto.BadgeResponse;
import com.greencampus.reward.web.dto.LeaderboardEntry;
import com.greencampus.reward.web.dto.RewardResponse;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Coeur metier de ms-reward : calcul des points, attribution des badges, classement.
 */
@Service
public class RewardService {

    private static final Logger log = LoggerFactory.getLogger(RewardService.class);

    private final RewardAccountRepository accountRepository;
    private final BadgeRepository badgeRepository;
    private final PointsHistoryRepository pointsHistoryRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final RewardProperties properties;
    private final MeterRegistry meterRegistry;

    public RewardService(RewardAccountRepository accountRepository,
                         BadgeRepository badgeRepository,
                         PointsHistoryRepository pointsHistoryRepository,
                         ProcessedEventRepository processedEventRepository,
                         RewardProperties properties,
                         MeterRegistry meterRegistry) {
        this.accountRepository = accountRepository;
        this.badgeRepository = badgeRepository;
        this.pointsHistoryRepository = pointsHistoryRepository;
        this.processedEventRepository = processedEventRepository;
        this.properties = properties;
        this.meterRegistry = meterRegistry;
    }

    /**
     * Traite un evenement TreePlanted de facon idempotente.
     *
     * @param event    evenement recu de Kafka
     * @param eventKey cle d'idempotence (eventId fourni par l'emetteur ou topic:partition:offset)
     * @return true si l'evenement a ete applique, false s'il avait deja ete traite
     */
    @Transactional
    public boolean handleTreePlanted(TreePlantedEvent event, String eventKey) {
        if (processedEventRepository.existsById(eventKey)) {
            meterRegistry.counter("greencampus.reward.events", "result", "duplicate").increment();
            log.info("Evenement TreePlanted deja traite, ignore: eventKey={}", eventKey);
            return false;
        }

        RewardAccount account = accountRepository.findByVolunteerIdForUpdate(event.volunteerId())
                .orElseGet(() -> accountRepository.save(new RewardAccount(event.volunteerId())));

        long points = (long) event.treesPlanted() * properties.getPointsPerTree();
        account.recordPlanting(event.treesPlanted(), points);
        accountRepository.save(account);

        pointsHistoryRepository.save(new PointsHistory(
                event.volunteerId(), event.campaignId(), event.treesPlanted(), points, eventKey, Instant.now()));

        int awardedBadges = awardBadges(account);

        // Marqueur d'idempotence enregistre dans la meme transaction que les points et badges.
        processedEventRepository.save(new ProcessedEvent(eventKey, Instant.now()));

        meterRegistry.counter("greencampus.reward.events", "result", "processed").increment();
        meterRegistry.counter("greencampus.reward.trees.recorded").increment(event.treesPlanted());
        meterRegistry.counter("greencampus.reward.points.awarded").increment(points);

        log.info("TreePlanted traite: volunteerId={}, campaignId={}, arbres={}, points={}, badgesAttribues={}, eventKey={}",
                event.volunteerId(), event.campaignId(), event.treesPlanted(), points, awardedBadges, eventKey);
        return true;
    }

    private int awardBadges(RewardAccount account) {
        Set<String> ownedCodes = new HashSet<>();
        for (Badge badge : badgeRepository.findByVolunteerIdOrderByAwardedAtAscCodeAsc(account.getVolunteerId())) {
            ownedCodes.add(badge.getCode());
        }

        int awarded = 0;
        List<RewardProperties.BadgeRule> rules = properties.getBadges().stream()
                .sorted(Comparator.comparingInt(RewardProperties.BadgeRule::getThreshold))
                .toList();

        for (RewardProperties.BadgeRule rule : rules) {
            if (account.getTotalTrees() >= rule.getThreshold() && ownedCodes.add(rule.getCode())) {
                badgeRepository.save(new Badge(
                        account.getVolunteerId(), rule.getCode(), rule.getName(), rule.getThreshold(), Instant.now()));
                meterRegistry.counter("greencampus.reward.badges.awarded", "code", rule.getCode()).increment();
                log.info("Badge attribue: volunteerId={}, code={}, seuil={}, totalArbres={}",
                        account.getVolunteerId(), rule.getCode(), rule.getThreshold(), account.getTotalTrees());
                awarded++;
            }
        }
        return awarded;
    }

    @Transactional(readOnly = true)
    public RewardResponse getReward(long volunteerId) {
        RewardAccount account = accountRepository.findByVolunteerId(volunteerId).orElse(null);
        List<BadgeResponse> badges = getBadges(volunteerId);
        if (account == null) {
            return new RewardResponse(volunteerId, 0L, 0L, badges);
        }
        return new RewardResponse(volunteerId, account.getTotalPoints(), account.getTotalTrees(), badges);
    }

    @Transactional(readOnly = true)
    public List<BadgeResponse> getBadges(long volunteerId) {
        return badgeRepository.findByVolunteerIdOrderByAwardedAtAscCodeAsc(volunteerId).stream()
                .map(BadgeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getLeaderboard(int limit) {
        meterRegistry.counter("greencampus.reward.leaderboard.requests").increment();
        List<RewardAccount> accounts = accountRepository
                .findAllByOrderByTotalPointsDescTotalTreesDescVolunteerIdAsc(PageRequest.of(0, limit));
        List<LeaderboardEntry> leaderboard = new ArrayList<>(accounts.size());
        int rank = 1;
        for (RewardAccount account : accounts) {
            leaderboard.add(new LeaderboardEntry(rank++, account.getVolunteerId(),
                    account.getTotalPoints(), account.getTotalTrees()));
        }
        return leaderboard;
    }
}
