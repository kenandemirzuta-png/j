package dev.crystalforge.core;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;

/** Slot-Wechsel (Obsidian/Crystal) inkl. Zurueckwechseln. Offhand hat Vorrang. */
public final class Hotbar {
    private int original = -1;

    public boolean has(LocalPlayer p, Item item, boolean allowSwitch) {
        if (p.getOffhandItem().is(item) || p.getMainHandItem().is(item)) {
            return true;
        }
        return allowSwitch && findSlot(p, item) >= 0;
    }

    /** @return die zu benutzende Hand oder null, wenn das Item nicht verfuegbar ist. */
    public InteractionHand select(LocalPlayer p, Item item, boolean allowSwitch) {
        if (p.getOffhandItem().is(item)) {
            return InteractionHand.OFF_HAND;
        }
        if (p.getMainHandItem().is(item)) {
            return InteractionHand.MAIN_HAND;
        }
        if (!allowSwitch) {
            return null;
        }
        int slot = findSlot(p, item);
        if (slot < 0) {
            return null;
        }
        Inventory inv = p.getInventory();
        if (original < 0) {
            original = inv.getSelectedSlot();
        }
        inv.setSelectedSlot(slot);
        return InteractionHand.MAIN_HAND;
    }

    private int findSlot(LocalPlayer p, Item item) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    public void restore(LocalPlayer p, boolean switchBack) {
        if (original >= 0) {
            if (switchBack) {
                p.getInventory().setSelectedSlot(original);
            }
            original = -1;
        }
    }
}
