package com.shiver.onlycrates.inventory.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.shiver.onlycrates.OnlyCrates;
import com.shiver.onlycrates.inventory.ContainerCrate;
import com.shiver.onlycrates.inventory.slot.SlotCrateUpgrade;
import com.shiver.onlycrates.network.NetworkHandler;
import com.shiver.onlycrates.tile.TileEntityBase;
import com.shiver.onlycrates.tile.TileEntityCrate;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiCrate extends GuiBase {

    private static final ResourceLocation RES_LOC = new ResourceLocation(OnlyCrates.MODID, "textures/gui/gui_crate.png");
    private static final ResourceLocation INVENTORY_LOC = new ResourceLocation(OnlyCrates.MODID, "textures/gui/gui_inventory.png");
    private static final ResourceLocation UPGRADES_LOC = new ResourceLocation(OnlyCrates.MODID, "textures/gui/gui_crate_upgrades.png");

    private static final int UPGRADE_PANEL_X = -23;
    private static final int UPGRADE_PANEL_Y = 4;
    private static final int UPGRADE_PANEL_WIDTH = 26;
    private static final int UPGRADE_PANEL_HEIGHT = 84;

    private final TileEntityCrate chest;
    private final int page;

    public GuiCrate(InventoryPlayer inventory, TileEntityBase tile, int page) {
        super(new ContainerCrate(inventory, tile, page));
        this.chest = (TileEntityCrate) tile;
        this.page = page;
        this.xSize = 242;
        this.ySize = 172 + 86;
    }

    @Override
    public void initGui() {
        super.initGui();
        int pageCount = this.chest.getPageCount();
        if (this.page > 0) {
            this.buttonList.add(new GuiButton(this.page - 1, this.guiLeft + 13, this.guiTop + 172, 20, 20, "<"));
        }
        if (this.page < pageCount - 1) {
            this.buttonList.add(new GuiButton(this.page + 1, this.guiLeft + 209, this.guiTop + 172, 20, 20, ">"));
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id >= 0 && button.id < this.chest.getPageCount()) {
            NetworkHandler.sendButtonPacket(this.chest, button.id);
        }
    }

    @Override
    protected boolean hasClickedOutside(int mouseX, int mouseY, int guiLeft, int guiTop) {
        boolean insideUpgradePanel = mouseX >= guiLeft + UPGRADE_PANEL_X
                && mouseX < guiLeft + UPGRADE_PANEL_X + UPGRADE_PANEL_WIDTH
                && mouseY >= guiTop + UPGRADE_PANEL_Y
                && mouseY < guiTop + UPGRADE_PANEL_Y + UPGRADE_PANEL_HEIGHT;
        if (insideUpgradePanel) {
            return false;
        }
        return super.hasClickedOutside(mouseX, mouseY, guiLeft, guiTop);
    }

    @Override
    protected void renderHoveredToolTip(int mouseX, int mouseY) {
        super.renderHoveredToolTip(mouseX, mouseY);
        if (this.mc.player.inventory.getItemStack().isEmpty()) {
            Slot hovered = this.getSlotUnderMouse();
            if (hovered instanceof SlotCrateUpgrade && !hovered.getHasStack()) {
                List<String> lines = new ArrayList<>();
                lines.add(I18n.format("gui.onlycrates.upgrade_slot"));
                lines.add(TextFormatting.GRAY + I18n.format("gui.onlycrates.upgrade_slot.desc"));
                this.drawHoveringText(lines, mouseX, mouseY);
            }
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int x, int y) {
        String text = Objects.requireNonNull(this.chest.getDisplayName()).getFormattedText();
        this.fontRenderer.drawString(text, this.xSize / 2 - this.fontRenderer.getStringWidth(text) / 2, -10, 16777215);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float f, int x, int y) {
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        this.mc.getTextureManager().bindTexture(RES_LOC);
        this.drawTexturedModalRect(this.guiLeft, this.guiTop, 0, 0, 242, 190);
        this.mc.getTextureManager().bindTexture(INVENTORY_LOC);
        this.drawTexturedModalRect(this.guiLeft + 33, this.guiTop + 172, 0, 0, 176, 86);
        this.mc.getTextureManager().bindTexture(UPGRADES_LOC);
        this.drawTexturedModalRect(this.guiLeft + UPGRADE_PANEL_X, this.guiTop + UPGRADE_PANEL_Y, 0, 0, UPGRADE_PANEL_WIDTH, UPGRADE_PANEL_HEIGHT);
    }
}
