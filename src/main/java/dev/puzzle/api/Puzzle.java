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
package dev.puzzle.api;

/** Static access point for mods. Set once by the bootstrap before any mod is constructed. */
public final class Puzzle {

    private static Loader loader;

    private Puzzle() {
    }

    /** Loader published before the real one exists (mixin plugins may query it very early). */
    private static final Loader PENDING = new Loader() {
        private final EventBus events = new EventBus();

        @Override
        public String version() {
            return "0.1.0";
        }

        @Override
        public java.nio.file.Path gameDir() {
            return java.nio.file.Path.of(System.getProperty("puzzle.gameDir", "."));
        }

        @Override
        public java.util.List<ModInfo> mods() {
            return java.util.List.of();
        }

        @Override
        public boolean isModLoaded(String id) {
            return false;
        }

        @Override
        public EventBus events() {
            return events;
        }

        @Override
        public ClassLoader gameClassLoader() {
            return Puzzle.class.getClassLoader();
        }

        @Override
        public void log(String message) {
            System.out.println("[Puzzle] " + message);
        }
    };

    private static volatile Loader discovery;

    /** Published before mixin plugins run so early lookups see the discovered mods. */
    public static void setDiscoveryLoader(Loader value) {
        if (discovery == null) {
            discovery = value;
        }
    }

    public static Loader getLoader() {
        Loader current = loader;
        if (current != null) {
            return current;
        }
        Loader early = discovery;
        return early != null ? early : PENDING;
    }

    public static void setLoader(Loader value) {
        if (loader != null) {
            throw new IllegalStateException("loader already set");
        }
        loader = value;
    }
}
