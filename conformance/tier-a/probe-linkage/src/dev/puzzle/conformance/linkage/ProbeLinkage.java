/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.linkage;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.common.Mod;

/**
 * Tier A probe: Forge-patched vanilla member linkage.
 *
 * <p>This skeleton references plain mojmap game jar symbols; the Forge patch members (KeyMapping
 * modifier conflict helpers, CommandSourceStack#getUnsidedLevel, EntityType#getTags,
 * BucketItem#getFluid) are exercised by {@link PatchedVanillaProbes}, compiled against the offline
 * patched game jar. The offline runtime linkage check resolves the injected members but instance
 * invocation is blocked by dependency mismatch; see probe.json / report.json for the recorded
 * runtime-check result.</p>
 */
@Mod("probe-linkage")
public final class ProbeLinkage {

    public ProbeLinkage() {
        Item.Properties props = new Item.Properties();
        System.out.println("[probe-linkage] constructed, props=" + props);
    }

    /** Existing vanilla overload: drawString(Font, String, int, int, int, boolean). */
    static int renderLabel(GuiGraphics graphics, Font font, String text, int x, int y, int color) {
        return graphics.drawString(font, text, x, y, color, true);
    }
}
