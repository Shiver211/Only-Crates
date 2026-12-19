package com.shiver.onlycrates.blocks;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.shiver.onlycrates.OnlyCrates;
import com.shiver.onlycrates.inventory.GuiHandler;
import com.shiver.onlycrates.tile.TileEntityBase;
import com.shiver.onlycrates.tile.TileEntityCrate;
import com.shiver.onlycrates.tile.TileEntityCrateConfigurable;
import com.shiver.onlycrates.tile.TileEntityCrateLarge;
import com.shiver.onlycrates.tile.TileEntityCrateMedium;
import com.shiver.onlycrates.tile.TileEntityInventoryBase;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.IItemHandlerModifiable;

public class BlockCrate extends BlockContainerBase {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public final int type;
    private final int configPages;
    private final String customDisplayName;
    private final String blockId;

    public BlockCrate(String name, int type) {
        this(name, type, 0, null, null);
    }

    public BlockCrate(String name, int pages, String customDisplayName, String blockId) {
        this(name, -1, pages, customDisplayName, blockId);
    }

    private BlockCrate(String name, int type, int pages, String customDisplayName, String blockId) {
        super(Material.WOOD, name);
        this.type = type;
        this.configPages = pages;
        this.customDisplayName = customDisplayName;
        this.blockId = blockId;
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        this.setHarvestLevel("axe", 0);
        this.setHardness(0.5F);
        this.setResistance(15.0F);
        this.setSoundType(SoundType.WOOD);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        switch (meta & 3) {
            case 1:
                return this.getDefaultState().withProperty(FACING, EnumFacing.SOUTH);
            case 2:
                return this.getDefaultState().withProperty(FACING, EnumFacing.WEST);
            case 3:
                return this.getDefaultState().withProperty(FACING, EnumFacing.EAST);
            case 0:
            default:
                return this.getDefaultState().withProperty(FACING, EnumFacing.NORTH);
        }
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        switch (state.getValue(FACING)) {
            case SOUTH:
                return 1;
            case WEST:
                return 2;
            case EAST:
                return 3;
            case NORTH:
            default:
                return 0;
        }
    }

