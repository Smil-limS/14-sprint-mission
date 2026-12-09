package com.sprint.mission.discodeit.service;

import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.RoleUpdateRequest;
import com.sprint.mission.discodeit.security.jwt.JwtInformation;
import org.springframework.security.access.prepost.PreAuthorize;

public interface AuthService {

    UserDto initAdmin();

    @PreAuthorize("hasRole('ADMIN')")
    UserDto updateRole(RoleUpdateRequest request);

    // Refresh Token을 검증하고 새 Access/Refresh Token(Rotation)을 발급하는 메서드 선언
    JwtInformation refreshToken(String refreshToken);
}
