package com.meditrack.service;

import com.meditrack.dto.AdmitRequest;
import com.meditrack.dto.NewPatientAdmitRequest;
import com.meditrack.exception.BedNotAvailableException;
import com.meditrack.exception.ResourceNotFoundException;
import com.meditrack.model.*;
import com.meditrack.repository.AdmissionRepository;
import com.meditrack.repository.BedRepository;
import com.meditrack.repository.DoctorRepository;
import com.meditrack.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdmissionService {

    private final AdmissionRepository admissionRepository;
    private final BedRepository bedRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final BedService bedService;

    public List<Admission> getAllAdmissions() {
        return admissionRepository.findAll();
    }

    public List<Admission> getActiveAdmissions() {
        return admissionRepository.findByStatus(AdmissionStatus.ADMITTED);
    }

    public Admission getAdmissionById(Long id) {
        return admissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Admission not found with id: " + id));
    }

    /**
     * Admits an existing patient to a bed. Fails fast if the bed is not
     * available, then flips it to OCCUPIED and broadcasts the change to
     * every connected dashboard in real time.
     */
    @Transactional
    public Admission admitPatient(AdmitRequest request) {
        Bed bed = bedRepository.findById(request.getBedId())
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found with id: " + request.getBedId()));

        if (bed.getStatus() != BedStatus.AVAILABLE) {
            throw new BedNotAvailableException("Bed " + bed.getBedNumber() + " is not available (current status: " + bed.getStatus() + ")");
        }

        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id: " + request.getPatientId()));

        Doctor doctor = null;
        if (request.getDoctorId() != null) {
            doctor = doctorRepository.findById(request.getDoctorId())
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id: " + request.getDoctorId()));
        }

        bed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(bed);

        Admission admission = new Admission();
        admission.setPatient(patient);
        admission.setBed(bed);
        admission.setDoctor(doctor);
        admission.setAdmissionTime(LocalDateTime.now());
        admission.setDiagnosis(request.getDiagnosis());
        admission.setStatus(AdmissionStatus.ADMITTED);
        Admission saved = admissionRepository.save(admission);

        bedService.broadcast(bed, "ADMIT", patient.getName());
        return saved;
    }

    /**
     * Convenience flow for the front desk: registers a brand new patient and
     * admits them to a chosen bed in one atomic step.
     */
    @Transactional
    public Admission admitNewPatient(NewPatientAdmitRequest request) {
        Patient patient = new Patient();
        patient.setName(request.getName());
        patient.setAge(request.getAge());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setAddress(request.getAddress());
        Patient savedPatient = patientRepository.save(patient);

        AdmitRequest admitRequest = new AdmitRequest();
        admitRequest.setPatientId(savedPatient.getId());
        admitRequest.setBedId(request.getBedId());
        admitRequest.setDoctorId(request.getDoctorId());
        admitRequest.setDiagnosis(request.getDiagnosis());
        return admitPatient(admitRequest);
    }

    /**
     * Discharges a patient: frees the bed (AVAILABLE) and broadcasts the
     * update so the bed grid refreshes for everyone watching.
     */
    @Transactional
    public Admission dischargePatient(Long admissionId) {
        Admission admission = getAdmissionById(admissionId);
        if (admission.getStatus() != AdmissionStatus.ADMITTED) {
            throw new BedNotAvailableException("Admission " + admissionId + " is already " + admission.getStatus());
        }

        admission.setStatus(AdmissionStatus.DISCHARGED);
        admission.setDischargeTime(LocalDateTime.now());
        admissionRepository.save(admission);

        Bed bed = admission.getBed();
        bed.setStatus(BedStatus.AVAILABLE);
        bedRepository.save(bed);

        bedService.broadcast(bed, "DISCHARGE", null);
        return admission;
    }

    /**
     * Transfers a patient from their current bed to a new available bed.
     */
    @Transactional
    public Admission transferPatient(Long admissionId, Long newBedId) {
        Admission admission = getAdmissionById(admissionId);
        if (admission.getStatus() != AdmissionStatus.ADMITTED) {
            throw new BedNotAvailableException("Only active admissions can be transferred");
        }

        Bed newBed = bedRepository.findById(newBedId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found with id: " + newBedId));
        if (newBed.getStatus() != BedStatus.AVAILABLE) {
            throw new BedNotAvailableException("Target bed " + newBed.getBedNumber() + " is not available");
        }

        Bed oldBed = admission.getBed();
        oldBed.setStatus(BedStatus.AVAILABLE);
        bedRepository.save(oldBed);
        bedService.broadcast(oldBed, "DISCHARGE", null);

        newBed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(newBed);

        admission.setStatus(AdmissionStatus.TRANSFERRED);
        admission.setDischargeTime(LocalDateTime.now());
        admissionRepository.save(admission);

        Admission newAdmission = new Admission();
        newAdmission.setPatient(admission.getPatient());
        newAdmission.setBed(newBed);
        newAdmission.setDoctor(admission.getDoctor());
        newAdmission.setAdmissionTime(LocalDateTime.now());
        newAdmission.setDiagnosis(admission.getDiagnosis());
        newAdmission.setStatus(AdmissionStatus.ADMITTED);
        Admission saved = admissionRepository.save(newAdmission);

        bedService.broadcast(newBed, "ADMIT", admission.getPatient().getName());
        return saved;
    }
}
