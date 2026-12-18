/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.eventbus.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Base class of every Forge event (API-compatible subset of Forge 1.21.1).
 *
 * <p>Verified against {@code eventbus-6.2.31.jar} with {@code javap}: {@link #isCancelable()} and
 * {@link #hasResult()} are both resolved from annotations on the event class (walking the superclass
 * chain), cached through a {@link ClassValue}; the {@link Result} field starts at {@link Result#DEFAULT}.
 * The bus itself never merges DENY/ALLOW across listeners: each listener reads and writes the mutable
 * field, and precedence between results is enforced by the consumer code that calls {@link #getResult()}.
 */
public class Event {

    private boolean isCanceled;
    private Result result = Result.DEFAULT;
    private EventPriority phase = EventPriority.NORMAL;

    private static final ClassValue<Boolean> CANCELABLE = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return hasAnnotation(type, Cancelable.class);
        }
    };

    private static final ClassValue<Boolean> HAS_RESULT = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return hasAnnotation(type, HasResult.class);
        }
    };

    private static boolean hasAnnotation(Class<?> type, Class<? extends java.lang.annotation.Annotation> annotation) {
        for (Class<?> current = type; current != null && current != Object.class;
             current = current.getSuperclass()) {
            if (current.isAnnotationPresent(annotation)) {
                return true;
            }
        }
        return false;
    }

    public boolean isCancelable() {
        return CANCELABLE.get(getClass());
    }

    public boolean isCanceled() {
        return isCanceled;
    }

    public void setCanceled(boolean canceled) {
        if (isCancelable()) {
            isCanceled = canceled;
        }
    }

    public void cancel() {
        setCanceled(true);
    }

    /**
     * {@code true} only for events annotated with {@link HasResult} (Forge 6.x semantics: the
     * annotation, not an implemented interface, decides whether an event carries a {@link Result}).
     */
    public boolean hasResult() {
        return HAS_RESULT.get(getClass());
    }

    public Result getResult() {
        return result;
    }

    public void setResult(Result result) {
        this.result = result;
    }

    public EventPriority getPhase() {
        return phase;
    }

    public void setPhase(EventPriority phase) {
        this.phase = phase;
    }

    /**
     * Marks an event class as carrying a tri-state {@link Result}. This mirrors the real
     * {@code net.minecraftforge.eventbus.api.Event.HasResult} nested annotation (RUNTIME retention,
     * TYPE target); the bus resolves {@link #hasResult()} through a {@link ClassValue} over the
     * class and its superclasses.
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface HasResult {
    }

    public enum Result {
        DENY,
        DEFAULT,
        ALLOW;

        public boolean isDefault() {
            return this == DEFAULT;
        }

        public boolean isDenied() {
            return this == DENY;
        }

        public boolean isAllowed() {
            return this == ALLOW;
        }
    }
}
