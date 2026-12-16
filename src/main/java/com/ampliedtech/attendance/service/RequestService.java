package com.ampliedtech.attendance.service;

import com.ampliedtech.attendance.dto.request.DecisionRequest;
import com.ampliedtech.attendance.dto.request.SubmitCorrectionRequest;
import com.ampliedtech.attendance.dto.request.SubmitLeaveRequest;
import com.ampliedtech.attendance.dto.response.AdminRequestsResponse;
import com.ampliedtech.attendance.dto.response.MyRequestsResponse;
import com.ampliedtech.attendance.entity.User;

/** Leave and attendance corrections: employees ask, admins decide. */
public interface RequestService {

    MyRequestsResponse getOwn(User user);

    void submitLeave(User user, SubmitLeaveRequest request);

    void submitCorrection(User user, SubmitCorrectionRequest request);

    void cancelLeave(User user, String id);

    void cancelCorrection(User user, String id);

    /** @param pending true for requests waiting for a decision, false for the latest decided ones */
    AdminRequestsResponse getForAdmin(boolean pending);

    void decideLeave(String id, DecisionRequest decision, String adminName);

    void decideCorrection(String id, DecisionRequest decision, String adminName);
}
