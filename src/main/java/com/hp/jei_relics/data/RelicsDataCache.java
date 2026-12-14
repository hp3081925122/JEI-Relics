package com.hp.jei_relics.data;

import com.hp.jei_relics.JeiRelics;
import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.RelicTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilitiesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.AbilityTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourceTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.ExperienceSourcesTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.activation.AbilityActivationTemplate;
import it.hurts.sskirillss.relics.api.relics.abilities.stats.AbilityStatTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.SynergyTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.AbilityConditionTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.conditions.RelicConditionTemplate;
import it.hurts.sskirillss.relics.api.relics.synergies.stats.SynergyStatTemplate;
import it.hurts.sskirillss.relics.client.screen.description.misc.DescriptionTextures;
import it.hurts.sskirillss.relics.init.RelicsItems;
import it.hurts.sskirillss.relics.items.relics.base.WearableRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.LevelingTemplate;
import it.hurts.sskirillss.relics.items.relics.base.data.research.ResearchTemplate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 扫描所有实现 IRelicItem 的物品并构建遗物能力页与协同联动页快照，自动通吃 Relics 本体与所有附属模组。
public final class RelicsDataCache {
    private static volatile @Nullable Snapshot cachedSnapshot;

    private RelicsDataCache() {
    }

    public static Snapshot getOrBuild() {
        Snapshot current = cachedSnapshot;
        if (current != null) {
            return current;
        }
        return rebuild();
    }

    public static Snapshot rebuild() {
        Snapshot built = buildSnapshot();
        cachedSnapshot = built;
        return built;
    }

    public static void clear() {
        cachedSnapshot = null;
    }

    public static List<RelicAbilitiesRecipe> getAbilityRecipes() {
        return getOrBuild().abilities();
    }

    public static List<RelicSynergyRecipe> getSynergyRecipes() {
        return getOrBuild().synergies();
    }

    public static ItemStack getAbilitiesCategoryIcon() {
        try {
            Item item = RelicsItems.ROLLER_SKATE.get();
            if (item != null && item != Items.AIR) {
                return new ItemStack(item);
            }
        } catch (Throwable ignored) {
        }
        List<RelicAbilitiesRecipe> list = getOrBuild().abilities();
        if (!list.isEmpty()) {
            return list.get(0).relicStack().copy();
        }
        return new ItemStack(Items.NETHER_STAR);
    }

    public static ItemStack getSynergiesCategoryIcon() {
        try {
            Item item = RelicsItems.KINETIC_BELT.get();
            if (item != null && item != Items.AIR) {
                return new ItemStack(item);
            }
        } catch (Throwable ignored) {
        }
        List<RelicSynergyRecipe> list = getOrBuild().synergies();
        if (!list.isEmpty()) {
            return list.get(0).ownerStack().copy();
        }
        return new ItemStack(Items.AMETHYST_SHARD);
    }

