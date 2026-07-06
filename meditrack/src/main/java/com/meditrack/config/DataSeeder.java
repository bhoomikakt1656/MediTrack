package com.meditrack.config;

import com.meditrack.model.*;
import com.meditrack.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final WardRepository wardRepository;
    private final BedRepository bedRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AdmissionRepository admissionRepository;

    @Override
    public void run(String... args) {
        if (wardRepository.count() > 0) {
            return; // already seeded
        }

        Ward icu = wardRepository.save(new Ward(null, "ICU", "ICU", "3rd Floor", null));
        Ward general = wardRepository.save(new Ward(null, "General Ward A", "GENERAL", "1st Floor", null));
        Ward pediatric = wardRepository.save(new Ward(null, "Pediatric Ward", "PEDIATRIC", "2nd Floor", null));
        Ward emergency = wardRepository.save(new Ward(null, "Emergency", "EMERGENCY", "Ground Floor", null));
        Ward maternity = wardRepository.save(new Ward(null, "Maternity Ward", "MATERNITY", "2nd Floor", null));

        for (int i = 1; i <= 6; i++) {
            bedRepository.save(new Bed(null, "ICU-" + String.format("%02d", i), BedStatus.AVAILABLE, icu, true, true));
        }
        for (int i = 1; i <= 10; i++) {
            bedRepository.save(new Bed(null, "GA-" + String.format("%02d", i), BedStatus.AVAILABLE, general, false, false));
        }
        for (int i = 1; i <= 8; i++) {
            bedRepository.save(new Bed(null, "PED-" + String.format("%02d", i), BedStatus.AVAILABLE, pediatric, false, true));
        }
        for (int i = 1; i <= 6; i++) {
            bedRepository.save(new Bed(null, "ER-" + String.format("%02d", i), BedStatus.AVAILABLE, emergency, true, true));
        }
        for (int i = 1; i <= 5; i++) {
            bedRepository.save(new Bed(null, "MAT-" + String.format("%02d", i), BedStatus.AVAILABLE, maternity, false, false));
        }

        Doctor d1 = doctorRepository.save(new Doctor(null, "Dr. Anjali Rao", "Cardiology", "9876543210", "anjali.rao@meditrack.com", true));
        Doctor d2 = doctorRepository.save(new Doctor(null, "Dr. Vikram Shah", "Emergency Medicine", "9876543211", "vikram.shah@meditrack.com", true));
        doctorRepository.save(new Doctor(null, "Dr. Meera Nair", "Pediatrics", "9876543212", "meera.nair@meditrack.com", true));
        doctorRepository.save(new Doctor(null, "Dr. Arjun Kapoor", "Orthopedics", "9876543213", "arjun.kapoor@meditrack.com", false));
        doctorRepository.save(new Doctor(null, "Dr. Sneha Iyer", "Gynecology", "9876543214", "sneha.iyer@meditrack.com", true));

        Patient p1 = patientRepository.save(new Patient(null, "Ramesh Kumar", 58, "Male", "9000000001", "Bengaluru", null, "Hypertension, chest pain"));
        Patient p2 = patientRepository.save(new Patient(null, "Sunita Verma", 34, "Female", "9000000002", "Bengaluru", null, "Fracture - left arm"));

        var icuBeds = bedRepository.findByWardId(icu.getId());
        var erBeds = bedRepository.findByWardId(emergency.getId());

        Bed occupiedIcuBed = icuBeds.get(0);
        occupiedIcuBed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(occupiedIcuBed);
        Admission a1 = new Admission();
        a1.setPatient(p1);
        a1.setBed(occupiedIcuBed);
        a1.setDoctor(d1);
        a1.setAdmissionTime(LocalDateTime.now().minusHours(5));
        a1.setDiagnosis("Acute chest pain, under observation");
        a1.setStatus(AdmissionStatus.ADMITTED);
        admissionRepository.save(a1);

        Bed occupiedErBed = erBeds.get(0);
        occupiedErBed.setStatus(BedStatus.OCCUPIED);
        bedRepository.save(occupiedErBed);
        Admission a2 = new Admission();
        a2.setPatient(p2);
        a2.setBed(occupiedErBed);
        a2.setDoctor(d2);
        a2.setAdmissionTime(LocalDateTime.now().minusHours(1));
        a2.setDiagnosis("Fracture stabilization");
        a2.setStatus(AdmissionStatus.ADMITTED);
        admissionRepository.save(a2);

        // Mark a couple of beds under maintenance / reserved for demo variety
        Bed maintenanceBed = icuBeds.get(1);
        maintenanceBed.setStatus(BedStatus.MAINTENANCE);
        bedRepository.save(maintenanceBed);

        Bed reservedBed = bedRepository.findByWardId(general.getId()).get(2);
        reservedBed.setStatus(BedStatus.RESERVED);
        bedRepository.save(reservedBed);

        System.out.println("=== MediTrack demo data seeded successfully ===");
    }
}
