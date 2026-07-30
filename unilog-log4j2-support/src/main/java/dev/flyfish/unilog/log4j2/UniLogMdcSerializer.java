/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.log4j2;

import co.elastic.logging.EcsJsonSerializer;
import co.elastic.logging.JsonUtils;
import co.elastic.logging.log4j2.MdcSerializer;
import dev.flyfish.unilog.security.MdcExportPolicy;
import org.apache.logging.log4j.core.LogEvent;

import java.util.Map;

/**
 * Log4j2 ECS MDC serializer that exports only UniLog-approved fields.
 *
 * <p>The public no-argument constructor is required by the Elastic ECS layout, which instantiates
 * this strategy from the class name configured in Log4j2 XML.</p>
 */
public final class UniLogMdcSerializer implements MdcSerializer {
    private final MdcExportPolicy exportPolicy = new MdcExportPolicy();

    /** Creates the serializer used by Log4j2 plugin configuration. */
    public UniLogMdcSerializer() {
    }

    @Override
    public void serializeMdc(LogEvent event, StringBuilder builder) {
        if (event == null) {
            return;
        }
        Map<String, String> selected = exportPolicy.select(event.getContextData().toMap());
        for (Map.Entry<String, String> entry : selected.entrySet()) {
            serializeEntry(builder, entry.getKey(), entry.getValue());
        }
    }

    private void serializeEntry(StringBuilder builder, String key, String value) {
        if (!MdcExportPolicy.isNumericField(key)) {
            EcsJsonSerializer.serializeMdcEntry(builder, key, value);
            return;
        }
        builder.append('"');
        JsonUtils.quoteAsString(key, builder);
        builder.append("\":").append(value).append(',');
    }
}
