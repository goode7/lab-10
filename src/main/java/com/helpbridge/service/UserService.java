package com.helpbridge.service;

import com.helpbridge.dao.OrganizationDao;
import com.helpbridge.dao.UserDao;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.Organization;
import com.helpbridge.model.Role;
import com.helpbridge.model.UserAccount;

import java.util.List;

/** User management rules for the two administrator roles, plus self-service profile changes. */
public class UserService {

    private final UserDao userDao = new UserDao();
    private final OrganizationDao orgDao = new OrganizationDao();

    /** Roles an administrator is allowed to create in their own enterprise. */
    public List<Role> manageableRoles(UserAccount admin) {
        return switch (admin.getRole()) {
            case CLIENT_ADMIN -> List.of(Role.EMPLOYEE, Role.CLIENT_ADMIN);
            case SERVICE_MANAGER -> List.of(Role.TECHNICIAN, Role.SERVICE_MANAGER);
            default -> List.of();
        };
    }

    public List<UserAccount> listManagedUsers(UserAccount admin) {
        List<Role> roles = manageableRoles(admin);
        return userDao.findByEnterprise(admin.getEnterpriseId()).stream()
                .filter(u -> roles.contains(u.getRole()))
                .toList();
    }

    /** Organizations a user with this role can belong to, inside the admin's enterprise. */
    public List<Organization> organizationsFor(UserAccount admin, Role role) {
        return orgDao.findByEnterprise(admin.getEnterpriseId()).stream()
                .filter(o -> o.getType() == role.homeOrgType())
                .toList();
    }

    public List<UserAccount> findByRole(UserAccount admin, Role role) {
        return userDao.findByEnterpriseAndRole(admin.getEnterpriseId(), role);
    }

    public void createUser(UserAccount admin, UserAccount user) {
        user.setUsername(Validators.username(user.getUsername()));
        Validators.password(user.getPlainPassword());
        validateCommon(admin, user);
        userDao.create(user);
    }

    public void updateUser(UserAccount admin, UserAccount user) {
        validateCommon(admin, user);
        if (user.getPlainPassword() != null && !user.getPlainPassword().isEmpty()) {
            Validators.password(user.getPlainPassword());
        }
        if (user.getId() == admin.getId() && !user.isActive()) {
            throw new ValidationException("You cannot deactivate your own account.");
        }
        if (user.getId() == admin.getId() && user.getRole() != admin.getRole()) {
            throw new ValidationException("You cannot change your own role.");
        }
        userDao.update(user);
    }

    private void validateCommon(UserAccount admin, UserAccount user) {
        user.setFullName(Validators.text(user.getFullName(), "Full name", 2, 100));
        user.setEmail(Validators.email(user.getEmail()));
        Validators.required(user.getRole(), "role");
        if (!manageableRoles(admin).contains(user.getRole())) {
            throw new ValidationException("You are not allowed to manage " + user.getRole().label() + " accounts.");
        }
        Organization org = orgDao.findById(user.getOrganizationId())
                .orElseThrow(() -> new ValidationException("Please choose an organization."));
        if (org.getEnterpriseId() != admin.getEnterpriseId()) {
            throw new ValidationException("You can only add users to your own enterprise.");
        }
        if (org.getType() != user.getRole().homeOrgType()) {
            throw new ValidationException("Users with the " + user.getRole().label() + " role must belong to a "
                    + user.getRole().homeOrgType().label() + ".");
        }
    }

    public void deleteUser(UserAccount admin, UserAccount selected) {
        UserAccount user = userDao.findById(selected.getId())
                .orElseThrow(() -> new ValidationException("This user no longer exists."));
        if (user.getId() == admin.getId()) {
            throw new ValidationException("You cannot delete your own account.");
        }
        if (!manageableRoles(admin).contains(user.getRole()) || user.getEnterpriseId() != admin.getEnterpriseId()) {
            throw new ValidationException("You are not allowed to delete this account.");
        }
        if (userDao.hasWorkRequests(user.getId())) {
            throw new ValidationException(user.getFullName() + " has work request history, so the account is kept for the audit trail.\n"
                    + "Edit the user and untick \"Active\" to block their login instead.");
        }
        userDao.delete(user.getId());
    }

    public UserAccount updateProfile(UserAccount user, String fullName, String email) {
        String cleanName = Validators.text(fullName, "Full name", 2, 100);
        String cleanEmail = Validators.email(email);
        String oldName = user.getFullName();
        String oldEmail = user.getEmail();
        user.setFullName(cleanName);
        user.setEmail(cleanEmail);
        try {
            userDao.update(user);
        } catch (RuntimeException e) {
            user.setFullName(oldName);
            user.setEmail(oldEmail);
            throw e;
        }
        return user;
    }
}
