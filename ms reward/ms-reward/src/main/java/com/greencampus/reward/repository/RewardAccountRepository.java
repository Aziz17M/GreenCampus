package com.greencampus.reward.repository;

import com.greencampus.reward.domain.RewardAccount;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RewardAccountRepository extends JpaRepository<RewardAccount, Long> {

    Optional<RewardAccount> findByVolunteerId(Long volunteerId);

    /**
     * Lecture verrouillee (SELECT ... FOR UPDATE) pour serialiser les mises a jour d'un meme compte.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from RewardAccount a where a.volunteerId = :volunteerId")
    Optional<RewardAccount> findByVolunteerIdForUpdate(@Param("volunteerId") Long volunteerId);

    /**
     * Classement : plus de points d'abord, puis plus d'arbres, puis l'identifiant du benevole.
     */
    List<RewardAccount> findAllByOrderByTotalPointsDescTotalTreesDescVolunteerIdAsc(Pageable pageable);
}
