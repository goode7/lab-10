package com.helpbridge.model;

import java.time.LocalDateTime;

/** One line in the audit trail of a work request. */
public record HistoryEntry(int requestId, RequestType requestType, String userName,
                           String action, String note, LocalDateTime createdAt) {
}
