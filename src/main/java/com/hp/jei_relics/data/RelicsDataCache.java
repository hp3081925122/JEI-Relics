package com.hp.jei_relics.data;

import com.hp.jei_relics.JeiRelics;
import it.hurts.sskirillss.relics.init.ItemRegistry;
import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.RelicData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.CastData;
import it.hurts.sskirillss.relics.items.relics.base.data.cast.misc.CastType;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilitiesData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilityData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.LevelingData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.StatData;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

// 扫描 1.20.1 所有实现 IRelicItem 的物品并构建遗物能力与经验来源快照，自动通吃 Relics 本体与附属。
public final class RelicsDataCache {
    private static volatile @Nullable List<RelicAbilitiesRecipe> cachedRecipes;

    private RelicsDataCache() {
    }

    public static List<RelicAbilitiesRecipe> getOrBuild() {
        List<RelicAbilitiesRecipe> current = cachedRecipes;
        if (current != null) {
            return current;
        }
        return rebuild();
    }

    public static List<RelicAbilitiesRecipe> rebuild() {
        List<RelicAbilitiesRecipe> built = buildRecipes();
        cachedRecipes = built;
        return built;
    }

    public static void clear() {
        cachedRecipes = null;
    }

    public static ItemStack getAbilitiesCategoryIcon() {
        try {
            Item item = ItemRegistry.RELIC_EXPERIENCE_BOTTLE.get();
            if (item != null && item != Items.AIR) {
                return new ItemStack(item);
            }
        } catch (Throwable ignored) {
        }
        List<RelicAbilitiesRecipe> list = getOrBuild();
        if (!list.isEmpty()) {
            return list.get(0).relicStack().copy();
        }
        return new ItemStack(Items.NETHER_STAR);
    }

    private static List<RelicAbilitiesRecipe> buildRecipes() {
        List<Map.Entry<ResourceLocation, IRelicItem>> relics = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (item instanceof IRelicItem relicItem) {
                ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
                if (id != null && item != Items.AIR) {
                    relics.add(Map.entry(id, relicItem));
                }
            }
        }

        relics.sort(Comparator
                .comparing((Map.Entry<ResourceLocation, IRelicItem> e) -> !"relics".equals(e.getKey().getNamespace()))
                .thenComparing(e -> e.getKey().getNamespace())
                .thenComparing(e -> e.getKey().getPath()));

        Player viewer = Minecraft.getInstance().player;
        List<RelicAbilitiesRecipe> recipes = new ArrayList<>(relics.size());

        for (Map.Entry<ResourceLocation, IRelicItem> entry : relics) {
            ResourceLocation relicId = entry.getKey();
            IRelicItem relic = entry.getValue();
            try {
                ItemStack stack = new ItemStack(relic.getItem());
                RelicData data = relic.getRelicData();
                if (data == null) {
                    continue;
                }

                LevelingData leveling = data.getLeveling();
                int relicMaxLevel = leveling != null ? Math.max(0, leveling.getMaxLevel()) : 10;
                int initialExpCost = leveling != null ? Math.max(0, leveling.getInitialCost()) : 0;
                int expStep = leveling != null ? Math.max(0, leveling.getStep()) : 0;

                AbilitiesData abilitiesData = data.getAbilities();
                Map<String, AbilityData> abilityMap = abilitiesData != null && abilitiesData.getAbilities() != null
                        ? abilitiesData.getAbilities()
                        : Map.of();

                List<RelicAbilitiesRecipe.AbilityEntry> parsedAbilities = new ArrayList<>(abilityMap.size());
                for (Map.Entry<String, AbilityData> abEntry : abilityMap.entrySet()) {
                    AbilityData ability = abEntry.getValue();
                    if (ability == null) {
                        continue;
                    }
                    parsedAbilities.add(buildAbilityEntry(relicId, stack, abEntry.getKey(), ability, relicMaxLevel, viewer));
                }

                if (parsedAbilities.isEmpty()) {
                    continue;
                }

                Component experienceGuide = RelicsTextHelper.resolveText(relicId, "description");
                recipes.add(new RelicAbilitiesRecipe(
                        relicId,
                        stack,
                        stack.getHoverName().copy(),
                        experienceGuide,
                        relicMaxLevel,
                        initialExpCost,
                        expStep,
                        List.copyOf(parsedAbilities)
                ));
            } catch (Throwable t) {
                JeiRelics.LOGGER.warn("Failed to extract 1.20.1 Relics JEI data for {}: {}", relicId, t.getMessage());
            }
        }

