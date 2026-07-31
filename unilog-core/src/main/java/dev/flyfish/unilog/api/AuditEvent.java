/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.api;

import dev.flyfish.unilog.internal.EcsEventTaxonomy;
import dev.flyfish.unilog.internal.EventNames;

import java.time.Instant;
import java.util.UUID;

/**
 * Immutable security or compliance audit fact.
 *
 * <p>An audit fact captures a stable action, ECS taxonomy, actor, target, outcome, reason, and a
 * controlled change summary. It intentionally avoids free-form object serialization and is emitted
 * through the dedicated synchronous audit channel.</p>
 */
public final class AuditEvent {
    private final String eventId;
    private final Instant occurredAt;
    private final String action;
    private final String category;
    private final String type;
    private final LogOutcome outcome;
    private final String actorType;
    private final String actorId;
    private final String sourceAddress;
    private final String sessionReference;
    private final String targetType;
    private final String targetId;
    private final String description;
    private final String reason;
    private final String changeSummary;
    private final LogFields identityFields;
    private final LogFields fields;
    private final LogFields requestFields;
    private final LogFields responseFields;

    private AuditEvent(Builder builder) {
        this.eventId = builder.eventId == null
            ? UUID.randomUUID().toString()
            : requiredBounded("eventId", builder.eventId, 128);
        this.occurredAt = builder.occurredAt == null ? Instant.now() : builder.occurredAt;
        this.action = EventNames.requireValid(builder.action);
        this.category = EcsEventTaxonomy.requireCategory(builder.category);
        this.type = EcsEventTaxonomy.requireType(builder.type);
        this.outcome = requireOutcome(builder.outcome);
        this.actorType = requiredBounded("actorType", builder.actorType, 64);
        this.actorId = requiredBounded("actorId", builder.actorId, 256);
        this.sourceAddress = optionalBounded("sourceAddress", builder.sourceAddress, 256);
        this.sessionReference = AuditContext.validateSessionReference(builder.sessionReference);
        requirePair("target", builder.targetType, builder.targetId);
        this.targetType = optionalBounded("targetType", builder.targetType, 64);
        this.targetId = optionalBounded("targetId", builder.targetId, 256);
        this.description = requiredBounded("description", builder.description, 2048);
        this.reason = optionalBounded("reason", builder.reason, 1024);
        this.changeSummary = optionalBounded("changeSummary", builder.changeSummary, 4096);
        this.identityFields = builder.identityFields == null
            ? LogFields.empty()
            : builder.identityFields;
        this.fields = builder.fields == null ? LogFields.empty() : builder.fields;
        this.requestFields = builder.requestFields == null
            ? LogFields.empty()
            : builder.requestFields;
        this.responseFields = builder.responseFields == null
            ? LogFields.empty()
            : builder.responseFields;
    }

    /**
     * Creates a builder for a stable audit action.
     *
     * @param action lowercase dot-separated action name
     * @return a new builder
     */
    public static Builder builder(String action) {
        return new Builder(action);
    }

    /**
     * Creates a builder using an application-owned type-safe event catalog.
     *
     * @param action stable audit action catalog entry
     * @return a new builder
     */
    public static Builder builder(LogEventName action) {
        if (action == null) {
            throw new IllegalArgumentException("action must not be null");
        }
        return builder(action.value());
    }

    /**
     * Creates a builder for a standard audit action and applies its ECS taxonomy defaults.
     *
     * @param action standard audit action
     * @return a new builder with category and type selected
     */
    public static Builder builder(StandardAuditAction action) {
        if (action == null) {
            throw new IllegalArgumentException("action must not be null");
        }
        return builder(action.value())
            .category(action.category())
            .type(action.type());
    }

    /**
     * @return stable caller-supplied or generated event identifier
     */
    public String getEventId() {
        return eventId;
    }

    /**
     * @return immutable UTC event occurrence time
     */
    public Instant getOccurredAt() {
        return occurredAt;
    }

    /**
     * @return stable lowercase dot-separated audit action
     */
    public String getAction() {
        return action;
    }

    /**
     * @return ECS event category
     */
    public String getCategory() {
        return category;
    }

    /**
     * @return ECS event type
     */
    public String getType() {
        return type;
    }

    /**
     * @return normalized operation outcome
     */
    public LogOutcome getOutcome() {
        return outcome;
    }

    /**
     * @return required actor type
     */
    public String getActorType() {
        return actorType;
    }

    /**
     * @return required actor identifier
     */
    public String getActorId() {
        return actorId;
    }

