package dev.leivur.stashrange;

import dev.leivur.stashrange.client.gui.LockGrid;
import dev.leivur.stashrange.client.gui.UiLayout;
import org.junit.jupiter.api.Test;

import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

class UiLogicTest {
    @Test
    void layoutShrinksOnSmallScreensAndStaysCentered() {
        UiLayout wide = new UiLayout(854, 480);
        assertEquals(UiLayout.MAX_WIDTH, wide.width());
        assertEquals((854 - UiLayout.MAX_WIDTH) / 2, wide.left());

        UiLayout small = new UiLayout(200, 150);
        assertEquals(200 - 2 * UiLayout.MARGIN, small.width());
        assertTrue(small.left() >= 0);
        assertTrue(small.rightX() + small.halfWidth() <= 200, "right column must fit on screen");
        assertTrue(small.left() + small.halfWidth() <= small.rightX(), "columns must not overlap");
    }

    @Test
    void layoutNeverGoesBelowMinWidthOrAboveTheTop() {
        UiLayout tiny = new UiLayout(100, 60);
        assertEquals(UiLayout.MIN_WIDTH, tiny.width());
        assertEquals(0, tiny.left());
        assertEquals(6, tiny.top(500));
        assertEquals(28, new UiLayout(854, 1000).top(100));
    }

    @Test
    void gridMapsToInventorySlots() {
        assertEquals(9, LockGrid.slotAt(0, 0));
        assertEquals(35, LockGrid.slotAt(8, 2));
        assertEquals(0, LockGrid.slotAt(0, 3));
        assertEquals(8, LockGrid.slotAt(8, 3));
        assertEquals(-1, LockGrid.slotAt(9, 0));
        assertEquals(-1, LockGrid.slotAt(0, 4));
    }

    @Test
    void everyGridCellIsALockableSlotAndAllAreDistinct() {
        var seen = new TreeSet<Integer>();
        for (int r = 0; r < LockGrid.ROWS; r++) {
            for (int c = 0; c < LockGrid.COLUMNS; c++) {
                int slot = LockGrid.slotAt(c, r);
                assertTrue(LockGrid.lockable(slot));
                assertTrue(seen.add(slot), "duplicate slot " + slot);
            }
        }
        assertEquals(36, seen.size());
    }

    @Test
    void armorSlotsCannotBeLocked() {
        var locked = new TreeSet<Integer>();
        for (int slot : new int[]{36, 37, 38, 39, 41, -1}) assertFalse(LockGrid.toggle(locked, slot));
        assertTrue(locked.isEmpty());
    }

    @Test
    void toggleAndMaskIncludeOffhand() {
        var locked = new TreeSet<Integer>();
        assertTrue(LockGrid.toggle(locked, 3));
        assertTrue(LockGrid.toggle(locked, LockGrid.OFFHAND));
        assertEquals((1L << 3) | (1L << 40), LockGrid.mask(locked));
        assertTrue(LockGrid.toggle(locked, 3));
        assertEquals(1L << 40, LockGrid.mask(locked));
    }
}
