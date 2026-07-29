package com.company.platform.logging;

/** Immutable audit fact: actor, action, target, outcome, and controlled summary. */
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
        this.eventId = builder.eventId;
        this.action = EventNames.requireValid(builder.action);
        this.category = EcsEventTaxonomy.requireCategory(builder.category);
        this.type = EcsEventTaxonomy.requireType(builder.type);
        this.outcome = builder.outcome;
        this.actorType = builder.actorType;
        this.actorId = builder.actorId;
        this.targetType = builder.targetType;
        this.targetId = builder.targetId;
        this.reason = builder.reason;
        this.changeSummary = builder.changeSummary;
        this.fields = builder.fields;
    }

    public static Builder builder(String action) { return new Builder(action); }
    public String getEventId() { return eventId; }
    public String getAction() { return action; }
    public String getCategory() { return category; }
    public String getType() { return type; }
    public LogOutcome getOutcome() { return outcome; }
    public String getActorType() { return actorType; }
    public String getActorId() { return actorId; }
    public String getTargetType() { return targetType; }
    public String getTargetId() { return targetId; }
    public String getReason() { return reason; }
    public String getChangeSummary() { return changeSummary; }
    public LogFields getFields() { return fields; }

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

        private Builder(String action) { this.action = action; }
        public Builder eventId(String value) { this.eventId = value; return this; }
        public Builder category(String value) { this.category = value; return this; }
        public Builder type(String value) { this.type = value; return this; }
        public Builder outcome(LogOutcome value) { this.outcome = value == null ? LogOutcome.UNKNOWN : value; return this; }
        public Builder actor(String type, String id) { this.actorType = type; this.actorId = id; return this; }
        public Builder target(String type, String id) { this.targetType = type; this.targetId = id; return this; }
        public Builder reason(String value) { this.reason = value; return this; }
        public Builder changeSummary(String value) { this.changeSummary = value; return this; }
        public Builder fields(LogFields value) { this.fields = value == null ? LogFields.empty() : value; return this; }
        public AuditEvent build() { return new AuditEvent(this); }
    }
}
