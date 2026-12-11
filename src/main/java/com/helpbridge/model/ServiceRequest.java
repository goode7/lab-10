package com.helpbridge.model;

import java.util.Map;
import java.util.Set;

import static com.helpbridge.model.RequestStatus.*;

/** WR2 - the client IT department escalates a problem to the IT service provider (between enterprises). */
public class ServiceRequest extends WorkRequest {

    private static final Map<RequestStatus, Set<RequestStatus>> FLOW = Map.of(
            OPEN, Set.of(ASSIGNED, REJECTED),
            ASSIGNED, Set.of(IN_PROGRESS, OPEN),     // OPEN again if the technician declines
            IN_PROGRESS, Set.of(RESOLVED),
            RESOLVED, Set.of(CLOSED, IN_PROGRESS));  // IN_PROGRESS again if the employee reopens

    @Override public RequestType getType() { return RequestType.SERVICE; }
    @Override public RequestStatus initialStatus() { return OPEN; }
    @Override protected Map<RequestStatus, Set<RequestStatus>> transitions() { return FLOW; }
}
