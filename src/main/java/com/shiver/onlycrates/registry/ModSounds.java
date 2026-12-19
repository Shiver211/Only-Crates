package com.shiver.onlycrates.registry;

import com.shiver.onlycrates.OnlyCrates;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

public final class ModSounds {

    public static SoundEvent CRATE_OPEN;
    public static SoundEvent CRATE_CLOSE;

    private ModSounds() {}

    public static void init() {
        CRATE_OPEN = create("block.crate.open");
        CRATE_CLOSE = create("block.crate.close");
    }

    private static SoundEvent create(String path) {
        ResourceLocation location = new ResourceLocation(OnlyCrates.MODID, path);
        SoundEvent sound = new SoundEvent(location);
        sound.setRegistryName(location);
        return sound;
    }
}
