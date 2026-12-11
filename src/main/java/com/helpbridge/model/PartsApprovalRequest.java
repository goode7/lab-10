package com.helpbridge.model;

import java.util.Map;
import java.util.Set;

import static com.helpbridge.model.RequestStatus.*;

/** WR4 - a technician asks the client to approve the cost of replacement parts (between enterprises). */
public class PartsApprovalRequest extends WorkRequest {

    private static final Map<RequestStatus, Set<RequestStatus>> FLOW = Map.of(
            PENDING, Set.of(APPROVED, DENIED));

    @Override public RequestType getType() { return RequestType.PARTS_APPROVAL; }
    @Override public RequestStatus initialStatus() { return PENDING; }
    @Override protected Map<RequestStatus, Set<RequestStatus>> transitions() { return FLOW; }
}
