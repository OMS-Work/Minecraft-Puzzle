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
