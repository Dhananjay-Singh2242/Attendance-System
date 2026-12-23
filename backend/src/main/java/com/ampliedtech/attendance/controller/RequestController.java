package com.ampliedtech.attendance.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ampliedtech.attendance.dto.request.SubmitCorrectionRequest;
import com.ampliedtech.attendance.dto.request.SubmitLeaveRequest;
import com.ampliedtech.attendance.dto.response.MyRequestsResponse;
import com.ampliedtech.attendance.service.RequestService;
import com.ampliedtech.attendance.service.UserService;
import jakarta.validation.Valid;

/** The signed-in employee's own leave and correction requests. */
@RestController
@RequestMapping("/api/requests")
@PreAuthorize("hasRole('USER')")
public class RequestController {
    private final RequestService requestService;
    private final UserService userService;

    public RequestController(RequestService requestService, UserService userService) {
        this.requestService = requestService;
        this.userService = userService;
    }

    @GetMapping("/me")
    public MyRequestsResponse getOwn(@AuthenticationPrincipal Jwt jwt) {
        return requestService.getOwn(userService.findOrCreateUserByJwt(jwt));
    }

    @PostMapping("/leave")
    @ResponseStatus(HttpStatus.CREATED)
    public void submitLeave(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SubmitLeaveRequest request) {
        requestService.submitLeave(userService.findOrCreateUserByJwt(jwt), request);
    }

    @PostMapping("/corrections")
    @ResponseStatus(HttpStatus.CREATED)
    public void submitCorrection(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SubmitCorrectionRequest request) {
        requestService.submitCorrection(userService.findOrCreateUserByJwt(jwt), request);
    }

    @PostMapping("/leave/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelLeave(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        requestService.cancelLeave(userService.findOrCreateUserByJwt(jwt), id);
    }

    @PostMapping("/corrections/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelCorrection(@AuthenticationPrincipal Jwt jwt, @PathVariable String id) {
        requestService.cancelCorrection(userService.findOrCreateUserByJwt(jwt), id);
    }
}
