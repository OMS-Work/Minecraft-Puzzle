/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.bus.api;

/** Builder for mod event buses (KotlinForForge creates its own bus through this). */
public interface BusBuilder {

    static BusBuilder builder() {
        return new Impl();
    }

    BusBuilder setExceptionHandler(IEventExceptionHandler handler);

    BusBuilder markerType(Class<?> type);

    BusBuilder allowPerPhasePost();

    BusBuilder setTrackPhases(boolean track);

    BusBuilder useModLauncher();

    BusBuilder classLoader(ClassLoader loader);

    IEventBus build();

    final class Impl implements BusBuilder {
        private IEventExceptionHandler exceptionHandler;
        private Class<?> markerType;
        private boolean allowPerPhasePost;

        @Override
        public BusBuilder setExceptionHandler(IEventExceptionHandler handler) {
            this.exceptionHandler = handler;
            return this;
        }

        @Override
        public BusBuilder markerType(Class<?> type) {
            this.markerType = type;
            return this;
        }

        @Override
        public BusBuilder allowPerPhasePost() {
            this.allowPerPhasePost = true;
            return this;
        }

        @Override
        public BusBuilder setTrackPhases(boolean track) {
            return this;
        }

        @Override
        public BusBuilder useModLauncher() {
            return this;
        }

        @Override
        public BusBuilder classLoader(ClassLoader loader) {
            return this;
        }

        @Override
        public IEventBus build() {
            return new EventBus();
        }
    }
}
