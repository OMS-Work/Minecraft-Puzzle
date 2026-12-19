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
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.Map;

/**
 * Tier A probe: Forge capability registration, attachment and token resolution.
 *
 * <p>On the mod-bus {@link RegisterCapabilitiesEvent} the probe registers its capability token;
 * on the game-bus {@link AttachCapabilitiesEvent} it attaches a provider resolving that token.
 * Because this lane does not yet patch any object-creation path to post the attach event, the probe
 * also drives the contract against a synthetic owner (attach → {@link AttachmentService} storage →
 * token resolution) and prints the resulting evidence.</p>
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

    public ProbeCapability() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::registerCapabilities);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, false,
                AttachCapabilitiesEvent.class, this::attach);
        System.out.println("[probe-capability] constructed");
    }

    /** Mod-bus lifecycle: register the probe capability token before common setup. */
    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        this.capability = event.register(ProbeImpl.class, CAP_KEY.toString(), new ProbeProvider());
        System.out.println("[probe-capability] capability registered: " + capability.name()
                + " token=" + capability.token());
        exerciseContract();
    }

    /** Game-bus attachment hook (future real creation path): attaches the probe provider. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void attach(AttachCapabilitiesEvent<Entity> event) {
        event.addCapability(CAP_KEY, new ProbeProvider());
    }

    /**
     * The entity / block-entity / item-stack creation hooks do not post {@link AttachCapabilitiesEvent}
     * yet (see ADR-0003 阶段 E 遗留). The probe therefore walks the contract against a synthetic owner:
     * attach → {@link AttachmentService} mirror → resolve by token, and prints the evidence.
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
}
