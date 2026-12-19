package com.shiver.onlycrates.inventory.slot;

import com.shiver.onlycrates.tile.TileEntityCrate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class SlotCrateUpgrade extends SlotItemHandler {

    private final TileEntityCrate tile;

    public SlotCrateUpgrade(TileEntityCrate tile, int index, int xPosition, int yPosition) {
        super(tile.upgradeInv, index, xPosition, yPosition);
        this.tile = tile;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return this.tile.isUpgradeValidForSlot(this.getSlotIndex(), stack);
    }

    @Override
    public int getSlotStackLimit() {
        return 1;
    }

    @Override
    public int getItemStackLimit(ItemStack stack) {
        return 1;
    }

    @Override
    public boolean canTakeStack(EntityPlayer playerIn) {
        return !this.tile.upgradeInv.extractItem(this.getSlotIndex(), 1, true, false).isEmpty();
    }

    @Override
    public ItemStack decrStackSize(int amount) {
        return this.tile.upgradeInv.extractItem(this.getSlotIndex(), amount, false, false);
    }
}
