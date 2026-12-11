package com.helpbridge.model;

import java.util.Map;
import java.util.Set;

import static com.helpbridge.model.RequestStatus.*;

/** WR3 - the service desk manager assigns the work to a technician (inside the provider enterprise). */
public class AssignmentRequest extends WorkRequest {

    private static final Map<RequestStatus, Set<RequestStatus>> FLOW = Map.of(
            ASSIGNED, Set.of(ACCEPTED, DECLINED),
            ACCEPTED, Set.of(IN_PROGRESS),
            IN_PROGRESS, Set.of(COMPLETED),
            COMPLETED, Set.of(IN_PROGRESS));         // back to work if the employee reopens

    @Override public RequestType getType() { return RequestType.ASSIGNMENT; }
    @Override public RequestStatus initialStatus() { return ASSIGNED; }
    @Override protected Map<RequestStatus, Set<RequestStatus>> transitions() { return FLOW; }
}
