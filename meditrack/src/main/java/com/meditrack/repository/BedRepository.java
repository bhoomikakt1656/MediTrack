package com.meditrack.repository;

import com.meditrack.model.Bed;
import com.meditrack.model.BedStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByWardId(Long wardId);
    List<Bed> findByStatus(BedStatus status);
    long countByStatus(BedStatus status);
}