        return List.copyOf(recipes);
    }

    private static RelicAbilitiesRecipe.AbilityEntry buildAbilityEntry(
            ResourceLocation relicId,
            ItemStack stack,
            String abilityId,
            AbilityData ability,
            int relicMaxLevel,
            @Nullable Player viewer
    ) {
        Component name = RelicsTextHelper.resolveName(relicId, "ability." + abilityId, abilityId);
        Component description = RelicsTextHelper.resolveText(relicId, "ability." + abilityId + ".description");
        ResourceLocation iconTexture = resolveAbilityIcon(relicId, stack, abilityId, ability, viewer);

        int rawMax = ability.getMaxLevel();
        int effectiveMaxLevel = rawMax < 0 ? relicMaxLevel : rawMax;

        CastData castData = ability.getCastData();
        boolean isActive = castData != null && castData.getType() != null && castData.getType() != CastType.NONE;

        List<RelicAbilitiesRecipe.StatLine> statLines = new ArrayList<>();
        Map<String, StatData> stats = ability.getStats();
        if (stats != null && !stats.isEmpty()) {
            for (Map.Entry<String, StatData> statEntry : stats.entrySet()) {
                String statId = statEntry.getKey();
                StatData stat = statEntry.getValue();
                if (stat == null) {
                    continue;
                }
                Component title = RelicsTextHelper.resolveName(relicId, "ability." + abilityId + ".stat." + statId + ".title", statId);
                Component value = RelicsTextHelper.formatStatValue(relicId, abilityId, statId, stat, effectiveMaxLevel);
                statLines.add(new RelicAbilitiesRecipe.StatLine(title, value));
            }
        }

        return new RelicAbilitiesRecipe.AbilityEntry(
                abilityId,
                name,
                iconTexture,
                Math.max(0, ability.getRequiredLevel()),
                Math.max(1, ability.getRequiredPoints()),
                Math.max(0, effectiveMaxLevel),
                isActive,
                description,
                List.copyOf(statLines)
        );
    }

    private static @Nullable ResourceLocation resolveAbilityIcon(
            ResourceLocation relicId,
            ItemStack stack,
            String abilityId,
            AbilityData ability,
            @Nullable Player viewer
    ) {
        String iconName = abilityId;
        if (ability.getIcon() != null) {
            try {
                String resolved = ability.getIcon().apply(viewer, stack, abilityId);
                if (resolved != null && !resolved.isBlank()) {
                    iconName = resolved;
                }
            } catch (Throwable ignored) {
            }
        }
        ResourceLocation modPath = new ResourceLocation(relicId.getNamespace(), "textures/gui/description/cards/" + relicId.getPath() + "/" + iconName + ".png");
        if (isTextureAvailable(modPath)) {
            return modPath;
        }
        if (!"relics".equals(relicId.getNamespace())) {
            ResourceLocation relicsPath = new ResourceLocation("relics", "textures/gui/description/cards/" + relicId.getPath() + "/" + iconName + ".png");
            if (isTextureAvailable(relicsPath)) {
                return relicsPath;
            }
        }
        return null;
    }

    private static boolean isTextureAvailable(@Nullable ResourceLocation location) {
        if (location == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.getResourceManager().getResource(location).isPresent();
    }
}
