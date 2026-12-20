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

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraftforge.eventbus.api.Cancelable;
import net.minecraftforge.eventbus.api.Event;

/**
 * Fired once per registered villager profession so mods can contribute trades.
 *
 * <p>Mirror of Forge 1.21.1 {@code VillagerTradesEvent}: the trades map is keyed by villager
 * level (1–5) and holds {@link VillagerTrades.ItemListing} lists per profession. The event lives
 * on the {@code MinecraftForge.EVENT_BUS}.</p>
 *
 * <p><b>诚实限制</b>：本 shim 尚未在村庄交易逻辑里派发该事件；监听器可注册到游戏事件总线，
 * 但交易列表的实际汇聚待服务端村庄交易桥接接入后补全。</p>
 */
@Cancelable
public class VillagerTradesEvent extends Event {

    protected final Int2ObjectMap<List<VillagerTrades.ItemListing>> trades;
    protected final VillagerProfession type;

    public VillagerTradesEvent(Int2ObjectMap<List<VillagerTrades.ItemListing>> trades,
                               VillagerProfession type) {
        this.trades = trades;
        this.type = type;
    }

    /** The trade lists by villager level for this profession. */
    public Int2ObjectMap<List<VillagerTrades.ItemListing>> getTrades() {
        return trades;
    }

    /** The profession whose trades are being gathered. */
    public VillagerProfession getType() {
        return type;
    }
}
