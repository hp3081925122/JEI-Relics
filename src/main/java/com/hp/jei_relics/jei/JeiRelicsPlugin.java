package com.hp.jei_relics.jei;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.data.RelicsDataCache;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import org.hp.hpslib.jei.runtime.IndexedLookupPlugin;
import org.hp.hpslib.jei.runtime.RuntimeRecipeSync;

import java.util.List;

// 注册 1.20.1 JEI Relics 的遗物能力与经验分类，并通过 HPSlib 托管运行时热同步。
@JeiPlugin
public final class JeiRelicsPlugin implements IModPlugin {
    private static final ResourceLocation UID = JeiRelics.id("jei_plugin");

    private static final RuntimeRecipeSync<RelicAbilitiesRecipe> ABILITIES_SYNC =
            new RuntimeRecipeSync<>(RelicAbilitiesCategory.RECIPE_KEY);

    private static final IndexedLookupPlugin<RelicAbilitiesRecipe> ABILITIES_LOOKUP =
            new IndexedLookupPlugin<>(RelicsDataCache::getOrBuild, recipe -> List.of(recipe.relicStack()));

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new RelicAbilitiesCategory(guiHelper, RelicsDataCache.getAbilitiesCategoryIcon())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<RelicAbilitiesRecipe> recipes = RelicsDataCache.getOrBuild();
        RelicAbilitiesCategory.RECIPE_KEY.registerRecipes(registration, recipes);
        ABILITIES_SYNC.markRegistered(recipes);
        ABILITIES_LOOKUP.invalidateCache();
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        RelicAbilitiesCategory.RECIPE_KEY.registerLookupPlugin(registration, ABILITIES_LOOKUP);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        ABILITIES_SYNC.onRuntimeAvailable(jeiRuntime);
        if (ABILITIES_SYNC.getRegisteredCount() == 0) {
            refreshRuntimeRecipes();
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        ABILITIES_SYNC.onRuntimeUnavailable();
        ABILITIES_LOOKUP.invalidateCache();
    }

    public static void refreshRuntimeRecipes() {
        if (ABILITIES_SYNC.getRuntime().isEmpty()) {
            return;
        }
        ABILITIES_SYNC.replaceRecipes(RelicsDataCache.getOrBuild());
        ABILITIES_LOOKUP.invalidateCache();
    }
}