    /**
     * @return trusted direct or proxy-resolved source address, or {@code null}
     */
    public String getSourceAddress() {
        return sourceAddress;
    }

    /**
     * @return one-way pseudonymous session reference, or {@code null}
     */
    public String getSessionReference() {
        return sessionReference;
    }

    /**
     * @return target type, or {@code null}
     */
    public String getTargetType() {
        return targetType;
    }

    /**
     * @return target identifier, or {@code null}
     */
    public String getTargetId() {
        return targetId;
    }

    /**
     * @return controlled human-readable operation description
     */
    public String getDescription() {
        return description;
    }

    /**
     * @return approved business reason or ticket reference, or {@code null}
     */
    public String getReason() {
        return reason;
    }

    /**
     * @return controlled change summary, or {@code null}
     */
    public String getChangeSummary() {
        return changeSummary;
    }

    /**
     * @return additional governed application fields
     */
    public LogFields getFields() {
        return fields;
    }

    /**
     * @return governed business identity fields inherited from the audit context
     */
    public LogFields getIdentityFields() {
        return identityFields;
    }

    /**
     * Returns the explicitly selected business request snapshot for this audit event.
     *
     * <p>An empty value means no request snapshot is recorded. UniLog never reads an HTTP request
     * body automatically.</p>
     *
     * @return governed request fields
     */
    public LogFields getRequestFields() {
        return requestFields;
    }

    /**
     * Returns the explicitly selected business response snapshot for this audit event.
     *
     * <p>An empty value means no response snapshot is recorded. UniLog never reads an HTTP response
     * body automatically.</p>
     *
     * @return governed response fields
     */
    public LogFields getResponseFields() {
        return responseFields;
    }

    private static void requirePair(String name, String type, String id) {
        if ((isBlank(type) && !isBlank(id)) || (!isBlank(type) && isBlank(id))) {
            throw new IllegalArgumentException(name + " type and id must be supplied together");
        }
    }

    private static String optionalBounded(String name, String value, int maxLength) {
        if (isBlank(value)) {
            return null;
        }
        return requiredBounded(name, value, maxLength);
    }

