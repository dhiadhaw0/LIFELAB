package com.lifelab.user.mapper;

import com.lifelab.storage.dto.FileUrls;
import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.dto.UserResponse;
import com.lifelab.user.entity.Role;
import com.lifelab.user.entity.User;
import com.lifelab.user.entity.UserProfile;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(imports = FileUrls.class)
public interface UserMapper {

    @Mapping(target = "id", source = "user.id")
    @Mapping(target = "roles", source = "user.roles")
    @Mapping(target = "createdAt", source = "user.createdAt")
    @Mapping(target = "displayName", source = "profile.displayName")
    @Mapping(target = "bio", source = "profile.bio")
    @Mapping(target = "avatarFileId", source = "profile.avatarFileId")
    @Mapping(target = "publicProfile", source = "profile.publicProfile")
    UserAccount toAccount(User user, UserProfile profile);

    @Mapping(target = "avatarUrl", expression = "java(FileUrls.of(account.avatarFileId()))")
    UserResponse toResponse(UserAccount account);

    default Set<String> roleNames(Set<Role> roles) {
        return roles.stream().map(Role::getName).collect(Collectors.toUnmodifiableSet());
    }
}
