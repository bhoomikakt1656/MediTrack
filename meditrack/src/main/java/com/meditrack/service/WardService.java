package com.meditrack.service;

import com.meditrack.exception.ResourceNotFoundException;
import com.meditrack.model.Ward;
import com.meditrack.repository.WardRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WardService {

    private final WardRepository wardRepository;

    public List<Ward> getAllWards() {
        return wardRepository.findAll();
    }

    public Ward getWardById(Long id) {
        return wardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ward not found with id: " + id));
    }

    public Ward createWard(Ward ward) {
        return wardRepository.save(ward);
    }

    public Ward updateWard(Long id, Ward updated) {
        Ward existing = getWardById(id);
        existing.setName(updated.getName());
        existing.setType(updated.getType());
        existing.setFloor(updated.getFloor());
        return wardRepository.save(existing);
    }

    public void deleteWard(Long id) {
        Ward ward = getWardById(id);
        wardRepository.delete(ward);
    }
}
