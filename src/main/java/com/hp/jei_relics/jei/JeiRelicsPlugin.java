package com.hp.jei_relics.jei;

import com.hp.jei_relics.JeiRelics;
import com.hp.jei_relics.data.RelicAbilitiesRecipe;
import com.hp.jei_relics.data.RelicSynergyRecipe;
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

// 注册 JEI Relics 的遗物能力与经验来源、遗物协同联动双分类，并通过 HPSlib 托管运行时热同步。
@JeiPlugin
public final class JeiRelicsPlugin implements IModPlugin {
    private static final ResourceLocation UID = JeiRelics.id("jei_plugin");

    private static final RuntimeRecipeSync<RelicAbilitiesRecipe> ABILITIES_SYNC =
            new RuntimeRecipeSync<>(RelicAbilitiesCategory.RECIPE_KEY);
    private static final RuntimeRecipeSync<RelicSynergyRecipe> SYNERGIES_SYNC =
            new RuntimeRecipeSync<>(RelicSynergyCategory.RECIPE_KEY);

    private static final IndexedLookupPlugin<RelicAbilitiesRecipe> ABILITIES_LOOKUP =
            new IndexedLookupPlugin<>(RelicsDataCache::getAbilityRecipes, recipe -> List.of(recipe.relicStack()));
    private static final IndexedLookupPlugin<RelicSynergyRecipe> SYNERGIES_LOOKUP =
            new IndexedLookupPlugin<>(RelicsDataCache::getSynergyRecipes, RelicSynergyRecipe::allRelatedStacks);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new RelicAbilitiesCategory(guiHelper, RelicsDataCache.getAbilitiesCategoryIcon()),
                new RelicSynergyCategory(guiHelper, RelicsDataCache.getSynergiesCategoryIcon())
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RelicsDataCache.Snapshot snapshot = RelicsDataCache.getOrBuild();
        RelicAbilitiesCategory.RECIPE_KEY.registerRecipes(registration, snapshot.abilities());
        RelicSynergyCategory.RECIPE_KEY.registerRecipes(registration, snapshot.synergies());

        ABILITIES_SYNC.markRegistered(snapshot.abilities());
        SYNERGIES_SYNC.markRegistered(snapshot.synergies());
        ABILITIES_LOOKUP.invalidateCache();
        SYNERGIES_LOOKUP.invalidateCache();
    }

    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        RelicAbilitiesCategory.RECIPE_KEY.registerLookupPlugin(registration, ABILITIES_LOOKUP);
        RelicSynergyCategory.RECIPE_KEY.registerLookupPlugin(registration, SYNERGIES_LOOKUP);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        ABILITIES_SYNC.onRuntimeAvailable(jeiRuntime);
        SYNERGIES_SYNC.onRuntimeAvailable(jeiRuntime);

        if (ABILITIES_SYNC.getRegisteredCount() == 0 && SYNERGIES_SYNC.getRegisteredCount() == 0) {
            refreshRuntimeRecipes();
        }
    }

    @Override
    public void onRuntimeUnavailable() {
        ABILITIES_SYNC.onRuntimeUnavailable();
        SYNERGIES_SYNC.onRuntimeUnavailable();
        ABILITIES_LOOKUP.invalidateCache();
        SYNERGIES_LOOKUP.invalidateCache();
    }

    public static void refreshRuntimeRecipes() {
        if (ABILITIES_SYNC.getRuntime().isEmpty()) {
            return;
        }
        RelicsDataCache.Snapshot snapshot = RelicsDataCache.getOrBuild();
        ABILITIES_SYNC.replaceRecipes(snapshot.abilities());
        SYNERGIES_SYNC.replaceRecipes(snapshot.synergies());
        ABILITIES_LOOKUP.invalidateCache();
        SYNERGIES_LOOKUP.invalidateCache();
    }
}
