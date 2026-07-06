package com.meditrack.controller;

import com.meditrack.dto.AdmitRequest;
import com.meditrack.dto.NewPatientAdmitRequest;
import com.meditrack.model.Admission;
import com.meditrack.service.AdmissionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admissions")
@RequiredArgsConstructor
public class AdmissionController {

    private final AdmissionService admissionService;

    @GetMapping
    public List<Admission> getAllAdmissions() {
        return admissionService.getAllAdmissions();
    }

    @GetMapping("/active")
    public List<Admission> getActiveAdmissions() {
        return admissionService.getActiveAdmissions();
    }

    @GetMapping("/{id}")
    public Admission getAdmission(@PathVariable Long id) {
        return admissionService.getAdmissionById(id);
    }

    @PostMapping
    public ResponseEntity<Admission> admitPatient(@Valid @RequestBody AdmitRequest request) {
        return new ResponseEntity<>(admissionService.admitPatient(request), HttpStatus.CREATED);
    }

    @PostMapping("/new-patient")
    public ResponseEntity<Admission> admitNewPatient(@Valid @RequestBody NewPatientAdmitRequest request) {
        return new ResponseEntity<>(admissionService.admitNewPatient(request), HttpStatus.CREATED);
    }

    @PostMapping("/{id}/discharge")
    public Admission dischargePatient(@PathVariable Long id) {
        return admissionService.dischargePatient(id);
    }

    @PostMapping("/{id}/transfer")
    public Admission transferPatient(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        return admissionService.transferPatient(id, body.get("newBedId"));
    }
}
