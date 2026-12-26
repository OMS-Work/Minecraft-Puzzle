package net.neoforged.neoforge.common.extensions;

/** NeoForge shading helper. */
public interface IBlockAndTintGetterExtension {
    default float getShade(float x, float y, float z, boolean shade) {
        return 1.0F;
    }
}
