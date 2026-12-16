package com.ampliedtech.attendance.service;

import com.ampliedtech.attendance.entity.User;
import com.ampliedtech.attendance.dto.request.UpdateUserRequest;
import com.ampliedtech.attendance.dto.response.AttendanceSummaryResponse;
import com.ampliedtech.attendance.dto.response.AttendanceResponse;
import com.ampliedtech.attendance.dto.response.DeleteUserResponse;
import com.ampliedtech.attendance.dto.response.UpdateUserResponse;
import com.ampliedtech.attendance.dto.response.UserResponse;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.Jwt;

public interface UserService extends UserDetailsService {

    /** Finds or creates a user from JWT and returns the entity. Used by attendance flow. */
    User findOrCreateUserByJwt(Jwt jwt);

    UserResponse getCurrentUser();

    DeleteUserResponse deleteUser(Long id);

    UpdateUserResponse updateUser(Long id, UpdateUserRequest updateData);

    Page<UserResponse> getAllUsers(int page, int size);

    Page<AttendanceResponse> getAllAttendance(int page, int size);

    List<AttendanceSummaryResponse> getCurrentUserAttendance();

    List<UserResponse> searchUsers(String keyword);

    List<AttendanceResponse> getAttendanceByDate(LocalDate date);

    void ensureUserExists(Jwt jwt);
}