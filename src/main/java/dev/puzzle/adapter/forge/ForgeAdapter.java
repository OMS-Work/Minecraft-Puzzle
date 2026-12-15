/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter.forge;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.ModAdapter;
import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.adapter.Platform;
import dev.puzzle.adapter.UnsupportedPlatformException;

import java.nio.file.Path;
import java.util.zip.ZipFile;

/**
 * Recognises legacy Forge mods ({@code META-INF/mods.toml}).
 *
 * <p>Same situation as NeoForge, plus Forge's own patch set and event bus. Kept as a separate
 * adapter because the two ecosystems will need different shims even if they share a lot.</p>
 */
public final class ForgeAdapter implements ModAdapter {

    public static final String METADATA = "META-INF/mods.toml";

    @Override
    public Platform platform() {
        return Platform.FORGE;
    }

    @Override
    public boolean matches(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.getEntry(METADATA) != null;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public ModDescriptor read(Path jar, AdapterContext context) {
        throw new UnsupportedPlatformException(
                "Forge mod detected: its classes reference net.minecraftforge.* and Forge's patched"
                        + " runtime. Requires a Forge API layer (not scheduled; see FEASIBILITY notes).");
    }
}
