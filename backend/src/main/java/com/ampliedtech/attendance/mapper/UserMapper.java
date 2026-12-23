package com.ampliedtech.attendance.mapper;

import java.util.Collections;
import java.util.List;

import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.dto.response.UpdateUserResponse;
import com.ampliedtech.attendance.dto.response.UserResponse;

public class UserMapper {
    private UserMapper() {
    }

    public static UserResponse toResponse(User user) {

        List<String> roles = user.getRole() != null
                ? List.of(user.getRole().name())
                : Collections.emptyList();

        return new UserResponse(
                user.getId(),
                user.getKeycloakId(),
                user.getEmail(),
                user.getName(),
                roles);
    }

    public static UpdateUserResponse toUpdateResponse(User user) {
        UpdateUserResponse res = new UpdateUserResponse();
        res.setId(user.getId());
        res.setEmail(user.getEmail());
        res.setName(user.getName());
        res.setMessage("User Updated");
        return res;
    }
}
