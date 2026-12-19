package com.shiver.onlycrates.tile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.shiver.onlycrates.OnlyCrates;
import com.shiver.onlycrates.inventory.ContainerCrate;
import com.shiver.onlycrates.inventory.GuiHandler;
import com.shiver.onlycrates.items.ItemCrateUpgrade;
import com.shiver.onlycrates.network.IButtonReactor;
import com.shiver.onlycrates.registry.ModItems;
import com.shiver.onlycrates.registry.ModSounds;
import com.shiver.onlycrates.util.AwfulUtil;
import com.shiver.onlycrates.util.ItemStackHandlerAA;
import com.shiver.onlycrates.util.StackUtil;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.ILootContainer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;

public class TileEntityCrate extends TileEntityInventoryBase implements IButtonReactor, ILootContainer {

    public static final int UPGRADE_SLOTS = 4;
    private static final int SLOTS_PER_PAGE = 9 * 13;
    private static final int EVENT_PLAYERS_USING = 1;
    private static final float LID_SPEED = 0.12F;

    private static final String TAG_UPGRADES = "Upgrades";
    private static final String TAG_SHULKER_UPGRADE = "ShulkerUpgrade";
    private static final String TAG_BLAST_PROOF_UPGRADE = "BlastProofUpgrade";
    private static final String TAG_PLAYERS_USING = "PlayersUsing";

    public ResourceLocation lootTable;
    public final ItemStackHandlerAA upgradeInv;

    public float lidAngle;
    public float prevLidAngle;
    public int numPlayersUsing;
    private int ticksSinceSync;
    private final Set<UUID> switchingPagePlayers = new HashSet<>();

    private String customDisplayName;

    public TileEntityCrate(int slotAmount, String name) {
        this(slotAmount, name, null);
    }

    public TileEntityCrate(int slotAmount, String name, String customDisplayName) {
        super(slotAmount, name);
        this.customDisplayName = customDisplayName;
        this.upgradeInv = new UpgradeStackHandler(UPGRADE_SLOTS);
    }

    public TileEntityCrate() {
        this(9 * 13, "Crate");
    }

    public int getPageCount() {
        int slots = this.inv != null ? this.inv.getSlots() : 0;
        return Math.max(1, (slots + SLOTS_PER_PAGE - 1) / SLOTS_PER_PAGE);
    }

    protected void setCustomDisplayName(String customDisplayName) {
        this.customDisplayName = customDisplayName;
    }

    protected String getCustomDisplayName() {
        return this.customDisplayName;
    }

    public boolean hasUpgrade(ItemCrateUpgrade.UpgradeType type) {
        if (type == null || this.upgradeInv == null) {
            return false;
        }
        for (int i = 0; i < this.upgradeInv.getSlots(); i++) {
            if (ItemCrateUpgrade.getUpgradeType(this.upgradeInv.getStackInSlot(i)) == type) {
                return true;
            }
        }
        return false;
    }

    public boolean hasShulkerUpgrade() {
        return this.hasUpgrade(ItemCrateUpgrade.UpgradeType.SHULKER);
    }

    public boolean hasBlastProofUpgrade() {
        return this.hasUpgrade(ItemCrateUpgrade.UpgradeType.BLAST_PROOF);
    }

    public boolean isUpgradeValidForSlot(int slot, ItemStack stack) {
        ItemCrateUpgrade.UpgradeType type = ItemCrateUpgrade.getUpgradeType(stack);
        if (type == null) {
            return false;
        }
        for (int i = 0; i < this.upgradeInv.getSlots(); i++) {
            if (i == slot) {
                continue;
            }
            if (ItemCrateUpgrade.getUpgradeType(this.upgradeInv.getStackInSlot(i)) == type) {
                return false;
            }
        }
        return true;
    }

    public void onContainerOpened(EntityPlayer player) {
        if (player == null || player.isSpectator() || this.world == null || this.world.isRemote) {
            return;
        }
        if (this.switchingPagePlayers.remove(player.getUniqueID())) {
            return;
        }
        if (this.numPlayersUsing < 0) {
            this.numPlayersUsing = 0;
        }
        this.numPlayersUsing++;
        this.world.addBlockEvent(this.pos, this.getBlockType(), EVENT_PLAYERS_USING, this.numPlayersUsing);
    }

