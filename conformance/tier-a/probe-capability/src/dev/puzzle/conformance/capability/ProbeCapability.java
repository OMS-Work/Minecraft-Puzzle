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
package dev.puzzle.conformance.capability;

import dev.puzzle.platform.forge.family.attachment.AttachmentService;
import dev.puzzle.platform.forge.family.attachment.AttachmentSyncService;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.impl.CapabilityAttachBridge;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;

/**
 * Tier A probe: Forge capability registration, attachment, token resolution, serialization
 * round-trip and loopback attachment sync.
 *
 * <p>On the mod-bus {@link RegisterCapabilitiesEvent} the probe registers its capability token;
 * on the game-bus {@link AttachCapabilitiesEvent} it attaches a provider resolving that token. The
 * real Entity / BlockEntity / ItemStack / Level constructors post the attach event through the
 * round7 creation hook; each listener is filtered by the generic event type. The probe also drives
 * the same contract against a synthetic owner (attach → {@link AttachmentService} storage → token
 * resolution) and prints the resulting evidence.</p>
 */
@Mod("probe-capability")
public final class ProbeCapability {

    /** Probe capability instance exposed through the attached provider. */
    public static final class ProbeImpl {
        private final String label;

        ProbeImpl(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        @Override
        public String toString() {
            return "ProbeImpl[" + label + "]";
        }
    }

    private static final ResourceLocation CAP_KEY =
            ResourceLocation.fromNamespaceAndPath("probe-capability", "probe");

    private Capability<ProbeImpl> capability;