    private static String requiredBounded(String name, String value, int maxLength) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(name + " must not exceed " + maxLength + " characters");
        }
        for (int index = 0; index < trimmed.length(); index++) {
            char character = trimmed.charAt(index);
            if (Character.isISOControl(character) || character == '\u2028' || character == '\u2029') {
                throw new IllegalArgumentException(name + " must be a single line");
            }
        }
        return trimmed;
    }

    private static LogOutcome requireOutcome(LogOutcome value) {
        if (value == null || value == LogOutcome.UNKNOWN) {
            throw new IllegalArgumentException("outcome must be SUCCESS or FAILURE");
        }
        return value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Builder for one immutable {@link AuditEvent}. */
    public static final class Builder {
        private String eventId;
        private Instant occurredAt;
        private final String action;
        private String category = "configuration";
        private String type = "change";
        private LogOutcome outcome;
        private String actorType;
        private String actorId;
        private String sourceAddress;
        private String sessionReference;
        private String targetType;
        private String targetId;
        private String description;
        private String reason;
        private String changeSummary;
        private LogFields identityFields = LogFields.empty();
        private LogFields fields = LogFields.empty();
        private LogFields requestFields = LogFields.empty();
        private LogFields responseFields = LogFields.empty();

        private Builder(String action) {
            this.action = action;
        }

        /**
         * Supplies a stable externally generated event identifier.
         *
         * @param value event identifier
         * @return this builder
         */
        public Builder eventId(String value) {
            this.eventId = value;
            return this;
        }

        /**
         * Supplies the original UTC occurrence time for delayed or replayed publication.
         *
         * @param value event occurrence time; {@code null} uses the build time
         * @return this builder
         */
        public Builder occurredAt(Instant value) {
            this.occurredAt = value;
            return this;
        }

        /**
         * Selects an ECS event category.
         *
         * @param value ECS category
         * @return this builder
         */
        public Builder category(String value) {
            this.category = value;
            return this;
        }

        /**
         * Selects an ECS event category without a raw string.
         *
         * @param value ECS category
         * @return this builder
         */
        public Builder category(AuditCategory value) {
            if (value == null) {
                throw new IllegalArgumentException("audit category must not be null");
            }
            return category(value.ecsValue());
        }

        /**
         * Selects an ECS event type.
         *
         * @param value ECS type
         * @return this builder
         */
        public Builder type(String value) {
            this.type = value;
            return this;
        }

        /**
         * Selects an ECS event type without a raw string.
         *
         * @param value ECS type
         * @return this builder
         */
        public Builder type(AuditType value) {
            if (value == null) {
                throw new IllegalArgumentException("audit type must not be null");
            }
            return type(value.ecsValue());
        }

        /**
         * Supplies the operation outcome.
         *
         * @param value required operation outcome; must be {@link LogOutcome#SUCCESS} or
         *              {@link LogOutcome#FAILURE}
         * @return this builder
         */
        public Builder outcome(LogOutcome value) {
            this.outcome = value;
            return this;
        }

        /**
         * Identifies the principal or system that performed the action.
         *
         * @param actorType actor classification, for example {@code user} or {@code service}
         * @param actorId stable actor identifier
         * @return this builder
         */
        public Builder actor(String actorType, String actorId) {
            this.actorType = actorType;
            this.actorId = actorId;
            return this;
        }

        /**
         * Identifies the principal using a common type-safe actor classification.
         *
         * @param actorType common actor classification
         * @param actorId stable actor identifier
         * @return this builder
         */
        public Builder actor(AuditActorType actorType, String actorId) {
            if (actorType == null) {
                throw new IllegalArgumentException("actorType must not be null");
            }
            return actor(actorType.value(), actorId);
        }

        /**
         * Applies a validated actor, source address, and pseudonymous session context.
         *
         * @param value audit context
         * @return this builder
         */
        public Builder context(AuditContext value) {
            if (value == null) {
                throw new IllegalArgumentException("audit context must not be null");
            }
            this.actorType = value.getActorType();
            this.actorId = value.getActorId();
            this.sourceAddress = value.getSourceAddress();
            this.sessionReference = value.getSessionReference();
            this.identityFields = LogFields.builder()
                .putAll(value.getIdentityFields())
                .build();
            return this;
        }

        /**
         * Supplies the trusted direct or proxy-resolved source address.
         *
         * @param value source address
         * @return this builder
         */
        public Builder sourceAddress(String value) {
            this.sourceAddress = value;
            return this;
        }

        /**
         * Supplies a one-way pseudonymous session reference.
         *
         * @param value value created by {@link AuditContext#pseudonymizeSession(String)}
         * @return this builder
         */
        public Builder sessionReference(String value) {
            this.sessionReference = value;
            return this;
        }

        /**
         * Identifies the resource affected by the action.
         *
         * @param targetType target classification, for example {@code role} or {@code document}
         * @param targetId stable target identifier
         * @return this builder
         */
        public Builder target(String targetType, String targetId) {
            this.targetType = targetType;
            this.targetId = targetId;
            return this;
        }

        /**
         * Supplies a controlled description of what the operation did.
         *
         * @param value non-sensitive operation description
         * @return this builder
         */
        public Builder description(String value) {
            this.description = value;
            return this;
        }

        /**
         * Supplies an approved reason, ticket, or authorization reference.
         *
         * @param value audit reason
         * @return this builder
         */
        public Builder reason(String value) {
            this.reason = value;
            return this;
        }

        /**
         * Supplies a controlled summary of the state change without embedding raw payloads.
         *
         * @param value change summary
         * @return this builder
         */
        public Builder changeSummary(String value) {
            this.changeSummary = value;
            return this;
        }

        /**
         * Supplies additional governed application fields.
         *
         * @param value additional fields; {@code null} becomes empty
         * @return this builder
         */
        public Builder fields(LogFields value) {
            this.fields = value == null ? LogFields.empty() : value;
            return this;
        }

        /**
         * Records an explicitly selected, privacy-reviewed business request snapshot.
         *
         * <p>This method does not inspect or serialize an HTTP request. The caller chooses every
         * field, and the normal UniLog key, type, length, count, and secret-redaction policy is
         * applied during publication.</p>
         *
         * @param value approved business request fields; {@code null} becomes empty
         * @return this builder
         */
        public Builder requestFields(LogFields value) {
            this.requestFields = value == null ? LogFields.empty() : value;
            return this;
        }

        /**
         * Records an explicitly selected, privacy-reviewed business response snapshot.
         *
         * <p>This method does not inspect or serialize an HTTP response. The caller chooses every
         * field, and the normal UniLog key, type, length, count, and secret-redaction policy is
         * applied during publication.</p>
         *
         * @param value approved business response fields; {@code null} becomes empty
         * @return this builder
         */
        public Builder responseFields(LogFields value) {
            this.responseFields = value == null ? LogFields.empty() : value;
            return this;
        }

        /**
         * Validates and creates the immutable audit event.
         *
         * @return immutable event
         */
        public AuditEvent build() {
            return new AuditEvent(this);
        }
    }
}
