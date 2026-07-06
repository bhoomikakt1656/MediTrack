package com.meditrack.controller;

import com.meditrack.model.Ward;
import com.meditrack.service.WardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/wards")
@RequiredArgsConstructor
public class WardController {

    private final WardService wardService;

    @GetMapping
    public List<Ward> getAllWards() {
        return wardService.getAllWards();
    }

    @GetMapping("/{id}")
    public Ward getWard(@PathVariable Long id) {
        return wardService.getWardById(id);
    }

    @PostMapping
    public ResponseEntity<Ward> createWard(@RequestBody Ward ward) {
        return new ResponseEntity<>(wardService.createWard(ward), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public Ward updateWard(@PathVariable Long id, @RequestBody Ward ward) {
        return wardService.updateWard(id, ward);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWard(@PathVariable Long id) {
        wardService.deleteWard(id);
        return ResponseEntity.noContent().build();
    }
}
