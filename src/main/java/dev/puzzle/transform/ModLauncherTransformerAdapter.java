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
package dev.puzzle.transform;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerActivity;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Bridges ModLauncher {@link ITransformer}s (NeoForge coremods) into Puzzle's class pipeline. */
public final class ModLauncherTransformerAdapter implements ClassTransformer {

    private final ITransformer<Object> transformer;
    private final String owner;
    private final String name;
    private final Set<ITransformer.Target> targets;

    @SuppressWarnings("unchecked")
    private ModLauncherTransformerAdapter(ITransformer<?> transformer, String owner) {
        this.transformer = (ITransformer<Object>) transformer;
        this.owner = owner;
        this.targets = transformer.targets() == null ? Set.of() : Set.copyOf(transformer.targets());
        String[] labels = transformer.labels();
        this.name = labels != null && labels.length > 0 && labels[0] != null ? labels[0]
                : transformer.getClass().getSimpleName();
    }

    public static List<ClassTransformer> wrap(net.neoforged.neoforgespi.coremod.ICoreMod coreMod, String owner) {
        List<ClassTransformer> result = new ArrayList<>();
        for (ITransformer<?> transformer : coreMod.getTransformers()) {
            addWrapped(result, transformer, owner);
        }
        return result;
    }

    public static List<ClassTransformer> wrapForge(net.minecraftforge.forgespi.coremod.ICoreMod coreMod, String owner) {
        List<ClassTransformer> result = new ArrayList<>();
        for (ITransformer<?> transformer : coreMod.getTransformers()) {
            addWrapped(result, transformer, owner);
        }
        return result;
    }

    private static void addWrapped(List<ClassTransformer> result, ITransformer<?> transformer, String owner) {
        if (transformer != null) {
            result.add(new ModLauncherTransformerAdapter(transformer, owner));
        }
    }

    @Override
    public TransformStage stage() {
        return TransformStage.PATCH;
    }

    @Override
    public int priority() {
        return 180;
    }

    @Override
    public String owner() {
        return owner;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean appliesTo(String className) {
        for (ITransformer.Target target : targets) {
            if (matchesClass(target, className)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public byte[] transform(String className, byte[] bytes) {
        if (targets.isEmpty()) {
            return bytes;
        }
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            boolean changed = false;
            for (ITransformer.Target target : targets) {
                if (!matchesClass(target, node.name)) {
                    continue;
                }
                switch (target.targetType()) {
                    case CLASS, PRE_CLASS -> {
                        ITransformerVotingContext context = new Context(node, null, null, bytes);
                        if (transformer.castVote(context) == TransformerVoteResult.YES) {
                            Object output = transformer.transform(node, context);
                            if (output instanceof ClassNode replaced) {
                                node = replaced;
                                changed = true;
                            }
                        }
                    }
                    case METHOD -> {
                        List<MethodNode> methods = new ArrayList<>(node.methods);
                        for (MethodNode method : methods) {
                            if (!target.elementName().isEmpty() && !target.elementName().equals(method.name)) {
                                continue;
                            }
                            if (!target.elementDescriptor().isEmpty()
                                    && !target.elementDescriptor().equals(method.desc)) {
                                continue;
                            }
                            ITransformerVotingContext context = new Context(node, method, null, bytes);
                            if (transformer.castVote(context) != TransformerVoteResult.YES) {
                                continue;
                            }
                            Object output = transformer.transform(method, context);
                            if (output instanceof MethodNode replaced && replaced != method) {
                                node.methods.set(node.methods.indexOf(method), replaced);
                                changed = true;
                            } else if (output != method) {
                                changed = true;
                            }
                        }
                    }
                    case FIELD -> {
                        List<FieldNode> fields = new ArrayList<>(node.fields);
                        for (FieldNode field : fields) {
                            if (!target.elementName().isEmpty() && !target.elementName().equals(field.name)) {
                                continue;
                            }
                            ITransformerVotingContext context = new Context(node, null, field, bytes);
                            if (transformer.castVote(context) != TransformerVoteResult.YES) {
                                continue;
                            }
                            Object output = transformer.transform(field, context);
                            if (output instanceof FieldNode replaced && replaced != field) {
                                node.fields.set(node.fields.indexOf(field), replaced);
                                changed = true;
                            } else if (output != field) {
                                changed = true;
                            }
                        }
                    }
                }
            }
            if (!changed) {
                return bytes;
            }
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            return writer.toByteArray();
        } catch (Throwable failure) {
            System.out.println("[Puzzle] coremod transformer " + owner + ":" + name
                    + " failed on " + className + ": " + failure);
            return bytes;
        }
    }

    private static boolean matchesClass(ITransformer.Target target, String className) {
        String targetName = target.className().replace('.', '/');
        return targetName.equals(className);
    }

    private static final class Context implements ITransformerVotingContext {
        private final ClassNode clazz;
        private final MethodNode method;
        private final FieldNode field;
        private final byte[] initialHash;

        private Context(ClassNode clazz, MethodNode method, FieldNode field, byte[] bytes) {
            this.clazz = clazz;
            this.method = method;
            this.field = field;
            this.initialHash = sha256(bytes);
        }

        @Override
        public String getClassName() {
            return clazz.name.replace('/', '.');
        }

        @Override
        public boolean doesClassExist() {
            return false;
        }

        @Override
        public byte[] getInitialClassSha256() {
            return initialHash.clone();
        }

        @Override
        public List<ITransformerActivity> getAuditActivities() {
            return List.of();
        }

        @Override
        public String getReason() {
            return ITransformerActivity.CLASSLOADING_REASON;
        }

        @Override
        public boolean applyFieldPredicate(FieldPredicate predicate) {
            if (field == null) {
                return false;
            }
            return predicate.test(field.access, field.name, field.desc, field.signature, field.value);
        }

        @Override
        public boolean applyMethodPredicate(MethodPredicate predicate) {
            if (method == null) {
                return false;
            }
            String[] exceptions = method.exceptions == null ? null
                    : method.exceptions.toArray(String[]::new);
            return predicate.test(method.access, method.name, method.desc, method.signature, exceptions);
        }

        @Override
        public boolean applyClassPredicate(ClassPredicate predicate) {
            String[] interfaces = clazz.interfaces == null ? null
                    : clazz.interfaces.toArray(String[]::new);
            return predicate.test(clazz.version, clazz.access, clazz.name, clazz.signature,
                    clazz.superName, interfaces);
        }

        @Override
        public boolean applyInstructionPredicate(InsnPredicate predicate) {
            if (method == null || method.instructions == null) {
                return false;
            }
            int count = method.instructions.size();
            for (AbstractInsnNode node : method.instructions) {
                if (node.getOpcode() >= 0 && predicate.test(count, node.getOpcode())) {
                    return true;
                }
            }
            return false;
        }

        private static byte[] sha256(byte[] bytes) {
            try {
                return MessageDigest.getInstance("SHA-256").digest(bytes);
            } catch (Exception ignored) {
                return new byte[0];
            }
        }
    }
}