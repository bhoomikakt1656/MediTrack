package com.meditrack.repository;

import com.meditrack.model.Admission;
import com.meditrack.model.AdmissionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdmissionRepository extends JpaRepository<Admission, Long> {
    List<Admission> findByStatus(AdmissionStatus status);
    List<Admission> findByBedId(Long bedId);
}
