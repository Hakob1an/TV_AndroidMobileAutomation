package am.teamtv.models;

public record ApiSession(
        String accessToken,
        String refreshToken,
        Long subscriberId,
        Long servicePointId,
        String location,
        String tariff
) {}
