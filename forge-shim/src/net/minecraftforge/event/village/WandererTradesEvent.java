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
