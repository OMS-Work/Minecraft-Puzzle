/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.world.poi;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge event allowing mods to attach extra blocks to a point-of-interest type.
 * Puzzle records the requests; the entries are not yet merged into the vanilla POI table.
 */
public class ExtendPoiTypesEvent extends Event {

    public record Addition(ResourceKey<PoiType> poiType, Block block, int maxTickets) {
    }

    private final List<Addition> additions = new ArrayList<>();

    public ExtendPoiTypesEvent() {
    }

    public void addBlockToPoi(ResourceKey<PoiType> poiType, Block block) {
        addBlockToPoi(poiType, block, 1);
    }

    public void addBlockToPoi(ResourceKey<PoiType> poiType, Block block, int maxTickets) {
        if (poiType == null || block == null) {
            return;
        }
        ResourceKey<PoiType> normalized = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, poiType.location());
        additions.add(new Addition(normalized, block, maxTickets));
    }

    public List<Addition> getAdditions() {
        return List.copyOf(additions);
    }
}