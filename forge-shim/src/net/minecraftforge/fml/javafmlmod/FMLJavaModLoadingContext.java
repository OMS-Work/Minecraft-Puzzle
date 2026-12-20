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
