package com.helpbridge.model;

import java.util.Map;
import java.util.Set;

import static com.helpbridge.model.RequestStatus.*;

/** WR1 - an employee asks their own company's IT department for help (inside the client enterprise). */
public class SupportRequest extends WorkRequest {

    private static final Map<RequestStatus, Set<RequestStatus>> FLOW = Map.of(
            PENDING, Set.of(ESCALATED, RESOLVED, REJECTED, CANCELLED),
            ESCALATED, Set.of(PENDING, CLOSED));   // PENDING again if the provider returns it

    @Override public RequestType getType() { return RequestType.SUPPORT; }
    @Override public RequestStatus initialStatus() { return PENDING; }
    @Override protected Map<RequestStatus, Set<RequestStatus>> transitions() { return FLOW; }
}
