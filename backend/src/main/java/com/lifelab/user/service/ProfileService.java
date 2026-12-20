package com.lifelab.user.service;

import com.lifelab.storage.dto.FileResponse;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.service.FileService;
import com.lifelab.user.dto.UserAccount;
import java.util.Optional;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Profile editing, including the avatar, which spans the user and storage modules. */
@Slf4j
@Service
public class ProfileService {

    private final UserService users;
    private final FileService files;

    public ProfileService(UserService users, FileService files) {
        this.users = users;
        this.files = files;
    }

    public UserAccount update(UUID userId, String displayName, String bio) {
        return users.updateProfile(userId, displayName, bio);
    }

    /** Stores the new avatar (public, square, re-encoded), switches the profile to it, then drops the old one. */
    public UserAccount replaceAvatar(UUID userId, MultipartFile upload) {
        FileResponse stored = files.upload(userId, upload, FilePurpose.AVATAR, FileVisibility.PUBLIC);
        Optional<UUID> previous;
        try {
            previous = users.setAvatar(userId, stored.id());
        } catch (RuntimeException e) {
            files.delete(userId, stored.id()); // do not leave an unlinked upload behind
            throw e;
        }
        previous.ifPresent(old -> deleteQuietly(userId, old));
        return users.getById(userId);
    }

    public UserAccount removeAvatar(UUID userId) {
        users.setAvatar(userId, null).ifPresent(old -> deleteQuietly(userId, old));
        return users.getById(userId);
    }

    private void deleteQuietly(UUID userId, UUID fileId) {
        try {
            files.delete(userId, fileId);
        } catch (RuntimeException e) {
            log.warn("Previous avatar {} could not be removed: {}", fileId, e.getMessage());
        }
    }
}
