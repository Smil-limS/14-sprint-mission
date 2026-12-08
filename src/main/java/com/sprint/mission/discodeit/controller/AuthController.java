package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.AuthApi;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.RoleUpdateRequest;
import com.sprint.mission.discodeit.security.DiscodeitUserDetails;
import com.sprint.mission.discodeit.service.AuthService;
import com.sprint.mission.discodeit.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/auth")
public class AuthController implements AuthApi {

    private final AuthService authService;
    private final UserService userService;

    @Override
    @GetMapping(path = "csrf-token")
    public ResponseEntity<Void> getCsrfToken(CsrfToken csrfToken) {
        String tokenValue = csrfToken.getToken();
        log.debug("CSRF 토큰 요청: {}", tokenValue);
        return ResponseEntity
            .status(HttpStatus.NON_AUTHORITATIVE_INFORMATION)
            .build();
    }

    @Override
    @GetMapping(path = "me")
    public ResponseEntity<UserDto> me(
        @AuthenticationPrincipal DiscodeitUserDetails userDetails
    ) {
        log.debug("현재 사용자 정보 조회 요청: {}", userDetails);

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        UserDto userDto = userService.find(userDetails.getUserDto().id());
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(userDto);
    }

    @Override
    @PutMapping(path = "role")
    public ResponseEntity<UserDto> updateRole(@RequestBody @Valid RoleUpdateRequest request) {
        log.info("권한 수정 요청: {}", request);
        UserDto updatedUser = authService.updateRole(request);
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(updatedUser);
    }
}
