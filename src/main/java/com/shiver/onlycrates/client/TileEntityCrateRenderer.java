package com.shiver.onlycrates.client;

import com.shiver.onlycrates.OnlyCrates;
import com.shiver.onlycrates.blocks.BlockCrate;
import com.shiver.onlycrates.tile.TileEntityCrate;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

@SideOnly(Side.CLIENT)
public class TileEntityCrateRenderer extends TileEntitySpecialRenderer<TileEntityCrate> {

    private static final ResourceLocation LID_TEXTURE = new ResourceLocation(OnlyCrates.MODID, "textures/blocks/crate_top.png");
    private static final float MAX_LID_ANGLE = 78.0F;

    @Override
    public void render(TileEntityCrate te, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (te == null || te.getWorld() == null) {
            return;
        }

        IBlockState state = te.getWorld().getBlockState(te.getPos());
        if (!(state.getBlock() instanceof BlockCrate)) {
            return;
        }

        EnumFacing facing = state.getPropertyKeys().contains(BlockCrate.FACING)
                ? state.getValue(BlockCrate.FACING)
                : EnumFacing.NORTH;

        float progress = te.prevLidAngle + (te.lidAngle - te.prevLidAngle) * partialTicks;
        if (progress < 0.0F) {
            progress = 0.0F;
        } else if (progress > 1.0F) {
            progress = 1.0F;
        }
        // Smooth cubic ease-out curve matching vanilla chests
        float eased = 1.0F - progress;
        eased = 1.0F - eased * eased * eased;
        float angleDeg = eased * MAX_LID_ANGLE;

        int light = te.getWorld().getCombinedLight(te.getPos(), 0);
        int lightU = light % 65536;
        int lightV = light / 65536;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5D, y, z + 0.5D);
        GlStateManager.rotate(getFacingYaw(facing), 0.0F, 1.0F, 0.0F);

        // Pivot around the top-back edge of the lid (y = 16/16, z = -7/16 in centered coords)
        GlStateManager.translate(0.0F, 1.0F, -7.0F / 16.0F);
        GlStateManager.rotate(-angleDeg, 1.0F, 0.0F, 0.0F);

        GlStateManager.disableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.enableCull();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightU, lightV);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        if (destroyStage >= 0) {
            this.bindTexture(DESTROY_STAGES[destroyStage]);
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(
                    GlStateManager.SourceFactor.DST_COLOR,
                    GlStateManager.DestFactor.SRC_COLOR,
                    GlStateManager.SourceFactor.ONE,
                    GlStateManager.DestFactor.ZERO
            );
            GlStateManager.color(1.0F, 1.0F, 1.0F, 0.5F);
        } else {
            this.bindTexture(LID_TEXTURE);
        }

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buf = tessellator.getBuffer();
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);

        // Main outer lid slab: x=[-7/16..7/16], y=[-1/16..0], z=[0..14/16]
        // Exact match to crate.json element [1, 15, 1] -> [15, 16, 15]
        addBox(
                buf,
                -7.0F / 16.0F, -1.0F / 16.0F, 0.0F,
                7.0F / 16.0F, 0.0F, 14.0F / 16.0F,
                1.0F / 16.0F, 15.0F / 16.0F,
                1.0F / 16.0F, 15.0F / 16.0F,
                0.0F, 1.0F / 16.0F,
                1.0F
        );

        // Fitted inner underside rim visible when lid opens: x=[-6/16..6/16], y=[-1.75/16..-1/16], z=[1/16..13/16]
        if (progress > 0.001F && destroyStage < 0) {
            addBox(
                    buf,
                    -6.0F / 16.0F, -1.75F / 16.0F, 1.0F / 16.0F,
                    6.0F / 16.0F, -1.0F / 16.0F, 13.0F / 16.0F,
                    2.0F / 16.0F, 14.0F / 16.0F,
                    2.0F / 16.0F, 14.0F / 16.0F,
                    1.0F / 16.0F, 2.0F / 16.0F,
                    0.75F
            );
        }

        tessellator.draw();

        if (destroyStage >= 0) {
            GlStateManager.disableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        }

        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }

    private static float getFacingYaw(EnumFacing facing) {
        switch (facing) {
            case SOUTH:
                return 0.0F;
            case WEST:
                return -90.0F;
            case NORTH:
                return 180.0F;
            case EAST:
                return 90.0F;
            default:
                return 180.0F;
        }
    }

    private static void addBox(
            BufferBuilder buf,
            float minX, float minY, float minZ,
            float maxX, float maxY, float maxZ,
            float uMin, float uMax,
            float vMin, float vMax,
            float sideVMin, float sideVMax,
            float tint
    ) {
        // Directional shades matching vanilla Minecraft block lighting
        float sUp = 1.0F * tint;
        float sDown = 0.55F * tint;
        float sNS = 0.8F * tint;
        float sEW = 0.65F * tint;

        // Top (+Y)
        buf.pos(minX, maxY, minZ).tex(uMin, vMin).color(sUp, sUp, sUp, 1.0F).endVertex();
        buf.pos(minX, maxY, maxZ).tex(uMin, vMax).color(sUp, sUp, sUp, 1.0F).endVertex();
        buf.pos(maxX, maxY, maxZ).tex(uMax, vMax).color(sUp, sUp, sUp, 1.0F).endVertex();
        buf.pos(maxX, maxY, minZ).tex(uMax, vMin).color(sUp, sUp, sUp, 1.0F).endVertex();

        // Bottom (-Y)
        buf.pos(minX, minY, maxZ).tex(uMin, vMax).color(sDown, sDown, sDown, 1.0F).endVertex();
        buf.pos(minX, minY, minZ).tex(uMin, vMin).color(sDown, sDown, sDown, 1.0F).endVertex();
        buf.pos(maxX, minY, minZ).tex(uMax, vMin).color(sDown, sDown, sDown, 1.0F).endVertex();
        buf.pos(maxX, minY, maxZ).tex(uMax, vMax).color(sDown, sDown, sDown, 1.0F).endVertex();

        // Front (+Z)
        buf.pos(minX, maxY, maxZ).tex(uMin, sideVMin).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(minX, minY, maxZ).tex(uMin, sideVMax).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(maxX, minY, maxZ).tex(uMax, sideVMax).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(maxX, maxY, maxZ).tex(uMax, sideVMin).color(sNS, sNS, sNS, 1.0F).endVertex();

        // Back (-Z)
        buf.pos(maxX, maxY, minZ).tex(uMin, sideVMin).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(maxX, minY, minZ).tex(uMin, sideVMax).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(minX, minY, minZ).tex(uMax, sideVMax).color(sNS, sNS, sNS, 1.0F).endVertex();
        buf.pos(minX, maxY, minZ).tex(uMax, sideVMin).color(sNS, sNS, sNS, 1.0F).endVertex();

        // East (+X)
        buf.pos(maxX, maxY, maxZ).tex(uMin, sideVMin).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(maxX, minY, maxZ).tex(uMin, sideVMax).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(maxX, minY, minZ).tex(uMax, sideVMax).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(maxX, maxY, minZ).tex(uMax, sideVMin).color(sEW, sEW, sEW, 1.0F).endVertex();

        // West (-X)
        buf.pos(minX, maxY, minZ).tex(uMin, sideVMin).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(minX, minY, minZ).tex(uMin, sideVMax).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(minX, minY, maxZ).tex(uMax, sideVMax).color(sEW, sEW, sEW, 1.0F).endVertex();
        buf.pos(minX, maxY, maxZ).tex(uMax, sideVMin).color(sEW, sEW, sEW, 1.0F).endVertex();
    }
}
