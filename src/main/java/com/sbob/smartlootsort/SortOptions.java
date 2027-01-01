package com.sbob.smartlootsort;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Shared sorting options passed from the client to the server (or used by the click
 * fallback). Keeping this class free of client-only types preserves the client/server split.
 */
public record SortOptions(SortMode mode, Map<ResourceLocation, SortRule> rules, Set<Integer> lockedSlots) {
    public static SortOptions standard() {
        return new SortOptions(SortMode.STANDARD, Collections.emptyMap(), Collections.emptySet());
    }
}
