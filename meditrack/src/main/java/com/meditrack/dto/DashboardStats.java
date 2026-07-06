package com.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DashboardStats {
    private long totalBeds;
    private long availableBeds;
    private long occupiedBeds;
    private long reservedBeds;
    private long maintenanceBeds;
    private long totalPatientsAdmitted;
    private long totalDoctors;
    private double occupancyRate;
}
