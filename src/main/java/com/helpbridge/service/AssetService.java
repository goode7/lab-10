package com.helpbridge.service;

import com.helpbridge.dao.AssetDao;
import com.helpbridge.exception.ValidationException;
import com.helpbridge.model.Asset;
import com.helpbridge.model.AssetStatus;
import com.helpbridge.model.Role;
import com.helpbridge.model.UserAccount;

import java.util.List;
import java.util.regex.Pattern;

/** IT asset inventory, managed by the client IT administrator. */
public class AssetService {

    private static final Pattern TAG = Pattern.compile("^[A-Z0-9-]{3,30}$");

    private final AssetDao assetDao = new AssetDao();

    public List<Asset> listForEnterprise(int enterpriseId) {
        return assetDao.findByEnterprise(enterpriseId);
    }

    public List<Asset> myAssets(UserAccount user) {
        return assetDao.findByAssignedUser(user.getId());
    }

    public void save(UserAccount admin, Asset asset) {
        requireAdmin(admin);
        String tag = asset.getAssetTag() == null ? "" : asset.getAssetTag().trim().toUpperCase();
        if (!TAG.matcher(tag).matches()) {
            throw new ValidationException("Asset tag must be 3-30 characters using capital letters, numbers and dashes, e.g. NW-LT-010.");
        }
        asset.setAssetTag(tag);
        asset.setName(Validators.text(asset.getName(), "Asset name", 2, 100));
        Validators.required(asset.getCategory(), "category");
        Validators.required(asset.getStatus(), "status");
        if (asset.getStatus() == AssetStatus.RETIRED && asset.getAssignedToId() != null) {
            throw new ValidationException("A retired asset cannot be assigned to someone.");
        }
        if (asset.getPurchaseDate() != null && asset.getPurchaseDate().isAfter(java.time.LocalDate.now())) {
            throw new ValidationException("The purchase date cannot be in the future.");
        }
        asset.setEnterpriseId(admin.getEnterpriseId());
        if (asset.getId() == 0) {
            assetDao.create(asset);
        } else {
            assetDao.update(asset);
        }
    }

    public void delete(UserAccount admin, Asset asset) {
        requireAdmin(admin);
        if (asset.getEnterpriseId() != admin.getEnterpriseId()) {
            throw new ValidationException("You can only delete your own company's assets.");
        }
        assetDao.delete(asset.getId());
    }

    private static void requireAdmin(UserAccount admin) {
        if (admin.getRole() != Role.CLIENT_ADMIN) {
            throw new ValidationException("Only the client IT administrator can manage assets.");
        }
    }
}
