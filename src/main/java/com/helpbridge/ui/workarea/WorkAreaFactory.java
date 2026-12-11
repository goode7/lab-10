package com.helpbridge.ui.workarea;

import com.helpbridge.model.UserAccount;

/** Factory pattern: picks the screen that matches the user's role. */
public final class WorkAreaFactory {

    private WorkAreaFactory() {
    }

    public static WorkArea create(UserAccount user, Runnable onProfileChanged) {
        return switch (user.getRole()) {
            case EMPLOYEE -> new EmployeeWorkArea(user, onProfileChanged);
            case CLIENT_ADMIN -> new ClientAdminWorkArea(user, onProfileChanged);
            case SERVICE_MANAGER -> new ServiceManagerWorkArea(user, onProfileChanged);
            case TECHNICIAN -> new TechnicianWorkArea(user, onProfileChanged);
        };
    }
}
