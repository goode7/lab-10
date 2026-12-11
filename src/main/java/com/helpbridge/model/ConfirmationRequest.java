package com.helpbridge.model;

import java.util.Map;
import java.util.Set;

import static com.helpbridge.model.RequestStatus.*;

/** WR5 - the technician asks the employee to confirm the problem is fixed (between enterprises). */
public class ConfirmationRequest extends WorkRequest {

    private static final Map<RequestStatus, Set<RequestStatus>> FLOW = Map.of(
            PENDING, Set.of(CONFIRMED, REOPENED));

    @Override public RequestType getType() { return RequestType.CONFIRMATION; }
    @Override public RequestStatus initialStatus() { return PENDING; }
    @Override protected Map<RequestStatus, Set<RequestStatus>> transitions() { return FLOW; }
}
