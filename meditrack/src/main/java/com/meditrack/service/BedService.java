package com.meditrack.service;

import com.meditrack.dto.BedStatusUpdateMessage;
import com.meditrack.exception.ResourceNotFoundException;
import com.meditrack.model.Bed;
import com.meditrack.model.BedStatus;
import com.meditrack.model.Ward;
import com.meditrack.repository.BedRepository;
import com.meditrack.repository.WardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BedService {

    private final BedRepository bedRepository;
    private final WardRepository wardRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public List<Bed> getAllBeds() {
        return bedRepository.findAll();
    }

    public Bed getBedById(Long id) {
        return bedRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found with id: " + id));
    }

    public List<Bed> getBedsByWard(Long wardId) {
        return bedRepository.findByWardId(wardId);
    }

    public List<Bed> getBedsByStatus(BedStatus status) {
        return bedRepository.findByStatus(status);
    }

    public Bed createBed(Long wardId, Bed bed) {
        Ward ward = wardRepository.findById(wardId)
                .orElseThrow(() -> new ResourceNotFoundException("Ward not found with id: " + wardId));
        bed.setWard(ward);
        if (bed.getStatus() == null) {
            bed.setStatus(BedStatus.AVAILABLE);
        }
        Bed saved = bedRepository.save(bed);
        broadcast(saved, "STATUS_CHANGE", null);
        return saved;
    }

    public Bed updateBedStatus(Long bedId, BedStatus status) {
        Bed bed = getBedById(bedId);
        bed.setStatus(status);
        Bed saved = bedRepository.save(bed);
        broadcast(saved, "STATUS_CHANGE", null);
        return saved;
    }

    public Bed updateBedDetails(Long bedId, Bed updated) {
        Bed bed = getBedById(bedId);
        bed.setBedNumber(updated.getBedNumber());
        bed.setHasVentilator(updated.isHasVentilator());
        bed.setHasOxygenSupply(updated.isHasOxygenSupply());
        return bedRepository.save(bed);
    }

    public void deleteBed(Long id) {
        Bed bed = getBedById(id);
        bedRepository.delete(bed);
    }

    /**
     * Publishes a bed status change to all subscribers of /topic/beds so
     * connected dashboards can update instantly without refreshing.
     */
    public void broadcast(Bed bed, String eventType, String patientName) {
        BedStatusUpdateMessage message = new BedStatusUpdateMessage(
                bed.getId(),
                bed.getWard().getId(),
                bed.getWard().getName(),
                bed.getBedNumber(),
                bed.getStatus(),
                patientName,
                eventType
        );
        messagingTemplate.convertAndSend("/topic/beds", message);
    }
}
