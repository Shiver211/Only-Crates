package com.shiver.onlycrates.inventory;

import com.shiver.onlycrates.inventory.slot.SlotCrateUpgrade;
import com.shiver.onlycrates.inventory.slot.SlotItemHandlerUnconditioned;
import com.shiver.onlycrates.items.ItemCrateUpgrade;
import com.shiver.onlycrates.tile.TileEntityBase;
import com.shiver.onlycrates.tile.TileEntityCrate;
import com.shiver.onlycrates.util.StackUtil;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public class ContainerCrate extends Container {

    public static final int CRATE_SLOT_COUNT = 9 * 13;
    public static final int UPGRADE_SLOT_START = CRATE_SLOT_COUNT;
    public static final int UPGRADE_SLOT_END = UPGRADE_SLOT_START + TileEntityCrate.UPGRADE_SLOTS - 1;
    public static final int UPGRADE_SLOT_X = -17;
    public static final int UPGRADE_SLOT_Y = 11;

    public final TileEntityCrate tileChest;

    public ContainerCrate(InventoryPlayer inventory, TileEntityBase tile, int page) {
        this.tileChest = (TileEntityCrate) tile;
        this.tileChest.onContainerOpened(inventory.player);

        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 13; j++) {
                this.addSlotToContainer(new SlotItemHandlerUnconditioned(this.tileChest.inv, CRATE_SLOT_COUNT * page + j + i * 13, 5 + j * 18, 5 + i * 18));
            }
        }

        for (int i = 0; i < TileEntityCrate.UPGRADE_SLOTS; i++) {
            this.addSlotToContainer(new SlotCrateUpgrade(this.tileChest, i, UPGRADE_SLOT_X, UPGRADE_SLOT_Y + i * 18));
        }

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlotToContainer(new Slot(inventory, j + i * 9 + 9, 33 + 8 + j * 18, 172 + 4 + i * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlotToContainer(new Slot(inventory, i, 33 + 8 + i * 18, 172 + 62));
        }
    }

    @Override
    public void onContainerClosed(EntityPlayer playerIn) {
        super.onContainerClosed(playerIn);
        this.tileChest.onContainerClosed(playerIn);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
        int inventoryStart = UPGRADE_SLOT_END + 1;
        int inventoryEnd = inventoryStart + 26;
        int hotbarStart = inventoryEnd + 1;
        int hotbarEnd = hotbarStart + 8;

        Slot theSlot = this.inventorySlots.get(slot);

        if (theSlot != null && theSlot.getHasStack()) {
            ItemStack newStack = theSlot.getStack();
            ItemStack currentStack = newStack.copy();

            if (slot >= inventoryStart) {
                boolean movedToUpgrade = false;
                if (newStack.getItem() instanceof ItemCrateUpgrade) {
                    movedToUpgrade = this.mergeItemStack(newStack, UPGRADE_SLOT_START, UPGRADE_SLOT_END + 1, false);
                }
                if (!movedToUpgrade && !this.mergeItemStack(newStack, 0, CRATE_SLOT_COUNT, false)) {
                    if (slot <= inventoryEnd) {
                        if (!this.mergeItemStack(newStack, hotbarStart, hotbarEnd + 1, false)) {
                            return StackUtil.getEmpty();
                        }
                    } else if (slot < hotbarEnd + 1 && !this.mergeItemStack(newStack, inventoryStart, inventoryEnd + 1, false)) {
                        return StackUtil.getEmpty();
                    }
                }
            } else if (!this.mergeItemStack(newStack, inventoryStart, hotbarEnd + 1, true)) {
                return StackUtil.getEmpty();
            }

            if (!StackUtil.isValid(newStack)) {
                theSlot.putStack(StackUtil.getEmpty());
            } else {
                theSlot.onSlotChanged();
            }

            if (newStack.getCount() == currentStack.getCount()) {
                return StackUtil.getEmpty();
            }
            theSlot.onTake(player, newStack);

            return currentStack;
        }
        return StackUtil.getEmpty();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return this.tileChest.canPlayerUse(player);
    }
}
