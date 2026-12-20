/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.minecraftforge.eventbus.api;

import net.minecraftforge.eventbus.EventBus;

import java.util.EnumSet;

/**
 * Builder for mod event buses (Forge 6.2.33 shape, verified against {@code eventbus-6.2.33.jar}
 * with {@code javap}). The shut-down start state, the dispatch marker-type check and the marker
 * type are wired onto the bus; phase tracking and the mod launcher integration are accepted for
 * API compatibility but are not enforced by the Puzzle synchronous bus.
 */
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

        @Override
        public BusBuilder setTrackPhases(boolean trackPhases) {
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
            return new EventBus(exceptionHandler, startShutdown, checkTypesOnDispatch, markerType);
        }
    }
}