    /** Object types already reported through the real creation hook (bounded, one line each). */
    private final java.util.Set<String> reportedRealTypes = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public ProbeCapability() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::registerCapabilities);
        EventBus bus = (EventBus) MinecraftForge.EVENT_BUS;
        bus.addGenericListenerRaw(Entity.class, EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, (AttachCapabilitiesEvent<?> event) -> attach(event));
        bus.addGenericListenerRaw(BlockEntity.class, EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, (AttachCapabilitiesEvent<?> event) -> attach(event));
        bus.addGenericListenerRaw(ItemStack.class, EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, (AttachCapabilitiesEvent<?> event) -> attach(event));
        bus.addGenericListenerRaw(Level.class, EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, (AttachCapabilitiesEvent<?> event) -> attach(event));
        System.out.println("[probe-capability] constructed");
    }

    /** Mod-bus lifecycle: register the probe capability token before common setup. */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        this.capability = event.register(ProbeImpl.class, CAP_KEY.toString(), new ProbeProvider());
        System.out.println("[probe-capability] capability registered: " + capability.name()
                + " token=" + capability.token());
        exerciseContract();
    }

    /**
     * Game-bus attachment hook fired from the real Entity / BlockEntity / ItemStack / Level
     * constructors (round7 阶段 E 创建钩子). Attaches the probe provider to the freshly created
     * object, resolves the token through the object-level {@link CapabilityAttachBridge} backed by
     * the family {@link AttachmentService}, exercises the serialize → deserialize → resolve round-trip
     * and pushes a loopback attachment sync message. One evidence line per object type is logged
     * so the frequent ItemStack creation path does not flood the run log.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void attach(AttachCapabilitiesEvent<?> event) {
        Object obj = event.getObject();
        event.addCapability(CAP_KEY, new ProbeProvider());
        if (capability == null || obj == null) {
            return;
        }

        // Grafted Forge-style root-class method: getCapability(Capability, Direction), resolved
        // through the bridge. Reflective invocation keeps the probe compiling against the plain
        // mojmap game jar; the method is installed by the runtime compat patch.
        String type = obj.getClass().getSimpleName();
        boolean first = reportedRealTypes.add(type);

        Method graft = graftMethod(obj);
        LazyOptional<ProbeImpl> direct = null;
        if (graft != null) {
            try {
                direct = (LazyOptional<ProbeImpl>) graft.invoke(obj, capability, null);
            } catch (Throwable failure) {
                System.out.println("[probe-capability] graft getCapability invoke failed: " + failure);
            }
        }
        LazyOptional<ProbeImpl> resolved = direct != null
                ? direct
                : CapabilityAttachBridge.resolve(obj, capability, null);

        // Heavy round-trips and evidence lines are emitted once per object type: the frequent
        // ItemStack / BlockEntity worldgen path must not flood the log or churn the snapshot.
        if (!first) {
            return;
        }
        System.out.println("[probe-capability] graft getCapability present=" + (graft != null)
                + " type=" + type);
        System.out.println("[probe-capability] real-attach type=" + type
                + " resolve present=" + resolved.isPresent()
                + " instance=" + resolved.orElse(null));

        serializationRoundTrip(obj);
        attachmentSyncRoundTrip(obj);
    }

    /**
     * Attach → serialize → deserialize → resolve round-trip: export the source owner's snapshot,
     * restore it onto a synthetic owner, then resolve the capability through the bridge.
     */
    private void serializationRoundTrip(Object source) {
        Map<String, Object> snapshot = AttachmentService.global().export(source);
        Object restoreOwner = new Object();
        AttachmentService.global().importExport(restoreOwner, snapshot);
        LazyOptional<ProbeImpl> restored =
                CapabilityAttachBridge.resolve(restoreOwner, capability, null);
        System.out.println("[probe-capability] serialization roundtrip present="
                + restored.isPresent() + " instance=" + restored.orElse(null));
    }

    /**
     * Loopback attachment sync: send the serialized payload over the family attachment channel;
     * the receive-side handler restores it on the registered source owner.
     */
    private void attachmentSyncRoundTrip(Object owner) {
        AttachmentSyncService.registerOwner(owner);
        Map<String, Object> snapshot = AttachmentService.global().export(owner);
        Object payload = snapshot.get(CAP_KEY.toString());
        int before = AttachmentSyncService.appliedCount();
        AttachmentSyncService.sendAttach(owner, CAP_KEY.toString(), payload);
        System.out.println("[probe-capability] attachment-sync roundtrip key=" + CAP_KEY
                + " payload=" + payload
                + " direction=" + NetworkDirection.CLIENT_TO_SERVER
                + " applied=" + (AttachmentSyncService.appliedCount() > before));
    }

    /**
     * Synthetic-owner contract walk that complements the real creation hook: attach →
     * {@link AttachmentService} mirror → resolve by token, printed as stable baseline evidence. The
     * real object creation path is exercised through the {@link #attach(AttachCapabilitiesEvent)}
     * game-bus listener.
     */
    private void exerciseContract() {
        Object owner = new Object();
        AttachCapabilitiesEvent<Object> attachEvent = new AttachCapabilitiesEvent<>(Object.class, owner);
        attachEvent.addCapability(CAP_KEY, new ProbeProvider());

        Map<String, Object> snapshot = AttachmentService.global().snapshot(owner);
        System.out.println("[probe-capability] attached keys=" + attachEvent.getCapabilities().keySet());
        System.out.println("[probe-capability] attachment snapshot keys=" + snapshot.keySet());

        LazyOptional<ProbeImpl> resolved = attachEvent.getCapability(capability, null);
        System.out.println("[probe-capability] resolve present=" + resolved.isPresent()
                + " instance=" + resolved.orElse(null));

        exerciseHandlerCapabilities();
    }

    /**
     * Walk the standard Forge item/fluid handler capabilities through the attached-provider
     * bridge: attach an {@link ItemStackHandler} and a {@link FluidTank} to a synthetic owner,
     * resolve them by {@link ForgeCapabilities} token, and exercise a real insert / fill so the
     * evidence line reflects live handler state rather than an empty present check.
     */
    private void exerciseHandlerCapabilities() {
        Object handlerOwner = new Object();
        ItemStackHandler itemHandler = new ItemStackHandler(2);
        FluidTank fluidHandler = new FluidTank(1000);
        AttachCapabilitiesEvent<Object> handlerEvent =
                new AttachCapabilitiesEvent<>(Object.class, handlerOwner);
        handlerEvent.addCapability(
                ResourceLocation.fromNamespaceAndPath("probe-capability", "handlers"),
                new HandlerProvider(itemHandler, fluidHandler));

        LazyOptional<IItemHandler> itemOpt =
                CapabilityAttachBridge.resolve(handlerOwner, ForgeCapabilities.ITEM_HANDLER, null);
        boolean itemPresent = itemOpt.isPresent();
        int storedItems = 0;
        if (itemPresent) {
            itemOpt.resolve().insertItem(0, new ItemStack(Items.DIRT, 16), false);
            storedItems = itemHandler.getStackInSlot(0).getCount();
        }
        System.out.println("[probe-capability] item-handler present=" + itemPresent
                + " slots=" + itemHandler.getSlots() + " stored=" + storedItems);

        LazyOptional<IFluidHandler> fluidOpt =
                CapabilityAttachBridge.resolve(handlerOwner, ForgeCapabilities.FLUID_HANDLER, null);
        boolean fluidPresent = fluidOpt.isPresent();
        int storedFluid = 0;
        if (fluidPresent) {
            fluidOpt.resolve().fill(new FluidStack(Fluids.WATER, 250), IFluidHandler.FluidAction.EXECUTE);
            storedFluid = fluidHandler.getFluidAmount();
        }
        System.out.println("[probe-capability] fluid-handler present=" + fluidPresent
                + " capacity=" + fluidHandler.getCapacity() + " stored=" + storedFluid);
    }

    private static Method graftMethod(Object obj) {
        try {
            return obj.getClass().getMethod("getCapability", Capability.class, Direction.class);
        } catch (NoSuchMethodException notFound) {
            return null;
        }
    }

    /** Provider resolving the probe capability token. */
    static final class ProbeProvider implements ICapabilityProvider {
        private final ProbeImpl instance = new ProbeImpl("probe");

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            if (capability != null && ProbeImpl.class.equals(capability.token().type())) {
                return LazyOptional.of(instance).cast();
            }
            return LazyOptional.empty();
        }
    }

    /** Provider exposing the standard Forge item/fluid handler capabilities. */
    static final class HandlerProvider implements ICapabilityProvider {
        private final ItemStackHandler itemHandler;
        private final FluidTank fluidHandler;

        HandlerProvider(ItemStackHandler itemHandler, FluidTank fluidHandler) {
            this.itemHandler = itemHandler;
            this.fluidHandler = fluidHandler;
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            if (capability == ForgeCapabilities.ITEM_HANDLER) {
                return LazyOptional.of(itemHandler).cast();
            }
            if (capability == ForgeCapabilities.FLUID_HANDLER) {
                return LazyOptional.of(fluidHandler).cast();
            }
            return LazyOptional.empty();
        }
    }
}
