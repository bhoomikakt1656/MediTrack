package com.meditrack.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Used to admit a brand-new patient (not yet in the system) directly to a bed
 * in a single operation.
 */
@Data
public class NewPatientAdmitRequest {
    @NotBlank
    private String name;

    private int age;
    private String gender;
    private String phone;
    private String address;

    @NotNull
    private Long bedId;

    private Long doctorId;
    private String diagnosis;
}
