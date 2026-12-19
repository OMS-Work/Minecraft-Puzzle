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