    public void onContainerClosed(EntityPlayer player) {
        if (player == null || player.isSpectator() || this.world == null || this.world.isRemote) {
            return;
        }
        if (this.switchingPagePlayers.contains(player.getUniqueID())) {
            return;
        }
        this.numPlayersUsing = Math.max(0, this.numPlayersUsing - 1);
        this.world.addBlockEvent(this.pos, this.getBlockType(), EVENT_PLAYERS_USING, this.numPlayersUsing);
    }

    @Override
    public boolean receiveClientEvent(int id, int type) {
        if (id == EVENT_PLAYERS_USING) {
            this.numPlayersUsing = Math.max(0, type);
            return true;
        }
        return super.receiveClientEvent(id, type);
    }

    @Override
    public void updateEntity() {
        super.updateEntity();

        if (this.world == null) {
            return;
        }

        if (!this.world.isRemote && this.numPlayersUsing != 0 && (this.ticksSinceSync + this.pos.getX() + this.pos.getY() + this.pos.getZ()) % 80 == 0) {
            int activePlayers = this.countActiveViewers();
            if (activePlayers != this.numPlayersUsing) {
                this.numPlayersUsing = activePlayers;
                this.world.addBlockEvent(this.pos, this.getBlockType(), EVENT_PLAYERS_USING, this.numPlayersUsing);
            }
        }
        this.ticksSinceSync++;

        this.prevLidAngle = this.lidAngle;

        if (this.numPlayersUsing > 0 && this.lidAngle == 0.0F) {
            if (!this.world.isRemote && ModSounds.CRATE_OPEN != null) {
                this.world.playSound(
                        null,
                        this.pos.getX() + 0.5D,
                        this.pos.getY() + 0.5D,
                        this.pos.getZ() + 0.5D,
                        ModSounds.CRATE_OPEN,
                        SoundCategory.BLOCKS,
                        0.65F,
                        this.world.rand.nextFloat() * 0.1F + 0.95F
                );
            }
        }

        if ((this.numPlayersUsing == 0 && this.lidAngle > 0.0F) || (this.numPlayersUsing > 0 && this.lidAngle < 1.0F)) {
            float previous = this.lidAngle;
            if (this.numPlayersUsing > 0) {
                this.lidAngle = Math.min(1.0F, this.lidAngle + LID_SPEED);
            } else {
                this.lidAngle = Math.max(0.0F, this.lidAngle - LID_SPEED);
            }

            if (this.lidAngle < 0.5F && previous >= 0.5F) {
                if (!this.world.isRemote && ModSounds.CRATE_CLOSE != null) {
                    this.world.playSound(
                            null,
                            this.pos.getX() + 0.5D,
                            this.pos.getY() + 0.5D,
                            this.pos.getZ() + 0.5D,
                            ModSounds.CRATE_CLOSE,
                            SoundCategory.BLOCKS,
                            0.65F,
                            this.world.rand.nextFloat() * 0.1F + 0.95F
                    );
                }
            }
        }
    }

