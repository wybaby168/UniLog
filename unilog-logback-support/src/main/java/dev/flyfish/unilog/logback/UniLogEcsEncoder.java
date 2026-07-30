/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.logback;

import ch.qos.logback.classic.pattern.ThrowableProxyConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.classic.spi.ThrowableProxy;
import ch.qos.logback.core.encoder.EncoderBase;
import co.elastic.logging.AdditionalField;
import co.elastic.logging.EcsJsonSerializer;
import co.elastic.logging.JsonUtils;
import dev.flyfish.unilog.security.MdcExportPolicy;
import org.slf4j.Marker;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Logback encoder that emits ECS-compatible NDJSON while applying UniLog's MDC export policy.
 *
 * <p>The Elastic serializer is retained for ECS field and exception compatibility, but the raw MDC
 * map is never delegated directly. Only fields selected and sanitized by {@link MdcExportPolicy}
 * are written to the event.</p>
 */
public final class UniLogEcsEncoder extends EncoderBase<ILoggingEvent> {
    private static final Charset UTF_8 = Charset.forName("UTF-8");

    private final ThrowableProxyConverter throwableConverter = new ThrowableProxyConverter();
    private final List<AdditionalField> additionalFields = new ArrayList<AdditionalField>();
    private final MdcExportPolicy mdcExportPolicy = new MdcExportPolicy();

    private String serviceName;
    private String serviceVersion;
    private String serviceEnvironment;
    private String serviceNodeName;
    private String eventDataset;
    private boolean includeMarkers;
    private boolean includeOrigin;
    private boolean stackTraceAsArray;

    @Override
    public void start() {
        throwableConverter.setContext(getContext());
        throwableConverter.start();
        eventDataset = EcsJsonSerializer.computeEventDataset(eventDataset, serviceName);
        super.start();
    }

    @Override
    public void stop() {
        throwableConverter.stop();
        super.stop();
    }

    @Override
    public byte[] encode(ILoggingEvent event) {
        StringBuilder builder = new StringBuilder(512);
        EcsJsonSerializer.serializeObjectStart(builder, event.getTimeStamp());
        EcsJsonSerializer.serializeLogLevel(builder, event.getLevel().toString());
        EcsJsonSerializer.serializeFormattedMessage(builder, event.getFormattedMessage());
        EcsJsonSerializer.serializeEcsVersion(builder);
        EcsJsonSerializer.serializeServiceName(builder, serviceName);
        EcsJsonSerializer.serializeServiceVersion(builder, serviceVersion);
        EcsJsonSerializer.serializeServiceEnvironment(builder, serviceEnvironment);
        EcsJsonSerializer.serializeServiceNodeName(builder, serviceNodeName);
        EcsJsonSerializer.serializeEventDataset(builder, eventDataset);
        EcsJsonSerializer.serializeThreadName(builder, event.getThreadName());
        EcsJsonSerializer.serializeLoggerName(builder, event.getLoggerName());
        EcsJsonSerializer.serializeAdditionalFields(builder, additionalFields);
        serializeMdc(builder, event.getMDCPropertyMap());
        serializeMarkers(builder, event.getMarker());
        serializeOrigin(builder, event);
        serializeThrowable(builder, event);
        EcsJsonSerializer.serializeObjectEnd(builder);
        return builder.toString().getBytes(UTF_8);
    }

    @Override
    public byte[] headerBytes() {
        return null;
    }

    @Override
    public byte[] footerBytes() {
        return null;
    }

    private void serializeMdc(StringBuilder builder, Map<String, String> context) {
        Map<String, String> selected = mdcExportPolicy.select(context);
        for (Map.Entry<String, String> entry : selected.entrySet()) {
            serializeMdcEntry(builder, entry.getKey(), entry.getValue());
        }
    }

    private void serializeMdcEntry(StringBuilder builder, String key, String value) {
        if (!MdcExportPolicy.isNumericField(key)) {
            EcsJsonSerializer.serializeMdcEntry(builder, key, value);
            return;
        }
        builder.append('"');
        JsonUtils.quoteAsString(key, builder);
        builder.append("\":").append(value).append(',');
    }

    private void serializeMarkers(StringBuilder builder, Marker marker) {
        if (!includeMarkers || marker == null) {
            return;
        }
        EcsJsonSerializer.serializeTagStart(builder);
        serializeMarker(builder, marker);
        EcsJsonSerializer.serializeTagEnd(builder);
    }

    private void serializeMarker(StringBuilder builder, Marker marker) {
        EcsJsonSerializer.serializeSingleTag(builder, marker.getName());
        Iterator<Marker> children = marker.iterator();
        while (children.hasNext()) {
            serializeMarker(builder, children.next());
        }
    }

    private void serializeOrigin(StringBuilder builder, ILoggingEvent event) {
        if (!includeOrigin) {
            return;
        }
        StackTraceElement[] callerData = event.getCallerData();
        if (callerData != null && callerData.length > 0) {
            EcsJsonSerializer.serializeOrigin(builder, callerData[0]);
        }
    }

    private void serializeThrowable(StringBuilder builder, ILoggingEvent event) {
        IThrowableProxy proxy = event.getThrowableProxy();
        if (proxy == null) {
            return;
        }
        if (proxy instanceof ThrowableProxy) {
            EcsJsonSerializer.serializeException(
                builder,
                ((ThrowableProxy) proxy).getThrowable(),
                stackTraceAsArray
            );
            return;
        }
        EcsJsonSerializer.serializeException(
            builder,
            proxy.getClassName(),
            proxy.getMessage(),
            throwableConverter.convert(event),
            stackTraceAsArray
        );
    }

    /** Adds one constant top-level field configured by Logback XML. */
    public void addAdditionalField(AdditionalField field) {
        if (field != null) {
            additionalFields.add(field);
        }
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }

    public void setServiceVersion(String serviceVersion) {
        this.serviceVersion = serviceVersion;
    }

    public void setServiceEnvironment(String serviceEnvironment) {
        this.serviceEnvironment = serviceEnvironment;
    }

    public void setServiceNodeName(String serviceNodeName) {
        this.serviceNodeName = serviceNodeName;
    }

    public void setEventDataset(String eventDataset) {
        this.eventDataset = eventDataset;
    }

    public void setIncludeMarkers(boolean includeMarkers) {
        this.includeMarkers = includeMarkers;
    }

    public void setIncludeOrigin(boolean includeOrigin) {
        this.includeOrigin = includeOrigin;
    }

    public void setStackTraceAsArray(boolean stackTraceAsArray) {
        this.stackTraceAsArray = stackTraceAsArray;
    }
}
