package com.shiver.onlycrates.items;

import javax.annotation.Nullable;

import com.shiver.onlycrates.blocks.BlockCrate;
import com.shiver.onlycrates.tile.TileEntityCrate;
import com.shiver.onlycrates.tile.TileEntityInventoryBase;
import com.shiver.onlycrates.util.StackUtil;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.InvWrapper;

public class ItemChestToCrateUpgrade extends Item {

    private final Class<? extends TileEntity> start;
    private final IBlockState end;
    @Nullable
    private final Block expectedBlock;

    public ItemChestToCrateUpgrade(String name, Class<? extends TileEntity> start, IBlockState end) {
        this(name, start, end, null);
    }

    public ItemChestToCrateUpgrade(String name, Class<? extends TileEntity> start, IBlockState end, @Nullable Block expectedBlock) {
        this.start = start;
        this.end = end;
        this.expectedBlock = expectedBlock;
        this.setMaxStackSize(64);
    }

    @Override
    public EnumActionResult onItemUseFirst(EntityPlayer player, World world, BlockPos pos, EnumFacing side, float hitX, float hitY, float hitZ, EnumHand hand) {
        ItemStack heldStack = player.getHeldItem(hand);
        if (player.isSneaking()) {
            IBlockState oldState = world.getBlockState(pos);
            if (this.expectedBlock != null && oldState.getBlock() != this.expectedBlock) {
                return EnumActionResult.PASS;
            }
            TileEntity tileHit = world.getTileEntity(pos);
            if (this.start.isInstance(tileHit)) {
                if (!world.isRemote) {
                    TileEntityCrate oldCrate = tileHit instanceof TileEntityCrate ? (TileEntityCrate) tileHit : null;
                    IItemHandlerModifiable chest = null;
                    if (tileHit instanceof IInventory) {
                        chest = new InvWrapper((IInventory) tileHit);
                    } else if (tileHit instanceof TileEntityInventoryBase) {
                        chest = ((TileEntityInventoryBase) tileHit).inv;
                    }

                    if (chest != null) {
                        ItemStack[] stacks = new ItemStack[chest.getSlots()];
                        for (int i = 0; i < stacks.length; i++) {
                            ItemStack aStack = chest.getStackInSlot(i);
                            stacks[i] = aStack.copy();
                        }

                        ItemStack[] upgradeStacks = null;
                        if (oldCrate != null && oldCrate.upgradeInv != null) {
                            upgradeStacks = new ItemStack[oldCrate.upgradeInv.getSlots()];
                            for (int i = 0; i < upgradeStacks.length; i++) {
                                upgradeStacks[i] = oldCrate.upgradeInv.getStackInSlot(i).copy();
                            }
                        }

                        IBlockState targetState = this.end;
                        if (targetState.getPropertyKeys().contains(BlockCrate.FACING)) {
                            EnumFacing preservedFacing = null;
                            if (oldState.getPropertyKeys().contains(BlockCrate.FACING)) {
                                preservedFacing = oldState.getValue(BlockCrate.FACING);
                            } else if (oldState.getPropertyKeys().contains(BlockChest.FACING)) {
                                preservedFacing = oldState.getValue(BlockChest.FACING);
                            }
                            if (preservedFacing != null && preservedFacing.getAxis().isHorizontal()) {
                                targetState = targetState.withProperty(BlockCrate.FACING, preservedFacing);
                            }
                        }

                        world.playEvent(2001, pos, Block.getStateId(oldState));
                        world.removeTileEntity(pos);
                        world.setBlockState(pos, targetState, 2);
                        if (!player.capabilities.isCreativeMode) {
                            heldStack.shrink(1);
                        }

                        TileEntity newTileHit = world.getTileEntity(pos);
                        if (newTileHit instanceof TileEntityInventoryBase) {
                            IItemHandlerModifiable newChest = ((TileEntityInventoryBase) newTileHit).inv;
                            for (int i = 0; i < stacks.length; i++) {
                                if (StackUtil.isValid(stacks[i])) {
                                    if (newChest.getSlots() > i) {
                                        newChest.setStackInSlot(i, stacks[i].copy());
                                    }
                                }
                            }
                        }
                        if (upgradeStacks != null && newTileHit instanceof TileEntityCrate) {
                            TileEntityCrate newCrate = (TileEntityCrate) newTileHit;
                            boolean copiedAny = false;
                            for (int i = 0; i < upgradeStacks.length && i < newCrate.upgradeInv.getSlots(); i++) {
                                if (StackUtil.isValid(upgradeStacks[i])) {
                                    newCrate.upgradeInv.setStackInSlot(i, upgradeStacks[i].copy());
                                    copiedAny = true;
                                }
                            }
                            if (copiedAny) {
                                newCrate.markDirty();
                                newCrate.sendUpdate();
                            }
                        }
                    }
                }
                return EnumActionResult.SUCCESS;
            }
        }
        return EnumActionResult.PASS;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }
}
