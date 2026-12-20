package com.lifelab.user.mapper;

import com.lifelab.user.dto.UserAccount;
import com.lifelab.user.dto.UserResponse;
import com.lifelab.user.entity.Role;
import com.lifelab.user.entity.User;
import com.lifelab.user.entity.UserProfile;
import java.util.Set;
import java.util.stream.Collectors;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface UserMapper {

    @Mapping(target = "id", source = "user.id")
    @Mapping(target = "roles", source = "user.roles")
    @Mapping(target = "displayName", source = "profile.displayName")
    UserAccount toAccount(User user, UserProfile profile);

    UserResponse toResponse(UserAccount account);

    default Set<String> roleNames(Set<Role> roles) {
        return roles.stream().map(Role::getName).collect(Collectors.toUnmodifiableSet());
    }
}
