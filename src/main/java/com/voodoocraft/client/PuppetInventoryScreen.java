package com.voodoocraft.client;

import com.voodoocraft.menu.PuppetInventoryMenu;
import com.voodoocraft.util.IdUtil;
import net.minecraft.client.Minecraft;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
//? if >=26.4 {
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
//?} else {
/*import net.minecraft.client.gui.screens.inventory.InventoryScreen;
*///?}
import net.minecraft.network.chat.Component;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;

/**
 * GUI D — Swamp Wood, Moss &amp; Pale-Bone Skull Reliquary screen for {@link PuppetInventoryMenu}.
 * Displays ONLY the possessed player's real inventory (4 armor slots, live 3D rotating victim
 * portrait over misty swamp water, offhand slot, working 2x2 crafting grid, 3x9 main inventory,
 * 1x9 hotbar, and live possession countdown) without exposing the caster's own inventory.
 */
public final class PuppetInventoryScreen extends AbstractContainerScreen<PuppetInventoryMenu> {

    private static final int GUI_W = 186;
    private static final int GUI_H = 192;
    private static final int TEX_PAD = 6;
    private static final int TEX_DRAW_W = GUI_W + TEX_PAD * 2; // 198
    private static final int TEX_DRAW_H = GUI_H + TEX_PAD * 2; // 204
    private static final float TEX_U1 = TEX_DRAW_W / 256.0f;
    private static final float TEX_V1 = TEX_DRAW_H / 256.0f;

    private static final int COLOR_TITLE = 0xFFE8DFD0;
    private static final int COLOR_TIMER = 0xFFA8DCD4;

    //? if >=1.21.11 {
    private static final Identifier TEXTURE = IdUtil.of("textures/gui/puppet_inventory.png");
    //?} else {
    /*private static final ResourceLocation TEXTURE = IdUtil.of("textures/gui/puppet_inventory.png");
    *///?}

    public PuppetInventoryScreen(PuppetInventoryMenu menu, Inventory ignoredCasterInv, Component title) {
        //? if >=26.1 {
        super(menu, ignoredCasterInv, title, GUI_W, GUI_H);
        //?} else {
        /*super(menu, ignoredCasterInv, title);
        this.imageWidth = GUI_W;
        this.imageHeight = GUI_H;
        *///?}
        this.titleLabelX = 13;
        this.titleLabelY = 11;
    }

    private LivingEntity resolveVictimEntity() {
        Minecraft mc = this.minecraft != null ? this.minecraft : Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            int entityId = this.menu.getVictimEntityId();
            if (entityId >= 0) {
                Entity found = mc.level.getEntity(entityId);
                if (found instanceof LivingEntity living) {
                    return living;
                }
            }
            Entity fallback = VoodooCraftClient.getPuppetTargetEntity();
            if (fallback instanceof LivingEntity living) {
                return living;
            }
            return mc.player;
        }
        return null;
    }

    private String formatTimerLabel() {
        int sec = this.menu.getRemainingSeconds();
        if (sec <= 0) {
            sec = VoodooCraftClient.getPuppetRemainingSeconds();
        }
        return Math.max(1, sec) + "s";
    }

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        super.extractBackground(g);
        int x0 = this.leftPos - TEX_PAD;
        int y0 = this.topPos - TEX_PAD;
        g.blit(TEXTURE, x0, y0, x0 + TEX_DRAW_W, y0 + TEX_DRAW_H, 0.0f, TEX_U1, 0.0f, TEX_V1);

        LivingEntity victim = resolveVictimEntity();
        if (victim != null) {
            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    g,
                    this.leftPos + 33,
                    this.topPos + 26,
                    this.leftPos + 83,
                    this.topPos + 96,
                    30.0f,
                    0.0625f,
                    victim
            );
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g) {
        g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, COLOR_TITLE, true);
        g.centeredText(this.font, formatTimerLabel(), 155, 11, COLOR_TIMER);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        int x0 = this.leftPos - TEX_PAD;
        int y0 = this.topPos - TEX_PAD;
        g.blit(TEXTURE, x0, y0, x0 + TEX_DRAW_W, y0 + TEX_DRAW_H, 0.0f, TEX_U1, 0.0f, TEX_V1);

        LivingEntity victim = resolveVictimEntity();
        if (victim != null) {
            InventoryScreen.extractEntityInInventoryFollowsMouse(
                    g,
                    this.leftPos + 33,
                    this.topPos + 26,
                    this.leftPos + 83,
                    this.topPos + 96,
                    30,
                    0.0625f,
                    (float) mouseX,
                    (float) mouseY,
                    victim
            );
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        g.text(this.font, this.title, this.titleLabelX, this.titleLabelY, COLOR_TITLE, true);
        g.centeredText(this.font, formatTimerLabel(), 155, 11, COLOR_TIMER);
    }
    *///?} else if >=1.21.11 {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x0 = this.leftPos - TEX_PAD;
        int y0 = this.topPos - TEX_PAD;
        g.blit(TEXTURE, x0, y0, x0 + TEX_DRAW_W, y0 + TEX_DRAW_H, 0.0f, TEX_U1, 0.0f, TEX_V1);

        LivingEntity victim = resolveVictimEntity();
        if (victim != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    g,
                    this.leftPos + 33,
                    this.topPos + 26,
                    this.leftPos + 83,
                    this.topPos + 96,
                    30,
                    0.0625f,
                    (float) mouseX,
                    (float) mouseY,
                    victim
            );
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, COLOR_TITLE, true);
        g.drawCenteredString(this.font, formatTimerLabel(), 155, 11, COLOR_TIMER);
    }
    *///?} else {
    /*@Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x0 = this.leftPos - TEX_PAD;
        int y0 = this.topPos - TEX_PAD;
        g.blit(TEXTURE, x0, y0, 0.0f, 0.0f, TEX_DRAW_W, TEX_DRAW_H, 256, 256);

        LivingEntity victim = resolveVictimEntity();
        if (victim != null) {
            InventoryScreen.renderEntityInInventoryFollowsMouse(
                    g,
                    this.leftPos + 33,
                    this.topPos + 26,
                    this.leftPos + 83,
                    this.topPos + 96,
                    30,
                    0.0625f,
                    (float) mouseX,
                    (float) mouseY,
                    victim
            );
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, COLOR_TITLE, true);
        g.drawCenteredString(this.font, formatTimerLabel(), 155, 11, COLOR_TIMER);
    }
    *///?}
}
