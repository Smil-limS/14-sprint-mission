package com.sprint.mission.discodeit.controller;

import com.sprint.mission.discodeit.controller.api.AuthApi;
import com.sprint.mission.discodeit.dto.data.JwtDto;
import com.sprint.mission.discodeit.dto.data.UserDto;
import com.sprint.mission.discodeit.dto.request.RoleUpdateRequest;
import com.sprint.mission.discodeit.security.jwt.JwtInformation;
import com.sprint.mission.discodeit.security.jwt.JwtTokenProvider;
import com.sprint.mission.discodeit.service.AuthService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
    private final JwtTokenProvider jwtTokenProvider;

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
    @PostMapping(path = "refresh")
    public ResponseEntity<JwtDto> refresh(
        @CookieValue(value = JwtTokenProvider.REFRESH_TOKEN_COOKIE_NAME, required = false)
        String refreshToken,
        HttpServletResponse response
    ) {
        log.info("토큰 재발급 요청");

        JwtInformation jwtInformation = authService.refreshToken(refreshToken);

        Cookie refreshCookie = jwtTokenProvider.generateRefreshTokenCookie(
            jwtInformation.refreshToken());
        response.addCookie(refreshCookie);

        JwtDto jwtDto = new JwtDto(jwtInformation.userDto(), jwtInformation.accessToken());
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(jwtDto);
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
