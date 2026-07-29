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

/**
 * Immutable security or compliance audit fact.
 *
 * <p>An audit fact captures a stable action, ECS taxonomy, actor, target, outcome, reason, and a
 * controlled change summary. It intentionally avoids free-form object serialization and is emitted
 * through the dedicated synchronous audit channel.</p>
 */
public final class AuditEvent {
    private final String eventId;
    private final String action;
    private final String category;
    private final String type;
    private final LogOutcome outcome;
    private final String actorType;
    private final String actorId;
    private final String targetType;
    private final String targetId;
    private final String reason;
    private final String changeSummary;
    private final LogFields fields;

    private AuditEvent(Builder builder) {
        this.eventId = optionalBounded("eventId", builder.eventId, 128);
        this.action = EventNames.requireValid(builder.action);
        this.category = EcsEventTaxonomy.requireCategory(builder.category);
        this.type = EcsEventTaxonomy.requireType(builder.type);
        this.outcome = builder.outcome == null ? LogOutcome.UNKNOWN : builder.outcome;
        requirePair("actor", builder.actorType, builder.actorId);
        requirePair("target", builder.targetType, builder.targetId);
        this.actorType = optionalBounded("actorType", builder.actorType, 64);
        this.actorId = optionalBounded("actorId", builder.actorId, 256);
        this.targetType = optionalBounded("targetType", builder.targetType, 64);
        this.targetId = optionalBounded("targetId", builder.targetId, 256);
        this.reason = optionalBounded("reason", builder.reason, 1024);
        this.changeSummary = optionalBounded("changeSummary", builder.changeSummary, 4096);
        this.fields = builder.fields == null ? LogFields.empty() : builder.fields;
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
     * @return caller-supplied event identifier, or {@code null} when one should be generated
     */
    public String getEventId() {
        return eventId;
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
     * @return actor type, or {@code null}
     */
    public String getActorType() {
        return actorType;
    }

    /**
     * @return actor identifier, or {@code null}
     */
    public String getActorId() {
        return actorId;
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

    private static void requirePair(String name, String type, String id) {
        if ((isBlank(type) && !isBlank(id)) || (!isBlank(type) && isBlank(id))) {
            throw new IllegalArgumentException(name + " type and id must be supplied together");
        }
    }

    private static String optionalBounded(String name, String value, int maxLength) {
        if (isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(name + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    /** Builder for one immutable {@link AuditEvent}. */
    public static final class Builder {
        private String eventId;
        private final String action;
        private String category = "configuration";
        private String type = "change";
        private LogOutcome outcome = LogOutcome.UNKNOWN;
        private String actorType;
        private String actorId;
        private String targetType;
        private String targetId;
        private String reason;
        private String changeSummary;
        private LogFields fields = LogFields.empty();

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
         * Supplies the operation outcome.
         *
         * @param value operation outcome; {@code null} becomes {@link LogOutcome#UNKNOWN}
         * @return this builder
         */
        public Builder outcome(LogOutcome value) {
            this.outcome = value == null ? LogOutcome.UNKNOWN : value;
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
         * Validates and creates the immutable audit event.
         *
         * @return immutable event
         */
        public AuditEvent build() {
            return new AuditEvent(this);
        }
    }
}
