package com.company.platform.logging;

public interface RequestIdGenerator {
    String generate();
    boolean isValid(String candidate);
}
