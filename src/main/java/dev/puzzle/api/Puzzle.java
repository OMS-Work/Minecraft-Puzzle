/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
