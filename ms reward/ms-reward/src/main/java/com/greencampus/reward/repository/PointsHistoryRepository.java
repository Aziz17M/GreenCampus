package com.greencampus.reward.repository;

import com.greencampus.reward.domain.PointsHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PointsHistoryRepository extends JpaRepository<PointsHistory, Long> {

    List<PointsHistory> findByVolunteerIdOrderByCreatedAtDescIdDesc(Long volunteerId);

    boolean existsByEventKey(String eventKey);
}
