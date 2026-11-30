package com.rumi.structuralmonitoring.infrastructure.web;

import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The user that rumi-api-gateway forwards in X-User-Id, X-Role and X-Building-Id after validating the JWT. The rules
 * of T11 (the same in every service):
 * <ul>
 *   <li>no identity, or a malformed one: 401 (the resolver);</li>
 *   <li>a building named by the request (query) that is not in the token: 403, checked before reading the database,
 *       so the answer does not tell whether the building exists;</li>
 *   <li>the readings of a building are for its ADMINISTRATOR only (403 for a RESIDENT or any other role).</li>
 * </ul>
 */
record GatewayUser(UUID userId, String role, Set<UUID> buildingIds) {

    static final String USER_ID_HEADER = "X-User-Id";
    static final String ROLE_HEADER = "X-Role";
    static final String BUILDING_IDS_HEADER = "X-Building-Id";
    static final String ADMINISTRATOR = "ADMINISTRATOR";

    GatewayUser {
        buildingIds = Set.copyOf(buildingIds);
    }

    static GatewayUser from(String userIdHeader, String roleHeader, String buildingIdsHeader) {
        return new GatewayUser(parseUserId(userIdHeader), roleHeader == null ? "" : roleHeader.trim(),
                parseBuildingIds(buildingIdsHeader));
    }

    /** The ADMINISTRATOR of that building: 403 otherwise, without reading the database. */
    void requireAdministratorOf(UUID buildingId) {
        if (!ADMINISTRATOR.equals(role)) {
            throw new MonitoringAccessDeniedException("Only the administrator of the building can read its readings");
        }
        if (!buildingIds.contains(buildingId)) {
            throw new MonitoringAccessDeniedException("You do not belong to building " + buildingId);
        }
    }

    private static UUID parseUserId(String header) {
        if (header == null || header.isBlank()) {
            throw new MissingGatewayIdentityException();
        }
        try {
            UUID userId = UUID.fromString(header.trim());
            if (!userId.toString().equalsIgnoreCase(header.trim())) {
                throw new MissingGatewayIdentityException();
            }
            return userId;
        } catch (IllegalArgumentException malformed) {
            throw new MissingGatewayIdentityException();
        }
    }

    private static Set<UUID> parseBuildingIds(String header) {
        if (header == null || header.isBlank()) {
            return Set.of();
        }
        try {
            return Arrays.stream(header.split(","))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .map(UUID::fromString)
                    .collect(Collectors.toUnmodifiableSet());
        } catch (IllegalArgumentException malformed) {
            throw new MissingGatewayIdentityException();
        }
    }
}
