package com.hp.jei_relics.client;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicsDataCache;
import com.hp.jei_relics.jei.JeiRelicsPlugin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

// 监听客户端配方、标签重载与登出事件，保证配置或语言变化后缓存与 JEI 页面及时刷新。
@EventBusSubscriber(modid = JeiRelics.MOD_ID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        rebuildAndRefresh();
    }

    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.shouldUpdateStaticData()) {
            rebuildAndRefresh();
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        RelicsDataCache.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RelicsDataCache.clear();
    }

    private static void rebuildAndRefresh() {
        RelicsDataCache.rebuild();
        if (ModList.get().isLoaded("jei")) {
            JeiRelicsPlugin.refreshRuntimeRecipes();
        }
    }
}
