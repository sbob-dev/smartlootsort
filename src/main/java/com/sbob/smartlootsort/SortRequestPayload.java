package com.sbob.smartlootsort;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Client request to sort a container or the player's main inventory. Carries the selected
 * mode, per-item sorting rules and locked slot indices so the shared server-side sorter
 * never needs to access client-only settings.
 */
public record SortRequestPayload(SortTarget target, SortMode mode, List<SortRule> rules,
        List<Integer> lockedSlots) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SortRequestPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(SmartLootSortMod.MOD_ID, "sort_request"));

    public static final StreamCodec<FriendlyByteBuf, SortRequestPayload> STREAM_CODEC =
            StreamCodec.of(SortRequestPayload::encode, SortRequestPayload::decode);

    public SortRequestPayload(SortTarget target) {
        this(target, SortMode.STANDARD, Collections.emptyList(), Collections.emptyList());
    }

    public static SortRequestPayload of(SortTarget target, SortOptions options) {
        SortOptions effective = options == null ? SortOptions.standard() : options;
        List<SortRule> rules = new ArrayList<>(effective.rules().values());
        List<Integer> locked = new ArrayList<>(effective.lockedSlots());
        Collections.sort(locked);
        return new SortRequestPayload(target, effective.mode(), rules, locked);
    }

    public SortOptions toOptions() {
        Map<ResourceLocation, SortRule> ruleMap = new LinkedHashMap<>();
        for (SortRule rule : this.rules) {
            if (rule != null && rule.itemId() != null) {
                ruleMap.put(rule.itemId(), rule);
            }
        }
        Set<Integer> locked = new LinkedHashSet<>(this.lockedSlots);
        return new SortOptions(this.mode == null ? SortMode.STANDARD : this.mode, ruleMap, locked);
    }

    private static void encode(FriendlyByteBuf buffer, SortRequestPayload payload) {
        buffer.writeVarInt(payload.target.id());
        buffer.writeUtf((payload.mode == null ? SortMode.STANDARD : payload.mode).name());
        buffer.writeVarInt(payload.rules.size());
        for (SortRule rule : payload.rules) {
            buffer.writeUtf(rule.itemId().toString());
            buffer.writeBoolean(rule.active());
            buffer.writeVarInt(rule.sortPriority());
            buffer.writeVarInt(rule.rarityOrdinal());
        }
        buffer.writeVarInt(payload.lockedSlots.size());
        for (Integer slot : payload.lockedSlots) {
            buffer.writeVarInt(slot == null ? 0 : slot);
        }
    }

    private static SortRequestPayload decode(FriendlyByteBuf buffer) {
        SortTarget target = SortTarget.byId(buffer.readVarInt());
        SortMode mode = SortMode.byName(buffer.readUtf(32), SortMode.STANDARD);
        int ruleCount = buffer.readVarInt();
        if (ruleCount < 0 || ruleCount > 4096) {
            throw new IllegalArgumentException("Invalid sort rule count: " + ruleCount);
        }
        List<SortRule> rules = new ArrayList<>(ruleCount);
        for (int i = 0; i < ruleCount; i++) {
            ResourceLocation id = ResourceLocation.tryParse(buffer.readUtf(256));
            boolean active = buffer.readBoolean();
            int priority = buffer.readVarInt();
            int rarity = buffer.readVarInt();
            if (id != null) {
                rules.add(new SortRule(id, active, priority, rarity));
            }
        }
        int lockedCount = buffer.readVarInt();
        if (lockedCount < 0 || lockedCount > 64) {
            throw new IllegalArgumentException("Invalid locked slot count: " + lockedCount);
        }
        List<Integer> locked = new ArrayList<>(lockedCount);
        for (int i = 0; i < lockedCount; i++) {
            locked.add(buffer.readVarInt());
        }
        return new SortRequestPayload(target, mode, rules, locked);
    }

    @Override
    public CustomPacketPayload.Type<SortRequestPayload> type() {
        return TYPE;
    }
}
