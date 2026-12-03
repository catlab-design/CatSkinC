package com.sammy.catskinc.client;

import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public final class PlayerSkinOverrideResolver {
    private PlayerSkinOverrideResolver() {
    }

    public static ResourceLocation resolveTexture(UUID uuid) {
        return resolveTexture(uuid, MyopiaLod.Level.L0);
    }

    /**
     * Resolves the override texture at a Myopia LOD level. Local (not yet synced) overrides
     * from {@link SkinOverrideStore} are always returned at full resolution.
     */
    public static ResourceLocation resolveTexture(UUID uuid, MyopiaLod.Level level) {
        return resolveTexture(uuid, level, Double.NaN);
    }

    /**
     * World-render variant: {@code distanceSq} is the squared distance to the local player
     * (used by the AUTO texture quality to pick lossless skins for the nearest players).
     */
    public static ResourceLocation resolveTexture(UUID uuid, MyopiaLod.Level level, double distanceSq) {
        ResolvedOverride override = resolveOverride(uuid, level, distanceSq);
        return override == null ? null : override.texture();
    }

    public static PlayerSkin resolvePlayerSkin(UUID uuid, PlayerSkin baseSkin) {
        ResolvedOverride override = resolveOverride(uuid);
        if (override == null || override.texture() == null) {
            return baseSkin;
        }

        PlayerSkin resolvedBase = baseSkin != null ? baseSkin : DefaultPlayerSkin.get(uuid);
        Object patched = SkinTextureFactory.withTextureAndModel(resolvedBase, override.texture(), override.slim());
        return patched instanceof PlayerSkin patchedSkin ? patchedSkin : resolvedBase;
    }

    private static ResolvedOverride resolveOverride(UUID uuid) {
        return resolveOverride(uuid, MyopiaLod.Level.L0, Double.NaN);
    }

    private static ResolvedOverride resolveOverride(UUID uuid, MyopiaLod.Level level, double distanceSq) {
        if (uuid == null) {
            return null;
        }

        SkinOverrideStore.Entry entry = SkinOverrideStore.get(uuid);
        if (entry != null && entry.texture != null) {
            return new ResolvedOverride(entry.texture, entry.slim);
        }

        ResourceLocation cached = SkinManagerClient.getCached(uuid, level, distanceSq);
        if (cached != null) {
            return new ResolvedOverride(cached, SkinManagerClient.isSlimOrNull(uuid));
        }

        SkinManagerClient.ensureFetch(uuid);
        return null;
    }

    private record ResolvedOverride(ResourceLocation texture, Boolean slim) {
    }
}