    private int countActiveViewers() {
        int count = 0;
        double range = 10.0D;
        AxisAlignedBB box = new AxisAlignedBB(
                this.pos.getX() - range, this.pos.getY() - range, this.pos.getZ() - range,
                this.pos.getX() + 1 + range, this.pos.getY() + 1 + range, this.pos.getZ() + 1 + range
        );
        List<EntityPlayer> players = this.world.getEntitiesWithinAABB(EntityPlayer.class, box);
        for (EntityPlayer player : players) {
            if (player.openContainer instanceof ContainerCrate) {
                if (((ContainerCrate) player.openContainer).tileChest == this) {
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public ITextComponent getDisplayName() {
        if (this.customDisplayName != null && !this.customDisplayName.isEmpty()) {
            return new TextComponentString(this.customDisplayName);
        }
        return super.getDisplayName();
    }

    @Override
    public void writeSyncableNBT(NBTTagCompound compound, NBTType type) {
        super.writeSyncableNBT(compound, type);
        this.saveUpgradeSlots(compound);
        if (type == NBTType.SYNC && this.numPlayersUsing > 0) {
            compound.setInteger(TAG_PLAYERS_USING, this.numPlayersUsing);
        }
        if (this.lootTable != null) {
            compound.setString("LootTable", this.lootTable.toString());
        }
    }

    @Override
    public void readSyncableNBT(NBTTagCompound compound, NBTType type) {
        super.readSyncableNBT(compound, type);
        this.loadUpgradeSlots(compound);
        if (type == NBTType.SYNC) {
            this.numPlayersUsing = Math.max(0, compound.getInteger(TAG_PLAYERS_USING));
        }
        if (compound.hasKey("LootTable")) {
            this.lootTable = new ResourceLocation(compound.getString("LootTable"));
        }
    }

    private void saveUpgradeSlots(NBTTagCompound compound) {
        if (this.upgradeInv == null) {
            return;
        }
        boolean hasAny = false;
        NBTTagList tagList = new NBTTagList();
        for (int i = 0; i < this.upgradeInv.getSlots(); i++) {
            ItemStack stack = this.upgradeInv.getStackInSlot(i);
            NBTTagCompound slotTag = new NBTTagCompound();
            if (StackUtil.isValid(stack)) {
                stack.writeToNBT(slotTag);
                hasAny = true;
            }
            tagList.appendTag(slotTag);
        }
        if (hasAny) {
            compound.setTag(TAG_UPGRADES, tagList);
        }
    }

    private void loadUpgradeSlots(NBTTagCompound compound) {
        if (this.upgradeInv == null) {
            return;
        }
        for (int i = 0; i < this.upgradeInv.getSlots(); i++) {
            this.upgradeInv.getItems().set(i, StackUtil.getEmpty());
        }

        if (compound.hasKey(TAG_UPGRADES)) {
            NBTTagList tagList = compound.getTagList(TAG_UPGRADES, 10);
            for (int i = 0; i < this.upgradeInv.getSlots() && i < tagList.tagCount(); i++) {
                NBTTagCompound slotTag = tagList.getCompoundTagAt(i);
                this.upgradeInv.getItems().set(i, slotTag.hasKey("id") ? new ItemStack(slotTag) : StackUtil.getEmpty());
            }
            return;
        }

        // Migrate legacy boolean upgrades into upgrade slots
        int nextSlot = 0;
        if (compound.getBoolean(TAG_SHULKER_UPGRADE) && ModItems.itemShulkerUpgrade != null && nextSlot < this.upgradeInv.getSlots()) {
            this.upgradeInv.getItems().set(nextSlot++, new ItemStack(ModItems.itemShulkerUpgrade));
        }
        if (compound.getBoolean(TAG_BLAST_PROOF_UPGRADE) && ModItems.itemBlastProofUpgrade != null && nextSlot < this.upgradeInv.getSlots()) {
            this.upgradeInv.getItems().set(nextSlot, new ItemStack(ModItems.itemBlastProofUpgrade));
        }
    }

    @Override
    public void onButtonPressed(int buttonID, EntityPlayer player) {
        if (player != null && this.pos != null) {
            int pageCount = this.getPageCount();
            if (buttonID >= 0 && buttonID < pageCount) {
                UUID uuid = player.getUniqueID();
                this.switchingPagePlayers.add(uuid);
                try {
                    player.openGui(OnlyCrates.INSTANCE, GuiHandler.GUI_CRATE_BASE + buttonID, this.world, this.pos.getX(), this.pos.getY(), this.pos.getZ());
                } finally {
                    this.switchingPagePlayers.remove(uuid);
                }
            }
        }
    }

    @Override
    public ResourceLocation getLootTable() {
        return this.lootTable;
    }

    public void fillWithLoot(EntityPlayer player) {
        if (this.lootTable != null && !this.world.isRemote && this.world instanceof WorldServer) {
            LootTable table = this.world.getLootTableManager().getLootTableFromLocation(this.lootTable);
            this.lootTable = null;
            LootContext.Builder builder = new LootContext.Builder((WorldServer) this.world);
            if (player != null) {
                builder.withLuck(player.getLuck());
            }
            AwfulUtil.fillInventory(table, this.inv, this.world.rand, builder.build());
        }
    }

    private class UpgradeStackHandler extends ItemStackHandlerAA {

        UpgradeStackHandler(int slots) {
            super(slots);
        }

        @Override
        public IAcceptor getAcceptor() {
            return (slot, stack, automation) -> !automation && TileEntityCrate.this.isUpgradeValidForSlot(slot, stack);
        }

        @Override
        public IRemover getRemover() {
            return (slot, automation) -> !automation;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            super.onContentsChanged(slot);
            TileEntityCrate.this.markDirty();
            TileEntityCrate.this.sendUpdate();
        }
    }
}
