package com.sbob.smartlootsort;

import net.minecraft.resources.ResourceLocation;

/**
 * Per-item sorting rule sent by the client together with a sort request. Keeping the
 * rules in the payload means the shared sorter stays independent from client settings.
 *
 * @param active         whether the item has an active configured highlight
 * @param sortPriority   user-defined priority (higher values sort first)
 * @param rarityOrdinal  configured rarity ordinal, used as a tie breaker (higher first)
 */
public record SortRule(ResourceLocation itemId, boolean active, int sortPriority, int rarityOrdinal) {
    public static final SortRule INACTIVE_PLACEHOLDER =
            new SortRule(ResourceLocation.fromNamespaceAndPath("smartlootsort", "inactive"), false, 0, 0);
}
