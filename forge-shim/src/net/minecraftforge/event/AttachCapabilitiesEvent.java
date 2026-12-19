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
package net.minecraftforge.event;

import dev.puzzle.platform.forge.family.attachment.AttachmentService;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.GenericEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Forge's {@code AttachCapabilitiesEvent<T>} (Forge 1.21.1 shape; ADR-0003 阶段 E).
 *
 * <p>In Forge 52.x this event fires at object creation for the following types, gathered through
 * {@code ForgeEventFactory.gatherCapabilities}:
 * <ul>
 *   <li>{@link net.minecraft.world.entity.Entity} — the {@code Entity} constructor, after
 *       {@code onEntityConstructing};</li>
 *   <li>{@link net.minecraft.world.level.block.entity.BlockEntity} — the {@code BlockEntity}
 *       constructor;</li>
 *   <li>{@link net.minecraft.world.item.ItemStack} — the {@code ItemStack} constructor (generic
 *       {@code ItemStack.class});</li>
 *   <li>{@link net.minecraft.world.level.Level} — {@code gatherCapabilities()} on
 *       {@code ClientLevel} / {@code ServerLevel}.</li>
 * </ul>
 *
 * <p><b>接线（阶段 E / round7 创建钩子）：</b>通过 {@link #addCapability(ResourceLocation, ICapabilityProvider)}
 * 挂载的 provider 会镜像进入 family {@link AttachmentService}（owner = 被构造对象，
 * key = 能力命名标识），作为附件实例的底层存储；{@link #getCapability(Capability, Direction)}
 * 在已挂载的 provider 链上按 token 解析实例。round7 起，Entity / BlockEntity / ItemStack / Level
 * 构造尾部由 {@code net.minecraftforge.impl.CapabilityAttachBridge} 投递本事件（经
 * {@code dev.puzzle.compat.AttachCreationHookCompat} 字节码注入）；对象级解析走
 * {@code CapabilityAttachBridge.resolve(owner, capability, side)}，同时覆盖自动挂载与显式挂载的
 * provider。附件生命周期（对象失效时的 {@code LazyOptional.invalidate}、dispatcher 摘除与回调）
 * 仍未接真实路径，见 ADR 遗留清单。</p>
 *
 * <p>NeoForge 的 attachment-data 兼容（{@code AttachmentInterfaceCompat} /
 * {@code CapabilityExtensionCompat} / {@code ItemStackCapabilityCompat}）服务 NeoForge 附件 API，
 * 结构与 Forge capability-provider 注册表不同，本轮不做薄桥。</p>
 */
public class AttachCapabilitiesEvent<T> extends GenericEvent<T> {

    private final T obj;
    private final Map<ResourceLocation, ICapabilityProvider> caps = new LinkedHashMap<>();
    private final Map<ResourceLocation, ICapabilityProvider> view = Collections.unmodifiableMap(caps);
    private final List<Runnable> listeners = new ArrayList<>();
    private final List<Runnable> listenersView = Collections.unmodifiableList(listeners);

    public AttachCapabilitiesEvent(Class<T> type, T obj) {
        super(type);
        this.obj = obj;
    }

    /** The object being created; little state is set on it at this point. */
    public T getObject() {
        return obj;
    }

    /**
     * Attach a capability provider. Keys must be unique; the domain is conventionally the mod id.
     * The provider is mirrored onto the family {@link AttachmentService} under
     * {@code owner = object, key = ResourceLocation}.
     */
    public void addCapability(ResourceLocation key, ICapabilityProvider cap) {
        if (caps.containsKey(key)) {
            throw new IllegalStateException("Duplicate Capability Key: " + key + " " + cap);
        }
        caps.put(key, cap);
        AttachmentService.global().attach(obj, key.toString(), cap);
    }

    /** Unmodifiable view of the capabilities attached to this object. */
    public Map<ResourceLocation, ICapabilityProvider> getCapabilities() {
        return view;
    }

    /**
     * Resolve {@code capability} from every provider attached to this object; the first present
     * optional wins. Empty when no attached provider supplies the capability.
     */
    public <V> LazyOptional<V> getCapability(Capability<V> capability, Direction side) {
        for (ICapabilityProvider provider : caps.values()) {
            LazyOptional<V> resolved = CapabilityManager.resolve(provider, capability, side);
            if (resolved != null && resolved.isPresent()) {
                return resolved;
            }
        }
        return LazyOptional.empty();
    }

    /** Register a callback fired when the attached object is invalidated (entity/TE removal). */
    public void addListener(Runnable listener) {
        this.listeners.add(listener);
    }

    public List<Runnable> getListeners() {
        return listenersView;
    }
}
