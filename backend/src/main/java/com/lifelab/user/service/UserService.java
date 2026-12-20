package com.lifelab.user.service;

import com.lifelab.common.exception.ConflictException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.entity.Role;
import com.lifelab.user.entity.User;
import com.lifelab.user.entity.UserProfile;
import com.lifelab.user.mapper.UserMapper;
import com.lifelab.user.repository.RoleRepository;
import com.lifelab.user.repository.UserProfileRepository;
import com.lifelab.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The user module's public API for other modules. Entities never leave this package. */
@Service
public class UserService {

    private final UserRepository users;
    private final UserProfileRepository profiles;
    private final RoleRepository roles;
    private final UserMapper mapper;
    private final Clock clock;

    public UserService(
            UserRepository users,
            UserProfileRepository profiles,
            RoleRepository roles,
            UserMapper mapper,
            Clock clock) {
        this.users = users;
        this.profiles = profiles;
        this.roles = roles;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findByEmail(String normalizedEmail) {
        return users.findByEmail(normalizedEmail).map(this::toAccount);
    }

    @Transactional(readOnly = true)
    public Optional<UserAccount> findById(UUID id) {
        return users.findById(id).map(this::toAccount);
    }

    @Transactional(readOnly = true)
    public UserAccount getById(UUID id) {
        return findById(id).orElseThrow(() -> ResourceNotFoundException.of("User"));
    }

    /** Creates an unverified account with the USER role and its profile in one transaction. */
    @Transactional
    public UserAccount createUser(String normalizedEmail, String passwordHash, String displayName) {
        if (users.findByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("An account with this email already exists");
        }
        Role userRole = roles.findByName("USER").orElseThrow(() -> new IllegalStateException("USER role missing"));
        User user = users.saveAndFlush(new User(normalizedEmail, passwordHash, Set.of(userRole)));
        UserProfile profile = profiles.save(new UserProfile(user.getId(), displayName));
        return mapper.toAccount(user, profile);
    }

    @Transactional
    public UserAccount updateProfile(UUID userId, String displayName, String bio) {
        UserProfile profile = profileOf(userId);
        profile.setDisplayName(displayName.trim());
        profile.setBio(bio == null || bio.isBlank() ? null : bio.trim());
        return mapper.toAccount(load(userId), profile);
    }

    @Transactional
    public UserAccount setPublicProfile(UUID userId, boolean publicProfile) {
        UserProfile profile = profileOf(userId);
        profile.setPublicProfile(publicProfile);
        return mapper.toAccount(load(userId), profile);
    }

    /** Points the profile at {@code fileId} (or clears it) and returns the previous avatar file, if any. */
    @Transactional
    public Optional<UUID> setAvatar(UUID userId, UUID fileId) {
        UserProfile profile = profileOf(userId);
        Optional<UUID> previous = Optional.ofNullable(profile.getAvatarFileId());
        profile.setAvatarFileId(fileId);
        return previous;
    }

    /** Hard delete; every owned row goes with it through ON DELETE CASCADE. */
    @Transactional
    public void deleteUser(UUID userId) {
        users.delete(load(userId));
    }

    @Transactional
    public void markEmailVerified(UUID userId) {
        load(userId).setEmailVerified(true);
    }

    @Transactional
    public void updatePassword(UUID userId, String newPasswordHash) {
        load(userId).setPasswordHash(newPasswordHash);
    }

    @Transactional
    public void recordLogin(UUID userId) {
        load(userId).setLastLoginAt(Instant.now(clock));
    }

    private UserProfile profileOf(UUID userId) {
        return profiles.findByUserId(userId).orElseThrow(() -> ResourceNotFoundException.of("User"));
    }

    private User load(UUID userId) {
        return users.findById(userId).orElseThrow(() -> ResourceNotFoundException.of("User"));
    }

    private UserAccount toAccount(User user) {
        UserProfile profile = profiles.findByUserId(user.getId()).orElseThrow();
        return mapper.toAccount(user, profile);
    }
}
