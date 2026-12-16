package am.teamtv.models;

public record ApiSession(
        String accessToken,
        String refreshToken,
        Long subscriberId,
        Long servicePointId,
        String location,
        String tariff,
        int epgBackDays,    // -1 if the login response has no value
        int epgForwardDays  // -1 if the login response has no value
) {}
