package com.sprint.mission.discodeit.security.jwt;

import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class InMemoryJwtRegistry implements JwtRegistry {

    private final Map<UUID, Queue<JwtInformation>> origin = new ConcurrentHashMap<>();
    private final Set<String> accessTokenIndexes = ConcurrentHashMap.newKeySet();
    private final Set<String> refreshTokenIndexes = ConcurrentHashMap.newKeySet();

    private final int maxActiveJwtCount;
    private final JwtTokenProvider jwtTokenProvider;

    public InMemoryJwtRegistry(
        @Value("${discodeit.jwt.max-active-count:1}") int maxActiveJwtCount,
        JwtTokenProvider jwtTokenProvider
    ) {
        this.maxActiveJwtCount = maxActiveJwtCount;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public void registerJwtInformation(JwtInformation jwtInformation) {
        UUID userId = jwtInformation.userDto().id();

        origin.compute(userId, (key, queue) -> {
            if (queue == null) {
                queue = new ConcurrentLinkedQueue<>();
            }

            while (queue.size() >= maxActiveJwtCount) {
                JwtInformation oldest = queue.poll();
                if (oldest != null) {
                    removeTokenIndex(oldest.accessToken(), oldest.refreshToken());
                }
            }

            queue.offer(jwtInformation);
            addTokenIndex(jwtInformation.accessToken(), jwtInformation.refreshToken());
            return queue;
        });
        log.debug("JWT 등록 완료: userId={}", userId);
    }

    @Override
    public void invalidateJwtInformationByUserId(UUID userId) {
        origin.computeIfPresent(userId, (key, queue) -> {
            queue.forEach(jwtInfo ->
                removeTokenIndex(jwtInfo.accessToken(), jwtInfo.refreshToken()));

            queue.clear();

            return null;
        });

        log.debug("JWT 무효화 완료: userId={}", userId);
    }

    @Override
    public boolean hasActiveJwtInformationByUserId(UUID userId) {
        Queue<JwtInformation> queue = origin.get(userId);

        return queue != null && !queue.isEmpty();
    }

    @Override
    public boolean hasActiveJwtInformationByAccessToken(String accessToken) {
        return accessTokenIndexes.contains(accessToken);
    }

    @Override
    public boolean hasActiveJwtInformationByRefreshToken(String refreshToken) {
        return refreshTokenIndexes.contains(refreshToken);
    }

    @Override
    public void rotateJwtInformation(String refreshToken, JwtInformation newJwtInformation) {
        origin.computeIfPresent(newJwtInformation.userDto().id(), (key, queue) -> {
            queue.stream()
                .filter(jwtInfo -> jwtInfo.refreshToken().equals(refreshToken))
                .findFirst()
                .ifPresent(oldJwtInfo -> {
                    removeTokenIndex(oldJwtInfo.accessToken(), oldJwtInfo.refreshToken());

                    queue.remove(oldJwtInfo);

                    JwtInformation rotated = oldJwtInfo.rotate(
                        newJwtInformation.accessToken(),
                        newJwtInformation.refreshToken()
                    );

                    queue.offer(rotated);
                    addTokenIndex(rotated.accessToken(), rotated.refreshToken());
                });
            return queue;
        });

        log.debug("JWT 로테이션 완료: userId={}", newJwtInformation.userDto().id());
    }

    @Scheduled(fixedDelay = 1000 * 60 * 5)
    @Override
    public void clearExpiredJwtInformation() {
        origin.keySet().forEach(userId ->
            origin.computeIfPresent(userId, (key, queue) -> {
                queue.removeIf(jwtInfo -> {
                    boolean isExpired =
                        !jwtTokenProvider.validateAccessToken(jwtInfo.accessToken())
                            && !jwtTokenProvider.validateRefreshToken(jwtInfo.refreshToken());
                    if (isExpired) {
                        removeTokenIndex(jwtInfo.accessToken(), jwtInfo.refreshToken());
                    }
                    return isExpired;
                });

                return queue.isEmpty() ? null : queue;
            })
        );

        log.debug("만료된 JWT 정리 완료");
    }

    private void addTokenIndex(String accessToken, String refreshToken) {
        accessTokenIndexes.add(accessToken);
        refreshTokenIndexes.add(refreshToken);
    }

    private void removeTokenIndex(String accessToken, String refreshToken) {
        accessTokenIndexes.remove(accessToken);
        refreshTokenIndexes.remove(refreshToken);
    }
}
