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
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;


/** NeoForge patches a handful of vanilla classes with extra members. */
public final class NeoForgeVanillaMembersCompat {

    private static final String FOOD_BUILDER = "net/minecraft/world/food/FoodProperties$Builder";
    private static final String RENDER_TYPES = "net/minecraft/client/renderer/ItemBlockRenderTypes";
    private static final String ITEM_PROPERTIES = "net/minecraft/client/renderer/item/ItemProperties";
    private static final String REGISTRY = "net/minecraft/core/Registry";
    private static final String FLUID = "net/minecraft/world/level/material/Fluid";
    private static final String MODEL_RESOURCE_LOCATION =
            "net/minecraft/client/resources/model/ModelResourceLocation";
    private static final String LANGUAGE_MANAGER =
            "net/minecraft/client/resources/language/LanguageManager";
    private static final String BLOCK_PROPERTIES =
            "net/minecraft/world/level/block/state/BlockBehaviour$Properties";
    private static final String FENCE_GATE = "net/minecraft/world/level/block/FenceGateBlock";
    private static final String FLOWER_POT = "net/minecraft/world/level/block/FlowerPotBlock";
    private static final String SWORD_ITEM = "net/minecraft/world/item/SwordItem";
    private static final String POWERED_RAIL = "net/minecraft/world/level/block/PoweredRailBlock";
    private static final String DETECTOR_RAIL = "net/minecraft/world/level/block/DetectorRailBlock";
    private static final String STAIR_BLOCK = "net/minecraft/world/level/block/StairBlock";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String NON_NULL_LIST = "net/minecraft/core/NonNullList";
    private static final String BAKED_MODEL = "net/minecraft/client/resources/model/BakedModel";

    private NeoForgeVanillaMembersCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return FOOD_BUILDER.replace('/', '.').equals(dotted)
                || RENDER_TYPES.replace('/', '.').equals(dotted)
                || ITEM_PROPERTIES.replace('/', '.').equals(dotted)
                || REGISTRY.replace('/', '.').equals(dotted)
                || FLUID.replace('/', '.').equals(dotted)
                || MODEL_RESOURCE_LOCATION.replace('/', '.').equals(dotted)
                || LANGUAGE_MANAGER.replace('/', '.').equals(dotted)
                || BLOCK_PROPERTIES.replace('/', '.').equals(dotted)
                || FENCE_GATE.replace('/', '.').equals(dotted)
                || FLOWER_POT.replace('/', '.').equals(dotted)
                || SWORD_ITEM.replace('/', '.').equals(dotted)
                || POWERED_RAIL.replace('/', '.').equals(dotted)
                || DETECTOR_RAIL.replace('/', '.').equals(dotted)
                || STAIR_BLOCK.replace('/', '.').equals(dotted)
                || ITEM.replace('/', '.').equals(dotted)
                || ITEM_STACK.replace('/', '.').equals(dotted)
                || NON_NULL_LIST.replace('/', '.').equals(dotted)
                || BAKED_MODEL.replace('/', '.').equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                String dotted = name.replace('/', '.');
                if (FOOD_BUILDER.replace('/', '.').equals(dotted)) {
                    foodEffect();
                } else if (RENDER_TYPES.replace('/', '.').equals(dotted)) {
                    renderLayer();
                } else if (ITEM_PROPERTIES.replace('/', '.').equals(dotted)) {
                    itemProperties();
                } else if (REGISTRY.replace('/', '.').equals(dotted)) {
                    registryAlias();
                } else if (FLUID.replace('/', '.').equals(dotted)) {
                    fluidType();
                } else if (MODEL_RESOURCE_LOCATION.replace('/', '.').equals(dotted)) {
                    modelResourceLocationStandalone();
                } else if (LANGUAGE_MANAGER.replace('/', '.').equals(dotted)) {
                    languageManagerJavaLocale();
                } else if (BLOCK_PROPERTIES.replace('/', '.').equals(dotted)) {
                    blockPropertiesLootFrom();
                } else if (FENCE_GATE.replace('/', '.').equals(dotted)) {
                    fenceGateSoundsConstructor();
                } else if (FLOWER_POT.replace('/', '.').equals(dotted)) {
                    flowerPotAddPlant();
                } else if (SWORD_ITEM.replace('/', '.').equals(dotted)) {
                    swordToolConstructor();
                } else if (POWERED_RAIL.replace('/', '.').equals(dotted)) {
                    poweredRailActivator();
                } else if (ITEM.replace('/', '.').equals(dotted)) {
                    itemMaxStackSizeOverride();
                } else if (ITEM_STACK.replace('/', '.').equals(dotted)) {
                    itemStackComponentSetter();
                } else if (NON_NULL_LIST.replace('/', '.').equals(dotted)) {
                    nonNullListHelpers();
                } else if (BAKED_MODEL.replace('/', '.').equals(dotted)) {
                    bakedModelRenderTypes();
                }
                super.visitEnd();
            }

            /** NeoForge adds render-type lookup to BakedModel. */
            private void bakedModelRenderTypes() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "getRenderTypes",
                        "(Lnet/minecraft/world/level/block/state/BlockState;"
                                + "Lnet/minecraft/util/RandomSource;"
                                + "Lnet/neoforged/neoforge/client/model/data/ModelData;)"
                                + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;", null, null);
                if (method != null) {
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "net/neoforged/neoforge/client/PuzzleClientBridges", "getRenderLayers",
                            "(Lnet/minecraft/world/level/block/state/BlockState;)"
                                    + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;", false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                MethodVisitor quads = super.visitMethod(Opcodes.ACC_PUBLIC, "getQuads",
                        "(Lnet/minecraft/world/level/block/state/BlockState;"
                                + "Lnet/minecraft/core/Direction;"
                                + "Lnet/minecraft/util/RandomSource;"
                                + "Lnet/neoforged/neoforge/client/model/data/ModelData;"
                                + "Lnet/minecraft/client/renderer/RenderType;)"
                                + "Ljava/util/List;", null, null);
                if (quads != null) {
                    quads.visitCode();
                    quads.visitVarInsn(Opcodes.ALOAD, 0);
                    quads.visitVarInsn(Opcodes.ALOAD, 1);
                    quads.visitVarInsn(Opcodes.ALOAD, 2);
                    quads.visitVarInsn(Opcodes.ALOAD, 3);
                    quads.visitMethodInsn(Opcodes.INVOKEINTERFACE, BAKED_MODEL, "getQuads",
                            "(Lnet/minecraft/world/level/block/state/BlockState;"
                                    + "Lnet/minecraft/core/Direction;"
                                    + "Lnet/minecraft/util/RandomSource;)"
                                    + "Ljava/util/List;", true);
                    quads.visitInsn(Opcodes.ARETURN);
                    quads.visitMaxs(0, 0);
                    quads.visitEnd();
                }
                MethodVisitor particleIcon = super.visitMethod(Opcodes.ACC_PUBLIC, "getParticleIcon",
                        "(Lnet/neoforged/neoforge/client/model/data/ModelData;)"
                                + "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", null, null);
                if (particleIcon != null) {
                    particleIcon.visitCode();
                    particleIcon.visitVarInsn(Opcodes.ALOAD, 0);
                    particleIcon.visitMethodInsn(Opcodes.INVOKEINTERFACE, BAKED_MODEL, "getParticleIcon",
                            "()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;", true);
                    particleIcon.visitInsn(Opcodes.ARETURN);
                    particleIcon.visitMaxs(0, 0);
                    particleIcon.visitEnd();
                }
            }

            /** NeoForge adds NonNullList.copyOf(Collection) and codecOf(Codec). */
            private void nonNullListHelpers() {
                MethodVisitor copy = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "copyOf",
                        "(Ljava/util/Collection;)L" + NON_NULL_LIST + ";",
                        "<E:Ljava/lang/Object;>(Ljava/util/Collection<+TE;>;)"
                                + "Lnet/minecraft/core/NonNullList<TE;>;", null);
                if (copy != null) {
                    copy.visitCode();
                    copy.visitVarInsn(Opcodes.ALOAD, 0);
                    copy.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/puzzle/bridge/NonNullListBridge",
                            "copyOf", "(Ljava/util/Collection;)L" + NON_NULL_LIST + ";", false);
                    copy.visitInsn(Opcodes.ARETURN);
                    copy.visitMaxs(0, 0);
                    copy.visitEnd();
                }
                MethodVisitor codec = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "codecOf",
                        "(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;",
                        "<E:Ljava/lang/Object;>(Lcom/mojang/serialization/Codec<TE;>;)"
                                + "Lcom/mojang/serialization/Codec<Lnet/minecraft/core/NonNullList<TE;>;>;", null);
                if (codec != null) {
                    codec.visitCode();
                    codec.visitVarInsn(Opcodes.ALOAD, 0);
                    codec.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/puzzle/bridge/NonNullListBridge",
                            "codecOf", "(Lcom/mojang/serialization/Codec;)Lcom/mojang/serialization/Codec;", false);
                    codec.visitInsn(Opcodes.ARETURN);
                    codec.visitMaxs(0, 0);
                    codec.visitEnd();
                }
            }

            /** NeoForge adds a constructor taking both sound events. */
            private void fenceGateSoundsConstructor() {
                MethodVisitor ctor = super.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                        "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;"
                                + "Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundEvent;)V",
                        null, null);
                if (ctor != null) {
                    ctor.visitCode();
                    ctor.visitVarInsn(Opcodes.ALOAD, 0);
                    ctor.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/world/level/block/state/properties/WoodType",
                            "OAK", "Lnet/minecraft/world/level/block/state/properties/WoodType;");
                    ctor.visitVarInsn(Opcodes.ALOAD, 1);
                    ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, FENCE_GATE, "<init>",
                            "(Lnet/minecraft/world/level/block/state/properties/WoodType;"
                                    + "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V", false);
                    ctor.visitInsn(Opcodes.RETURN);
                    ctor.visitMaxs(0, 0);
                    ctor.visitEnd();
                }
            }

            /** NeoForge patches PoweredRailBlock with an {@code isActivator} flag: a public {@code (Properties, boolean)} constructor and an {@code isActivator()} getter. */
            private void poweredRailActivator() {
                super.visitField(Opcodes.ACC_PRIVATE, "isActivator", "Z", null, null).visitEnd();
                MethodVisitor ctor = super.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                        "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;Z)V",
                        null, null);
                if (ctor != null) {
                    ctor.visitCode();
                    ctor.visitVarInsn(Opcodes.ALOAD, 0);
                    ctor.visitVarInsn(Opcodes.ALOAD, 1);
                    ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, POWERED_RAIL, "<init>",
                            "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V", false);
                    ctor.visitVarInsn(Opcodes.ALOAD, 0);
                    ctor.visitVarInsn(Opcodes.ILOAD, 2);
                    ctor.visitFieldInsn(Opcodes.PUTFIELD, POWERED_RAIL, "isActivator", "Z");
                    ctor.visitInsn(Opcodes.RETURN);
                    ctor.visitMaxs(0, 0);
                    ctor.visitEnd();
                }
                MethodVisitor isActivator = super.visitMethod(Opcodes.ACC_PUBLIC, "isActivator", "()Z",
                        null, null);
                if (isActivator != null) {
                    isActivator.visitCode();
                    isActivator.visitVarInsn(Opcodes.ALOAD, 0);
                    isActivator.visitFieldInsn(Opcodes.GETFIELD, POWERED_RAIL, "isActivator", "Z");
                    isActivator.visitInsn(Opcodes.IRETURN);
                    isActivator.visitMaxs(0, 0);
                    isActivator.visitEnd();
                }
            }

            /** NeoForge adds Item.getMaxStackSize(ItemStack) alongside the vanilla no-arg overload. */
            private void itemMaxStackSizeOverride() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "getMaxStackSize",
                        "(Lnet/minecraft/world/item/ItemStack;)I", null, null);
                if (method != null) {
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ITEM, "getDefaultMaxStackSize", "()I", false);
                    method.visitInsn(Opcodes.IRETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
            }

            /** NeoForge adds ItemStack.set(Supplier<DataComponentType<T>>, T). */
            private void itemStackComponentSetter() {
                MethodVisitor set = super.visitMethod(Opcodes.ACC_PUBLIC, "set",
                        "(Ljava/util/function/Supplier;Ljava/lang/Object;)Ljava/lang/Object;",
                        "<T:Ljava/lang/Object;>(Ljava/util/function/Supplier<"
                                + "Lnet/minecraft/core/component/DataComponentType<+TT;>;>;TT;)TT;", null);
                if (set != null) {
                    set.visitCode();
                    set.visitVarInsn(Opcodes.ALOAD, 0);
                    set.visitVarInsn(Opcodes.ALOAD, 1);
                    set.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get",
                            "()Ljava/lang/Object;", true);
                    set.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/core/component/DataComponentType");
                    set.visitVarInsn(Opcodes.ALOAD, 2);
                    set.visitMethodInsn(Opcodes.INVOKEVIRTUAL, ITEM_STACK, "set",
                            "(Lnet/minecraft/core/component/DataComponentType;Ljava/lang/Object;)Ljava/lang/Object;",
                            false);
                    set.visitInsn(Opcodes.ARETURN);
                    set.visitMaxs(0, 0);
                    set.visitEnd();
                }
            }

            /** NeoForge adds SwordItem(Tier, Properties, Tool). */
            private void swordToolConstructor() {
                MethodVisitor ctor = super.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                        "(Lnet/minecraft/world/item/Tier;Lnet/minecraft/world/item/Item$Properties;"
                                + "Lnet/minecraft/world/item/component/Tool;)V",
                        null, null);
                if (ctor != null) {
                    ctor.visitCode();
                    ctor.visitVarInsn(Opcodes.ALOAD, 0);
                    ctor.visitVarInsn(Opcodes.ALOAD, 1);
                    ctor.visitVarInsn(Opcodes.ALOAD, 2);
                    ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, SWORD_ITEM, "<init>",
                            "(Lnet/minecraft/world/item/Tier;Lnet/minecraft/world/item/Item$Properties;)V", false);
                    ctor.visitInsn(Opcodes.RETURN);
                    ctor.visitMaxs(0, 0);
                    ctor.visitEnd();
                }
            }

            /** NeoForge exposes FlowerPotBlock.addPlant(ResourceLocation, Supplier). */
            private void flowerPotAddPlant() {
                MethodVisitor add = super.visitMethod(Opcodes.ACC_PUBLIC, "addPlant",
                        "(Lnet/minecraft/resources/ResourceLocation;Ljava/util/function/Supplier;)V", null, null);
                if (add != null) {
                    add.visitCode();
                    add.visitVarInsn(Opcodes.ALOAD, 1);
                    add.visitVarInsn(Opcodes.ALOAD, 2);
                    add.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "net/neoforged/neoforge/common/PuzzleFlowerPotPlants", "addPlant",
                            "(Lnet/minecraft/resources/ResourceLocation;Ljava/util/function/Supplier;)V", false);
                    add.visitInsn(Opcodes.RETURN);
                    add.visitMaxs(0, 0);
                    add.visitEnd();
                }
            }

            /** NeoForge aliases: lootFrom(Supplier), lootFrom(ResourceKey), lootFrom(Block). */
            private void blockPropertiesLootFrom() {
                String self = "Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;";
                MethodVisitor supplier = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "lootFrom", "(Ljava/util/function/Supplier;)" + self, null, null);
                if (supplier != null) {
                    supplier.visitCode();
                    supplier.visitVarInsn(Opcodes.ALOAD, 0);
                    supplier.visitVarInsn(Opcodes.ALOAD, 1);
                    supplier.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "net/neoforged/neoforge/common/PuzzleBlockHelpers", "lootKey",
                            "(Ljava/util/function/Supplier;)Lnet/minecraft/resources/ResourceKey;", false);
                    supplier.visitFieldInsn(Opcodes.PUTFIELD,
                            "net/minecraft/world/level/block/state/BlockBehaviour$Properties",
                            "drops", "Lnet/minecraft/resources/ResourceKey;");
                    supplier.visitVarInsn(Opcodes.ALOAD, 0);
                    supplier.visitInsn(Opcodes.ARETURN);
                    supplier.visitMaxs(0, 0);
                    supplier.visitEnd();
                }
                MethodVisitor key = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "lootFrom", "(Lnet/minecraft/resources/ResourceKey;)" + self, null, null);
                if (key != null) {
                    key.visitCode();
                    key.visitVarInsn(Opcodes.ALOAD, 0);
                    key.visitVarInsn(Opcodes.ALOAD, 1);
                    key.visitFieldInsn(Opcodes.PUTFIELD,
                            "net/minecraft/world/level/block/state/BlockBehaviour$Properties",
                            "drops", "Lnet/minecraft/resources/ResourceKey;");
                    key.visitVarInsn(Opcodes.ALOAD, 0);
                    key.visitInsn(Opcodes.ARETURN);
                    key.visitMaxs(0, 0);
                    key.visitEnd();
                }
                MethodVisitor block = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "lootFrom", "(Lnet/minecraft/world/level/block/Block;)" + self, null, null);
                if (block != null) {
                    block.visitCode();
                    block.visitVarInsn(Opcodes.ALOAD, 0);
                    block.visitVarInsn(Opcodes.ALOAD, 1);
                    block.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                            "net/minecraft/world/level/block/state/BlockBehaviour$Properties",
                            "dropsLike", "(Lnet/minecraft/world/level/block/Block;)" + self, false);
                    block.visitInsn(Opcodes.ARETURN);
                    block.visitMaxs(0, 0);
                    block.visitEnd();
                }
            }

            private void modelResourceLocationStandalone() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "standalone",
                        "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/resources/model/ModelResourceLocation;",
                        null, null);
                method.visitCode();
                method.visitTypeInsn(Opcodes.NEW, MODEL_RESOURCE_LOCATION);
                method.visitInsn(Opcodes.DUP);
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitLdcInsn("");
                method.visitMethodInsn(Opcodes.INVOKESPECIAL, MODEL_RESOURCE_LOCATION, "<init>",
                        "(Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)V", false);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void languageManagerJavaLocale() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "getJavaLocale", "()Ljava/util/Locale;", null, null);
                method.visitCode();
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Locale", "getDefault",
                        "()Ljava/util/Locale;", false);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void foodEffect() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "effect",
                        "(Ljava/util/function/Supplier;F)Lnet/minecraft/world/food/FoodProperties$Builder;",
                        "(Ljava/util/function/Supplier<Lnet/minecraft/world/effect/MobEffectInstance;>;F)"
                                + "Lnet/minecraft/world/food/FoodProperties$Builder;",
                        null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get",
                        "()Ljava/lang/Object;", true);
                method.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/world/effect/MobEffectInstance");
                method.visitVarInsn(Opcodes.FLOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/food/FoodProperties$Builder",
                        "effect",
                        "(Lnet/minecraft/world/effect/MobEffectInstance;F)Lnet/minecraft/world/food/FoodProperties$Builder;",
                        false);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void renderLayer() {
                MethodVisitor set = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "setRenderLayer",
                        "(Lnet/minecraft/world/level/block/Block;"
                                + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;)V",
                        null, null);
                set.visitCode();
                set.visitVarInsn(Opcodes.ALOAD, 0);
                set.visitVarInsn(Opcodes.ALOAD, 1);
                set.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/neoforged/neoforge/client/PuzzleClientBridges",
                        "applyRenderLayerTypes",
                        "(Lnet/minecraft/world/level/block/Block;"
                                + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;)V", false);
                set.visitInsn(Opcodes.RETURN);
                set.visitMaxs(0, 0);
                set.visitEnd();

                MethodVisitor direct = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "setRenderLayer",
                        "(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/client/renderer/RenderType;)V",
                        null, null);
                direct.visitCode();
                direct.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/client/renderer/ItemBlockRenderTypes",
                        "TYPE_BY_BLOCK", "Ljava/util/Map;");
                direct.visitVarInsn(Opcodes.ALOAD, 0);
                direct.visitVarInsn(Opcodes.ALOAD, 1);
                direct.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map", "put",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                direct.visitInsn(Opcodes.POP);
                direct.visitInsn(Opcodes.RETURN);
                direct.visitMaxs(0, 0);
                direct.visitEnd();

                MethodVisitor predicate = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "setRenderLayer",
                        "(Lnet/minecraft/world/level/block/Block;Ljava/util/function/Predicate;)V",
                        null, null);
                predicate.visitCode();
                predicate.visitVarInsn(Opcodes.ALOAD, 0);
                predicate.visitVarInsn(Opcodes.ALOAD, 1);
                predicate.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/PuzzleClientBridges",
                        "applyRenderLayer",
                        "(Lnet/minecraft/world/level/block/Block;Ljava/util/function/Predicate;)V", false);
                predicate.visitInsn(Opcodes.RETURN);
                predicate.visitMaxs(0, 0);
                predicate.visitEnd();

                MethodVisitor fluid = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "setRenderLayer",
                        "(Lnet/minecraft/world/level/material/Fluid;Lnet/minecraft/client/renderer/RenderType;)V",
                        null, null);
                fluid.visitCode();
                fluid.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/client/renderer/ItemBlockRenderTypes",
                        "TYPE_BY_FLUID", "Ljava/util/Map;");
                fluid.visitVarInsn(Opcodes.ALOAD, 0);
                fluid.visitVarInsn(Opcodes.ALOAD, 1);
                fluid.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/Map", "put",
                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true);
                fluid.visitInsn(Opcodes.POP);
                fluid.visitInsn(Opcodes.RETURN);
                fluid.visitMaxs(0, 0);
                fluid.visitEnd();

                MethodVisitor getLayers = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "getRenderLayers",
                        "(Lnet/minecraft/world/level/block/state/BlockState;)"
                                + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;",
                        null, null);
                getLayers.visitCode();
                getLayers.visitVarInsn(Opcodes.ALOAD, 0);
                getLayers.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/PuzzleClientBridges",
                        "getRenderLayers",
                        "(Lnet/minecraft/world/level/block/state/BlockState;)"
                                + "Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;", false);
                getLayers.visitInsn(Opcodes.ARETURN);
                getLayers.visitMaxs(0, 0);
                getLayers.visitEnd();
            }

            private void registryAlias() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "addAlias",
                        "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;)V",
                        null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/neoforged/neoforge/registries/RegistryAliases", "addAlias",
                        "(Ljava/lang/Object;Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/resources/ResourceLocation;)V", false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void fluidType() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "getFluidType", "()Lnet/neoforged/neoforge/fluids/FluidType;", null, null);
                method.visitCode();
                method.visitMethodInsn(Opcodes.INVOKESTATIC,
                        "net/neoforged/neoforge/fluids/FluidType", "defaultType",
                        "()Lnet/neoforged/neoforge/fluids/FluidType;", false);
                method.visitInsn(Opcodes.ARETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();
            }

            private void itemProperties() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "register",
                        "(Lnet/minecraft/world/item/Item;Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/client/renderer/item/ItemPropertyFunction;)V",
                        null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/PuzzleClientBridges", "clamp",
                        "(Lnet/minecraft/client/renderer/item/ItemPropertyFunction;)"
                                + "Lnet/minecraft/client/renderer/item/ClampedItemPropertyFunction;", false);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, "net/minecraft/client/renderer/item/ItemProperties",
                        "register",
                        "(Lnet/minecraft/world/item/Item;Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/client/renderer/item/ClampedItemPropertyFunction;)V", false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(0, 0);
                method.visitEnd();

                MethodVisitor generic = super.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "registerGeneric",
                        "(Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/client/renderer/item/ItemPropertyFunction;)"
                                + "Lnet/minecraft/client/renderer/item/ItemPropertyFunction;",
                        null, null);
                generic.visitCode();
                generic.visitVarInsn(Opcodes.ALOAD, 0);
                generic.visitVarInsn(Opcodes.ALOAD, 1);
                generic.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/PuzzleClientBridges",
                        "registerGeneric",
                        "(Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/client/renderer/item/ItemPropertyFunction;)"
                                + "Lnet/minecraft/client/renderer/item/ItemPropertyFunction;", false);
                generic.visitInsn(Opcodes.ARETURN);
                generic.visitMaxs(0, 0);
                generic.visitEnd();
            }
        };
        reader.accept(visitor, ClassReader.SKIP_FRAMES);
        if (name.contains("ItemBlockRenderTypes")) {
            byte[] out = writer.toByteArray();
            System.out.println("[Puzzle] patch-out " + name + " " + bytes.length + "->" + out.length);
            return out;
        }
        System.out.println("[Puzzle] compat: added NeoForge members to " + dotted);
        byte[] out = writer.toByteArray();
        if (POWERED_RAIL.replace('/', '.').equals(dotted)) {
            return railDefaultStateHook(out, POWERED_RAIL);
        }
        if (DETECTOR_RAIL.replace('/', '.').equals(dotted)) {
            return railDefaultStateHook(out, DETECTOR_RAIL);
        }
        if (STAIR_BLOCK.replace('/', '.').equals(dotted)) {
            return stairWaterloggedTolerance(out);
        }
        return out;
    }

    private static final String PROPERTIES_DESC =
            "(Lnet/minecraft/world/level/block/state/BlockBehaviour$Properties;)V";

    /** NeoForge splits the default-state assignment out of the rail constructors into an overridable {@code protected void registerDefaultState()} hook. */
    private static byte[] railDefaultStateHook(byte[] bytes, String owner) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode ctor : node.methods) {
            if (!"<init>".equals(ctor.name) || !PROPERTIES_DESC.equals(ctor.desc)) {
                continue;
            }
            int superIndex = -1;
            int endIndex = -1;
            for (int i = 0; i < ctor.instructions.size(); i++) {
                AbstractInsnNode insn = ctor.instructions.get(i);
                if (superIndex < 0 && insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKESPECIAL && "<init>".equals(call.name)
                        && "net/minecraft/world/level/block/BaseRailBlock".equals(call.owner)) {
                    superIndex = i;
                } else if (superIndex >= 0 && insn instanceof MethodInsnNode call
                        && "registerDefaultState".equals(call.name)
                        && "(Lnet/minecraft/world/level/block/state/BlockState;)V".equals(call.desc)) {
                    endIndex = i;
                    break;
                }
            }
            if (superIndex < 0 || endIndex <= superIndex) {
                continue;
            }
            MethodNode register = new MethodNode(Opcodes.ACC_PROTECTED, "registerDefaultState", "()V",
                    null, null);
            for (int i = superIndex + 1; i <= endIndex; i++) {
                AbstractInsnNode insn = ctor.instructions.get(i);
                if (insn.getOpcode() >= 0) {
                    // Clone: an instruction node stays linked in the constructor list until the range is removed below, and InsnList.add would re-link it.
                    register.instructions.add(insn.clone(new java.util.HashMap<>()));
                }
            }
            register.instructions.add(new InsnNode(Opcodes.RETURN));
            AbstractInsnNode superInsn = ctor.instructions.get(superIndex);
            for (int i = endIndex; i > superIndex; i--) {
                ctor.instructions.remove(ctor.instructions.get(i));
            }
            ctor.instructions.insert(superInsn, registerHookCall(owner));
            node.methods.add(register);
            break;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static InsnList registerHookCall(String owner) {
        InsnList call = new InsnList();
        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
        call.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, owner, "registerDefaultState", "()V", false));
        return call;
    }

    /** FramedBlocks' double stairs drop WATERLOGGED from their state definition; the vanilla StairBlock constructor then trips over the missing property while building its default state. */
    private static byte[] stairWaterloggedTolerance(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode ctor : node.methods) {
            if (!"<init>".equals(ctor.name)) {
                continue;
            }
            for (AbstractInsnNode insn = ctor.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode call) || !"setValue".equals(call.name)
                        || !"net/minecraft/world/level/block/state/BlockState".equals(call.owner)) {
                    continue;
                }
                boolean waterlogged = false;
                int seen = 0;
                for (AbstractInsnNode prev = insn.getPrevious();
                        prev != null && seen < 8 && !waterlogged; prev = prev.getPrevious(), seen++) {
                    if (prev instanceof FieldInsnNode field && "WATERLOGGED".equals(field.name)) {
                        waterlogged = true;
                    }
                }
                if (waterlogged) {
                    call.name = "trySetValue";
                }
            }
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
