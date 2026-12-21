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
package dev.puzzle.conformance.fluidlevel;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Tier A probe: reach a real dedicated-server {@link ServerLevel} and exercise the Forge
 * FluidUtil / FluidType / world-level capability resolution against it (round16-B).
 *
 * <p>The standalone kernel self-test can only allocate an {@code InMemoryLevel} via
 * {@code unsafeAllocate}; this probe is the real-Level runnable path. When booted in a complete
 * server environment, the {@link ServerStartedEvent} callback holds the real overworld level and
 * prints evidence lines for the level class/dimension, the resolved fluid handler capability, the
 * registered FluidType resolution, and the ultra-warm vaporization decision.
 */
@Mod("probe-fluid-level")
public final class ProbeFluidLevel {

    public ProbeFluidLevel() {
        FMLJavaModLoadingContext.get().getModEventBus();
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                ServerStartedEvent.class, this::onServerStarted);
        System.out.println("[probe-fluid-level] constructed");
    }

    private void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        if (level == null) {
            System.out.println("[probe-fluid-level] overworld level unavailable");
            return;
        }

        BlockPos origin = BlockPos.ZERO;
        Fluid originFluid = level.getFluidState(origin).getType();
        String originKey;
        try {
            originKey = originFluid.builtInRegistryHolder().key().location().toString();
        } catch (Throwable failure) {
            originKey = String.valueOf(originFluid);
        }
        System.out.println("[probe-fluid-level] real level class=" + level.getClass().getName()
                + " dimension=" + level.dimension().location()
                + " fluid-at-origin=" + originKey);

        // World-level capability resolution on the real level: block entity -> chunk -> level provider.
        LazyOptional<IFluidHandler> fluidOpt = CapabilityAttachBridge.resolveAt(
                level, origin, ForgeCapabilities.FLUID_HANDLER, null);
        System.out.println("[probe-fluid-level] level FLUID_HANDLER present=" + fluidOpt.isPresent());

        // FluidType deferred registration resolved against the real level's fluid.
        FluidType probeType = new FluidType(FluidType.Properties.create()
                .descriptionId("fluid.probe.fluid"));
        FluidType.register(Fluids.LAVA, probeType);
        FluidStack lava = new FluidStack(Fluids.LAVA, 1000);
        System.out.println("[probe-fluid-level] registered type resolves="
                + (lava.getFluidType() == probeType));

        // Vaporization decision on the real dimension (water in an ultra-warm dimension).
        FluidStack water = new FluidStack(Fluids.WATER, 1000);
        boolean vaporizes = FluidType.defaultType().isVaporizedOnPlacement(level, origin, water);
        System.out.println("[probe-fluid-level] water vaporizes in real dimension=" + vaporizes);
    }
}
