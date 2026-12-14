package com.hp.jei_relics;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

// JEI Relics 模组主入口，定义全局标识与日志器。
@Mod(JeiRelics.MOD_ID)
public final class JeiRelics {
    public static final String MOD_ID = "jei_relics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public JeiRelics(IEventBus modEventBus, ModContainer modContainer) {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
