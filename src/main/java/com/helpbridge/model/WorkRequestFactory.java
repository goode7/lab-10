package com.helpbridge.model;

/** Factory pattern: creates the right WorkRequest subclass for a type. */
public final class WorkRequestFactory {

    private WorkRequestFactory() {
    }

    public static WorkRequest create(RequestType type) {
        return switch (type) {
            case SUPPORT -> new SupportRequest();
            case SERVICE -> new ServiceRequest();
            case ASSIGNMENT -> new AssignmentRequest();
            case PARTS_APPROVAL -> new PartsApprovalRequest();
            case CONFIRMATION -> new ConfirmationRequest();
        };
    }
}
