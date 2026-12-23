/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.minecraftforge.eventbus.api;

import net.minecraftforge.eventbus.ListenerList;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Base class of every Forge event (API-compatible subset of Forge 1.21.1). */
public class Event {

    private boolean isCanceled;
    private Result result = Result.DEFAULT;
    private EventPriority phase;

    public boolean isCancelable() {
        return EventListenerHelper.isCancelable(getClass());
    }

    public boolean isCanceled() {
        return isCanceled;
    }

    public void setCanceled(boolean canceled) {
        if (!isCancelable()) {
            throw new UnsupportedOperationException(
                    "Attempted to call Event#setCanceled() on a non-cancelable event of type: "
                            + getClass().getCanonicalName());
        }
        if (seenPhase(EventPriority.MONITOR)) {
            throw new IllegalStateException(
                    "Attempted to call Event#setCanceled() after the MONITOR phase");
        }
        isCanceled = canceled;
    }

    public void cancel() {
        setCanceled(true);
    }

    /** Real eventbus internal check: the event has already been (or is being) dispatched in a phase whose ordinal is >= phase.ordinal(). null (not yet dispatched) counts as unseen. */
    private boolean seenPhase(EventPriority phase) {
        return this.phase != null && this.phase.ordinal() >= phase.ordinal();
    }

    /** true only for events annotated with HasResult (Forge 6.x semantics: the annotation, not an implemented interface, decides whether an event carries a Result). */
    public boolean hasResult() {
        return EventListenerHelper.hasResult(getClass());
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

    /** Marks the phase the bus is dispatching in. */
    public void setPhase(EventPriority phase) {
        java.util.Objects.requireNonNull(phase, "setPhase argument must not be null");
        if (seenPhase(phase)) {
            throw new IllegalArgumentException(
                    "Attempted to set event phase to " + phase + " when already " + this.phase);
        }
        this.phase = phase;
    }

    /** Internal listener registry for the runtime event class. */
    public ListenerList getListenerList() {
        return EventListenerHelper.getListenerListInternal(getClass(), true);
    }

    /** Marks an event class as carrying a tri-state Result. */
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
