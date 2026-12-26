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
    private static final String FLUID_STATE = "net/minecraft/world/level/material/FluidState";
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
    private static final String FRIENDLY_BYTE_BUF = "net/minecraft/network/FriendlyByteBuf";
    private static final String CONNECTION = "net/minecraft/network/Connection";
    private static final String LEVEL = "net/minecraft/world/level/Level";
    private static final String BLOCK_ENTITY = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String LEVEL_CHUNK = "net/minecraft/world/level/chunk/LevelChunk";
    private static final String BAKED_QUAD = "net/minecraft/client/renderer/block/model/BakedQuad";
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String BLOCK_AND_TINT_GETTER = "net/minecraft/world/level/BlockAndTintGetter";
    private static final String BLOCK_STATE_EXTENSION = "net/neoforged/neoforge/common/extensions/IBlockStateExtension";
    private static final String BLOCK_AND_TINT_GETTER_EXTENSION = "net/neoforged/neoforge/common/extensions/IBlockAndTintGetterExtension";
    private static final String MODEL_BAKER_IMPL = "net/minecraft/client/resources/model/ModelBakery$ModelBakerImpl";
    private static final String BLOCK_MODEL = "net/minecraft/client/renderer/block/model/BlockModel";
    private static final String ABSTRACT_WIDGET = "net/minecraft/client/gui/components/AbstractWidget";
    private static final String BLOCK_GEOMETRY_CONTEXT = "net/neoforged/neoforge/client/model/geometry/BlockGeometryBakingContext";
    private static final String BAKED_QUAD_CTOR5 = "([IILnet/minecraft/core/Direction;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;Z)V";
    private static final String BAKED_QUAD_CTOR6 = "([IILnet/minecraft/core/Direction;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;ZZ)V";
    private static final String FRIENDLY_BYTE_BUF_EXTENSION =
            "net/neoforged/neoforge/common/extensions/IFriendlyByteBufExtension";

    private NeoForgeVanillaMembersCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return FOOD_BUILDER.replace('/', '.').equals(dotted)
                || RENDER_TYPES.replace('/', '.').equals(dotted)
                || ITEM_PROPERTIES.replace('/', '.').equals(dotted)
                || REGISTRY.replace('/', '.').equals(dotted)
                || FLUID.replace('/', '.').equals(dotted)
                || FLUID_STATE.replace('/', '.').equals(dotted)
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
                || BAKED_MODEL.replace('/', '.').equals(dotted)
                || FRIENDLY_BYTE_BUF.replace('/', '.').equals(dotted)
                || CONNECTION.replace('/', '.').equals(dotted)
                || LEVEL.replace('/', '.').equals(dotted)
                || BLOCK_ENTITY.replace('/', '.').equals(dotted)
                || LEVEL_CHUNK.replace('/', '.').equals(dotted)
                || BAKED_QUAD.replace('/', '.').equals(dotted)
                || BLOCK_STATE.replace('/', '.').equals(dotted)
                || BLOCK_AND_TINT_GETTER.replace('/', '.').equals(dotted)
                || MODEL_BAKER_IMPL.replace('/', '.').equals(dotted)
                || BLOCK_MODEL.replace('/', '.').equals(dotted)
                || ABSTRACT_WIDGET.replace('/', '.').equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
                if (FRIENDLY_BYTE_BUF.equals(name)) {
                    java.util.List<String> list = new java.util.ArrayList<>(java.util.Arrays.asList(interfaces));
                    if (!list.contains(FRIENDLY_BYTE_BUF_EXTENSION)) {
                        list.add(FRIENDLY_BYTE_BUF_EXTENSION);
                    }
                    interfaces = list.toArray(new String[0]);
                }
                if (BLOCK_STATE.equals(name)) {
                    java.util.List<String> list = new java.util.ArrayList<>(java.util.Arrays.asList(interfaces));
                    if (!list.contains(BLOCK_STATE_EXTENSION)) {
                        list.add(BLOCK_STATE_EXTENSION);
                    }
                    interfaces = list.toArray(new String[0]);
                }
                if (BLOCK_AND_TINT_GETTER.equals(name)) {
                    java.util.List<String> list = new java.util.ArrayList<>(java.util.Arrays.asList(interfaces));
                    if (!list.contains(BLOCK_AND_TINT_GETTER_EXTENSION)) {
                        list.add(BLOCK_AND_TINT_GETTER_EXTENSION);
                    }
                    interfaces = list.toArray(new String[0]);
                }
                super.visit(version, access, name, signature, superName, interfaces);
            }

            @Override
            public org.objectweb.asm.MethodVisitor visitMethod(int access, String methodName, String descriptor,
                    String signature, String[] exceptions) {
                org.objectweb.asm.MethodVisitor target = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (ABSTRACT_WIDGET.replace('/', '.').equals(name.replace('/', '.')) && "<init>".equals(methodName)) {
                    return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, target) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.ICONST_M1);
                                super.visitFieldInsn(Opcodes.PUTFIELD, ABSTRACT_WIDGET, "packedFGColor", "I");
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (BLOCK_MODEL.replace('/', '.').equals(name.replace('/', '.')) && "<init>".equals(methodName)) {
                    return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, target) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitTypeInsn(Opcodes.NEW, BLOCK_GEOMETRY_CONTEXT);
                                super.visitInsn(Opcodes.DUP);
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitMethodInsn(Opcodes.INVOKESPECIAL, BLOCK_GEOMETRY_CONTEXT, "<init>",
                                        "(Lnet/minecraft/client/renderer/block/model/BlockModel;)V", false);
                                super.visitFieldInsn(Opcodes.PUTFIELD, BLOCK_MODEL, "customData",
                                        "Lnet/neoforged/neoforge/client/model/geometry/BlockGeometryBakingContext;");
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                if (MODEL_BAKER_IMPL.replace('/', '.').equals(name.replace('/', '.')) && "bake".equals(methodName)
                        && "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/model/ModelState;)Lnet/minecraft/client/resources/model/BakedModel;".equals(descriptor)) {
                    return new ReplaceBodyMethodVisitor(target, MODEL_BAKER_IMPL, "modelTextureGetter") {
                        @Override
                        protected void emitBody(MethodVisitor mv) {
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitVarInsn(Opcodes.ALOAD, 1);
                            mv.visitVarInsn(Opcodes.ALOAD, 2);
                            mv.visitVarInsn(Opcodes.ALOAD, 0);
                            mv.visitFieldInsn(Opcodes.GETFIELD, MODEL_BAKER_IMPL, "modelTextureGetter",
                                    "Ljava/util/function/Function;");
                            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MODEL_BAKER_IMPL, "bake",
                                    "(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/client/resources/model/ModelState;Ljava/util/function/Function;)Lnet/minecraft/client/resources/model/BakedModel;", false);
                            mv.visitInsn(Opcodes.ARETURN);
                        }
                    };
                }
                if (BAKED_QUAD.replace('/', '.').equals(name.replace('/', '.'))
                        && "<init>".equals(methodName) && BAKED_QUAD_CTOR5.equals(descriptor)) {
                    return new org.objectweb.asm.MethodVisitor(Opcodes.ASM9, target) {
                        @Override
                        public void visitInsn(int opcode) {
                            if (opcode == Opcodes.RETURN) {
                                super.visitVarInsn(Opcodes.ALOAD, 0);
                                super.visitInsn(Opcodes.ICONST_1);
                                super.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "hasAmbientOcclusion", "Z");
                            }
                            super.visitInsn(opcode);
                        }
                    };
                }
                return target;
            }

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
                } else if (FLUID_STATE.replace('/', '.').equals(dotted)) {
                    fluidStateType();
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
                    bakedModelAmbientOcclusion();
                } else if (CONNECTION.replace('/', '.').equals(dotted)) {
                    connectionDirection();
                } else if (LEVEL.replace('/', '.').equals(dotted)) {
                    levelModelDataManager();
                } else if (BLOCK_ENTITY.replace('/', '.').equals(dotted)) {
                    blockEntityModelData();
                } else if (LEVEL_CHUNK.replace('/', '.').equals(dotted)) {
                    levelChunkAuxLight();
                } else if (BAKED_QUAD.replace('/', '.').equals(dotted)) {
                    bakedQuad();
                } else if (MODEL_BAKER_IMPL.replace('/', '.').equals(dotted)) {
                    modelBakerImpl();
                } else if (BLOCK_MODEL.replace('/', '.').equals(dotted)) {
                    org.objectweb.asm.FieldVisitor fv = super.visitField(
                            Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "customData",
                            "Lnet/neoforged/neoforge/client/model/geometry/BlockGeometryBakingContext;", null, null);
                    if (fv != null) {
                        fv.visitEnd();
                    }
                } else if (ABSTRACT_WIDGET.replace('/', '.').equals(dotted)) {
                    abstractWidget();
                }
                super.visitEnd();
            }

            /** NeoForge adds a settable foreground color to AbstractWidget. */
            private void abstractWidget() {
                org.objectweb.asm.FieldVisitor fv = super.visitField(
                        Opcodes.ACC_PROTECTED, "packedFGColor", "I", null, null);
                if (fv != null) {
                    fv.visitEnd();
                }
                MethodVisitor get = super.visitMethod(Opcodes.ACC_PUBLIC, "getFGColor", "()I", null, null);
                if (get != null) {
                    get.visitCode();
                    org.objectweb.asm.Label fallback = new org.objectweb.asm.Label();
                    org.objectweb.asm.Label inactive = new org.objectweb.asm.Label();
                    org.objectweb.asm.Label done = new org.objectweb.asm.Label();
                    get.visitVarInsn(Opcodes.ALOAD, 0);
                    get.visitFieldInsn(Opcodes.GETFIELD, ABSTRACT_WIDGET, "packedFGColor", "I");
                    get.visitInsn(Opcodes.DUP);
                    get.visitInsn(Opcodes.ICONST_M1);
                    get.visitJumpInsn(Opcodes.IF_ICMPEQ, fallback);
                    get.visitInsn(Opcodes.IRETURN);
                    get.visitLabel(fallback);
                    get.visitInsn(Opcodes.POP);
                    get.visitVarInsn(Opcodes.ALOAD, 0);
                    get.visitFieldInsn(Opcodes.GETFIELD, ABSTRACT_WIDGET, "active", "Z");
                    get.visitJumpInsn(Opcodes.IFEQ, inactive);
                    get.visitLdcInsn(16777215);
                    get.visitJumpInsn(Opcodes.GOTO, done);
                    get.visitLabel(inactive);
                    get.visitLdcInsn(10526880);
                    get.visitLabel(done);
                    get.visitInsn(Opcodes.IRETURN);
                    get.visitMaxs(3, 1);
                    get.visitEnd();
                }
                MethodVisitor set = super.visitMethod(Opcodes.ACC_PUBLIC, "setFGColor", "(I)V", null, null);
                if (set != null) {
                    set.visitCode();
                    set.visitVarInsn(Opcodes.ALOAD, 0);
                    set.visitVarInsn(Opcodes.ILOAD, 1);
                    set.visitFieldInsn(Opcodes.PUTFIELD, ABSTRACT_WIDGET, "packedFGColor", "I");
                    set.visitInsn(Opcodes.RETURN);
                    set.visitMaxs(2, 2);
                    set.visitEnd();
                }
                MethodVisitor clear = super.visitMethod(Opcodes.ACC_PUBLIC, "clearFGColor", "()V", null, null);
                if (clear != null) {
                    clear.visitCode();
                    clear.visitVarInsn(Opcodes.ALOAD, 0);
                    clear.visitInsn(Opcodes.ICONST_M1);
                    clear.visitFieldInsn(Opcodes.PUTFIELD, ABSTRACT_WIDGET, "packedFGColor", "I");
                    clear.visitInsn(Opcodes.RETURN);
                    clear.visitMaxs(2, 1);
                    clear.visitEnd();
                }
            }

            /** NeoForge adds a PacketFlow direction accessor to Connection (Moonlight uses it for payload contexts). */
            private void connectionDirection() {
                MethodVisitor direction = super.visitMethod(Opcodes.ACC_PUBLIC, "getDirection",
                        "()Lnet/minecraft/network/protocol/PacketFlow;", null, null);
                if (direction != null) {
                    direction.visitCode();
                    direction.visitVarInsn(Opcodes.ALOAD, 0);
                    direction.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CONNECTION, "getReceiving",
                            "()Lnet/minecraft/network/protocol/PacketFlow;", false);
                    direction.visitInsn(Opcodes.ARETURN);
                    direction.visitMaxs(0, 0);
                    direction.visitEnd();
                }
            }

            /** NeoForge adds a per-level cache for block entity model data (used by Sodium). */
            private void levelModelDataManager() {
                MethodVisitor manager = super.visitMethod(Opcodes.ACC_PUBLIC, "getModelDataManager",
                        "()Lnet/neoforged/neoforge/client/model/data/ModelDataManager;", null, null);
                if (manager != null) {
                    manager.visitCode();
                    manager.visitVarInsn(Opcodes.ALOAD, 0);
                    manager.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/model/data/ModelDataManager", "get",
                            "(Lnet/minecraft/world/level/Level;)Lnet/neoforged/neoforge/client/model/data/ModelDataManager;", false);
                    manager.visitInsn(Opcodes.ARETURN);
                    manager.visitMaxs(0, 0);
                    manager.visitEnd();
                }
            }

            /** NeoForge adds sprites-aware bake/getTopLevelModel/getModelTextureGetter methods used by Fabric's model loading API. */
            private void modelBakerImpl() {
                MethodVisitor bake = super.visitMethod(Opcodes.ACC_PUBLIC, "bake",
                        "(Lnet/minecraft/resources/ResourceLocation;"
                                + "Lnet/minecraft/client/resources/model/ModelState;"
                                + "Ljava/util/function/Function;)"
                                + "Lnet/minecraft/client/resources/model/BakedModel;", null, null);
                if (bake != null) {
                    bake.visitCode();
                    bake.visitVarInsn(Opcodes.ALOAD, 0);
                    bake.visitVarInsn(Opcodes.ALOAD, 0);
                    bake.visitVarInsn(Opcodes.ALOAD, 1);
                    bake.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MODEL_BAKER_IMPL, "getModel",
                            "(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/resources/model/UnbakedModel;", false);
                    bake.visitVarInsn(Opcodes.ALOAD, 2);
                    bake.visitVarInsn(Opcodes.ALOAD, 3);
                    bake.visitMethodInsn(Opcodes.INVOKEVIRTUAL, MODEL_BAKER_IMPL, "bakeUncached",
                            "(Lnet/minecraft/client/resources/model/UnbakedModel;"
                                    + "Lnet/minecraft/client/resources/model/ModelState;"
                                    + "Ljava/util/function/Function;)"
                                    + "Lnet/minecraft/client/resources/model/BakedModel;", false);
                    bake.visitInsn(Opcodes.ARETURN);
                    bake.visitMaxs(0, 0);
                    bake.visitEnd();
                }
                MethodVisitor bakeUncached = super.visitMethod(Opcodes.ACC_PUBLIC, "bakeUncached",
                        "(Lnet/minecraft/client/resources/model/UnbakedModel;"
                                + "Lnet/minecraft/client/resources/model/ModelState;"
                                + "Ljava/util/function/Function;)"
                                + "Lnet/minecraft/client/resources/model/BakedModel;", null, null);
                if (bakeUncached != null) {
                    bakeUncached.visitCode();
                    bakeUncached.visitVarInsn(Opcodes.ALOAD, 0);
                    bakeUncached.visitVarInsn(Opcodes.ALOAD, 1);
                    bakeUncached.visitVarInsn(Opcodes.ALOAD, 2);
                    bakeUncached.visitVarInsn(Opcodes.ALOAD, 3);
                    bakeUncached.visitMethodInsn(Opcodes.INVOKESTATIC, "dev/puzzle/bridge/ModelBakerBridge",
                            "bakeUncached",
                            "(Lnet/minecraft/client/resources/model/ModelBaker;"
                                    + "Lnet/minecraft/client/resources/model/UnbakedModel;"
                                    + "Lnet/minecraft/client/resources/model/ModelState;"
                                    + "Ljava/util/function/Function;)"
                                    + "Lnet/minecraft/client/resources/model/BakedModel;", false);
                    bakeUncached.visitInsn(Opcodes.ARETURN);
                    bakeUncached.visitMaxs(0, 0);
                    bakeUncached.visitEnd();
                }
                MethodVisitor textureGetter = super.visitMethod(Opcodes.ACC_PUBLIC, "getModelTextureGetter",
                        "()Ljava/util/function/Function;", null, null);
                if (textureGetter != null) {
                    textureGetter.visitCode();
                    textureGetter.visitVarInsn(Opcodes.ALOAD, 0);
                    textureGetter.visitFieldInsn(Opcodes.GETFIELD, MODEL_BAKER_IMPL, "modelTextureGetter",
                            "Ljava/util/function/Function;");
                    textureGetter.visitInsn(Opcodes.ARETURN);
                    textureGetter.visitMaxs(0, 0);
                    textureGetter.visitEnd();
                }
            }

            /** NeoForge adds model/render-type aware AO control to BakedModel. */
            private void bakedModelAmbientOcclusion() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "useAmbientOcclusion",
                        "(Lnet/minecraft/world/level/block/state/BlockState;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Lnet/neoforged/neoforge/common/util/TriState;",
                        null, null);
                if (method != null) {
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitMethodInsn(Opcodes.INVOKEINTERFACE, BAKED_MODEL, "useAmbientOcclusion", "()Z", true);
                    org.objectweb.asm.Label noAo = new org.objectweb.asm.Label();
                    method.visitJumpInsn(Opcodes.IFEQ, noAo);
                    method.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/util/TriState", "DEFAULT",
                            "Lnet/neoforged/neoforge/common/util/TriState;");
                    org.objectweb.asm.Label done = new org.objectweb.asm.Label();
                    method.visitJumpInsn(Opcodes.GOTO, done);
                    method.visitLabel(noAo);
                    method.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/common/util/TriState", "FALSE",
                            "Lnet/neoforged/neoforge/common/util/TriState;");
                    method.visitLabel(done);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
            }

            /** NeoForge 1.21.1 adds an ambient occlusion flag and a 6-arg constructor to BakedQuad. */
            private void bakedQuad() {
                org.objectweb.asm.FieldVisitor ao = super.visitField(
                        Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "hasAmbientOcclusion", "Z", null, null);
                ao.visitEnd();
                org.objectweb.asm.MethodVisitor getter = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "hasAmbientOcclusion", "()Z", null, null);
                getter.visitCode();
                getter.visitVarInsn(Opcodes.ALOAD, 0);
                getter.visitFieldInsn(Opcodes.GETFIELD, BAKED_QUAD, "hasAmbientOcclusion", "Z");
                getter.visitInsn(Opcodes.IRETURN);
                getter.visitMaxs(0, 0);
                getter.visitEnd();
                org.objectweb.asm.MethodVisitor ctor = super.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                        BAKED_QUAD_CTOR6, null, null);
                ctor.visitCode();
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ALOAD, 1);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "vertices", "[I");
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ILOAD, 2);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "tintIndex", "I");
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ALOAD, 3);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "direction", "Lnet/minecraft/core/Direction;");
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ALOAD, 4);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "sprite",
                        "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;");
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ILOAD, 5);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "shade", "Z");
                ctor.visitVarInsn(Opcodes.ALOAD, 0);
                ctor.visitVarInsn(Opcodes.ILOAD, 6);
                ctor.visitFieldInsn(Opcodes.PUTFIELD, BAKED_QUAD, "hasAmbientOcclusion", "Z");
                ctor.visitInsn(Opcodes.RETURN);
                ctor.visitMaxs(0, 0);
                ctor.visitEnd();
            }

            /** NeoForge adds per-chunk auxiliary light managers (Sodium casts them to SodiumAuxiliaryLightManager). */
            private void levelChunkAuxLight() {
                MethodVisitor byPos = super.visitMethod(Opcodes.ACC_PUBLIC, "getAuxLightManager",
                        "(Lnet/minecraft/core/BlockPos;)Lnet/neoforged/neoforge/common/world/AuxiliaryLightManager;",
                        null, null);
                if (byPos != null) {
                    byPos.visitCode();
                    byPos.visitVarInsn(Opcodes.ALOAD, 0);
                    byPos.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/common/world/LevelChunkAuxiliaryLightManager",
                            "get", "(Lnet/minecraft/world/level/chunk/LevelChunk;)Lnet/neoforged/neoforge/common/world/LevelChunkAuxiliaryLightManager;", false);
                    byPos.visitInsn(Opcodes.ARETURN);
                    byPos.visitMaxs(0, 0);
                    byPos.visitEnd();
                }
                MethodVisitor byChunk = super.visitMethod(Opcodes.ACC_PUBLIC, "getAuxLightManager",
                        "(Lnet/minecraft/world/level/ChunkPos;)Lnet/neoforged/neoforge/common/world/LevelChunkAuxiliaryLightManager;",
                        null, null);
                if (byChunk != null) {
                    byChunk.visitCode();
                    byChunk.visitVarInsn(Opcodes.ALOAD, 0);
                    byChunk.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/common/world/LevelChunkAuxiliaryLightManager",
                            "get", "(Lnet/minecraft/world/level/chunk/LevelChunk;)Lnet/neoforged/neoforge/common/world/LevelChunkAuxiliaryLightManager;", false);
                    byChunk.visitInsn(Opcodes.ARETURN);
                    byChunk.visitMaxs(0, 0);
                    byChunk.visitEnd();
                }
            }

            /** NeoForge adds model data hooks to BlockEntity. */
            private void blockEntityModelData() {
                MethodVisitor get = super.visitMethod(Opcodes.ACC_PUBLIC, "getModelData",
                        "()Lnet/neoforged/neoforge/client/model/data/ModelData;", null, null);
                if (get != null) {
                    get.visitCode();
                    get.visitFieldInsn(Opcodes.GETSTATIC, "net/neoforged/neoforge/client/model/data/ModelData",
                            "EMPTY", "Lnet/neoforged/neoforge/client/model/data/ModelData;");
                    get.visitInsn(Opcodes.ARETURN);
                    get.visitMaxs(0, 0);
                    get.visitEnd();
                }
                MethodVisitor refresh = super.visitMethod(Opcodes.ACC_PUBLIC, "requestModelDataUpdate", "()V",
                        null, null);
                if (refresh != null) {
                    refresh.visitCode();
                    refresh.visitVarInsn(Opcodes.ALOAD, 0);
                    refresh.visitMethodInsn(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/client/model/data/ModelDataManager",
                            "requestRefreshFor",
                            "(Lnet/minecraft/world/level/block/entity/BlockEntity;)V", false);
                    refresh.visitInsn(Opcodes.RETURN);
                    refresh.visitMaxs(0, 0);
                    refresh.visitEnd();
                }
                MethodVisitor outline = super.visitMethod(Opcodes.ACC_PUBLIC, "hasCustomOutlineRendering",
                        "(Lnet/minecraft/world/entity/player/Player;)Z", null, null);
                if (outline != null) {
                    outline.visitCode();
                    outline.visitInsn(Opcodes.ICONST_0);
                    outline.visitInsn(Opcodes.IRETURN);
                    outline.visitMaxs(0, 0);
                    outline.visitEnd();
                }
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
                MethodVisitor modelData = super.visitMethod(Opcodes.ACC_PUBLIC, "getModelData",
                        "(Lnet/minecraft/world/level/BlockAndTintGetter;"
                                + "Lnet/minecraft/core/BlockPos;"
                                + "Lnet/minecraft/world/level/block/state/BlockState;"
                                + "Lnet/neoforged/neoforge/client/model/data/ModelData;)"
                                + "Lnet/neoforged/neoforge/client/model/data/ModelData;", null, null);
                if (modelData != null) {
                    modelData.visitCode();
                    modelData.visitVarInsn(Opcodes.ALOAD, 4);
                    modelData.visitInsn(Opcodes.ARETURN);
                    modelData.visitMaxs(0, 0);
                    modelData.visitEnd();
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

            private void fluidStateType() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "getFluidType", "()Lnet/neoforged/neoforge/fluids/FluidType;", null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/world/level/material/FluidState", "getType",
                        "()Lnet/minecraft/world/level/material/Fluid;", false);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL,
                        "net/minecraft/world/level/material/Fluid", "getFluidType",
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

    /** Replaces a method body with simple straight-line bytecode. */
    private abstract static class ReplaceBodyMethodVisitor extends MethodVisitor {
        private final MethodVisitor delegate;
        private boolean emitted;

        ReplaceBodyMethodVisitor(MethodVisitor delegate, String owner, String unused) {
            super(Opcodes.ASM9);
            this.delegate = delegate;
        }

        protected abstract void emitBody(MethodVisitor mv);

        @Override
        public void visitCode() {
            if (!emitted) {
                emitted = true;
                emitBody(delegate);
            }
        }

        @Override public void visitInsn(int opcode) { }
        @Override public void visitIntInsn(int opcode, int operand) { }
        @Override public void visitVarInsn(int opcode, int var) { }
        @Override public void visitTypeInsn(int opcode, String type) { }
        @Override public void visitFieldInsn(int opcode, String owner, String name, String descriptor) { }
        @Override public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) { }
        @Override public void visitInvokeDynamicInsn(String name, String descriptor, org.objectweb.asm.Handle bootstrapMethodHandle, Object... bootstrapMethodArguments) { }
        @Override public void visitJumpInsn(int opcode, org.objectweb.asm.Label label) { }
        @Override public void visitLabel(org.objectweb.asm.Label label) { }
        @Override public void visitLdcInsn(Object value) { }
        @Override public void visitIincInsn(int var, int increment) { }
        @Override public void visitTableSwitchInsn(int min, int max, org.objectweb.asm.Label dflt, org.objectweb.asm.Label... labels) { }
        @Override public void visitLookupSwitchInsn(org.objectweb.asm.Label dflt, int[] keys, org.objectweb.asm.Label[] labels) { }
        @Override public void visitMultiANewArrayInsn(String descriptor, int numDimensions) { }
        @Override public void visitTryCatchBlock(org.objectweb.asm.Label start, org.objectweb.asm.Label end, org.objectweb.asm.Label handler, String type) { }
        @Override public void visitLocalVariable(String name, String descriptor, String signature, org.objectweb.asm.Label start, org.objectweb.asm.Label end, int index) { }
        @Override public void visitLineNumber(int line, org.objectweb.asm.Label start) { }
        @Override public void visitMaxs(int maxStack, int maxLocals) { }

        @Override
        public void visitEnd() {
            delegate.visitMaxs(0, 0);
            delegate.visitEnd();
        }
    }
}
