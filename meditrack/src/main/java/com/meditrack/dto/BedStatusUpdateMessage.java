package com.meditrack.dto;

import com.meditrack.model.BedStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Broadcast over WebSocket whenever a bed's status changes, so all connected
 * dashboards update in real time without polling.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BedStatusUpdateMessage {
    private Long bedId;
    private Long wardId;
    private String wardName;
    private String bedNumber;
    private BedStatus status;
    private String patientName; // null if bed became available
    private String eventType;   // ADMIT, DISCHARGE, RESERVE, STATUS_CHANGE
}
