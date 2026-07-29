package com.company.platform.logging;

import org.slf4j.MDC;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Restores every changed MDC key when the scope closes, including keys that were previously absent. */
public final class MdcScope implements AutoCloseable {
    private final Map<String, String> previous = new HashMap<String, String>();
    private final Set<String> previouslyAbsent = new HashSet<String>();
    private boolean closed;

    private MdcScope(Map<String, String> additions) {
        if (additions == null) {
            return;
        }
        for (Map.Entry<String, String> entry : additions.entrySet()) {
            String key = entry.getKey();
            String old = MDC.get(key);
            if (old == null) {
                previouslyAbsent.add(key);
            } else {
                previous.put(key, old);
            }
            if (entry.getValue() == null) {
                MDC.remove(key);
            } else {
                MDC.put(key, entry.getValue());
            }
        }
    }

    public static MdcScope open(Map<String, String> additions) {
        return new MdcScope(additions);
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        for (String key : previouslyAbsent) {
            MDC.remove(key);
        }
        for (Map.Entry<String, String> entry : previous.entrySet()) {
            MDC.put(entry.getKey(), entry.getValue());
        }
    }
}
