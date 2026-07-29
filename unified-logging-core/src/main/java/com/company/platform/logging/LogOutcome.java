package com.company.platform.logging;

public enum LogOutcome {
    SUCCESS("success"),
    FAILURE("failure"),
    UNKNOWN("unknown");

    private final String ecsValue;

    LogOutcome(String ecsValue) {
        this.ecsValue = ecsValue;
    }

    public String ecsValue() {
        return ecsValue;
    }
}
