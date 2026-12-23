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

import net.minecraftforge.eventbus.EventBus;

import java.util.EnumSet;

/** Builder for mod event buses (Forge 6.2.33 shape, verified against eventbus-6.2.33.jar with javap). */
public interface BusBuilder {

    static BusBuilder builder() {
        return new Impl();
    }

    /** Alias for {@link #builder()} (common Forge modder entry point). */
    static BusBuilder create() {
        return builder();
    }

    BusBuilder setTrackPhases(boolean trackPhases);

    default BusBuilder setPhasesToTrack(EnumSet<EventPriority> phases) {
        return this;
    }

    default BusBuilder setPhasesToTrack(EventPriority... phases) {
        return this;
    }

    default BusBuilder setPhasesToTrack(EventPriority phase) {
        return this;
    }

    BusBuilder setExceptionHandler(IEventExceptionHandler exceptionHandler);

    /** Re-install the bus's own default exception handler (no-op: the default is always active). */
    BusBuilder installDefaultExceptionHandler();

    BusBuilder startShutdown();

    BusBuilder checkTypesOnDispatch();

    BusBuilder markerType(Class<?> markerType);

    BusBuilder useModLauncher();

    /** Accepted for API compatibility; the Puzzle bus uses the caller's class loader. */
    BusBuilder classLoader(ClassLoader classLoader);

    IEventBus build();

    final class Impl implements BusBuilder {
        private IEventExceptionHandler exceptionHandler;
        private Class<?> markerType = Event.class;
        private boolean startShutdown;
        private boolean checkTypesOnDispatch;
        private boolean trackPhases = true;
        private final EnumSet<EventPriority> phasesToTrack = EnumSet.allOf(EventPriority.class);

        @Override
        public BusBuilder setTrackPhases(boolean trackPhases) {
            this.trackPhases = trackPhases;
            return this;
        }

        @Override
        public BusBuilder setPhasesToTrack(EnumSet<EventPriority> phases) {
            this.phasesToTrack.clear();
            if (phases != null) {
                this.phasesToTrack.addAll(phases);
            }
            return this;
        }

        @Override
        public BusBuilder setPhasesToTrack(EventPriority... phases) {
            this.phasesToTrack.clear();
            if (phases != null) {
                for (EventPriority phase : phases) {
                    this.phasesToTrack.add(phase);
                }
            }
            return this;
        }

        @Override
        public BusBuilder setPhasesToTrack(EventPriority phase) {
            this.phasesToTrack.clear();
            if (phase != null) {
                this.phasesToTrack.add(phase);
            }
            return this;
        }

        @Override
        public BusBuilder setExceptionHandler(IEventExceptionHandler exceptionHandler) {
            this.exceptionHandler = exceptionHandler;
            return this;
        }

        @Override
        public BusBuilder installDefaultExceptionHandler() {
            this.exceptionHandler = null;
            return this;
        }

        @Override
        public BusBuilder startShutdown() {
            this.startShutdown = true;
            return this;
        }

        @Override
        public BusBuilder checkTypesOnDispatch() {
            this.checkTypesOnDispatch = true;
            return this;
        }

        @Override
        public BusBuilder markerType(Class<?> markerType) {
            // Real bus only accepts interface marker types (verified against eventbus-6.2.33
            // bytecode: a class marker throws IllegalArgumentException "Cannot specify a class
            // marker type").
            if (markerType != null && !markerType.isInterface()) {
                throw new IllegalArgumentException("Cannot specify a class marker type");
            }
            this.markerType = markerType == null ? Event.class : markerType;
            return this;
        }

        @Override
        public BusBuilder useModLauncher() {
            return this;
        }

        @Override
        public BusBuilder classLoader(ClassLoader classLoader) {
            return this;
        }

        @Override
        public IEventBus build() {
            return new EventBus(exceptionHandler, startShutdown, checkTypesOnDispatch, markerType,
                    trackPhases, phasesToTrack);
        }
    }
}