    private static Snapshot buildSnapshot() {
        List<RelicAbilitiesRecipe> abilityRecipes = new ArrayList<>();
        List<RelicSynergyRecipe> synergyRecipes = new ArrayList<>();

        List<Map.Entry<ResourceLocation, IRelicItem>> relics = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof IRelicItem relicItem) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (id != null && item != Items.AIR) {
                    relics.add(Map.entry(id, relicItem));
                }
            }
        }

        // 先按命名空间（relics 本体优先）再按路径稳定排序，便于浏览与测试。
        relics.sort(Comparator
                .comparing((Map.Entry<ResourceLocation, IRelicItem> e) -> !"relics".equals(e.getKey().getNamespace()))
                .thenComparing(e -> e.getKey().getNamespace())
                .thenComparing(e -> e.getKey().getPath()));

        LivingEntity viewer = Minecraft.getInstance().player;

        for (Map.Entry<ResourceLocation, IRelicItem> entry : relics) {
            ResourceLocation relicId = entry.getKey();
            IRelicItem relic = entry.getValue();
            try {
                ItemStack stack = new ItemStack(relic.getItem());
                RelicTemplate template = relic.getDefaultRelicTemplate();
                if (template == null) {
                    continue;
                }

                AbilitiesTemplate abilitiesTemplate = template.getAbilities();
                Map<String, AbilityTemplate> abilityMap = abilitiesTemplate != null && abilitiesTemplate.getAbilities() != null
                        ? abilitiesTemplate.getAbilities()
                        : Map.of();
                Map<String, SynergyTemplate> synergyMap = abilitiesTemplate != null && abilitiesTemplate.getSynergies() != null
                        ? abilitiesTemplate.getSynergies()
                        : Map.of();

                LevelingTemplate leveling = template.getLeveling();
                int maxRank = leveling != null ? Math.max(0, leveling.getMaxRank()) : 0;
                int initialExpCost = leveling != null ? Math.max(0, (int) Math.round(leveling.getInitialCost())) : 0;
                int maxLevel = calculateRelicMaxLevel(abilityMap, maxRank);

                List<RelicAbilitiesRecipe.AbilityEntry> parsedAbilities = new ArrayList<>(abilityMap.size());
                for (Map.Entry<String, AbilityTemplate> abEntry : abilityMap.entrySet()) {
                    AbilityTemplate abilityTemplate = abEntry.getValue();
                    if (abilityTemplate == null) {
                        continue;
                    }
                    parsedAbilities.add(buildAbilityEntry(relicId, stack, abEntry.getKey(), abilityTemplate, maxRank, viewer));
                }

                if (!parsedAbilities.isEmpty()) {
                    Component overview = RelicsTextHelper.resolveFormattedDescription(relicId, "description", new Object[0]);
                    Component containersLabel = (template.getActiveContainers() == null || template.getActiveContainers().isEmpty())
                            && relic instanceof WearableRelicItem
                            ? Component.translatable("jei.jei_relics.container.curios")
                            : RelicsTextHelper.formatActiveContainers(template.getActiveContainers());
                    abilityRecipes.add(new RelicAbilitiesRecipe(
                            relicId,
                            stack,
                            stack.getHoverName().copy(),
                            overview,
                            maxLevel,
                            maxRank,
                            initialExpCost,
                            containersLabel,
                            synergyMap.size(),
                            List.copyOf(parsedAbilities)
                    ));
                }

                for (Map.Entry<String, SynergyTemplate> synEntry : synergyMap.entrySet()) {
                    SynergyTemplate synergyTemplate = synEntry.getValue();
                    if (synergyTemplate == null) {
                        continue;
                    }
                    RelicSynergyRecipe synergyRecipe = buildSynergyRecipe(relicId, stack, synEntry.getKey(), synergyTemplate);
                    if (synergyRecipe != null) {
                        synergyRecipes.add(synergyRecipe);
                    }
                }
            } catch (Throwable t) {
                JeiRelics.LOGGER.warn("Failed to extract Relics JEI data for {}: {}", relicId, t.getMessage());
            }
        }

        return new Snapshot(List.copyOf(abilityRecipes), List.copyOf(synergyRecipes));
    }

    private static int calculateRelicMaxLevel(Map<String, AbilityTemplate> abilityMap, int maxRank) {
        int total = 0;
        for (AbilityTemplate ability : abilityMap.values()) {
            if (ability != null) {
                try {
                    total += Math.max(0, ability.getLevelContribution(maxRank));
                } catch (Throwable ignored) {
                    total += Math.max(0, ability.getLevelContribution());
                }
            }
        }
        return total;
    }

    private static RelicAbilitiesRecipe.AbilityEntry buildAbilityEntry(
            ResourceLocation relicId,
            ItemStack stack,
            String abilityId,
            AbilityTemplate ability,
            int relicMaxRank,
            @Nullable LivingEntity viewer
    ) {
        Component name = RelicsTextHelper.resolveName(relicId, "ability." + abilityId, abilityId);
        ResourceLocation iconTexture = resolveAbilityIcon(stack, abilityId);

        Object[] statArgs = buildAbilityStatArgs(ability);
        String descSuffix = resolveModeDescriptionSuffix("ability." + abilityId, ability.getModes());
        Component description = RelicsTextHelper.resolveFormattedDescription(relicId, descSuffix, statArgs);

        // 收集阶位解锁强化，按需求阶位升序排列。
        List<RelicAbilitiesRecipe.RankModifierEntry> rankModifiers = new ArrayList<>();
        if (ability.getRankModifiers() != null && !ability.getRankModifiers().isEmpty()) {
            List<Map.Entry<Integer, String>> sortedModifiers = new ArrayList<>(ability.getRankModifiers().entries());
            sortedModifiers.sort(Comparator.comparingInt(Map.Entry::getKey));
            for (Map.Entry<Integer, String> mod : sortedModifiers) {
                Component modDesc = RelicsTextHelper.resolveFormattedDescription(
                        relicId,
                        "ability." + abilityId + ".rank_modifier." + mod.getValue(),
                        statArgs
                );
                if (modDesc != null) {
                    rankModifiers.add(new RelicAbilitiesRecipe.RankModifierEntry(mod.getKey(), modDesc));
                }
            }
        }

        // 收集能力经验获取来源。
        List<RelicAbilitiesRecipe.ExperienceSourceEntry> expSources = buildExperienceSources(relicId, stack, abilityId, ability, viewer);

        AbilityActivationTemplate activation = ability.getActivation();
        boolean isActive = activation != null && activation.isActive();

        ResearchTemplate research = ability.getResearchTemplate();
        boolean requiresResearch = research != null && research.getStars() != null && !research.getStars().isEmpty();

        int abilityMaxLevel;
        try {
            abilityMaxLevel = Math.max(0, ability.getLevelContribution(relicMaxRank));
        } catch (Throwable ignored) {
            abilityMaxLevel = Math.max(0, ability.getLevelContribution());
        }

        return new RelicAbilitiesRecipe.AbilityEntry(
                abilityId,
                name,
                iconTexture,
                Math.max(0, ability.getRequiredLevel()),
                Math.max(0, ability.getRequiredRank()),
                abilityMaxLevel,
                isActive,
                requiresResearch,
                description,
                List.copyOf(rankModifiers),
                List.copyOf(expSources)
        );
    }

    private static List<RelicAbilitiesRecipe.ExperienceSourceEntry> buildExperienceSources(
            ResourceLocation relicId,
            ItemStack stack,
            String abilityId,
            AbilityTemplate ability,
            @Nullable LivingEntity viewer
    ) {
        ExperienceSourcesTemplate sourcesTemplate = ability.getExperienceSources();
        if (sourcesTemplate == null || sourcesTemplate.getSources() == null || sourcesTemplate.getSources().isEmpty()) {
            return List.of();
        }
        List<RelicAbilitiesRecipe.ExperienceSourceEntry> entries = new ArrayList<>();
        for (Map.Entry<String, ExperienceSourceTemplate> entry : sourcesTemplate.getSources().entrySet()) {
            String sourceId = entry.getKey();
            ExperienceSourceTemplate source = entry.getValue();
            if (source == null) {
                continue;
            }
            Component desc = null;
            if (source.getDescriptionComponent() != null) {
                try {
                    desc = source.getDescriptionComponent().apply(viewer, stack, abilityId, sourceId);
                } catch (Throwable ignored) {
                }
            }
            if (desc == null || desc.getString().isBlank()) {
                desc = RelicsTextHelper.resolveFormattedDescription(
                        relicId,
                        "ability." + abilityId + ".experience_source." + sourceId,
                        new Object[0]
                );
            }
            if (desc == null || desc.getString().isBlank()) {
                continue;
            }

            Component condition = null;
            if (source.getConditionComponent() != null) {
                try {
                    Component rawCond = source.getConditionComponent().apply(viewer, stack, abilityId, sourceId);
                    if (rawCond != null && !rawCond.getString().isBlank()) {
                        condition = rawCond;
                    }
                } catch (Throwable ignored) {
                }
            }
            entries.add(new RelicAbilitiesRecipe.ExperienceSourceEntry(desc, condition));
        }
        return entries;
    }

    private static @Nullable RelicSynergyRecipe buildSynergyRecipe(
            ResourceLocation ownerId,
            ItemStack ownerStack,
            String synergyId,
            SynergyTemplate synergy
    ) {
        Component synergyName = RelicsTextHelper.resolveName(ownerId, "synergy." + synergyId, synergyId);
        ResourceLocation iconTexture = resolveSynergyIcon(ownerStack, synergyId);

        Object[] statArgs = buildSynergyStatArgs(synergy);
        String descSuffix = resolveModeDescriptionSuffix("synergy." + synergyId, synergy.getModes());
        Component description = RelicsTextHelper.resolveFormattedDescription(ownerId, descSuffix, statArgs);

        List<RelicAbilitiesRecipe.RankModifierEntry> rankModifiers = new ArrayList<>();
        if (synergy.getRankModifiers() != null && !synergy.getRankModifiers().isEmpty()) {
            List<Map.Entry<Integer, String>> sortedModifiers = new ArrayList<>(synergy.getRankModifiers().entries());
            sortedModifiers.sort(Comparator.comparingInt(Map.Entry::getKey));
            for (Map.Entry<Integer, String> mod : sortedModifiers) {
                Component modDesc = RelicsTextHelper.resolveFormattedDescription(
                        ownerId,
                        "synergy." + synergyId + ".rank_modifier." + mod.getValue(),
                        statArgs
                );
                if (modDesc != null) {
                    rankModifiers.add(new RelicAbilitiesRecipe.RankModifierEntry(mod.getKey(), modDesc));
                }
            }
        }

        // 解析协同所需的全部遗物条件并去重汇总相关物品，确保任意参与遗物按 R/U 都能检索到本协同页。
        List<RelicSynergyRecipe.PartnerEntry> partners = new ArrayList<>();
        Map<ResourceLocation, ItemStack> relatedById = new LinkedHashMap<>();
        relatedById.put(ownerId, ownerStack.copy());

        if (synergy.getRelicConditions() != null) {
            for (RelicConditionTemplate condition : synergy.getRelicConditions()) {
                if (condition == null || condition.getRelic() == null) {
                    continue;
                }
                IRelicItem requiredRelic;
                try {
                    requiredRelic = condition.getRelic().get();
                } catch (Throwable ignored) {
                    continue;
                }
                if (requiredRelic == null) {
                    continue;
                }
                Item item = requiredRelic.getItem();
                ResourceLocation reqId = BuiltInRegistries.ITEM.getKey(item);
                if (reqId == null || item == Items.AIR) {
                    continue;
                }
                ItemStack reqStack = new ItemStack(item);
                relatedById.putIfAbsent(reqId, reqStack.copy());

                List<RelicSynergyRecipe.AbilityRequirement> abilityReqs = new ArrayList<>();
                if (condition.getAbilityConditions() != null) {
                    for (AbilityConditionTemplate abCond : condition.getAbilityConditions()) {
                        if (abCond == null || abCond.getId() == null) {
                            continue;
                        }
                        Component abName = RelicsTextHelper.resolveName(reqId, "ability." + abCond.getId(), abCond.getId());
                        abilityReqs.add(new RelicSynergyRecipe.AbilityRequirement(
                                abName,
                                Math.max(0.0D, abCond.getProgress()),
                                Math.max(0, abCond.getQuality())
                        ));
                    }
                }

                partners.add(new RelicSynergyRecipe.PartnerEntry(
                        reqId,
                        reqStack,
                        reqStack.getHoverName().copy(),
                        Math.max(0, condition.getLevel()),
                        Math.max(0, condition.getRank()),
                        Math.max(0, condition.getQuality()),
                        Math.max(0.0D, condition.getProgress()),
                        List.copyOf(abilityReqs)
                ));
            }
        }

        ResourceLocation recipeId = JeiRelics.id("synergies/" + ownerId.getNamespace() + "/" + ownerId.getPath() + "/" + synergyId);
        return new RelicSynergyRecipe(
                recipeId,
                ownerId,
                synergyId,
                ownerStack.copy(),
                ownerStack.getHoverName().copy(),
                synergyName,
                iconTexture,
                description,
                List.copyOf(rankModifiers),
                List.copyOf(partners),
                List.copyOf(relatedById.values())
        );
    }

    private static Object[] buildAbilityStatArgs(AbilityTemplate ability) {
        Map<String, AbilityStatTemplate> stats = ability.getStats();
        if (stats == null || stats.isEmpty()) {
            return new Object[0];
        }
        Object[] args = new Object[stats.size()];
        int i = 0;
        for (AbilityStatTemplate stat : stats.values()) {
            args[i++] = stat != null ? RelicsTextHelper.formatAbilityStatRange(stat) : Component.literal("?");
        }
        return args;
    }

    private static Object[] buildSynergyStatArgs(SynergyTemplate synergy) {
        Map<String, SynergyStatTemplate> stats = synergy.getStats();
        if (stats == null || stats.isEmpty()) {
            return new Object[0];
        }
        Object[] args = new Object[stats.size()];
        int i = 0;
        for (SynergyStatTemplate stat : stats.values()) {
            args[i++] = stat != null ? RelicsTextHelper.formatSynergyStatRange(stat) : Component.literal("?");
        }
        return args;
    }

    private static String resolveModeDescriptionSuffix(String baseSuffix, @Nullable List<String> modes) {
        if (modes == null || modes.isEmpty()) {
            return baseSuffix + ".description";
        }
        String chosenMode = modes.contains("enabled") ? "enabled" : modes.get(0);
        return baseSuffix + "." + chosenMode + ".description";
    }

    private static @Nullable ResourceLocation resolveAbilityIcon(ItemStack stack, String abilityId) {
        try {
            ResourceLocation tex = DescriptionTextures.getAbilityCardTexture(stack, abilityId);
            return isTextureAvailable(tex) ? tex : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static @Nullable ResourceLocation resolveSynergyIcon(ItemStack stack, String synergyId) {
        try {
            ResourceLocation tex = DescriptionTextures.getSynergyCardTexture(stack, synergyId);
            return isTextureAvailable(tex) ? tex : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isTextureAvailable(@Nullable ResourceLocation location) {
        if (location == null) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        return mc != null && mc.getResourceManager().getResource(location).isPresent();
    }

    public record Snapshot(
            List<RelicAbilitiesRecipe> abilities,
            List<RelicSynergyRecipe> synergies
    ) {
    }
}
