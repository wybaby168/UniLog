/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.context.MdcScope;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.regex.Pattern;

/**
 * Validated actor, network-source, and pseudonymous session context for audit events.
 *
 * <p>Callers must pass the client address returned by the trusted UniLog client-address resolver.
 * Raw session identifiers are never retained: {@link Builder#sessionId(String)} immediately replaces
 * the supplied value with a SHA-256 reference suitable only for correlation.</p>
 */
public final class AuditContext {
    private static final Pattern SESSION_REFERENCE = Pattern.compile("sha256:[0-9a-f]{64}");

    private final String actorType;
    private final String actorId;
    private final String sourceAddress;
    private final String sessionReference;

    private AuditContext(Builder builder) {
        this.actorType = requiredSingleLine("actorType", builder.actorType, 64);
        this.actorId = requiredSingleLine("actorId", builder.actorId, 256);
        this.sourceAddress = optionalSingleLine("sourceAddress", builder.sourceAddress, 256);
        this.sessionReference = validateSessionReference(builder.sessionReference);
    }

    /**
     * Starts a context for one authenticated user, administrator, service, or system actor.
     *
     * @param actorType actor classification, such as {@code user}, {@code admin}, or {@code service}
     * @param actorId stable non-secret actor identifier
     * @return context builder
     */
    public static Builder builder(String actorType, String actorId) {
        return new Builder(actorType, actorId);
    }

    /**
     * Produces a one-way correlation reference without retaining the raw session identifier.
     *
     * @param rawSessionId existing session identifier
     * @return lowercase {@code sha256:...} reference
     */
    public static String pseudonymizeSession(String rawSessionId) {
        String value = requiredSingleLine("rawSessionId", rawSessionId, 4096);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(7 + hashed.length * 2);
            result.append("sha256:");
            for (byte item : hashed) {
                int unsigned = item & 0xff;
                if (unsigned < 16) {
                    result.append('0');
                }
                result.append(Integer.toHexString(unsigned));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is required by every supported JVM", impossible);
        }
    }

    /**
     * @return actor classification
     */
    public String getActorType() {
        return actorType;
    }

    /**
     * @return stable actor identifier
     */
    public String getActorId() {
        return actorId;
    }

    /**
     * Returns the stable authenticated user identifier exported to application and access logs.
     *
     * @return actor identifier for {@code user} and {@code admin} actors, otherwise {@code null}
     */
    public String getUserId() {
        return isUserActor() ? actorId : null;
    }

    /**
     * @return trusted client or service source address, or {@code null}
     */
    public String getSourceAddress() {
        return sourceAddress;
    }

    /**
     * @return one-way session reference, or {@code null}
     */
    public String getSessionReference() {
        return sessionReference;
    }

    /**
     * Opens a scoped MDC overlay so application logs emitted inside the scope carry the safe actor,
     * source-address, and pseudonymous session correlation fields.
     *
     * <p>The returned scope must be closed on the same thread. Request and trace identifiers remain
     * owned by the UniLog correlation filter and are not replaced.</p>
     *
     * @return open scope for use with try-with-resources
     */
    public MdcScope openScope() {
        LinkedHashMap<String, String> fields = new LinkedHashMap<String, String>();
        if (isUserActor()) {
            fields.put("user.id", actorId);
        }
        if (sourceAddress != null) {
            fields.put("client.address", sourceAddress);
        }
        if (sessionReference != null) {
            fields.put("session.reference", sessionReference);
        }
        return MdcScope.open(fields);
    }

    private boolean isUserActor() {
        return "user".equalsIgnoreCase(actorType) || "admin".equalsIgnoreCase(actorType);
    }

    static String validateSessionReference(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim();
        if (!SESSION_REFERENCE.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "sessionReference must be a sha256 reference created by AuditContext"
            );
        }
        return normalized;
    }

    private static String optionalSingleLine(String name, String value, int maximumLength) {
        return value == null || value.trim().isEmpty()
            ? null
            : requiredSingleLine(name, value, maximumLength);
    }

    private static String requiredSingleLine(String name, String value, int maximumLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength) {
            throw new IllegalArgumentException(
                name + " must not exceed " + maximumLength + " characters"
            );
        }
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if (Character.isISOControl(character) || character == '\u2028' || character == '\u2029') {
                throw new IllegalArgumentException(name + " must be a single line");
            }
        }
        return normalized;
    }

    /** Builder for a validated {@link AuditContext}. */
    public static final class Builder {
        private final String actorType;
        private final String actorId;
        private String sourceAddress;
        private String sessionReference;

        private Builder(String actorType, String actorId) {
            this.actorType = actorType;
            this.actorId = actorId;
        }

        /**
         * Supplies an address resolved through a trusted network boundary.
         *
         * @param value trusted source address
         * @return this builder
         */
        public Builder sourceAddress(String value) {
            this.sourceAddress = value;
            return this;
        }

        /**
         * Hashes an existing session identifier immediately and retains only the reference.
         *
         * @param value raw existing session identifier
         * @return this builder
         */
        public Builder sessionId(String value) {
            this.sessionReference = pseudonymizeSession(value);
            return this;
        }

        /**
         * Supplies an already pseudonymized session reference.
         *
         * @param value {@code sha256:...} reference
         * @return this builder
         */
        public Builder sessionReference(String value) {
            this.sessionReference = validateSessionReference(value);
            return this;
        }

        /**
         * @return immutable validated context
         */
        public AuditContext build() {
            return new AuditContext(this);
        }
    }
}
