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
package net.minecraftforge.event.village;

import java.util.List;

import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired to gather the wandering merchant's generic and rare trade lists.
 *
 * <p>Mirror of Forge 1.21.1 {@code WandererTradesEvent}: the wanderer picks a few trades from
 * {@link #getGenericTrades()} and one rare trade from {@link #getRareTrades()}. Registered on the
 * {@code MinecraftForge.EVENT_BUS} alongside {@link VillagerTradesEvent}.</p>
 *
 * <p><b>诚实限制</b>：本 shim 尚未在流浪商人交易逻辑里派发该事件；监听器可注册，交易汇聚待
 * 服务端村庄交易桥接接入后补全。</p>
 */
public class WandererTradesEvent extends Event {

    protected final List<VillagerTrades.ItemListing> generic;
    protected final List<VillagerTrades.ItemListing> rare;

    public WandererTradesEvent(List<VillagerTrades.ItemListing> generic,
                               List<VillagerTrades.ItemListing> rare) {
        this.generic = generic;
        this.rare = rare;
    }

    /** Trades offered from the generic wandering merchant list. */
    public List<VillagerTrades.ItemListing> getGenericTrades() {
        return generic;
    }

    /** Trades offered from the rare wandering merchant list. */
    public List<VillagerTrades.ItemListing> getRareTrades() {
        return rare;
    }
}
