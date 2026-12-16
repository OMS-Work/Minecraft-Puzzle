package net.neoforged.fml.loading;

import java.io.PrintStream;

/** Minimal stand-in for NeoForge's stdout/stderr wrapper used by mods that swap System.out. */
public class TracingPrintStream extends PrintStream {
    private final org.slf4j.Logger logger;
    private final String prefix;

    public TracingPrintStream(org.slf4j.Logger logger, PrintStream backing) {
        this(logger, "STDOUT", backing);
    }

    public TracingPrintStream(org.slf4j.Logger logger, String prefix, PrintStream backing) {
        super(backing, true);
        this.logger = logger;
        this.prefix = prefix == null ? "" : prefix;
    }

    @Override
    public void println(String message) {
        if (logger != null) {
            logger.info("{}{}", prefix, message);
        }
    }
}