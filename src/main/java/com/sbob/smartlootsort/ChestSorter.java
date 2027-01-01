package com.sbob.smartlootsort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Shared sorting logic. Works on any supported {@link AbstractContainerMenu} and never references client classes.
 *
 * <p>Two application strategies are provided:
 * <ul>
 *   <li>{@link #sortInPlace} mutates the slots directly (used by the server-side payload handler).</li>
 *   <li>{@link #sortWithClicks} transforms the slots using ordinary left-click pickup actions only
 *       (used as a fallback against vanilla servers that do not have the mod installed).</li>
 * </ul>
 */
public final class ChestSorter {
    public static final Comparator<ItemStack> STACK_COMPARATOR = ChestSorter::compareStacks;

    private static final int CLICK_OPERATION_LIMIT_PER_SLOT = 4;

    @FunctionalInterface
    public interface SlotClicker {
        void click(int slotIndex);
    }

    private ChestSorter() {
    }

    public static boolean isSupportedMenu(AbstractContainerMenu menu) {
        if (menu == null) {
            return false;
        }

        MenuType<?> type;
        try {
            type = menu.getType();
        } catch (UnsupportedOperationException e) {
            return false;
        }

        return type == MenuType.GENERIC_9x1
                || type == MenuType.GENERIC_9x2
                || type == MenuType.GENERIC_9x3
                || type == MenuType.GENERIC_9x4
                || type == MenuType.GENERIC_9x5
                || type == MenuType.GENERIC_9x6
                || type == MenuType.GENERIC_3x3
                || type == MenuType.CRAFTER_3x3
                || type == MenuType.HOPPER
                || type == MenuType.SHULKER_BOX;
    }

    public static List<Slot> findContainerSlots(AbstractContainerMenu menu, Player player) {
        List<Slot> result = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (slot.container instanceof Inventory) {
                continue;
            }
            if (!slot.isActive() || slot.isFake()) {
                continue;
            }
            if (!slot.mayPickup(player)) {
                continue;
            }
            if (!slot.mayPlace(slot.getItem())) {
                continue;
            }
            result.add(slot);
        }
        return result;
    }

    public static List<Slot> findPlayerSlots(AbstractContainerMenu menu) {
        return findPlayerSlots(menu, Set.of());
    }

    public static List<Slot> findPlayerSlots(AbstractContainerMenu menu, Set<Integer> lockedSlots) {
        List<Slot> result = new ArrayList<>();
        for (Slot slot : menu.slots) {
            if (!(slot.container instanceof Inventory) || !slot.isActive() || slot.isFake()) {
                continue;
            }
            // Only sort the main inventory (indices 9-35). Hotbar slots (0-8), armor and offhand
            // must stay untouched so tools and items placed on the hotbar never move.
            int containerSlot = slot.getContainerSlot();
            if (Inventory.isHotbarSlot(containerSlot) || containerSlot >= Inventory.INVENTORY_SIZE) {
                continue;
            }
            if (lockedSlots != null && lockedSlots.contains(containerSlot)) {
                continue;
            }
            result.add(slot);
        }
        return result;
    }

    private static List<List<Slot>> groupsFor(AbstractContainerMenu menu, Player player,
            SortTarget target, SortOptions options) {
        List<List<Slot>> groups = new ArrayList<>(2);
        if (target == SortTarget.CONTAINER || target == SortTarget.EVERYTHING) {
            groups.add(findContainerSlots(menu, player));
        }
        if (target == SortTarget.PLAYER_INVENTORY || target == SortTarget.EVERYTHING) {
            groups.add(findPlayerSlots(menu, options.lockedSlots()));
        }
        return groups;
    }

    /**
     * Merges identical stacks and sorts the selected slots directly inside the given menu.
     *
     * @return {@code true} if at least one slot changed
     */
    public static boolean sortInPlace(AbstractContainerMenu menu, Player player, SortTarget target) {
        return sortInPlace(menu, player, target, SortOptions.standard());
    }

    public static boolean sortInPlace(AbstractContainerMenu menu, Player player, SortTarget target,
            SortOptions options) {
        if (!isSupportedMenu(menu)) {
            return false;
        }
        SortOptions effective = options == null ? SortOptions.standard() : options;

        boolean changed = false;
        for (List<Slot> group : groupsFor(menu, player, target, effective)) {
            List<ItemStack> desired = buildSortedStacks(group, effective);
            for (int i = 0; i < group.size(); i++) {
                Slot slot = group.get(i);
                ItemStack wanted = i < desired.size() ? desired.get(i) : ItemStack.EMPTY;
                if (!ItemStack.matches(slot.getItem(), wanted)) {
                    slot.set(wanted);
                    changed = true;
                }
            }
        }
        return changed;
    }

    /**
     * Merges identical stacks and sorts the selected slots using only ordinary pickup clicks.
     * The caller must provide a clicker that invokes a left-click PICKUP on the given menu slot index.
     * The cursor (carried stack) must be empty before calling this method.
     *
     * @return {@code true} if any click operations were performed
     */
    public static boolean sortWithClicks(AbstractContainerMenu menu, Player player, SortTarget target, SlotClicker clicker) {
        return sortWithClicks(menu, player, target, SortOptions.standard(), clicker);
    }

    public static boolean sortWithClicks(AbstractContainerMenu menu, Player player, SortTarget target,
            SortOptions options, SlotClicker clicker) {
        if (!isSupportedMenu(menu) || !menu.getCarried().isEmpty()) {
            return false;
        }
        SortOptions effective = options == null ? SortOptions.standard() : options;

        boolean changed = false;
        for (List<Slot> group : groupsFor(menu, player, target, effective)) {
            if (group.isEmpty()) {
                continue;
            }
            changed |= mergeGroupWithClicks(menu, group, clicker);
            if (!menu.getCarried().isEmpty()) {
                return changed;
            }
            changed |= reorderGroupWithClicks(menu, group, effective, clicker);
            if (!menu.getCarried().isEmpty()) {
                return changed;
            }
        }
        return changed;
    }

    /**
     * Merges identical stacks of a slot group into as few stacks as possible, preserving components.
     * Returns fresh stacks sorted for placement; the caller pads the remaining slots with {@link ItemStack#EMPTY}.
     */
    public static List<ItemStack> buildSortedStacks(List<Slot> slots) {
        return buildSortedStacks(slots, SortOptions.standard());
    }

    public static List<ItemStack> buildSortedStacks(List<Slot> slots, SortOptions options) {
        SortOptions effective = options == null ? SortOptions.standard() : options;
        List<ItemStack> merged = new ArrayList<>();
        for (Slot slot : slots) {
            ItemStack source = slot.getItem();
            if (source.isEmpty()) {
                continue;
            }

            ItemStack remaining = source.copy();
            int max = remaining.getMaxStackSize();
            if (max <= 0) {
                continue;
            }

            for (ItemStack existing : merged) {
                if (remaining.isEmpty()) {
                    break;
                }
                if (!ItemStack.isSameItemSameComponents(existing, remaining)) {
                    continue;
                }
                int room = Math.min(existing.getMaxStackSize(), max) - existing.getCount();
                if (room <= 0) {
                    continue;
                }
                int moved = Math.min(room, remaining.getCount());
                existing.grow(moved);
                remaining.shrink(moved);
            }

            if (!remaining.isEmpty()) {
                merged.add(remaining);
            }
        }

        merged.sort(comparatorFor(effective));
        return merged;
    }

    private static List<ItemStack> sortedExistingStacks(List<Slot> slots, SortOptions options) {
        List<ItemStack> stacks = new ArrayList<>();
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) {
                stacks.add(stack.copy());
            }
        }
        stacks.sort(comparatorFor(options));
        return stacks;
    }

    public static Comparator<ItemStack> comparatorFor(SortOptions options) {
        if (options == null || options.mode() != SortMode.RARITY) {
            return STACK_COMPARATOR;
        }
        Map<ResourceLocation, SortRule> rules = options.rules();
        return (first, second) -> compareConfigured(first, second, rules);
    }

    private static int compareConfigured(ItemStack first, ItemStack second,
            Map<ResourceLocation, SortRule> rules) {
        if (first.isEmpty() || second.isEmpty()) {
            return compareStacks(first, second);
        }
        SortRule firstRule = lookupRule(first, rules);
        SortRule secondRule = lookupRule(second, rules);
        boolean firstConfigured = firstRule != null && firstRule.active();
        boolean secondConfigured = secondRule != null && secondRule.active();
        if (firstConfigured != secondConfigured) {
            return firstConfigured ? -1 : 1;
        }
        if (firstConfigured) {
            int priority = Integer.compare(firstRule.sortPriority(), secondRule.sortPriority());
            if (priority != 0) {
                return -priority;
            }
            int rarity = Integer.compare(firstRule.rarityOrdinal(), secondRule.rarityOrdinal());
            if (rarity != 0) {
                return -rarity;
            }
        }
        return compareStacks(first, second);
    }

    /**
     * Returns the rule for a stack. Explicit client rules win; without an explicit entry the
     * automatic tier mapping is used, while explicit removal markers suppress the automatic tier.
     */
    private static SortRule lookupRule(ItemStack stack, Map<ResourceLocation, SortRule> rules) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        SortRule explicit = rules == null ? null : rules.get(id);
        if (explicit != null) {
            if (!explicit.active()) {
                return null;
            }
            return explicit;
        }
        int tier = LootHighlighter.getItemTier(stack);
        if (tier >= LootHighlighter.TIER_UNCOMMON) {
            // Legacy automatic tiers map to RARE/EPIC/LEGENDARY whose ordinals are 2/3/4,
            // which numerically equals the tier value.
            return new SortRule(id, true, 0, tier);
        }
        return null;
    }

    public static int compareStacks(ItemStack first, ItemStack second) {
        if (first.isEmpty() && second.isEmpty()) {
            return 0;
        }
        if (first.isEmpty()) {
            return 1;
        }
        if (second.isEmpty()) {
            return -1;
        }

        int tierCompare = Integer.compare(LootHighlighter.getItemTier(second), LootHighlighter.getItemTier(first));
        if (tierCompare != 0) {
            return tierCompare;
        }

        String idFirst = BuiltInRegistries.ITEM.getKey(first.getItem()).toString();
        String idSecond = BuiltInRegistries.ITEM.getKey(second.getItem()).toString();
        int idCompare = idFirst.compareTo(idSecond);
        if (idCompare != 0) {
            return idCompare;
        }

        int countCompare = Integer.compare(second.getCount(), first.getCount());
        if (countCompare != 0) {
            return countCompare;
        }

        return first.getComponentsPatch().toString().compareTo(second.getComponentsPatch().toString());
    }

    private static boolean mergeGroupWithClicks(AbstractContainerMenu menu, List<Slot> group, SlotClicker clicker) {
        boolean changed = false;
        for (int i = 0; i < group.size(); i++) {
            Slot target = group.get(i);
            ItemStack targetStack = target.getItem();
            if (targetStack.isEmpty() || targetStack.getCount() >= targetStack.getMaxStackSize()) {
                continue;
            }

            for (int j = i + 1; j < group.size(); j++) {
                targetStack = target.getItem();
                if (targetStack.getCount() >= targetStack.getMaxStackSize()) {
                    break;
                }

                Slot source = group.get(j);
                ItemStack sourceStack = source.getItem();
                if (sourceStack.isEmpty() || !ItemStack.isSameItemSameComponents(targetStack, sourceStack)) {
                    continue;
                }

                clicker.click(source.index);
                if (menu.getCarried().isEmpty()) {
                    continue;
                }
                clicker.click(target.index);
                if (!menu.getCarried().isEmpty()) {
                    clicker.click(source.index);
                }
                changed = true;

                if (!menu.getCarried().isEmpty()) {
                    return changed;
                }
            }
        }
        return changed;
    }

    private static boolean reorderGroupWithClicks(AbstractContainerMenu menu, List<Slot> group,
            SortOptions options, SlotClicker clicker) {
        List<ItemStack> wantedStacks = sortedExistingStacks(group, options);
        int size = group.size();
        int operationLimit = size * CLICK_OPERATION_LIMIT_PER_SLOT + 8;
        int operations = 0;
        boolean changed = false;

        for (int i = 0; i < size; i++) {
            ItemStack wanted = i < wantedStacks.size() ? wantedStacks.get(i) : ItemStack.EMPTY;
            if (ItemStack.matches(group.get(i).getItem(), wanted)) {
                continue;
            }
            if (operations >= operationLimit) {
                break;
            }

            if (!wanted.isEmpty()) {
                int sourcePosition = -1;
                for (int k = i + 1; k < size; k++) {
                    if (ItemStack.matches(group.get(k).getItem(), wanted)) {
                        sourcePosition = k;
                        break;
                    }
                }
                if (sourcePosition < 0) {
                    continue;
                }

                if (swapByClicks(menu, group.get(sourcePosition), group.get(i), clicker)) {
                    changed = true;
                }
                operations++;
            } else {
                int emptyPosition = -1;
                for (int k = i + 1; k < size; k++) {
                    if (group.get(k).getItem().isEmpty()) {
                        emptyPosition = k;
                        break;
                    }
                }
                if (emptyPosition < 0) {
                    continue;
                }

                if (moveByClicks(menu, group.get(i), group.get(emptyPosition), clicker)) {
                    changed = true;
                }
                operations++;
            }

            if (!menu.getCarried().isEmpty()) {
                break;
            }
        }
        return changed;
    }

    /**
     * Moves the stack in {@code source} into {@code target}, returning any remainder to {@code source}.
     * This works both as a plain move into an empty slot and as a merge/swap when the target holds a stack.
     */
    private static boolean swapByClicks(AbstractContainerMenu menu, Slot source, Slot target, SlotClicker clicker) {
        if (!menu.getCarried().isEmpty()) {
            return false;
        }
        clicker.click(source.index);
        if (menu.getCarried().isEmpty()) {
            return false;
        }
        clicker.click(target.index);
        if (!menu.getCarried().isEmpty()) {
            clicker.click(source.index);
        }
        return true;
    }

    private static boolean moveByClicks(AbstractContainerMenu menu, Slot from, Slot to, SlotClicker clicker) {
        if (!menu.getCarried().isEmpty()) {
            return false;
        }
        clicker.click(from.index);
        if (menu.getCarried().isEmpty()) {
            return false;
        }
        clicker.click(to.index);
        if (!menu.getCarried().isEmpty()) {
            clicker.click(from.index);
        }
        return true;
    }
}
