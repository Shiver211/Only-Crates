package com.shiver.onlycrates.proxy;

import java.util.Objects;

import com.shiver.onlycrates.OnlyCrates;
import com.shiver.onlycrates.blocks.BlockCrate;
import com.shiver.onlycrates.client.CustomCrateResourcePack;
import com.shiver.onlycrates.client.TileEntityCrateRenderer;
import com.shiver.onlycrates.registry.ModBlocks;
import com.shiver.onlycrates.registry.ModItems;
import com.shiver.onlycrates.tile.TileEntityCrate;
import com.shiver.onlycrates.tile.TileEntityCrateConfigurable;
import com.shiver.onlycrates.tile.TileEntityCrateLarge;
import com.shiver.onlycrates.tile.TileEntityCrateMedium;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = OnlyCrates.MODID, value = Side.CLIENT)
public class ClientProxy extends CommonProxy {

    @Override
    public void preInit() {
        CustomCrateResourcePack.register();
    }

    @Override
    public void init() {
        TileEntityCrateRenderer renderer = new TileEntityCrateRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCrate.class, renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCrateMedium.class, renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCrateLarge.class, renderer);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCrateConfigurable.class, renderer);
    }

    @SubscribeEvent
    public static void onModelRegistry(ModelRegistryEvent event) {
        registerItemModel(Item.getItemFromBlock(ModBlocks.blockCrate));
        registerItemModel(Item.getItemFromBlock(ModBlocks.blockCrateMedium));
        registerItemModel(Item.getItemFromBlock(ModBlocks.blockCrateLarge));
        for (Block block : ModBlocks.getExtraCrates()) {
            registerExtraCrateModel(block);
        }

        registerItemModel(ModItems.itemChestToCrateUpgrade);
        registerItemModel(ModItems.itemSmallToMediumCrateUpgrade);
        registerItemModel(ModItems.itemMediumToLargeCrateUpgrade);
        registerItemModel(ModItems.itemShulkerUpgrade);
        registerItemModel(ModItems.itemBlastProofUpgrade);
    }

    private static void registerItemModel(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(Objects.requireNonNull(item.getRegistryName()), "inventory"));
    }

    private static void registerExtraCrateModel(Block block) {
        ResourceLocation registryName = Objects.requireNonNull(block.getRegistryName());
        ModelLoader.setCustomStateMapper(block, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                EnumFacing facing = state.getPropertyKeys().contains(BlockCrate.FACING)
                        ? state.getValue(BlockCrate.FACING)
                        : EnumFacing.NORTH;
                return new ModelResourceLocation(registryName, "facing=" + facing.getName());
            }
        });
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0, new ModelResourceLocation(registryName, "inventory"));
    }
}
