package com.dev.quikkkk.modules.user.dto.response;

public record CreateStudentAdminResponse(
        ClientProfileResponse student,
        String email,
        boolean accessSent
) {}