package dev.leivur.stashrange.logic;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import java.util.HashSet;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

/**
 * Pure container-to-container moves. Merging reuses vanilla {@link HopperBlockEntity#addItem} so stack limits,
 * components and {@code canPlaceItem} rules are exactly the game's.
 */
public final class StashOps {
    private StashOps() {}

    /** Item types currently present in {@code container}. */
    public static Set<Item> itemTypes(Container container) {
        Set<Item> types = new HashSet<>();
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack s = container.getItem(i);
            if (!s.isEmpty()) types.add(s.getItem());
        }
        return types;
    }

    /**
     * Terraria "quick stack": moves stacks from {@code source} into {@code target} only for item types that
     * {@code target} already holds.
     *
     * @return number of items moved
     */
    public static int stack(Container source, IntPredicate sourceSlots, Container target, Predicate<ItemStack> allowed) {
        Set<Item> wanted = itemTypes(target);
        if (wanted.isEmpty()) return 0;
        int moved = 0;
        for (int i = 0; i < source.getContainerSize(); i++) {
            if (!sourceSlots.test(i)) continue;
            ItemStack stack = source.getItem(i);
            if (stack.isEmpty() || !wanted.contains(stack.getItem()) || !allowed.test(stack)) continue;
            int before = stack.getCount();
            ItemStack rest = HopperBlockEntity.addItem(null, target, stack, null);
            moved += before - rest.getCount();
            source.setItem(i, rest);
        }
        if (moved > 0) {
            source.setChanged();
            target.setChanged();
        }
        return moved;
    }

    /**
     * "Restock": tops up non-full stacks in {@code dest} (slots accepted by {@code destSlots}) from {@code from}.
     *
     * @return number of items moved
     */
    public static int restock(Container dest, IntPredicate destSlots, Container from, Predicate<ItemStack> allowed) {
        int moved = 0;
        for (int i = 0; i < dest.getContainerSize(); i++) {
            if (!destSlots.test(i)) continue;
            ItemStack want = dest.getItem(i);
            if (want.isEmpty() || !want.isStackable() || !allowed.test(want)) continue;
            for (int j = 0; j < from.getContainerSize() && want.getCount() < want.getMaxStackSize(); j++) {
                ItemStack src = from.getItem(j);
                if (src.isEmpty() || !ItemStack.isSameItemSameComponents(want, src)) continue;
                int take = Math.min(src.getCount(), want.getMaxStackSize() - want.getCount());
                if (take <= 0) continue;
                src.shrink(take);
                want.grow(take);
                if (src.isEmpty()) from.setItem(j, ItemStack.EMPTY);
                moved += take;
            }
        }
        if (moved > 0) {
            dest.setChanged();
            from.setChanged();
        }
        return moved;
    }
}
