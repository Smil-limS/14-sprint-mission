package com.sprint.mission.discodeit.security.jwt;

import com.sprint.mission.discodeit.dto.data.UserDto;

public record JwtInformation(
    UserDto userDto,
    String accessToken,
    String refreshToken
) {

    public JwtInformation rotate(String newAccessToken, String newRefreshToken) {
        return new JwtInformation(this.userDto, newAccessToken, newRefreshToken);
    }
}
