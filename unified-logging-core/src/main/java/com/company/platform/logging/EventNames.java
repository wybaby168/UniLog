package com.company.platform.logging;

import java.util.regex.Pattern;

final class EventNames {
    private static final Pattern EVENT_NAME = Pattern.compile("[a-z0-9]+(?:\\.[a-z0-9]+)*");

    private EventNames() {
    }

    static String requireValid(String value) {
        if (value == null || !EVENT_NAME.matcher(value).matches()) {
            throw new IllegalArgumentException(
                "Event name must use lowercase dot notation, for example order.created: " + value
            );
        }
        return value;
    }
}
