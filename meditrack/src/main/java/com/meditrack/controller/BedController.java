package com.meditrack.controller;

import com.meditrack.model.Bed;
import com.meditrack.model.BedStatus;
import com.meditrack.service.BedService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/beds")
@RequiredArgsConstructor
public class BedController {

    private final BedService bedService;

    @GetMapping
    public List<Bed> getAllBeds() {
        return bedService.getAllBeds();
    }

    @GetMapping("/{id}")
    public Bed getBed(@PathVariable Long id) {
        return bedService.getBedById(id);
    }

    @GetMapping("/ward/{wardId}")
    public List<Bed> getBedsByWard(@PathVariable Long wardId) {
        return bedService.getBedsByWard(wardId);
    }

    @GetMapping("/status/{status}")
    public List<Bed> getBedsByStatus(@PathVariable BedStatus status) {
        return bedService.getBedsByStatus(status);
    }

    @PostMapping("/ward/{wardId}")
    public ResponseEntity<Bed> createBed(@PathVariable Long wardId, @RequestBody Bed bed) {
        return new ResponseEntity<>(bedService.createBed(wardId, bed), HttpStatus.CREATED);
    }

    @PatchMapping("/{id}/status")
    public Bed updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        BedStatus status = BedStatus.valueOf(body.get("status").toUpperCase());
        return bedService.updateBedStatus(id, status);
    }

    @PutMapping("/{id}")
    public Bed updateBed(@PathVariable Long id, @RequestBody Bed bed) {
        return bedService.updateBedDetails(id, bed);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBed(@PathVariable Long id) {
        bedService.deleteBed(id);
        return ResponseEntity.noContent().build();
    }
}
