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
