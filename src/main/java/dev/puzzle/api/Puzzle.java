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
