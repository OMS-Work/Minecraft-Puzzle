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
package net.neoforged.neoforge.client.event;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceProvider;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.lifecycle.LifecycleEventDriver;
import net.neoforged.neoforge.client.gui.map.RegisterMapDecorationRenderersEvent;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.common.NeoForge;

/** Fires the NeoForge client registration events mods rely on for keys, colour handlers, particles, tooltip factories, shaders, GUI layers, client extensions, reload listeners and extra models. */
public final class ClientRegistrationDriver {
    private static boolean fired;
    private static boolean shadersFired;
    private static boolean summaryLogged;

    private static Options options;
    private static BlockColors blockColors;
    private static ItemColors itemColors;
    private static ParticleEngine particleEngine;
    private static ResourceProvider resourceProvider;

    private static int keyMappings;
    private static int blockColorsRegistered;
    private static int itemColorsRegistered;
    private static int particles;
    private static int shaders;
    private static int models;
    private static int geometryLoaders;

    private static final List<LayeredDraw.Layer> LAYERS_ABOVE = new ArrayList<>();
    private static final List<LayeredDraw.Layer> LAYERS_BELOW = new ArrayList<>();
    private static final Map<ModelResourceLocation, Object> EXTRA_MODELS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, IGeometryLoader> GEOMETRY_LOADERS = new LinkedHashMap<>();
    private static boolean layersAttached;

    private ClientRegistrationDriver() {
    }

    public static void fire() {
        if (fired) {
            return;
        }
        fired = true;
        Minecraft mc = minecraft();
        if (mc != null) {
            options = mc.options;
            blockColors = mc.getBlockColors();
            itemColors = reflectField(mc, "itemColors", ItemColors.class);
            particleEngine = mc.particleEngine;
            resourceProvider = mc.getResourceManager();
        }
        post(new RegisterKeyMappingsEvent());
        post(new RegisterColorHandlersEvent.Item(itemColors));
        post(new RegisterColorHandlersEvent.Block(blockColors));
        post(new RegisterColorHandlersEvent.ColorResolvers());
        post(new RegisterParticleProvidersEvent(particleEngine));
        post(new net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent());
        post(new RegisterClientTooltipComponentFactoriesEvent());
        // RegisterShadersEvent must run after the initial resource reload, once mod packs are visible to the ResourceManager; ClientReloadListeners fires it from a reload listener.
        post(new RegisterClientReloadListenersEvent());
        post(new RegisterGuiLayersEvent());
        post(new ModelEvent.RegisterAdditional());
        post(new ModelEvent.RegisterGeometryLoaders());
        post(new RegisterItemDecorationsEvent());
        post(new RegisterMapDecorationRenderersEvent());
        post(new RegisterRecipeBookCategoriesEvent());
        attachGuiLayers();
        logSummary();
    }

    /** Fires shader registration once the resource manager has loaded all mod resource packs. */
    public static synchronized void fireShaders() {
        if (shadersFired) {
            return;
        }
        shadersFired = true;
        try {
            post(new RegisterShadersEvent(resourceProvider()));
        } catch (Throwable failure) {
            System.out.println("[Puzzle] shader registration failed: " + failure);
        }
        System.out.println("[Puzzle] shader registration: " + shaders + " shader(s)");
    }

    /** Called when the client tick notices setup has not run yet. */
    public static void ensureLayersAttached() {
        if (!fired || layersAttached) {
            return;
        }
        attachGuiLayers();
    }

    private static void logSummary() {
        if (summaryLogged) {
            return;
        }
        summaryLogged = true;
        System.out.println("[Puzzle] client registration: keys=" + keyMappings
                + " blockColors=" + blockColorsRegistered + " itemColors=" + itemColorsRegistered
                + " particles=" + particles + " tooltips=" + ClientTooltipFactories.size()
                + " shaders=" + shaders + " layers=" + (LAYERS_ABOVE.size() + LAYERS_BELOW.size())
                + " models=" + models + " geometry=" + geometryLoaders);
    }

