package com.meditrack.service;

import com.meditrack.dto.DashboardStats;
import com.meditrack.model.AdmissionStatus;
import com.meditrack.model.BedStatus;
import com.meditrack.repository.AdmissionRepository;
import com.meditrack.repository.BedRepository;
import com.meditrack.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final BedRepository bedRepository;
    private final AdmissionRepository admissionRepository;
    private final DoctorRepository doctorRepository;

    public DashboardStats getStats() {
        long total = bedRepository.count();
        long available = bedRepository.countByStatus(BedStatus.AVAILABLE);
        long occupied = bedRepository.countByStatus(BedStatus.OCCUPIED);
        long reserved = bedRepository.countByStatus(BedStatus.RESERVED);
        long maintenance = bedRepository.countByStatus(BedStatus.MAINTENANCE);
        long activeAdmissions = admissionRepository.findByStatus(AdmissionStatus.ADMITTED).size();
        long doctors = doctorRepository.count();
        double occupancyRate = total == 0 ? 0.0 : (occupied * 100.0) / total;

        return new DashboardStats(total, available, occupied, reserved, maintenance,
                activeAdmissions, doctors, Math.round(occupancyRate * 100.0) / 100.0);
    }
}
