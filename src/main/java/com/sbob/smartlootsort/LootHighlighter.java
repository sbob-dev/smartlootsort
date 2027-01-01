package com.sbob.smartlootsort;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

/**
 * Shared, side-agnostic rarity tier logic. Rendering and the on/off toggle live in the client package.
 */
public final class LootHighlighter {
    public static final int TIER_NONE = 0;
    public static final int TIER_COMMON = 1;
    public static final int TIER_UNCOMMON = 2;
    public static final int TIER_RARE = 3;
    public static final int TIER_EPIC = 4;

    private LootHighlighter() {
    }

    public static int getItemTier(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return TIER_NONE;
        }

        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        Rarity rarity = stack.getRarity();

        if (rarity == Rarity.EPIC
                || id.contains("netherite")
                || stack.is(Items.TOTEM_OF_UNDYING)
                || stack.is(Items.BEACON)
                || stack.is(Items.NETHER_STAR)
                || stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return TIER_EPIC;
        }

        if (rarity == Rarity.RARE
                || stack.isEnchanted()
                || stack.is(Items.ENCHANTED_BOOK)
                || id.contains("diamond")
                || stack.is(Items.ELYTRA)
                || id.contains("smithing_template")
                || id.contains("music_disc")) {
            return TIER_RARE;
        }

        if (rarity == Rarity.UNCOMMON
                || id.contains("gold")
                || id.contains("emerald")
                || id.contains("lapis")
                || stack.is(Items.ENDER_PEARL)
                || stack.is(Items.GOLDEN_APPLE)
                || stack.is(Items.BLAZE_ROD)
                || stack.is(Items.GHAST_TEAR)) {
            return TIER_UNCOMMON;
        }

        if (id.contains("iron")
                || id.contains("redstone")
                || id.contains("coal")
                || id.contains("copper")
                || stack.has(DataComponents.FOOD)) {
            return TIER_COMMON;
        }

        return TIER_NONE;
    }
}
