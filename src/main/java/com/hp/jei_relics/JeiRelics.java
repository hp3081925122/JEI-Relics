package com.hp.jei_relics;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

// JEI Relics 1.20.1 Forge 模组主入口，定义全局标识与日志器。
@Mod(JeiRelics.MOD_ID)
public final class JeiRelics {
    public static final String MOD_ID = "jei_relics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public JeiRelics() {
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
