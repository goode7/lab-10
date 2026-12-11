package com.helpbridge.service;

import com.helpbridge.dao.OrganizationDao;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.OrgType;
import com.helpbridge.model.Organization;
import com.helpbridge.model.UserAccount;

import java.util.List;

/** Departments (client side) and support teams (provider side). */
public class OrganizationService {

    private final OrganizationDao orgDao = new OrganizationDao();

    /** The organization type each administrator can create and delete. */
    public OrgType manageableType(UserAccount admin) {
        return switch (admin.getRole()) {
            case CLIENT_ADMIN -> OrgType.CLIENT_DEPARTMENT;
            case SERVICE_MANAGER -> OrgType.FIELD_SUPPORT;
            default -> throw new ValidationException("Only administrators can manage organizations.");
        };
    }

    public List<Organization> listForEnterprise(int enterpriseId) {
        return orgDao.findByEnterprise(enterpriseId);
    }

    /** Every service desk in the ecosystem, used when escalating a request. */
    public List<Organization> serviceDesks() {
        return orgDao.findByType(OrgType.SERVICE_DESK);
    }

    public void save(UserAccount admin, Organization org) {
        org.setName(Validators.text(org.getName(), "Name", 2, 100));
        if (org.getId() == 0) {
            org.setType(manageableType(admin));
            org.setEnterpriseId(admin.getEnterpriseId());
            orgDao.create(org);
        } else {
            checkOwned(admin, org);
            orgDao.update(org);
        }
    }

    public void delete(UserAccount admin, Organization org) {
        checkOwned(admin, org);
        if (org.getMemberCount() > 0) {
            throw new ValidationException("\"" + org.getName() + "\" still has " + org.getMemberCount()
                    + " user(s). Move or delete them first.");
        }
        orgDao.delete(org.getId());
    }

    private void checkOwned(UserAccount admin, Organization org) {
        if (org.getEnterpriseId() != admin.getEnterpriseId() || org.getType() != manageableType(admin)) {
            throw new ValidationException("You can only change " + manageableType(admin).label() + " records of your own enterprise.");
        }
    }
}
