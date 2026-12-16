package com.ampliedtech.attendance.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ampliedtech.attendance.dto.request.DecisionRequest;
import com.ampliedtech.attendance.dto.response.AdminRequestsResponse;
import com.ampliedtech.attendance.service.RequestService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/requests")
public class AdminRequestController {
    private final RequestService requestService;

    public AdminRequestController(RequestService requestService) {
        this.requestService = requestService;
    }

    @GetMapping
    public AdminRequestsResponse getRequests(@RequestParam(defaultValue = "true") boolean pending) {
        return requestService.getForAdmin(pending);
    }

    @PostMapping("/leave/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decideLeave(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
            @Valid @RequestBody DecisionRequest decision) {
        requestService.decideLeave(id, decision, adminName(jwt));
    }

    @PostMapping("/corrections/{id}/decision")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void decideCorrection(@AuthenticationPrincipal Jwt jwt, @PathVariable String id,
            @Valid @RequestBody DecisionRequest decision) {
        requestService.decideCorrection(id, decision, adminName(jwt));
    }

    private static String adminName(Jwt jwt) {
        String name = jwt.getClaimAsString("name");
        return name != null && !name.isBlank() ? name : jwt.getClaimAsString("preferred_username");
    }
}
