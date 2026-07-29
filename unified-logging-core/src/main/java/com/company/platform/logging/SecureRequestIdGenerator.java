package com.company.platform.logging;

import java.util.UUID;
import java.util.regex.Pattern;

public final class SecureRequestIdGenerator implements RequestIdGenerator {
    private static final Pattern SAFE = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{7,127}");

    @Override
    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    @Override
    public boolean isValid(String candidate) {
        return candidate != null && SAFE.matcher(candidate).matches();
    }
}
