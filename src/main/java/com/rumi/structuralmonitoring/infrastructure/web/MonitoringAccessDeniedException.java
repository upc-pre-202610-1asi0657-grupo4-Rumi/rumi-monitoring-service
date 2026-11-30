package com.rumi.structuralmonitoring.infrastructure.web;

/**
 * The signed-in user may not read the readings of the building (403): the building is not in its token, or the user
 * is not its administrator.
 */
public class MonitoringAccessDeniedException extends RuntimeException {

    public MonitoringAccessDeniedException(String message) {
        super(message);
    }
}