    @Override
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta, EntityLivingBase placer) {
        return this.getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Override
    public TileEntity createNewTileEntity(World world, int par2) {
        if (this.configPages > 0) {
            return new TileEntityCrateConfigurable(this.configPages, this.customDisplayName);
        }
        switch (this.type) {
            case 1:
                return new TileEntityCrateMedium();
            case 2:
                return new TileEntityCrateLarge();
            default:
                return new TileEntityCrate();
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing par6, float par7, float par8, float par9) {
        if (!world.isRemote) {
            TileEntityCrate chest = (TileEntityCrate) world.getTileEntity(pos);
            if (chest != null) {
                chest.fillWithLoot(player);
                player.openGui(OnlyCrates.INSTANCE, GuiHandler.GUI_CRATE_BASE, world, pos.getX(), pos.getY(), pos.getZ());
            }
            return true;
        }
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.EPIC;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase entity, ItemStack stack) {
        world.setBlockState(pos, state.withProperty(FACING, entity.getHorizontalFacing().getOpposite()), 2);
        super.onBlockPlacedBy(world, pos, state, entity, stack);
        if (stack.getTagCompound() != null) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof TileEntityCrate) {
                NBTTagList list = stack.getTagCompound().getTagList("Items", 10);
                IItemHandlerModifiable inv = ((TileEntityCrate) tile).inv;
                for (int i = 0; i < list.tagCount() && i < inv.getSlots(); i++) {
                    NBTTagCompound compound = list.getCompoundTagAt(i);
                    if (compound != null && compound.hasKey("id")) {
                        inv.setStackInSlot(i, new ItemStack(list.getCompoundTagAt(i)));
                    }
                }
            }
        }
    }

    @Override
    public float getExplosionResistance(World world, BlockPos pos, @Nullable Entity exploder, Explosion explosion) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityCrate && ((TileEntityCrate) tile).hasBlastProofUpgrade()) {
            return 6000000.0F;
        }
        return super.getExplosionResistance(world, pos, exploder, explosion);
    }

    @Override
    public void onBlockExploded(World world, BlockPos pos, Explosion explosion) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityCrate && ((TileEntityCrate) tile).hasBlastProofUpgrade()) {
            return;
        }
        super.onBlockExploded(world, pos, explosion);
    }

    @Override
    protected void dropExtraInventories(World world, BlockPos position, @Nullable TileEntity tile) {
        if (tile instanceof TileEntityCrate) {
            this.dropHandler(((TileEntityCrate) tile).upgradeInv, world, position);
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityCrate && ((TileEntityCrate) tile).hasShulkerUpgrade()) {
            TileEntityCrate chest = (TileEntityCrate) tile;
            NBTTagCompound data = new NBTTagCompound();
            chest.writeSyncableNBT(data, TileEntityBase.NBTType.SAVE_BLOCK);

            List<String> keysToRemove = new ArrayList<>();
            for (String key : data.getKeySet()) {
                NBTBase tag = data.getTag(key);
                if (tag instanceof NBTTagInt) {
                    if (((NBTTagInt) tag).getInt() == 0) {
                        keysToRemove.add(key);
                    }
                }
            }
            for (String key : keysToRemove) {
                data.removeTag(key);
            }

            ItemStack stack = new ItemStack(this.getItemDropped(state, chest.getWorld().rand, fortune), 1, this.damageDropped(state));
            NBTTagCompound stackTag = new NBTTagCompound();
            if (!data.isEmpty()) {
                stackTag.setTag("Data", data);
            }
            TileEntityInventoryBase.saveSlots(chest.inv, stackTag);
            if (!stackTag.isEmpty()) {
                stack.setTagCompound(stackTag);
            }
            drops.add(stack);
            return;
        }
        super.getDrops(drops, world, pos, state, fortune);
    }

    @Override
    public boolean shouldDropInventory(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityCrate) {
            return !((TileEntityCrate) tile).hasShulkerUpgrade();
        }
        return true;
    }

    @Override
    protected ItemBlockBase getItemBlock() {
        return new TheItemBlock(this);
    }

    public String getCustomDisplayName() {
        return this.customDisplayName;
    }

    public String getBlockId() {
        return this.blockId;
    }

    public static class TheItemBlock extends ItemBlockBase {

        public TheItemBlock(net.minecraft.block.Block block) {
            super(block);
        }

        @Override
        public void addInformation(ItemStack stack, World playerIn, List<String> tooltip, ITooltipFlag advanced) {
            int type = this.block instanceof BlockCrate ? ((BlockCrate) this.block).type : -1;
            if (type == 2) {
                tooltip.add(TextFormatting.ITALIC + I18n.format("container." + OnlyCrates.MODID + ".CrateLarge.desc"));
            } else if (type == 0) {
                tooltip.add(TextFormatting.ITALIC + I18n.format("container." + OnlyCrates.MODID + ".Crate.desc"));
            }

            if (stack.hasTagCompound() && stack.getTagCompound() != null && stack.getTagCompound().hasKey("Data")) {
                NBTTagCompound data = stack.getTagCompound().getCompoundTag("Data");
                if (data.hasKey("Upgrades")) {
                    NBTTagList upgrades = data.getTagList("Upgrades", 10);
                    List<String> upgradeNames = new ArrayList<>();
                    for (int i = 0; i < upgrades.tagCount(); i++) {
                        NBTTagCompound slotTag = upgrades.getCompoundTagAt(i);
                        if (slotTag.hasKey("id")) {
                            ItemStack upgradeStack = new ItemStack(slotTag);
                            if (!upgradeStack.isEmpty()) {
                                upgradeNames.add(upgradeStack.getDisplayName());
                            }
                        }
                    }
                    if (!upgradeNames.isEmpty()) {
                        tooltip.add(TextFormatting.GOLD + I18n.format("tooltip.onlycrates.installed_upgrades"));
                        for (String name : upgradeNames) {
                            tooltip.add(TextFormatting.GRAY + " - " + name);
                        }
                    }
                }
            }
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            if (this.block instanceof BlockCrate) {
                String displayName = ((BlockCrate) this.block).getCustomDisplayName();
                if (displayName != null && !displayName.isEmpty()) {
                    return displayName;
                }
            }
            return super.getItemStackDisplayName(stack);
        }

        @Override
        public NBTTagCompound getNBTShareTag(ItemStack stack) {
            NBTTagCompound tag = stack.getTagCompound();
            if (tag != null && tag.hasKey("Data")) {
                NBTTagCompound share = new NBTTagCompound();
                share.setTag("Data", tag.getCompoundTag("Data").copy());
                return share;
            }
            return null;
        }
    }
}
