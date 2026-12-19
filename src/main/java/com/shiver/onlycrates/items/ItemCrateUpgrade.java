package com.shiver.onlycrates.items;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ItemCrateUpgrade extends Item {

    public enum UpgradeType {
        SHULKER("tooltip.onlycrates.shulker_upgrade"),
        BLAST_PROOF("tooltip.onlycrates.blast_proof_upgrade");

        private final String tooltipKey;

        UpgradeType(String tooltipKey) {
            this.tooltipKey = tooltipKey;
        }

        public String getTooltipKey() {
            return this.tooltipKey;
        }
    }

    private final UpgradeType type;

    public ItemCrateUpgrade(UpgradeType type) {
        this.type = type;
        this.setMaxStackSize(64);
    }

    public UpgradeType getType() {
        return this.type;
    }

    @Nullable
    public static UpgradeType getUpgradeType(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof ItemCrateUpgrade) {
            return ((ItemCrateUpgrade) stack.getItem()).getType();
        }
        return null;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.RARE;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World playerIn, List<String> tooltip, ITooltipFlag advanced) {
        tooltip.add(TextFormatting.GRAY + I18n.format(this.type.getTooltipKey()));
        tooltip.add(TextFormatting.DARK_GRAY + I18n.format("tooltip.onlycrates.install_in_gui"));
    }
}
