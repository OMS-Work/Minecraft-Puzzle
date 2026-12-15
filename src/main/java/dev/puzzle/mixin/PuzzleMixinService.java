/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixin;

import dev.puzzle.boot.GameClassLoader;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleURI;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.logging.LoggerAdapterConsole;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.IAdviceProvider;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.IClassProvider;
import org.spongepowered.asm.service.IClassTracker;
import org.spongepowered.asm.service.IFeatureValidator;
import org.spongepowered.asm.service.IMixinAuditTrail;
import org.spongepowered.asm.service.IMixinInternal;
import org.spongepowered.asm.service.IMixinService;
import org.spongepowered.asm.service.ITransformer;
import org.spongepowered.asm.service.ITransformerProvider;
import org.spongepowered.asm.util.ReEntranceLock;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;

/**
 * Mixin service for Puzzle: hands Mixin the game/mod class bytes from Puzzle's own class loader and
 * keeps the transformer around so the class loader can run it before {@code defineClass}.
 */
public final class PuzzleMixinService implements IMixinService, IClassProvider, IClassBytecodeProvider,
        IClassTracker, ITransformerProvider {

    private static volatile GameClassLoader gameLoader;
    private static volatile URI containerUri;
    private static volatile String sideName = "SERVER";
    private static volatile IMixinTransformer transformer;
    private static volatile IMixinTransformerFactory transformerFactory;

    private final ReEntranceLock lock = new ReEntranceLock(1);
    private final Set<String> classes = ConcurrentHashMap.newKeySet();

    public static void bind(GameClassLoader loader, URI uri, String side) {
        gameLoader = loader;
        containerUri = uri;
        sideName = side;
    }

    public static IMixinTransformer transformer() {
        return transformer;
    }

    /**
     * Mixin snapshots the config list when a transformer is constructed, so the transformer must be
     * built <em>after</em> {@code Mixins.addConfiguration} calls. The factory is captured from
     * {@link #offer(IMixinInternal)} during {@code MixinBootstrap.init()}.
     */
    public static IMixinTransformer createTransformer() {
        IMixinTransformerFactory factory = transformerFactory;
        if (factory == null) {
            return transformer;
        }
        transformer = factory.createTransformer();
        return transformer;
    }

    private GameClassLoader loader() {
        GameClassLoader loader = gameLoader;
        if (loader == null) {
            throw new IllegalStateException("Puzzle mixin service used before bind()");
        }
        return loader;
    }

    // --- IMixinService -----------------------------------------------------

    @Override
    public String getName() {
        return "Puzzle";
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public void prepare() {
    }

    @Override
    public MixinEnvironment.Phase getInitialPhase() {
        // Report the real launch phase: returning DEFAULT here makes Mixin believe the game has
        // already passed pre-init and it silently drops every configuration registered afterwards.
        return MixinEnvironment.Phase.PREINIT;
    }

    @Override
    public void offer(IMixinInternal internal) {
        // Only capture the factory: MixinTransformer must be constructed exactly once, after the
        // configuration list is complete.
        if (internal instanceof IMixinTransformerFactory factory) {
            transformerFactory = factory;
        }
    }

    @Override
    public void init() {
    }

    @Override
    public void beginPhase() {
    }

    @Override
    public void checkEnv(Object bootSource) {
    }

    @Override
    public ReEntranceLock getReEntranceLock() {
        return lock;
    }

    @Override
    public IClassProvider getClassProvider() {
        return this;
    }

    @Override
    public IClassBytecodeProvider getBytecodeProvider() {
        return this;
    }

    @Override
    public ITransformerProvider getTransformerProvider() {
        return this;
    }

    @Override
    public IClassTracker getClassTracker() {
        return this;
    }

    @Override
    public IMixinAuditTrail getAuditTrail() {
        return null;
    }

    @Override
    public IFeatureValidator getFeatureValidator() {
        return IFeatureValidator.ALLOW_ALL;
    }

    @Override
    public IAdviceProvider getAdviceProvider() {
        return (requiredCompatibility, requiredCompatibilityString) ->
                "Puzzle supports mixin compatibility up to " + requiredCompatibilityString;
    }

    @Override
    public Collection<String> getPlatformAgents() {
        return List.of("org.spongepowered.asm.launch.platform.MixinPlatformAgentDefault");
    }

    @Override
    public IContainerHandle getPrimaryContainer() {
        return new ContainerHandleURI(containerUri);
    }

    @Override
    public Collection<IContainerHandle> getMixinContainers() {
        return Collections.emptyList();
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        return loader().rawResource(name);
    }

    @Override
    public String getSideName() {
        return sideName;
    }

    @Override
    public MixinEnvironment.CompatibilityLevel getMinCompatibilityLevel() {
        return MixinEnvironment.CompatibilityLevel.JAVA_8;
    }

    @Override
    public MixinEnvironment.CompatibilityLevel getMaxCompatibilityLevel() {
        return MixinEnvironment.CompatibilityLevel.JAVA_21;
    }

    @Override
    public ILogger getLogger(String name) {
        return new LoggerAdapterConsole(name);
    }

    // --- IClassProvider ----------------------------------------------------

    @Override
    public URL[] getClassPath() {
        return loader().getURLs();
    }

    @Override
    public Class<?> findClass(String name) throws ClassNotFoundException {
        return Class.forName(name, false, loader());
    }

    @Override
    public Class<?> findClass(String name, boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, loader());
    }

    @Override
    public Class<?> findAgentClass(String name, boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, PuzzleMixinService.class.getClassLoader());
    }

    // --- IClassBytecodeProvider -------------------------------------------

    @Override
    public ClassNode getClassNode(String name) throws ClassNotFoundException, IOException {
        return getClassNode(name, true, 0);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers) throws ClassNotFoundException, IOException {
        return getClassNode(name, runTransformers, 0);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers, int readerFlags)
            throws ClassNotFoundException, IOException {
        byte[] bytes = loader().mixinClassBytes(name);
        if (bytes == null) {
            throw new ClassNotFoundException(name);
        }
        // Mixin classes are read raw (compat's accessor rewriter would strip @Accessor/@Invoker and
        // get them rejected as target type mismatches). Ordinary classes are read after compat, so
        // grafted interfaces and redirected members survive Mixin rebuilding the class.
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, readerFlags);
        return node;
    }

    // --- IClassTracker -----------------------------------------------------

    @Override
    public void registerInvalidClass(String className) {
        classes.add(className);
    }

    @Override
    public boolean isClassLoaded(String className) {
        return loader().isLoaded(className);
    }

    @Override
    public String getClassRestrictions(String className) {
        return "";
    }

    // --- ITransformerProvider ---------------------------------------------

    @Override
    public Collection<ITransformer> getTransformers() {
        return Collections.emptyList();
    }

    @Override
    public Collection<ITransformer> getDelegatedTransformers() {
        return Collections.emptyList();
    }

    @Override
    public void addTransformerExclusion(String name) {
    }
}
