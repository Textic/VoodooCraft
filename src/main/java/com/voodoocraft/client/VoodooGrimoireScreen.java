package com.voodoocraft.client;

import com.voodoocraft.registry.ModItems;
import com.voodoocraft.ritual.RitualCircleDetector;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.11 {
import net.minecraft.client.input.MouseButtonEvent;
//?}
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Interactive 7-chapter double-page dark occult Voodoo Grimoire screen.
 * Includes a live rotatable 3D multiblock viewport with auto-spin, mouse-drag orbit,
 * Y-layer slicing, hover coordinate inspection, and real Minecraft item icons.
 */
public class VoodooGrimoireScreen extends Screen {

    private static final int BOOK_WIDTH = 340;
    private static final int BOOK_HEIGHT = 216;
    private static final int PAGE_OFFSET_Y = 22;
    private static final int PAGE_HEIGHT = 168;
    private static final int LEFT_PAGE_OFFSET_X = 6;
    private static final int PAGE_WIDTH = 161;
    private static final int SPINE_OFFSET_X = 167;
    private static final int SPINE_WIDTH = 6;
    private static final int RIGHT_PAGE_OFFSET_X = 173;

    private static final int VIEWPORT_REL_X = 3;
    private static final int VIEWPORT_REL_Y = 17;
    private static final int VIEWPORT_WIDTH = 155;
    private static final int VIEWPORT_HEIGHT = 117;
    private static final int VIEWPORT_FOOTER_H = 13;

    private static final int SPIN_BTN_W = 42;
    private static final int SPIN_BTN_H = 11;

    private static final int COLOR_BACKDROP = 0xA80B0712;
    private static final int COLOR_LEATHER = 0xFF2B1B2E;
    private static final int COLOR_LEATHER_DARK = 0xFF170D1A;
    private static final int COLOR_GOLD = 0xFFC89B3C;
    private static final int COLOR_GOLD_BRIGHT = 0xFFE8C15A;
    private static final int COLOR_PAGE_LEFT = 0xFF1C1522;
    private static final int COLOR_PAGE_RIGHT = 0xFF241C2B;
    private static final int COLOR_SPINE_OUTER = 0xFF120B17;
    private static final int COLOR_SPINE_CORE = 0xFF0A060E;
    private static final int COLOR_VIEWPORT_BG = 0xFF100B16;
    private static final int COLOR_VIEWPORT_BORDER = 0xFF4B2E63;
    private static final int COLOR_PILL_BG = 0xFF24162A;
    private static final int COLOR_PILL_HOVER = 0xFF392347;
    private static final int COLOR_PILL_ACTIVE = 0xFF562E75;
    private static final int COLOR_TEXT_PRIMARY = 0xFFEEDCC5;
    private static final int COLOR_TEXT_SUBTLE = 0xFFB5A3C4;
    private static final int COLOR_TEXT_MUTED = 0xFF837294;
    private static final int COLOR_TEXT_ACCENT = 0xFFC69AF7;
    private static final int COLOR_HOVER_FILL = 0x3CE8C15A;
    private static final int COLOR_SHADOW = 0x5A000000;
    private static final int COLOR_GRID_DOT = 0x558A5CB8;
    private static final int COLOR_DIVIDER = 0xFF3D294C;

    private static final int LAYER_ALL = Integer.MIN_VALUE;
    private static final int[] LAYER_VALUES = {LAYER_ALL, -1, 0, 1, 2, 3};
    private static final String[] LAYER_LABELS = {"All", "Y=-1", "Y=0", "Y=+1", "Y=+2", "Y=+3"};

    private static final String[] CHAPTER_TABS = {
            "1.Altar",
            "2.Curses",
            "3.Tier I",
            "4.Tier II",
            "5.Tier III",
            "6.Rituals",
            "7.Link/Trance"
    };

    private static final float AUTO_SPIN_DEG_PER_SEC = 27.0f;

    private int chapter = 0;
    private int layerSlice = LAYER_ALL;
    private boolean autoSpin = true;
    private float yawDeg = 38.0f;
    private float pitchDeg = 28.0f;
    private boolean dragging = false;
    private long lastFrameNanos = 0L;

    private int bookX;
    private int bookY;

    private Button prevButton;
    private Button nextButton;

    private final List<PillRect> chapterPills = new ArrayList<>();
    private final List<PillRect> layerPills = new ArrayList<>();
    private PillRect spinPill;

    private record PillRect(int index, int x, int y, int w, int h, String label) {
        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }

    private static final class ProjectedBlock {
        final RitualCircleDetector.BlueprintBlock block;
        final ItemStack stack;
        final float screenX;
        final float screenY;
        final float depth;
        final float scale;

        ProjectedBlock(
                RitualCircleDetector.BlueprintBlock block,
                ItemStack stack,
                float screenX,
                float screenY,
                float depth,
                float scale
        ) {
            this.block = block;
            this.stack = stack;
            this.screenX = screenX;
            this.screenY = screenY;
            this.depth = depth;
            this.scale = scale;
        }
    }

    private interface Canvas {
        void fill(int x1, int y1, int x2, int y2, int color);

        void text(String text, int x, int y, int color, boolean shadow);

        void centeredText(String text, int cx, int y, int color);

        void scaledItem(ItemStack stack, float cx, float cy, float scale);

        void enableScissor(int x1, int y1, int x2, int y2);

        void disableScissor();

        default void outline(int x, int y, int w, int h, int color) {
            fill(x, y, x + w, y + 1, color);
            fill(x, y + h - 1, x + w, y + h, color);
            fill(x, y, x + 1, y + h, color);
            fill(x + w - 1, y, x + w, y + h, color);
        }
    }

    public VoodooGrimoireScreen() {
        super(Component.translatable("screen.voodoocraft.grimoire.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        this.bookX = (this.width - BOOK_WIDTH) / 2;
        this.bookY = (this.height - BOOK_HEIGHT) / 2;

        int footerY = this.bookY + BOOK_HEIGHT - 22;
        this.prevButton = this.addRenderableWidget(
                Button.builder(Component.literal("< Prev"), btn -> setChapter(this.chapter - 1))
                        .bounds(this.bookX + 8, footerY, 54, 16)
                        .build()
        );
        this.nextButton = this.addRenderableWidget(
                Button.builder(Component.literal("Next >"), btn -> setChapter(this.chapter + 1))
                        .bounds(this.bookX + BOOK_WIDTH - 62, footerY, 54, 16)
                        .build()
        );

        rebuildLayoutRects();
        updateNavButtons();
        this.lastFrameNanos = System.nanoTime();
    }

    private void rebuildLayoutRects() {
        this.chapterPills.clear();
        int totalInnerW = BOOK_WIDTH - 12;
        int gap = 2;
        int[] widths = new int[CHAPTER_TABS.length];
        int sumW = 0;
        for (int i = 0; i < CHAPTER_TABS.length; i++) {
            widths[i] = this.font.width(CHAPTER_TABS[i]) + 4;
            sumW += widths[i];
        }
        int gapsTotal = gap * (CHAPTER_TABS.length - 1);
        int extra = totalInnerW - (sumW + gapsTotal);
        if (extra > 0) {
            int perPill = extra / CHAPTER_TABS.length;
            int rem = extra % CHAPTER_TABS.length;
            for (int i = 0; i < widths.length; i++) {
                widths[i] += perPill + (i < rem ? 1 : 0);
            }
        }
        int curX = this.bookX + 6;
        int tabY = this.bookY + 5;
        for (int i = 0; i < CHAPTER_TABS.length; i++) {
            this.chapterPills.add(new PillRect(i, curX, tabY, widths[i], 13, CHAPTER_TABS[i]));
            curX += widths[i] + gap;
        }

        int vpX = getViewportX();
        int vpY = getViewportY();
        this.spinPill = new PillRect(
                0,
                vpX + VIEWPORT_WIDTH - SPIN_BTN_W - 3,
                vpY + 3,
                SPIN_BTN_W,
                SPIN_BTN_H,
                "Spin"
        );

        this.layerPills.clear();
        int slicerY = this.bookY + PAGE_OFFSET_Y + 137;
        int[] sliceWidths = new int[LAYER_LABELS.length];
        int sliceSum = 0;
        for (int i = 0; i < LAYER_LABELS.length; i++) {
            sliceWidths[i] = this.font.width(LAYER_LABELS[i]) + 3;
            sliceSum += sliceWidths[i];
        }
        int sliceGap = 1;
        int sliceExtra = VIEWPORT_WIDTH - (sliceSum + sliceGap * (LAYER_LABELS.length - 1));
        if (sliceExtra > 0) {
            int per = sliceExtra / LAYER_LABELS.length;
            int rem = sliceExtra % LAYER_LABELS.length;
            for (int i = 0; i < sliceWidths.length; i++) {
                sliceWidths[i] += per + (i < rem ? 1 : 0);
            }
        }
        int sx = vpX;
        for (int i = 0; i < LAYER_LABELS.length; i++) {
            this.layerPills.add(new PillRect(i, sx, slicerY, sliceWidths[i], 12, LAYER_LABELS[i]));
            sx += sliceWidths[i] + sliceGap;
        }
    }

    private void setChapter(int nextChapter) {
        int clamped = Math.clamp(nextChapter, 0, CHAPTER_TABS.length - 1);
        if (clamped != this.chapter) {
            this.chapter = clamped;
            this.layerSlice = LAYER_ALL;
            this.dragging = false;
            updateNavButtons();
        }
    }

    private void updateNavButtons() {
        if (this.prevButton != null) {
            this.prevButton.active = this.chapter > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = this.chapter < CHAPTER_TABS.length - 1;
        }
    }

    private boolean is3dChapter() {
        return this.chapter == 0 || this.chapter == 2 || this.chapter == 3 || this.chapter == 4;
    }

    private int getViewportX() {
        return this.bookX + LEFT_PAGE_OFFSET_X + VIEWPORT_REL_X;
    }

    private int getViewportY() {
        return this.bookY + PAGE_OFFSET_Y + VIEWPORT_REL_Y;
    }

    private void playClickSound() {
        if (this.minecraft != null) {
            //? if >=26.4 {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f, 0.25f));
            //?} else {
            /*this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
            *///?}
        }
    }

    private boolean handleMouseDown(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        for (PillRect pill : this.chapterPills) {
            if (pill.contains(mouseX, mouseY)) {
                playClickSound();
                setChapter(pill.index());
                return true;
            }
        }
        if (is3dChapter()) {
            if (this.spinPill != null && this.spinPill.contains(mouseX, mouseY)) {
                playClickSound();
                this.autoSpin = !this.autoSpin;
                return true;
            }
            for (PillRect pill : this.layerPills) {
                if (pill.contains(mouseX, mouseY)) {
                    playClickSound();
                    this.layerSlice = LAYER_VALUES[pill.index()];
                    return true;
                }
            }
            int vpX = getViewportX();
            int vpY = getViewportY();
            if (mouseX >= vpX && mouseX < vpX + VIEWPORT_WIDTH
                    && mouseY >= vpY && mouseY < vpY + VIEWPORT_HEIGHT) {
                this.dragging = true;
                return true;
            }
        }
        return false;
    }

    private boolean handleMouseDrag(double dx, double dy, int button) {
        if (button == 0 && this.dragging && is3dChapter()) {
            this.yawDeg = (this.yawDeg + (float) dx * 0.95f) % 360.0f;
            if (this.yawDeg < 0.0f) {
                this.yawDeg += 360.0f;
            }
            this.pitchDeg = Math.clamp(this.pitchDeg + (float) dy * 0.70f, -15.0f, 65.0f);
            return true;
        }
        return false;
    }

    private boolean handleMouseUp(int button) {
        if (button == 0 && this.dragging) {
            this.dragging = false;
            return true;
        }
        return false;
    }

    private void renderGrimoire(Canvas c, int mouseX, int mouseY) {
        long now = System.nanoTime();
        if (this.lastFrameNanos > 0L && this.autoSpin && !this.dragging && is3dChapter()) {
            float deltaSec = Math.min(0.05f, (now - this.lastFrameNanos) / 1_000_000_000.0f);
            this.yawDeg = (this.yawDeg + AUTO_SPIN_DEG_PER_SEC * deltaSec) % 360.0f;
        }
        this.lastFrameNanos = now;

        drawBookFrame(c, mouseX, mouseY);

        int leftX = this.bookX + LEFT_PAGE_OFFSET_X;
        int rightX = this.bookX + RIGHT_PAGE_OFFSET_X;
        int pageY = this.bookY + PAGE_OFFSET_Y;

        switch (this.chapter) {
            case 0 -> renderChapterAltar(c, leftX, rightX, pageY, mouseX, mouseY);
            case 1 -> renderChapterCurses(c, leftX, rightX, pageY);
            case 2 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 1);
            case 3 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 2);
            case 4 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 3);
            case 5 -> renderChapterRituals(c, leftX, rightX, pageY);
            case 6 -> renderChapterLinkAndTrance(c, leftX, rightX, pageY);
            default -> {
            }
        }
    }

    private void drawBookFrame(Canvas c, int mouseX, int mouseY) {
        // Outer plum leather cover and gilded antique gold border
        c.fill(this.bookX, this.bookY, this.bookX + BOOK_WIDTH, this.bookY + BOOK_HEIGHT, COLOR_LEATHER);
        c.outline(this.bookX, this.bookY, BOOK_WIDTH, BOOK_HEIGHT, COLOR_GOLD);
        c.outline(this.bookX + 2, this.bookY + 2, BOOK_WIDTH - 4, BOOK_HEIGHT - 4, COLOR_LEATHER_DARK);

        // Decorative antique-gold corner studs
        c.fill(this.bookX + 1, this.bookY + 1, this.bookX + 4, this.bookY + 4, COLOR_GOLD_BRIGHT);
        c.fill(this.bookX + BOOK_WIDTH - 4, this.bookY + 1, this.bookX + BOOK_WIDTH - 1, this.bookY + 4, COLOR_GOLD_BRIGHT);
        c.fill(this.bookX + 1, this.bookY + BOOK_HEIGHT - 4, this.bookX + 4, this.bookY + BOOK_HEIGHT - 1, COLOR_GOLD_BRIGHT);
        c.fill(this.bookX + BOOK_WIDTH - 4, this.bookY + BOOK_HEIGHT - 4, this.bookX + BOOK_WIDTH - 1, this.bookY + BOOK_HEIGHT - 1, COLOR_GOLD_BRIGHT);

        // Left & right pages + center spine crease
        int pageY = this.bookY + PAGE_OFFSET_Y;
        c.fill(this.bookX + LEFT_PAGE_OFFSET_X, pageY, this.bookX + LEFT_PAGE_OFFSET_X + PAGE_WIDTH, pageY + PAGE_HEIGHT, COLOR_PAGE_LEFT);
        c.fill(this.bookX + RIGHT_PAGE_OFFSET_X, pageY, this.bookX + RIGHT_PAGE_OFFSET_X + PAGE_WIDTH, pageY + PAGE_HEIGHT, COLOR_PAGE_RIGHT);

        int spineX = this.bookX + SPINE_OFFSET_X;
        c.fill(spineX, pageY, spineX + SPINE_WIDTH, pageY + PAGE_HEIGHT, COLOR_SPINE_OUTER);
        c.fill(spineX + 2, pageY, spineX + SPINE_WIDTH - 2, pageY + PAGE_HEIGHT, COLOR_SPINE_CORE);
        c.fill(spineX + 2, pageY + 2, spineX + 4, pageY + 10, COLOR_GOLD);
        c.fill(spineX + 2, pageY + PAGE_HEIGHT - 10, spineX + 4, pageY + PAGE_HEIGHT - 2, COLOR_GOLD);

        c.outline(this.bookX + LEFT_PAGE_OFFSET_X, pageY, BOOK_WIDTH - 12, PAGE_HEIGHT, COLOR_DIVIDER);

        // Top clickable chapter pills
        for (PillRect pill : this.chapterPills) {
            boolean active = pill.index() == this.chapter;
            boolean hovered = pill.contains(mouseX, mouseY);
            int bg = active ? COLOR_PILL_ACTIVE : (hovered ? COLOR_PILL_HOVER : COLOR_PILL_BG);
            int border = active ? COLOR_GOLD_BRIGHT : (hovered ? COLOR_GOLD : COLOR_DIVIDER);
            int textColor = active ? COLOR_GOLD_BRIGHT : (hovered ? COLOR_TEXT_PRIMARY : COLOR_TEXT_SUBTLE);
            c.fill(pill.x(), pill.y(), pill.x() + pill.w(), pill.y() + pill.h(), bg);
            c.outline(pill.x(), pill.y(), pill.w(), pill.h(), border);
            c.centeredText(pill.label(), pill.x() + pill.w() / 2, pill.y() + 3, textColor);
        }

        // Bottom footer title and page indicator
        String pageCounter = "Voodoo Grimoire  -  Chapter " + (this.chapter + 1) + " / " + CHAPTER_TABS.length;
        c.centeredText(pageCounter, this.bookX + BOOK_WIDTH / 2, this.bookY + BOOK_HEIGHT - 17, COLOR_GOLD);
    }

    private void renderChapterAltar(Canvas c, int leftX, int rightX, int pageY, int mouseX, int mouseY) {
        c.centeredText("Altar & Candles (3D)", leftX + PAGE_WIDTH / 2, pageY + 5, COLOR_GOLD_BRIGHT);
        render3dViewport(c, buildAltarShowcaseBlueprint(), 2, 0.0f, 22.0f, 1.02f, mouseX, mouseY);

        int x = rightX + 6;
        int w = PAGE_WIDTH - 12;
        int y = pageY + 5;
        c.text("I. Altar & Awakening", x, y, COLOR_GOLD_BRIGHT, true);
        y += 12;
        c.fill(x, y - 2, x + w, y - 1, COLOR_DIVIDER);

        y = drawIconBullet(c, ModItems.rawStrawEffigy(), "Place & Awaken",
                "Put Raw Effigy on Altar, right-click empty hand (XP + HP).", x, y, w);
        y = drawIconBullet(c, Items.CANDLE, "Candle Speedup",
                "Lit Candles within 3 blocks speed up rituals to 30 ticks.", x, y, w);
        y = drawIconBullet(c, ModItems.taglockNeedle(), "Taglock Essence",
                "Use on mob, Sneak on Bed, or Sneak+air for self-essence!", x, y, w);
        drawIconBullet(c, Items.NETHER_STAR, "Bind / Eternal",
                "Needle/Head binds; Milk cleanses; Nether Star = Eternal!", x, y, w);

        c.fill(x, pageY + PAGE_HEIGHT - 22, x + w, pageY + PAGE_HEIGHT - 21, COLOR_DIVIDER);
        drawWrappedText(c, "Tip: Right-click Altar with Grimoire for 3D hologram!", x, pageY + PAGE_HEIGHT - 19, w, COLOR_GOLD);
    }

    private void renderChapterCurses(Canvas c, int leftX, int rightX, int pageY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        int ly = pageY + 5;
        c.text("II. Doll Tiers & Curses", lx, ly, COLOR_GOLD_BRIGHT, true);
        ly += 12;
        c.fill(lx, ly - 2, lx + w, ly - 1, COLOR_DIVIDER);

        ly = drawIconBullet(c, ModItems.strawVoodooDoll(), "Tier I - Straw Doll",
                "32 uses, 96b. Pin, Fire, Drown & Push curses.", lx, ly, w);
        ly = drawIconBullet(c, ModItems.soulVoodooDoll(), "Tier II - Soul Doll",
                "64 uses, 256b. +Launch, Fall, Portals & Wither.", lx, ly, w);
        ly = drawIconBullet(c, ModItems.abyssalVoodooDoll(), "Tier III - Abyssal",
                "128 uses, Cross-Dim, Bosses! +Lightning & Void.", lx, ly, w);
        drawIconBullet(c, ModItems.voodooPin(), "Triggering Curses",
                "Hold Pin + Doll & click, or drop in Fire/Water/Void.", lx, ly, w);

        int rx = rightX + 6;
        int ry = pageY + 5;
        c.text("Wards & Counterplay", rx, ry, COLOR_GOLD_BRIGHT, true);
        ry += 12;
        c.fill(rx, ry - 2, rx + w, ry - 1, COLOR_DIVIDER);

        ry = drawIconBullet(c, ModItems.voodooWard(), "Voodoo Ward (12)",
                "Sneak+Right-Click to self-bind, or bind on Altar for an ally. Blocks curses & rituals!", rx, ry, w);
        ry = drawIconBullet(c, ModItems.wardTable(), "Voodoo Ward Table",
                "Holds up to 6 bound Wards for remote hands-free protection across dimensions.", rx, ry, w);
        ry = drawIconBullet(c, Items.MILK_BUCKET, "Cleanse & Sever",
                "Milk or Water on Altar unbinds Dolls/Wards. Milk on empty Altar severs Soul Links.", rx, ry, w);

        c.fill(rx, pageY + PAGE_HEIGHT - 22, rx + w, pageY + PAGE_HEIGHT - 21, COLOR_DIVIDER);
        drawWrappedText(c, "Ward drain: Swap 3, Summon 4, Soul Link / Possession 12.", rx, pageY + PAGE_HEIGHT - 19, w, COLOR_TEXT_ACCENT);
    }

    private void renderChapterCircleTier(
            Canvas c,
            int leftX,
            int rightX,
            int pageY,
            int mouseX,
            int mouseY,
            int tier
    ) {
        String titleLeft;
        String titleRight;
        int gridRadius;
        float yCenter;
        float unitPx;
        float itemScale;
        if (tier == 1) {
            titleLeft = "Tier I - Lesser (5x5)";
            titleRight = "III. Lesser Circle (5x5)";
            gridRadius = 2;
            yCenter = -0.35f;
            unitPx = 19.5f;
            itemScale = 0.90f;
        } else if (tier == 2) {
            titleLeft = "Tier II - Greater (7x7)";
            titleRight = "IV. Greater Circle (7x7)";
            gridRadius = 3;
            yCenter = 0.25f;
            unitPx = 14.5f;
            itemScale = 0.76f;
        } else {
            titleLeft = "Tier III - Abyssal (9x9)";
            titleRight = "V. Abyssal Circle (9x9)";
            gridRadius = 4;
            yCenter = 0.85f;
            unitPx = 11.2f;
            itemScale = 0.64f;
        }

        c.centeredText(titleLeft, leftX + PAGE_WIDTH / 2, pageY + 5, COLOR_GOLD_BRIGHT);
        List<RitualCircleDetector.BlueprintBlock> blueprint = RitualCircleDetector.getBlueprint(tier);
        render3dViewport(c, blueprint, gridRadius, yCenter, unitPx, itemScale, mouseX, mouseY);

        int rx = rightX + 6;
        int w = PAGE_WIDTH - 12;
        int ry = pageY + 5;
        c.text(titleRight, rx, ry, COLOR_GOLD_BRIGHT, true);
        ry += 11;
        c.fill(rx, ry - 1, rx + w, ry, COLOR_DIVIDER);
        ry += 3;

        // Materials checklist using real Minecraft item icons derived from RitualCircleDetector
        Map<String, MaterialCount> counts = aggregateBlueprintMaterials(blueprint, tier);
        String header = tier == 1
                ? "Materials (17 + Altar):"
                : (tier == 2 ? "Adds to Tier I (+20 = 37):" : "Adds to Tier I-II (+28 = 65):");
        c.text(header, rx, ry, COLOR_TEXT_ACCENT, false);
        ry += 10;

        for (MaterialCount mat : counts.values()) {
            c.scaledItem(new ItemStack(mat.item), rx + 6.0f, ry + 5.0f, 0.68f);
            c.text(mat.count + "x " + mat.name, rx + 15, ry + 1, COLOR_TEXT_PRIMARY, false);
            ry += 12;
        }

        ry += 2;
        c.fill(rx, ry, rx + w, ry + 1, COLOR_DIVIDER);
        ry += 4;
        c.text("Unlocks:", rx, ry, COLOR_GOLD, false);
        ry += 10;

        String unlocks;
        if (tier == 1) {
            unlocks = "Soul Link (2 normal), Soul Swap (same dim), Hex Transfer, Sever other link.";
        } else if (tier == 2) {
            unlocks = "Soul Link (3-4 normal), Puppet Possession (same dim), Summon (same dim).";
        } else {
            unlocks = "Boss Soul Links (uncapped HP!), Cross-Dim Swap, Summon & Possession!";
        }
        drawWrappedText(c, unlocks, rx, ry, w, COLOR_TEXT_SUBTLE);

        c.fill(rx, pageY + PAGE_HEIGHT - 22, rx + w, pageY + PAGE_HEIGHT - 21, COLOR_DIVIDER);
        drawWrappedText(c, "Right-click Altar with Grimoire for 3D world hologram!", rx, pageY + PAGE_HEIGHT - 19, w, COLOR_GOLD);
    }

    private void renderChapterRituals(Canvas c, int leftX, int rightX, int pageY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        int ly = pageY + 5;
        c.text("VI. Souls & Catalysts", lx, ly, COLOR_GOLD_BRIGHT, true);
        ly += 12;
        c.fill(lx, ly - 2, lx + w, ly - 1, COLOR_DIVIDER);

        ly = drawIconBullet(c, ModItems.taglockNeedle(), "Offer 1-4 Souls",
                "Use filled Needles (returned empty!) or Player Heads on an empty Altar. Sneak+Empty clears.", lx, ly, w);
        ly = drawIconBullet(c, Items.SOUL_LANTERN, "Timed Soul Link (2-4)",
                "T1 (2), T2 (3-4), T3 (Boss). Lasts 5 min (3 min for Bosses).", lx, ly, w);
        drawIconBullet(c, Items.NETHER_STAR, "Permanent Link (2-4)",
                "Same circle tiers; lasts forever until shared death, Totem, or Milk sever!", lx, ly, w);

        int rx = rightX + 6;
        int ry = pageY + 5;
        c.text("Occult Catalysts", rx, ry, COLOR_GOLD_BRIGHT, true);
        ry += 12;
        c.fill(rx, ry - 2, rx + w, ry - 1, COLOR_DIVIDER);

        ry = drawIconBullet(c, Items.ENDER_EYE, "Possession (1 soul)",
                "T2 / T3 x-dim. Pilot victim 20s.", rx, ry, w);
        ry = drawIconBullet(c, Items.CHORUS_FRUIT, "Soul Swap (1 or 2)",
                "T1 / T3 x-dim. 1=self, 2=A<->B.", rx, ry, w);
        ry = drawIconBullet(c, Items.ENDER_PEARL, "Summon (1 soul)",
                "T2 / T3 x-dim. 5s pull + bolt.", rx, ry, w);
        ry = drawIconBullet(c, Items.FERMENTED_SPIDER_EYE, "Hex Transfer (1)",
                "T1. Bad effects + 6 HP drain.", rx, ry, w);
        drawIconBullet(c, Items.MILK_BUCKET, "Sever Link (0 or 1)",
                "0=self, 1=target (T1). Unlinks.", rx, ry, w);
    }

    private void renderChapterLinkAndTrance(Canvas c, int leftX, int rightX, int pageY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        int ly = pageY + 5;
        c.text("VII. Soul Link Rules", lx, ly, COLOR_GOLD_BRIGHT, true);
        ly += 12;
        c.fill(lx, ly - 2, lx + w, ly - 1, COLOR_DIVIDER);

        ly = drawIconBullet(c, Items.SOUL_LANTERN, "Shared Max HP Pool",
                "Linked souls adopt the highest base Max HP in the group (uncapped: 500 HP Warden!).", lx, ly, w);
        ly = drawIconBullet(c, Items.TOTEM_OF_UNDYING, "Shared Fate & Totem",
                "Damage, healing & death mirror across all souls. A Totem defies death & snaps the link!", lx, ly, w);
        drawIconBullet(c, ModItems.voodooWard(), "Anti-Exploit & Ward",
                "Bonus HP pauses if host mob unloads. Full Voodoo Ward blocks linking.", lx, ly, w);

        int rx = rightX + 6;
        int ry = pageY + 5;
        c.text("Puppet Possession", rx, ry, COLOR_GOLD_BRIGHT, true);
        ry += 12;
        c.fill(rx, ry - 2, rx + w, ry - 1, COLOR_DIVIDER);

        ry = drawIconBullet(c, Items.ENDER_EYE, "20s Live Control",
                "Your camera attaches to the victim. Steer WASD, Jump, Sneak & Look in real time!", rx, ry, w);
        ry = drawIconBullet(c, ModItems.voodooAltar(), "Vulnerable Body",
                "Your real body stays at the Altar. Any damage breaks the trance with Nausea!", rx, ry, w);
        drawIconBullet(c, Items.ENDER_PEARL, "Release & Cooldown",
                "Press Drop (Q) to exit early. 2 min cooldown per target; Bosses off by default.", rx, ry, w);
    }

    private void render3dViewport(
            Canvas c,
            List<RitualCircleDetector.BlueprintBlock> blueprint,
            int gridRadius,
            float yCenter,
            float unitPx,
            float baseItemScale,
            int mouseX,
            int mouseY
    ) {
        int vpX = getViewportX();
        int vpY = getViewportY();
        int sceneBottom = vpY + VIEWPORT_HEIGHT - VIEWPORT_FOOTER_H;

        c.fill(vpX, vpY, vpX + VIEWPORT_WIDTH, vpY + VIEWPORT_HEIGHT, COLOR_VIEWPORT_BG);
        c.outline(vpX, vpY, VIEWPORT_WIDTH, VIEWPORT_HEIGHT, COLOR_VIEWPORT_BORDER);

        // Corner accent ticks
        c.fill(vpX + 1, vpY + 1, vpX + 4, vpY + 2, COLOR_GOLD);
        c.fill(vpX + 1, vpY + 1, vpX + 2, vpY + 4, COLOR_GOLD);
        c.fill(vpX + VIEWPORT_WIDTH - 4, vpY + 1, vpX + VIEWPORT_WIDTH - 1, vpY + 2, COLOR_GOLD);

        float centerX = vpX + VIEWPORT_WIDTH * 0.5f;
        float centerY = vpY + (VIEWPORT_HEIGHT - VIEWPORT_FOOTER_H) * 0.5f + 4.0f;

        double radYaw = Math.toRadians(this.yawDeg);
        double radPitch = Math.toRadians(this.pitchDeg);
        float cosY = (float) Math.cos(radYaw);
        float sinY = (float) Math.sin(radYaw);
        float cosP = (float) Math.cos(radPitch);
        float sinP = (float) Math.sin(radPitch);

        c.enableScissor(vpX + 1, vpY + 1, vpX + VIEWPORT_WIDTH - 1, sceneBottom);

        // Subtle projected 3D floor grid at y = -1 so depth and tilt are immediately legible
        float gridY = -1.35f - yCenter;
        for (int gx = -gridRadius; gx <= gridRadius; gx++) {
            for (int gz = -gridRadius; gz <= gridRadius; gz++) {
                float rx = gx * cosY - gz * sinY;
                float rz = gx * sinY + gz * cosY;
                float cz = rz * cosP + gridY * sinP;
                float persp = Math.clamp(1.0f / (1.0f - cz * 0.024f), 0.78f, 1.25f);
                int sx = Math.round(centerX + rx * unitPx * persp);
                int sy = Math.round(centerY - (gridY * cosP - rz * sinP) * unitPx * persp);
                int dotColor = (gx == 0 && gz == 0) ? COLOR_GOLD : COLOR_GRID_DOT;
                c.fill(sx, sy, sx + 1, sy + 1, dotColor);
            }
        }

        // Filter by active Y-layer slice and project into 3D camera space
        List<ProjectedBlock> projected = new ArrayList<>(blueprint.size());
        for (RitualCircleDetector.BlueprintBlock block : blueprint) {
            if (this.layerSlice != LAYER_ALL && block.dy() != this.layerSlice) {
                continue;
            }
            Item item = block.displayItem();
            if (item == null) {
                continue;
            }
            float bx = block.dx();
            float by = block.dy() - yCenter;
            float bz = block.dz();

            float rx = bx * cosY - bz * sinY;
            float rz = bx * sinY + bz * cosY;
            float cz = rz * cosP + by * sinP;
            float persp = Math.clamp(1.0f / (1.0f - cz * 0.024f), 0.78f, 1.25f);
            float sx = centerX + rx * unitPx * persp;
            float sy = centerY - (by * cosP - rz * sinP) * unitPx * persp;
            float itemScale = baseItemScale * persp;

            projected.add(new ProjectedBlock(block, new ItemStack(item), sx, sy, cz, itemScale));
        }

        // Painter's algorithm: sort back-to-front by camera depth
        projected.sort(Comparator.comparingDouble(p -> p.depth));

        // Front-to-back hit-test so the topmost visible block under cursor is highlighted
        ProjectedBlock hovered = null;
        boolean insideScene = mouseX >= vpX + 1 && mouseX < vpX + VIEWPORT_WIDTH - 1
                && mouseY >= vpY + 1 && mouseY < sceneBottom
                && (this.spinPill == null || !this.spinPill.contains(mouseX, mouseY));
        if (insideScene) {
            for (int i = projected.size() - 1; i >= 0; i--) {
                ProjectedBlock candidate = projected.get(i);
                float hitRadius = Math.max(5.5f, 7.5f * candidate.scale);
                if (Math.abs(mouseX - candidate.screenX) <= hitRadius
                        && Math.abs(mouseY - candidate.screenY) <= hitRadius) {
                    hovered = candidate;
                    break;
                }
            }
        }

        // Draw drop shadow, optional hover gold highlight, and real Minecraft 3D block item
        for (ProjectedBlock entry : projected) {
            int ix = Math.round(entry.screenX);
            int iy = Math.round(entry.screenY);
            int shadowHalf = Math.max(2, Math.round(4.5f * entry.scale));
            int shadowOffset = Math.max(3, Math.round(6.0f * entry.scale));
            c.fill(ix - shadowHalf, iy + shadowOffset, ix + shadowHalf, iy + shadowOffset + 2, COLOR_SHADOW);

            if (entry == hovered) {
                int boxHalf = Math.max(6, Math.round(8.5f * entry.scale));
                c.fill(ix - boxHalf, iy - boxHalf, ix + boxHalf, iy + boxHalf, COLOR_HOVER_FILL);
                c.outline(ix - boxHalf, iy - boxHalf, boxHalf * 2, boxHalf * 2, COLOR_GOLD_BRIGHT);
            }

            c.scaledItem(entry.stack, entry.screenX, entry.screenY, entry.scale);
        }

        c.disableScissor();

        // Top-left drag hint & top-right Spin toggle pill
        c.text(this.dragging ? "Orbiting..." : "Drag 3D", vpX + 4, vpY + 4, COLOR_TEXT_MUTED, false);
        if (this.spinPill != null) {
            boolean spinHover = this.spinPill.contains(mouseX, mouseY);
            int bg = this.autoSpin ? COLOR_PILL_ACTIVE : (spinHover ? COLOR_PILL_HOVER : COLOR_PILL_BG);
            int border = this.autoSpin ? COLOR_GOLD_BRIGHT : (spinHover ? COLOR_GOLD : COLOR_VIEWPORT_BORDER);
            c.fill(this.spinPill.x(), this.spinPill.y(), this.spinPill.x() + this.spinPill.w(), this.spinPill.y() + this.spinPill.h(), bg);
            c.outline(this.spinPill.x(), this.spinPill.y(), this.spinPill.w(), this.spinPill.h(), border);
            String spinText = this.autoSpin ? "Spin:ON" : "Spin:OFF";
            c.centeredText(spinText, this.spinPill.x() + this.spinPill.w() / 2, this.spinPill.y() + 2,
                    this.autoSpin ? COLOR_GOLD_BRIGHT : COLOR_TEXT_SUBTLE);
        }

        // Viewport footer: hovered block name + (X, Y, Z) coordinates or idle hint
        c.fill(vpX + 1, sceneBottom, vpX + VIEWPORT_WIDTH - 1, vpY + VIEWPORT_HEIGHT - 1, 0xFF170F20);
        c.fill(vpX + 1, sceneBottom, vpX + VIEWPORT_WIDTH - 1, sceneBottom + 1, COLOR_VIEWPORT_BORDER);
        if (hovered != null) {
            RitualCircleDetector.BlueprintBlock b = hovered.block;
            String info = b.displayName() + " (" + b.dx() + "," + b.dy() + "," + b.dz() + ")";
            c.centeredText(truncateToWidth(info, VIEWPORT_WIDTH - 6), vpX + VIEWPORT_WIDTH / 2, sceneBottom + 3, COLOR_GOLD_BRIGHT);
        } else {
            String sliceText = this.layerSlice == LAYER_ALL ? "All Layers" : ("Layer Y=" + this.layerSlice);
            c.centeredText("Hover block | " + sliceText, vpX + VIEWPORT_WIDTH / 2, sceneBottom + 3, COLOR_TEXT_MUTED);
        }

        // Layer slicer buttons row
        for (PillRect pill : this.layerPills) {
            boolean active = LAYER_VALUES[pill.index()] == this.layerSlice;
            boolean pillHover = pill.contains(mouseX, mouseY);
            int bg = active ? COLOR_PILL_ACTIVE : (pillHover ? COLOR_PILL_HOVER : COLOR_PILL_BG);
            int border = active ? COLOR_GOLD_BRIGHT : (pillHover ? COLOR_GOLD : COLOR_DIVIDER);
            int color = active ? COLOR_GOLD_BRIGHT : (pillHover ? COLOR_TEXT_PRIMARY : COLOR_TEXT_SUBTLE);
            c.fill(pill.x(), pill.y(), pill.x() + pill.w(), pill.y() + pill.h(), bg);
            c.outline(pill.x(), pill.y(), pill.w(), pill.h(), border);
            c.centeredText(pill.label(), pill.x() + pill.w() / 2, pill.y() + 2, color);
        }

        String shownText = "Blocks shown: " + projected.size() + " / " + blueprint.size();
        c.centeredText(shownText, vpX + VIEWPORT_WIDTH / 2, this.bookY + PAGE_OFFSET_Y + 154, COLOR_TEXT_SUBTLE);
    }

    private int drawIconBullet(Canvas c, Item icon, String heading, String body, int x, int y, int maxWidth) {
        c.scaledItem(new ItemStack(icon), x + 7.0f, y + 6.0f, 0.72f);
        c.text(heading, x + 16, y, COLOR_GOLD_BRIGHT, false);
        int nextY = drawWrappedText(c, body, x + 16, y + 9, maxWidth - 16, COLOR_TEXT_PRIMARY);
        return Math.max(y + 18, nextY + 2);
    }

    private int drawWrappedText(Canvas c, String text, int x, int y, int maxWidth, int color) {
        if (text == null || text.isEmpty()) {
            return y;
        }
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int curY = y;
        for (String word : words) {
            String candidate = line.isEmpty() ? word : (line + " " + word);
            if (!line.isEmpty() && this.font.width(candidate) > maxWidth) {
                c.text(line.toString(), x, curY, color, false);
                curY += 9;
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(candidate);
            }
        }
        if (!line.isEmpty()) {
            c.text(line.toString(), x, curY, color, false);
            curY += 9;
        }
        return curY;
    }

    private String truncateToWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String suffix = "..";
        int limit = Math.max(0, maxWidth - this.font.width(suffix));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            sb.append(text.charAt(i));
            if (this.font.width(sb.toString()) > limit) {
                sb.setLength(Math.max(0, sb.length() - 1));
                break;
            }
        }
        return sb + suffix;
    }

    private static List<RitualCircleDetector.BlueprintBlock> buildAltarShowcaseBlueprint() {
        List<RitualCircleDetector.BlueprintBlock> list = new ArrayList<>(6);
        list.add(new RitualCircleDetector.BlueprintBlock(0, 0, 0, 0, "Voodoo Altar", ModItems.voodooAltar()));
        list.add(new RitualCircleDetector.BlueprintBlock(-1, 0, -1, 0, "Lit Candle", Items.CANDLE));
        list.add(new RitualCircleDetector.BlueprintBlock(1, 0, -1, 0, "Lit Candle", Items.CANDLE));
        list.add(new RitualCircleDetector.BlueprintBlock(-1, 0, 1, 0, "Lit Candle", Items.CANDLE));
        list.add(new RitualCircleDetector.BlueprintBlock(1, 0, 1, 0, "Lit Candle", Items.CANDLE));
        list.add(new RitualCircleDetector.BlueprintBlock(0, 0, -2, 0, "Lit Candle", Items.CANDLE));
        return list;
    }

    private static final class MaterialCount {
        final String name;
        final Item item;
        int count;

        MaterialCount(String name, Item item, int count) {
            this.name = name;
            this.item = item;
            this.count = count;
        }
    }

    private static Map<String, MaterialCount> aggregateBlueprintMaterials(
            List<RitualCircleDetector.BlueprintBlock> blueprint,
            int targetTier
    ) {
        Map<String, MaterialCount> map = new LinkedHashMap<>();
        for (RitualCircleDetector.BlueprintBlock block : blueprint) {
            if (block.minTier() == 0) {
                if (targetTier == 1) {
                    map.put(block.displayName(), new MaterialCount(block.displayName(), block.displayItem(), 1));
                }
                continue;
            }
            if (targetTier > 1 && block.minTier() != targetTier) {
                continue;
            }
            MaterialCount existing = map.get(block.displayName());
            if (existing == null) {
                map.put(block.displayName(), new MaterialCount(block.displayName(), block.displayItem(), 1));
            } else {
                existing.count++;
            }
        }
        return map;
    }

    //? if >=26.1 {
    private Canvas wrapCanvas(GuiGraphicsExtractor g) {
        return new Canvas() {
            @Override
            public void fill(int x1, int y1, int x2, int y2, int color) {
                g.fill(x1, y1, x2, y2, color);
            }

            @Override
            public void text(String text, int x, int y, int color, boolean shadow) {
                g.text(VoodooGrimoireScreen.this.font, text, x, y, color, shadow);
            }

            @Override
            public void centeredText(String text, int cx, int y, int color) {
                g.centeredText(VoodooGrimoireScreen.this.font, text, cx, y, color);
            }

            @Override
            public void scaledItem(ItemStack stack, float cx, float cy, float scale) {
                g.pose().pushMatrix();
                g.pose().translate(cx - 8.0f * scale, cy - 8.0f * scale);
                g.pose().scale(scale, scale);
                g.fakeItem(stack, 0, 0);
                g.pose().popMatrix();
            }

            @Override
            public void enableScissor(int x1, int y1, int x2, int y2) {
                g.enableScissor(x1, y1, x2, y2);
            }

            @Override
            public void disableScissor() {
                g.disableScissor();
            }
        };
    }
    //?} else if >=1.21.11 {
    /*private Canvas wrapCanvas(GuiGraphics g) {
        return new Canvas() {
            @Override
            public void fill(int x1, int y1, int x2, int y2, int color) {
                g.fill(x1, y1, x2, y2, color);
            }

            @Override
            public void text(String text, int x, int y, int color, boolean shadow) {
                g.drawString(VoodooGrimoireScreen.this.font, text, x, y, color, shadow);
            }

            @Override
            public void centeredText(String text, int cx, int y, int color) {
                g.drawCenteredString(VoodooGrimoireScreen.this.font, text, cx, y, color);
            }

            @Override
            public void scaledItem(ItemStack stack, float cx, float cy, float scale) {
                g.pose().pushMatrix();
                g.pose().translate(cx - 8.0f * scale, cy - 8.0f * scale);
                g.pose().scale(scale, scale);
                g.renderFakeItem(stack, 0, 0);
                g.pose().popMatrix();
            }

            @Override
            public void enableScissor(int x1, int y1, int x2, int y2) {
                g.enableScissor(x1, y1, x2, y2);
            }

            @Override
            public void disableScissor() {
                g.disableScissor();
            }
        };
    }
    *///?} else {
    /*private Canvas wrapCanvas(GuiGraphics g) {
        return new Canvas() {
            @Override
            public void fill(int x1, int y1, int x2, int y2, int color) {
                g.fill(x1, y1, x2, y2, color);
            }

            @Override
            public void text(String text, int x, int y, int color, boolean shadow) {
                g.drawString(VoodooGrimoireScreen.this.font, text, x, y, color, shadow);
            }

            @Override
            public void centeredText(String text, int cx, int y, int color) {
                g.drawCenteredString(VoodooGrimoireScreen.this.font, text, cx, y, color);
            }

            @Override
            public void scaledItem(ItemStack stack, float cx, float cy, float scale) {
                g.pose().pushPose();
                g.pose().translate(cx - 8.0f * scale, cy - 8.0f * scale, 0.0f);
                g.pose().scale(scale, scale, 1.0f);
                g.renderFakeItem(stack, 0, 0);
                g.pose().popPose();
            }

            @Override
            public void enableScissor(int x1, int y1, int x2, int y2) {
                g.enableScissor(x1, y1, x2, y2);
            }

            @Override
            public void disableScissor() {
                g.disableScissor();
            }
        };
    }
    *///?}

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, COLOR_BACKDROP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
        renderGrimoire(wrapCanvas(g), mouseX, mouseY);
        super.extractRenderState(g);
    }
    //?} else if >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, COLOR_BACKDROP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        renderGrimoire(wrapCanvas(g), mouseX, mouseY);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }
    *///?} else if >=1.21.11 {
    /*@Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, COLOR_BACKDROP);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderGrimoire(wrapCanvas(g), mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }
    *///?} else {
    /*@Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Drawn manually before book content in render() so buttons stay cleanly above pages.
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, COLOR_BACKDROP);
        renderGrimoire(wrapCanvas(g), mouseX, mouseY);
        super.render(g, mouseX, mouseY, partialTick);
    }
    *///?}

    //? if >=1.21.11 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (handleMouseDown(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (handleMouseDrag(dx, dy, event.button())) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (handleMouseUp(event.button())) {
            return true;
        }
        return super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (handleMouseDown(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (handleMouseDrag(dx, dy, button)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (handleMouseUp(button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
    *///?}
}
