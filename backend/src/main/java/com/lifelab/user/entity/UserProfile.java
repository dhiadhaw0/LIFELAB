package com.lifelab.user.entity;

import com.lifelab.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "user_profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserProfile extends BaseEntity {

    @Column(name = "user_id", nullable = false, updatable = false, unique = true)
    private UUID userId;

    @Setter
    @Column(name = "display_name", nullable = false, length = 80)
    private String displayName;

    @Setter
    @Column(length = 500)
    private String bio;

    /** Plain id (no JPA relation): the file belongs to the storage module. */
    @Setter
    @Column(name = "avatar_file_id")
    private UUID avatarFileId;

    /** Opt-in: a profile is private until its owner makes it public. */
    @Setter
    @Column(name = "public_profile", nullable = false)
    private boolean publicProfile;

    public UserProfile(UUID userId, String displayName) {
        this.userId = userId;
        this.displayName = displayName;
    }
}
