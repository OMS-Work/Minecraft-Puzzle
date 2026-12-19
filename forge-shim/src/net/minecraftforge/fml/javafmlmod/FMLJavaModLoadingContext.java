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
package net.minecraftforge.fml.javafmlmod;

import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Forge's javafml loading context: gives a mod access to its own event bus while it is being
 * constructed. {@link net.minecraftforge.impl.ForgeLoaderSupport} pushes a context per mod.
 */
public class FMLJavaModLoadingContext extends ModLoadingContext {

    private static final ThreadLocal<FMLJavaModLoadingContext> CURRENT = new ThreadLocal<>();

    private final ModContainer container;
    private final IEventBus modEventBus;

    public FMLJavaModLoadingContext(ModContainer container, IEventBus modEventBus) {
        super(container);
        this.container = container;
        this.modEventBus = modEventBus;
    }

    public static FMLJavaModLoadingContext get() {
        FMLJavaModLoadingContext context = CURRENT.get();
        return context != null ? context : new FMLJavaModLoadingContext(
                new ModContainer("puzzle-fallback", new EventBus()), new EventBus());
    }

    /** Makes {@code context} the current one on this thread (used while constructing a mod). */
    public static void push(FMLJavaModLoadingContext context) {
        CURRENT.set(context);
        ModLoadingContext.setActiveContainer(context.container);
    }

    public static void pop() {
        CURRENT.remove();
        ModLoadingContext.setActiveContainer(null);
    }

    public IEventBus getModEventBus() {
        return modEventBus;
    }

    @Override
    public ModContainer getContainer() {
        return container;
    }
}