    private static void post(Event event) {
        LifecycleEventDriver.postToModBuses(event);
        try {
            NeoForge.EVENT_BUS.post(event);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] " + event.getClass().getSimpleName() + " failed: " + failure);
        }
    }

    static Options options() {
        if (options == null) {
            Minecraft mc = minecraft();
            if (mc != null) {
                options = mc.options;
            }
        }
        return options;
    }

    static BlockColors blockColors() {
        if (blockColors == null) {
            Minecraft mc = minecraft();
            if (mc != null) {
                blockColors = mc.getBlockColors();
            }
        }
        return blockColors;
    }

    static ItemColors itemColors() {
        if (itemColors == null) {
            Minecraft mc = minecraft();
            if (mc != null) {
                itemColors = reflectField(mc, "itemColors", ItemColors.class);
            }
        }
        return itemColors;
    }

    static ParticleEngine particleEngine() {
        if (particleEngine == null) {
            Minecraft mc = minecraft();
            if (mc != null) {
                particleEngine = mc.particleEngine;
            }
        }
        return particleEngine;
    }

    static ResourceProvider resourceProvider() {
        if (resourceProvider == null) {
            Minecraft mc = minecraft();
            if (mc != null) {
                resourceProvider = mc.getResourceManager();
            }
        }
        return resourceProvider;
    }

    private static Minecraft minecraft() {
        try {
            return Minecraft.getInstance();
        } catch (Throwable failure) {
            return null;
        }
    }

    private static <T> T reflectField(Object target, String name, Class<T> type) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return type.cast(field.get(target));
        } catch (Throwable failure) {
            return null;
        }
    }

    // ---- registration callbacks -------------------------------------------------------------

    static void registerKeyMapping(KeyMapping keyMapping) {
        Options opts = options();
        if (opts == null) {
            return;
        }
        try {
            Field field;
            try {
                field = Options.class.getField("keyMappings");
            } catch (NoSuchFieldException missing) {
                field = Options.class.getDeclaredField("keyMappings");
            }
            field.setAccessible(true);
            KeyMapping[] current = (KeyMapping[]) field.get(opts);
            if (current == null) {
                current = new KeyMapping[0];
            }
            for (KeyMapping existing : current) {
                if (existing == keyMapping) {
                    return;
                }
            }
            KeyMapping[] next = new KeyMapping[current.length + 1];
            System.arraycopy(current, 0, next, 0, current.length);
            next[current.length] = keyMapping;
            field.set(opts, next);
            keyMappings++;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] key mapping registration failed for " + keyMapping.getName() + ": " + failure);
        }
    }

    static void noteBlockColor() {
        blockColorsRegistered++;
    }

    static void noteItemColor() {
        itemColorsRegistered++;
    }

    private static Method particleRegister(ParticleEngine engine, Object argument, String parameterType) {
        for (Method method : ParticleEngine.class.getDeclaredMethods()) {
            if (!"register".equals(method.getName()) || method.getParameterCount() != 2) {
                continue;
            }
            Class<?> second = method.getParameterTypes()[1];
            if (second.getName().equals(parameterType) && second.isInstance(argument)) {
                return method;
            }
        }
        return null;
    }

    private static void invokeParticle(ParticleEngine engine, ParticleType<?> type, Object argument, String parameterType) {
        if (engine == null || type == null || argument == null) {
            return;
        }
        try {
            Method method = particleRegister(engine, argument, parameterType);
            if (method == null) {
                System.out.println("[Puzzle] no ParticleEngine.register overload for " + parameterType
                        + " (type=" + type + ")");
                return;
            }
            method.setAccessible(true);
            method.invoke(engine, type, argument);
            particles++;
        } catch (Throwable failure) {
            System.out.println("[Puzzle] particle registration failed for " + type + ": "
                    + (failure.getCause() != null ? failure.getCause() : failure));
        }
    }

    static void registerParticle(ParticleEngine engine, ParticleType<?> type, Object provider) {
        invokeParticle(engine, type, provider, "net.minecraft.client.particle.ParticleProvider");
    }

    static void registerParticleSprite(ParticleEngine engine, ParticleType<?> type, Object sprite) {
        invokeParticle(engine, type, sprite, "net.minecraft.client.particle.ParticleProvider$Sprite");
    }

    static void registerParticleSpriteSet(ParticleEngine engine, ParticleType<?> type, Object registration) {
        invokeParticle(engine, type, registration,
                "net.minecraft.client.particle.ParticleEngine$SpriteParticleRegistration");
    }

    static void registerShader(ShaderInstance shader, Consumer<ShaderInstance> onLoaded) {
        shaders++;
        if (onLoaded != null) {
            try {
                onLoaded.accept(shader);
            } catch (Throwable failure) {
                System.out.println("[Puzzle] shader callback failed: " + failure);
            }
        }
    }

    static void addGuiLayer(LayeredDraw.Layer layer, boolean above) {
        if (layer == null) {
            return;
        }
        if (above) {
            LAYERS_ABOVE.add(layer);
        } else {
            LAYERS_BELOW.add(layer);
        }
    }

    static void registerAdditionalModel(ModelResourceLocation location) {
        if (location == null) {
            return;
        }
        EXTRA_MODELS.putIfAbsent(location, Boolean.TRUE);
        models++;
    }

    static void registerGeometryLoader(ResourceLocation name, IGeometryLoader loader) {
        if (name == null || loader == null) {
            return;
        }
        GEOMETRY_LOADERS.put(name, loader);
        geometryLoaders++;
    }

    private static void attachGuiLayers() {
        if (layersAttached) {
            return;
        }
        Minecraft mc = minecraft();
        if (mc == null || mc.gui == null) {
            if (!LAYERS_ABOVE.isEmpty() || !LAYERS_BELOW.isEmpty()) {
                System.out.println("[Puzzle] GUI layers deferred: gui not ready");
            }
            return;
        }
        try {
            Field guiLayers = Gui.class.getDeclaredField("layers");
            guiLayers.setAccessible(true);
            Object layered = guiLayers.get(mc.gui);
            if (layered == null) {
                return;
            }
            Field listField = LayeredDraw.class.getDeclaredField("layers");
            listField.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<LayeredDraw.Layer> list = (List<LayeredDraw.Layer>) listField.get(layered);
            if (list == null) {
                return;
            }
            if (!LAYERS_BELOW.isEmpty()) {
                list.addAll(0, new ArrayList<>(LAYERS_BELOW));
            }
            if (!LAYERS_ABOVE.isEmpty()) {
                list.addAll(new ArrayList<>(LAYERS_ABOVE));
            }
            layersAttached = true;
            if (!LAYERS_ABOVE.isEmpty() || !LAYERS_BELOW.isEmpty()) {
                System.out.println("[Puzzle] GUI layers attached: above=" + LAYERS_ABOVE.size()
                        + " below=" + LAYERS_BELOW.size() + " total=" + list.size());
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] GUI layer attach failed: " + failure);
        }
    }
}
