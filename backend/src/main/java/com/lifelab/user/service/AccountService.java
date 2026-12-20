package com.lifelab.user.service;

import com.lifelab.common.exception.BadRequestException;
import com.lifelab.common.exception.ErrorCode;
import com.lifelab.storage.service.FileService;
import com.lifelab.user.dto.UserAccount;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AccountService {

    private final UserService users;
    private final FileService files;
    private final PasswordEncoder passwordEncoder;

    public AccountService(UserService users, FileService files, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.files = files;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Permanently deletes the account and everything it owns. Order matters: capture the stored-object keys,
     * delete the database rows (cascading to every owned table), and only then remove the bytes, so a failure
     * can never leave a live account pointing at missing files.
     */
    public void deleteAccount(UUID userId, String password) {
        UserAccount account = users.getById(userId);
        if (!passwordEncoder.matches(password, account.passwordHash())) {
            throw new BadRequestException(ErrorCode.INVALID_CURRENT_PASSWORD, "The password is incorrect");
        }
        List<String> keys = files.storageKeysOwnedBy(userId);
        users.deleteUser(userId);
        files.deleteBlobs(keys);
    }
}
