/*
 * Copyright 2026 Flyfish Open Source Studio
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.flyfish.unilog.context;

import org.slf4j.MDC;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Thread-confined scope that temporarily overlays selected MDC entries.
 *
 * <p>The scope records the previous value of every touched key and restores those values in reverse
 * order when closed. Keys added by unrelated code while the scope is active are intentionally left
 * unchanged. All input is validated before the first MDC mutation, and a partial installation is
 * rolled back if the underlying MDC adapter throws.</p>
 */
public final class MdcScope implements AutoCloseable {
    private static final int MAX_KEY_LENGTH = 256;

    private final Thread owner = Thread.currentThread();
    private final Map<String, String> previousValues = new HashMap<String, String>();
    private final Set<String> previouslyAbsent = new HashSet<String>();
    private final List<String> touchedKeys = new ArrayList<String>();
    private boolean closed;

    private MdcScope(Map<String, String> additions) {
        Map<String, String> validated = validate(additions);
        try {
            for (Map.Entry<String, String> entry : validated.entrySet()) {
                install(entry.getKey(), entry.getValue());
            }
        } catch (RuntimeException failure) {
            restoreTouchedKeys(failure);
            throw failure;
        }
    }

    /**
     * Opens a scope containing the supplied MDC overlay.
     *
     * @param additions entries to add, replace, or remove; a {@code null} value removes the key
     * @return an open scope that must be closed on the creating thread
     * @throws IllegalArgumentException when a key is null, blank, overlong, or contains controls
     * @throws RuntimeException when the active MDC adapter rejects an operation
     */
    public static MdcScope open(Map<String, String> additions) {
        return new MdcScope(additions);
    }

    /**
     * Restores all keys touched by this scope.
     *
     * @throws IllegalStateException when called from a thread other than the creating thread
     */
    @Override
    public void close() {
        if (Thread.currentThread() != owner) {
            throw new IllegalStateException("MDC scope must be closed by the thread that opened it");
        }
        if (closed) {
            return;
        }
        closed = true;
        restoreTouchedKeys(null);
    }

    private void install(String key, String value) {
        String previous = MDC.get(key);
        if (previous == null) {
            previouslyAbsent.add(key);
        } else {
            previousValues.put(key, previous);
        }
        touchedKeys.add(key);
        if (value == null) {
            MDC.remove(key);
        } else {
            MDC.put(key, value);
        }
    }

    private void restoreTouchedKeys(RuntimeException primaryFailure) {
        RuntimeException restoreFailure = null;
        for (int index = touchedKeys.size() - 1; index >= 0; index--) {
            String key = touchedKeys.get(index);
            try {
                if (previouslyAbsent.contains(key)) {
                    MDC.remove(key);
                } else {
                    MDC.put(key, previousValues.get(key));
                }
            } catch (RuntimeException failure) {
                if (restoreFailure == null) {
                    restoreFailure = failure;
                } else {
                    restoreFailure.addSuppressed(failure);
                }
            }
        }
        touchedKeys.clear();
        previouslyAbsent.clear();
        previousValues.clear();
        if (restoreFailure != null) {
            if (primaryFailure != null) {
                primaryFailure.addSuppressed(restoreFailure);
            } else {
                throw restoreFailure;
            }
        }
    }

    private static Map<String, String> validate(Map<String, String> additions) {
        if (additions == null || additions.isEmpty()) {
            return new LinkedHashMap<String, String>();
        }
        LinkedHashMap<String, String> validated = new LinkedHashMap<String, String>();
        for (Map.Entry<String, String> entry : additions.entrySet()) {
            String key = entry.getKey();
            requireValidKey(key);
            validated.put(key, entry.getValue());
        }
        return validated;
    }

    private static void requireValidKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("MDC key must not be blank");
        }
        if (key.length() > MAX_KEY_LENGTH) {
            throw new IllegalArgumentException(
                "MDC key must not exceed " + MAX_KEY_LENGTH + " characters"
            );
        }
        for (int index = 0; index < key.length(); index++) {
            if (Character.isISOControl(key.charAt(index))) {
                throw new IllegalArgumentException("MDC key must not contain control characters");
            }
        }
    }
}
