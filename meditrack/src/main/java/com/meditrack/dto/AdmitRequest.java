package com.meditrack.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdmitRequest {
    @NotNull
    private Long patientId;

    @NotNull
    private Long bedId;

    private Long doctorId;

    private String diagnosis;
}
