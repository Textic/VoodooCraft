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

    private static final int BOOK_WIDTH = 364;
    private static final int BOOK_HEIGHT = 230;
    private static final int PAGE_OFFSET_Y = 23;
    private static final int PAGE_HEIGHT = 180;
    private static final int LEFT_PAGE_OFFSET_X = 6;
    private static final int PAGE_WIDTH = 173;
    private static final int SPINE_OFFSET_X = 179;
    private static final int SPINE_WIDTH = 6;
    private static final int RIGHT_PAGE_OFFSET_X = 185;

    private static final int VIEWPORT_REL_X = 4;
    private static final int VIEWPORT_REL_Y = 17;
    private static final int VIEWPORT_WIDTH = 165;
    private static final int VIEWPORT_HEIGHT = 122;
    private static final int VIEWPORT_FOOTER_H = 14;

    private static final int SPIN_BTN_W = 48;
    private static final int SPIN_BTN_H = 12;
    private static final int TIP_BANNER_H = 24;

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
    private static final int COLOR_TIP_BG = 0xFF1A1123;
    private static final int COLOR_PILL_DIM_BG = 0xFF181020;
    private static final int COLOR_PILL_DIM_TEXT = 0xFF5A4C69;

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
            "7.Link"
    };

    private static final float AUTO_SPIN_DEG_PER_SEC = 27.0f;
    private static final int SCROLL_BTN_W = 10;
    private static final int SCROLL_BTN_H = 10;
    private static final int SCROLL_STEP_PX = 18;

    // Persist last viewed chapter & 3D orbit preferences across close/reopen
    private static int savedChapter = 0;
    private static boolean savedAutoSpin = true;
    private static float savedYawDeg = 38.0f;
    private static float savedPitchDeg = 28.0f;

    private int chapter = Math.clamp(savedChapter, 0, CHAPTER_TABS.length - 1);
    private int layerSlice = LAYER_ALL;
    private boolean autoSpin = savedAutoSpin;
    private float yawDeg = savedYawDeg;
    private float pitchDeg = savedPitchDeg;
    private boolean dragging = false;
    private long lastFrameNanos = 0L;

    private int leftScrollY = 0;
    private int rightScrollY = 0;
    private int leftMaxScroll = 0;
    private int rightMaxScroll = 0;
    private PillRect leftScrollUpPill;
    private PillRect leftScrollDownPill;
    private PillRect leftScrollTrack;
    private PillRect rightScrollUpPill;
    private PillRect rightScrollDownPill;
    private PillRect rightScrollTrack;

    private int bookX;
    private int bookY;

    private Button prevButton;
    private Button nextButton;

    private final List<PillRect> chapterPills = new ArrayList<>();
    private final List<PillRect> layerPills = new ArrayList<>();
    private PillRect spinPill;

    @FunctionalInterface
    private interface PageBodyDrawer {
        int draw(int x, int y, int width);
    }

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

        int footerY = this.bookY + BOOK_HEIGHT - 23;
        this.prevButton = this.addRenderableWidget(
                Button.builder(Component.literal("< Prev"), btn -> setChapter(this.chapter - 1))
                        .bounds(this.bookX + 8, footerY, 56, 16)
                        .build()
        );
        this.nextButton = this.addRenderableWidget(
                Button.builder(Component.literal("Next >"), btn -> setChapter(this.chapter + 1))
                        .bounds(this.bookX + BOOK_WIDTH - 64, footerY, 56, 16)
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
            widths[i] = this.font.width(CHAPTER_TABS[i]) + 6;
            sumW += widths[i];
        }
        int gapsTotal = gap * (CHAPTER_TABS.length - 1);
        int availableForTabs = totalInnerW - gapsTotal;
        int delta = availableForTabs - sumW;
        if (delta > 0) {
            int perPill = delta / CHAPTER_TABS.length;
            int rem = delta % CHAPTER_TABS.length;
            for (int i = 0; i < widths.length; i++) {
                widths[i] += perPill + (i < rem ? 1 : 0);
            }
        } else if (delta < 0 && sumW > 0) {
            // Proportionally shrink tabs so they never overflow the right border under any font.
            int assigned = 0;
            for (int i = 0; i < widths.length; i++) {
                widths[i] = Math.max(18, (widths[i] * availableForTabs) / sumW);
                assigned += widths[i];
            }
            int idx = widths.length - 1;
            while (assigned > availableForTabs && idx >= 0) {
                if (widths[idx] > 18) {
                    widths[idx]--;
                    assigned--;
                }
                idx = (idx == 0) ? widths.length - 1 : idx - 1;
            }
        }
        int curX = this.bookX + 6;
        int tabY = this.bookY + 5;
        for (int i = 0; i < CHAPTER_TABS.length; i++) {
            String fitLabel = truncateToWidth(CHAPTER_TABS[i], Math.max(8, widths[i] - 4));
            this.chapterPills.add(new PillRect(i, curX, tabY, widths[i], 14, fitLabel));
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
        int slicerY = this.bookY + PAGE_OFFSET_Y + 143;
        int[] sliceWidths = new int[LAYER_LABELS.length];
        int sliceSum = 0;
        for (int i = 0; i < LAYER_LABELS.length; i++) {
            sliceWidths[i] = this.font.width(LAYER_LABELS[i]) + 4;
            sliceSum += sliceWidths[i];
        }
        int sliceGap = 1;
        int sliceAvailable = VIEWPORT_WIDTH - sliceGap * (LAYER_LABELS.length - 1);
        int sliceExtra = sliceAvailable - sliceSum;
        if (sliceExtra > 0) {
            int per = sliceExtra / LAYER_LABELS.length;
            int rem = sliceExtra % LAYER_LABELS.length;
            for (int i = 0; i < sliceWidths.length; i++) {
                sliceWidths[i] += per + (i < rem ? 1 : 0);
            }
        } else if (sliceExtra < 0 && sliceSum > 0) {
            for (int i = 0; i < sliceWidths.length; i++) {
                sliceWidths[i] = Math.max(16, (sliceWidths[i] * sliceAvailable) / sliceSum);
            }
        }
        int sx = vpX;
        for (int i = 0; i < LAYER_LABELS.length; i++) {
            this.layerPills.add(new PillRect(i, sx, slicerY, sliceWidths[i], 13, LAYER_LABELS[i]));
            sx += sliceWidths[i] + sliceGap;
        }
    }

    private void setChapter(int nextChapter) {
        int clamped = Math.clamp(nextChapter, 0, CHAPTER_TABS.length - 1);
        savedChapter = clamped;
        if (clamped != this.chapter) {
            this.chapter = clamped;
            this.layerSlice = LAYER_ALL;
            this.dragging = false;
            this.leftScrollY = 0;
            this.rightScrollY = 0;
            this.leftMaxScroll = 0;
            this.rightMaxScroll = 0;
            updateNavButtons();
        }
    }

    @Override
    public void removed() {
        savedChapter = this.chapter;
        savedAutoSpin = this.autoSpin;
        savedYawDeg = this.yawDeg;
        savedPitchDeg = this.pitchDeg;
        super.removed();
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

    private boolean handleMouseDown(double mouseX, double mouseY, boolean primaryClick) {
        if (!primaryClick) {
            return false;
        }
        for (PillRect pill : this.chapterPills) {
            if (pill.contains(mouseX, mouseY)) {
                playClickSound();
                setChapter(pill.index());
                return true;
            }
        }
        if (handleScrollBarClick(true, mouseX, mouseY) || handleScrollBarClick(false, mouseX, mouseY)) {
            return true;
        }
        if (is3dChapter()) {
            if (this.spinPill != null && this.spinPill.contains(mouseX, mouseY)) {
                playClickSound();
                this.autoSpin = !this.autoSpin;
                savedAutoSpin = this.autoSpin;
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

    private boolean handleScrollBarClick(boolean isLeft, double mouseX, double mouseY) {
        int maxScroll = isLeft ? this.leftMaxScroll : this.rightMaxScroll;
        if (maxScroll <= 0) {
            return false;
        }
        PillRect up = isLeft ? this.leftScrollUpPill : this.rightScrollUpPill;
        PillRect down = isLeft ? this.leftScrollDownPill : this.rightScrollDownPill;
        PillRect track = isLeft ? this.leftScrollTrack : this.rightScrollTrack;
        if (up != null && up.contains(mouseX, mouseY)) {
            adjustPageScroll(isLeft, -SCROLL_STEP_PX);
            playClickSound();
            return true;
        }
        if (down != null && down.contains(mouseX, mouseY)) {
            adjustPageScroll(isLeft, SCROLL_STEP_PX);
            playClickSound();
            return true;
        }
        if (track != null && track.contains(mouseX, mouseY) && track.h() > 0) {
            double ratio = Math.clamp((mouseY - track.y()) / (double) track.h(), 0.0, 1.0);
            int target = (int) Math.round(ratio * maxScroll);
            if (isLeft) {
                this.leftScrollY = Math.clamp(target, 0, maxScroll);
            } else {
                this.rightScrollY = Math.clamp(target, 0, maxScroll);
            }
            playClickSound();
            return true;
        }
        return false;
    }

    private void adjustPageScroll(boolean isLeft, int deltaPx) {
        if (isLeft) {
            this.leftScrollY = Math.clamp(this.leftScrollY + deltaPx, 0, this.leftMaxScroll);
        } else {
            this.rightScrollY = Math.clamp(this.rightScrollY + deltaPx, 0, this.rightMaxScroll);
        }
    }

    private boolean handleMouseDrag(double dx, double dy, boolean primaryClick) {
        if (primaryClick && this.dragging && is3dChapter()) {
            this.yawDeg = (this.yawDeg - (float) dx * 0.95f) % 360.0f;
            if (this.yawDeg < 0.0f) {
                this.yawDeg += 360.0f;
            }
            this.pitchDeg = Math.clamp(this.pitchDeg + (float) dy * 0.70f, -15.0f, 65.0f);
            savedYawDeg = this.yawDeg;
            savedPitchDeg = this.pitchDeg;
            return true;
        }
        return false;
    }

    private boolean handleMouseUp(boolean primaryClick) {
        if (primaryClick && this.dragging) {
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
            savedYawDeg = this.yawDeg;
        }
        this.lastFrameNanos = now;

        // Reset per-frame scroll hitboxes before rendering current chapter
        this.leftScrollUpPill = null;
        this.leftScrollDownPill = null;
        this.leftScrollTrack = null;
        this.rightScrollUpPill = null;
        this.rightScrollDownPill = null;
        this.rightScrollTrack = null;
        if (is3dChapter()) {
            this.leftMaxScroll = 0;
            this.leftScrollY = 0;
        }

        drawBookFrame(c, mouseX, mouseY);

        int leftX = this.bookX + LEFT_PAGE_OFFSET_X;
        int rightX = this.bookX + RIGHT_PAGE_OFFSET_X;
        int pageY = this.bookY + PAGE_OFFSET_Y;

        switch (this.chapter) {
            case 0 -> renderChapterAltar(c, leftX, rightX, pageY, mouseX, mouseY);
            case 1 -> renderChapterCurses(c, leftX, rightX, pageY, mouseX, mouseY);
            case 2 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 1);
            case 3 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 2);
            case 4 -> renderChapterCircleTier(c, leftX, rightX, pageY, mouseX, mouseY, 3);
            case 5 -> renderChapterRituals(c, leftX, rightX, pageY, mouseX, mouseY);
            case 6 -> renderChapterLinkAndTrance(c, leftX, rightX, pageY, mouseX, mouseY);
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
        c.centeredText(pageCounter, this.bookX + BOOK_WIDTH / 2, this.bookY + BOOK_HEIGHT - 19, COLOR_GOLD);
    }

    private void drawTipBanner(Canvas c, String tip, int x, int pageY, int w, int accentColor, int textColor) {
        int boxY = pageY + PAGE_HEIGHT - TIP_BANNER_H - 2;
        c.fill(x, boxY, x + w, boxY + TIP_BANNER_H, COLOR_TIP_BG);
        c.outline(x, boxY, w, TIP_BANNER_H, COLOR_DIVIDER);
        c.fill(x, boxY, x + 2, boxY + TIP_BANNER_H, accentColor);
        drawWrappedText(c, tip, x + 5, boxY + 3, w - 8, textColor);
    }

    /**
     * Renders a scissored text page body with automatic mouse-wheel and clickable up/down scroll
     * controls whenever content overflows the visible region, guaranteeing zero overlap with footers.
     */
    private void renderScrollablePage(
            Canvas c,
            boolean isLeft,
            int pageX,
            int contentTopY,
            int contentBottomY,
            int mouseX,
            int mouseY,
            PageBodyDrawer bodyDrawer
    ) {
        int prevMax = isLeft ? this.leftMaxScroll : this.rightMaxScroll;
        int scrollY = Math.clamp(isLeft ? this.leftScrollY : this.rightScrollY, 0, Math.max(0, prevMax));
        int textX = pageX + 5;
        int textW = PAGE_WIDTH - 19; // Always reserves clean right gutter for scrollbar if needed

        c.enableScissor(pageX + 2, contentTopY, pageX + PAGE_WIDTH - 2, contentBottomY);
        int endY = bodyDrawer.draw(textX, contentTopY - scrollY, textW);
        c.disableScissor();

        int contentH = endY - (contentTopY - scrollY);
        int visibleH = Math.max(1, contentBottomY - contentTopY);
        int maxScroll = Math.max(0, contentH - visibleH);
        int clampedScroll = Math.clamp(scrollY, 0, maxScroll);

        if (isLeft) {
            this.leftMaxScroll = maxScroll;
            this.leftScrollY = clampedScroll;
        } else {
            this.rightMaxScroll = maxScroll;
            this.rightScrollY = clampedScroll;
        }

        if (maxScroll <= 0) {
            return;
        }

        int barX = pageX + PAGE_WIDTH - SCROLL_BTN_W - 2;
        PillRect upPill = new PillRect(0, barX, contentTopY, SCROLL_BTN_W, SCROLL_BTN_H, "^");
        PillRect downPill = new PillRect(1, barX, contentBottomY - SCROLL_BTN_H, SCROLL_BTN_W, SCROLL_BTN_H, "v");
        int trackTop = contentTopY + SCROLL_BTN_H + 1;
        int trackH = Math.max(0, (contentBottomY - SCROLL_BTN_H - 1) - trackTop);
        PillRect trackRect = new PillRect(2, barX + 1, trackTop, SCROLL_BTN_W - 2, trackH, "");

        if (isLeft) {
            this.leftScrollUpPill = upPill;
            this.leftScrollDownPill = downPill;
            this.leftScrollTrack = trackRect;
        } else {
            this.rightScrollUpPill = upPill;
            this.rightScrollDownPill = downPill;
            this.rightScrollTrack = trackRect;
        }

        boolean canUp = clampedScroll > 0;
        boolean canDown = clampedScroll < maxScroll;
        boolean upHover = canUp && upPill.contains(mouseX, mouseY);
        boolean downHover = canDown && downPill.contains(mouseX, mouseY);

        // Up button
        c.fill(upPill.x(), upPill.y(), upPill.x() + upPill.w(), upPill.y() + upPill.h(),
                upHover ? COLOR_PILL_HOVER : (canUp ? COLOR_PILL_BG : COLOR_PILL_DIM_BG));
        c.outline(upPill.x(), upPill.y(), upPill.w(), upPill.h(),
                upHover ? COLOR_GOLD_BRIGHT : (canUp ? COLOR_GOLD : COLOR_DIVIDER));
        c.centeredText("^", upPill.x() + upPill.w() / 2, upPill.y() + 2,
                upHover ? COLOR_GOLD_BRIGHT : (canUp ? COLOR_TEXT_PRIMARY : COLOR_PILL_DIM_TEXT));

        // Down button (highlighted in gold when more content exists below)
        c.fill(downPill.x(), downPill.y(), downPill.x() + downPill.w(), downPill.y() + downPill.h(),
                downHover ? COLOR_PILL_ACTIVE : (canDown ? COLOR_PILL_BG : COLOR_PILL_DIM_BG));
        c.outline(downPill.x(), downPill.y(), downPill.w(), downPill.h(),
                downHover ? COLOR_GOLD_BRIGHT : (canDown ? COLOR_GOLD_BRIGHT : COLOR_DIVIDER));
        c.centeredText("v", downPill.x() + downPill.w() / 2, downPill.y() + 1,
                canDown ? COLOR_GOLD_BRIGHT : COLOR_PILL_DIM_TEXT);

        // Scrollbar track & proportional gold thumb
        if (trackH >= 6) {
            c.fill(trackRect.x(), trackRect.y(), trackRect.x() + trackRect.w(), trackRect.y() + trackRect.h(), COLOR_VIEWPORT_BG);
            c.outline(trackRect.x(), trackRect.y(), trackRect.w(), trackRect.h(), COLOR_DIVIDER);
            int thumbH = Math.max(8, (trackH * visibleH) / Math.max(1, contentH));
            int travel = Math.max(0, trackH - thumbH - 2);
            int thumbY = trackRect.y() + 1 + (travel * clampedScroll) / Math.max(1, maxScroll);
            c.fill(trackRect.x() + 1, thumbY, trackRect.x() + trackRect.w() - 1, thumbY + thumbH, COLOR_GOLD);
        }
    }

    private void renderChapterAltar(Canvas c, int leftX, int rightX, int pageY, int mouseX, int mouseY) {
        c.centeredText("Altar & Candles (3D)", leftX + PAGE_WIDTH / 2, pageY + 5, COLOR_GOLD_BRIGHT);
        render3dViewport(c, buildAltarShowcaseBlueprint(), 2, 0.0f, 22.0f, 1.02f, mouseX, mouseY);

        int x = rightX + 6;
        int w = PAGE_WIDTH - 12;
        int headerY = pageY + 5;
        c.text("I. Altar & Awakening", x, headerY, COLOR_GOLD_BRIGHT, true);
        c.fill(x, headerY + 10, x + w, headerY + 11, COLOR_DIVIDER);

        int contentTop = pageY + 18;
        int contentBottom = pageY + PAGE_HEIGHT - TIP_BANNER_H - 4;
        renderScrollablePage(c, false, rightX, contentTop, contentBottom, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, ModItems.rawStrawEffigy(), "Place & Awaken",
                    "Put Raw Effigy on Altar, right-click empty hand (XP + HP).", bx, y, bw);
            y = drawIconBullet(c, Items.CANDLE, "Candle Speedup",
                    "Lit Candles within 3 blocks speed up rituals to 30 ticks.", bx, y, bw);
            y = drawIconBullet(c, ModItems.taglockNeedle(), "Taglock Essence",
                    "Use on mob/player (Sneak behind for stealth), Bed, or click empty Altar for your own blood!", bx, y, bw);
            y = drawIconBullet(c, Items.NETHER_STAR, "Bind / Eternal",
                    "Needle/Head binds; Milk cleanses; Nether Star = Eternal!", bx, y, bw);
            return y + 2;
        });

        drawTipBanner(c, "Tip: Click Altar w/ Grimoire for hologram (Creative: Sneak+Click builds!)", x, pageY, w, COLOR_GOLD, COLOR_GOLD_BRIGHT);
    }

    private void renderChapterCurses(Canvas c, int leftX, int rightX, int pageY, int mouseX, int mouseY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        c.text("II. Doll Tiers & Curses", lx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(lx, pageY + 15, lx + w, pageY + 16, COLOR_DIVIDER);

        renderScrollablePage(c, true, leftX, pageY + 18, pageY + PAGE_HEIGHT - 4, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, ModItems.strawVoodooDoll(), "Tier I - Straw Doll",
                    "64 dur, 128b. Pin, Fire, Drown, Push & Ritual Vessel.", bx, y, bw);
            y = drawIconBullet(c, ModItems.soulVoodooDoll(), "Tier II - Soul Doll",
                    "160 dur, Unlimited range. +Launch, Fall, Portals & Wither.", bx, y, bw);
            y = drawIconBullet(c, ModItems.abyssalVoodooDoll(), "Tier III - Abyssal",
                    "500 dur, Cross-Dim & Bosses! +Lightning, Void & Boss Rituals.", bx, y, bw);
            y = drawIconBullet(c, ModItems.voodooPin(), "Triggering Curses",
                    "Hold Pin+Doll & click, or drop in Fire/Water/Void.", bx, y, bw);
            return y + 2;
        });

        int rx = rightX + 6;
        c.text("Wards & Counterplay", rx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(rx, pageY + 15, rx + w, pageY + 16, COLOR_DIVIDER);

        int rightBottom = pageY + PAGE_HEIGHT - TIP_BANNER_H - 4;
        renderScrollablePage(c, false, rightX, pageY + 18, rightBottom, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, ModItems.voodooWard(), "Voodoo Ward (12)",
                    "Sneak+Use to self-bind, or bind on Altar for an ally. Blocks curses & rituals!", bx, y, bw);
            y = drawIconBullet(c, ModItems.wardTable(), "Voodoo Ward Table",
                    "Holds up to 6 bound Wards OR active Soul-Link Voodoo Dolls across dimensions!", bx, y, bw);
            y = drawIconBullet(c, Items.MILK_BUCKET, "Cleanse & Sever",
                    "Milk or Water on Altar unbinds Dolls & Wards. Milk on empty Altar severs Links.", bx, y, bw);
            return y + 2;
        });

        drawTipBanner(c, "Ward drain: Swap 3, Summon 4, Soul Link / Possession 12.", rx, pageY, w, COLOR_TEXT_ACCENT, COLOR_TEXT_ACCENT);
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
            titleLeft = "Tier I - Bayou (5x5)";
            titleRight = "III. Bayou Circle (5x5)";
            gridRadius = 2;
            yCenter = -0.15f;
            unitPx = 19.5f;
            itemScale = 0.90f;
        } else if (tier == 2) {
            titleLeft = "Tier II - Coven (7x7)";
            titleRight = "IV. Swamp Coven (7x7)";
            gridRadius = 3;
            yCenter = 0.20f;
            unitPx = 14.5f;
            itemScale = 0.76f;
        } else {
            titleLeft = "Tier III - Abyssal (9x9)";
            titleRight = "V. Abyssal Bayou (9x9)";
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
        c.text(titleRight, rx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(rx, pageY + 15, rx + w, pageY + 16, COLOR_DIVIDER);

        Map<String, MaterialCount> counts = aggregateBlueprintMaterials(blueprint, tier);
        String header = tier == 1
                ? "Materials (17 + Altar):"
                : (tier == 2 ? "Adds to Tier I (+20 = 37):" : "Adds to Tier I-II (+28 = 65):");
        String unlocks;
        String howToUse;
        if (tier == 1) {
            unlocks = "Soul Link Dolls (2 souls), Soul Swap Dolls (same-dim), Hex Transfer Dolls, and severing another's Link.";
            howToUse = "Order (Ch. 6): 1) Place filled Blood Needles FIRST on an empty Altar. 2) Place an Unbound Voodoo Doll SECOND. 3) Click Catalyst THIRD!";
        } else if (tier == 2) {
            unlocks = "3-4 Soul Link Dolls, Possession Dolls (control mobs/players/Bosses!), and Summoning a target to your Altar.";
            howToUse = "For Possession Doll: Blood -> Unbound Doll -> Eye of Ender. For direct Summon: Blood (no Doll) -> Ender Pearl.";
        } else {
            unlocks = "Boss Soul Link Dolls (200-500 HP!), plus Cross-Dimension Swap, Summon & Possession (requires Tier III Abyssal Doll)!";
            howToUse = "Altar updates its tier live and drops tier if any block breaks. Creative: Sneak + Click Altar with Grimoire to auto-build!";
        }

        int rightBottom = pageY + PAGE_HEIGHT - TIP_BANNER_H - 4;
        renderScrollablePage(c, false, rightX, pageY + 18, rightBottom, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            c.text(header, bx, y, COLOR_TEXT_ACCENT, false);
            y += 10;

            for (MaterialCount mat : counts.values()) {
                c.scaledItem(new ItemStack(mat.item), bx + 6.0f, y + 5.0f, 0.68f);
                String label = mat.count + "x " + mat.name;
                if ("Lit Candle".equals(mat.name)) {
                    label = mat.count + "x Lit Candle (light it!)";
                } else if ("Water Cauldron".equals(mat.name)) {
                    label = mat.count + "x Water Cauldron (fill w/ Water)";
                } else if ("Lit Soul Campfire".equals(mat.name)) {
                    label = mat.count + "x Soul Campfire (keep lit!)";
                } else if ("Swamp Flora".equals(mat.name)) {
                    label = mat.count + "x Swamp Flora (Fern/Orchid/etc.)";
                } else if ("Mangrove Log".equals(mat.name)) {
                    label = mat.count + "x Mangrove Log (or Dark Oak)";
                } else if ("Stripped Mangrove Log".equals(mat.name)) {
                    label = mat.count + "x Stripped Mangrove (or Planks)";
                }
                c.text(truncateToWidth(label, bw - 16), bx + 15, y + 1, COLOR_TEXT_PRIMARY, false);
                y += 12;
            }

            y += 2;
            c.fill(bx, y, bx + bw, y + 1, COLOR_DIVIDER);
            y += 4;
            c.text("Unlocks:", bx, y, COLOR_GOLD, false);
            y += 10;
            y = drawWrappedText(c, unlocks, bx, y, bw, COLOR_TEXT_PRIMARY);
            y += 4;
            c.text("How to Use:", bx, y, COLOR_TEXT_ACCENT, false);
            y += 10;
            y = drawWrappedText(c, howToUse, bx, y, bw, COLOR_TEXT_SUBTLE);
            return y + 2;
        });

        drawTipBanner(c, "Grimoire on Altar: hologram! Creative: Sneak+Click auto-builds!", rx, pageY, w, COLOR_GOLD, COLOR_GOLD_BRIGHT);
    }

    private void renderChapterRituals(Canvas c, int leftX, int rightX, int pageY, int mouseX, int mouseY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        c.text("VI. Ritual Doll Forging", lx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(lx, pageY + 15, lx + w, pageY + 16, COLOR_DIVIDER);

        renderScrollablePage(c, true, leftX, pageY + 18, pageY + PAGE_HEIGHT - 4, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, ModItems.taglockNeedle(), "Step 1: Blood FIRST",
                    "Offer 1-4 filled Needles or Heads on an EMPTY Altar first! Click empty hand to pop one back (Sneak takes all).", bx, y, bw);
            y = drawIconBullet(c, ModItems.soulVoodooDoll(), "Step 2: Unbound Doll",
                    "Place ANY unbound Voodoo Doll on the Altar! Higher tiers last longer; Tier III Abyssal handles Bosses & Cross-Dim.", bx, y, bw);
            y = drawIconBullet(c, Items.SOUL_LANTERN, "Step 3: Catalyst",
                    "Click the Altar with a Catalyst to forge a Ritual Voodoo Doll! Empty needles return to you.", bx, y, bw);
            y = drawIconBullet(c, Items.SOUL_LANTERN, "Soul Link Doll",
                    "2-4 Blood + Unbound Doll + Soul Lantern (or Nether Star = Eternal!). Works as a FULL Voodoo Doll on all linked souls & on Ward Tables!", bx, y, bw);
            y = drawIconBullet(c, Items.NETHER_STAR, "Eternal Infusion",
                    "Fuse any Ritual Doll with a Nether Star on an Altar for infinite durability & permanent Soul Links!", bx, y, bw);
            return y + 2;
        });

        int rx = rightX + 6;
        c.text("Spells & Direct Rituals", rx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(rx, pageY + 15, rx + w, pageY + 16, COLOR_DIVIDER);

        renderScrollablePage(c, false, rightX, pageY + 18, pageY + PAGE_HEIGHT - 4, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, Items.ENDER_EYE, "Possession Doll",
                    "1 Blood + Doll + Eye of Ender (Tier II/III). Right-click Doll to possess target for 30s (single-use per forge)!", bx, y, bw);
            y = drawIconBullet(c, Items.CHORUS_FRUIT, "Soul Swap Doll",
                    "1-2 Blood + Doll + Chorus Fruit (Tier I/III). Right-click Doll to swap positions (-16 dur)!", bx, y, bw);
            y = drawIconBullet(c, Items.FERMENTED_SPIDER_EYE, "Hex Transfer Doll",
                    "1 Blood + Doll + Fermented Eye (Tier I). Right-click Doll to dump bad effects + drain 6 HP (-12 dur)!", bx, y, bw);
            y = drawIconBullet(c, Items.ENDER_PEARL, "Direct Summon (No Doll)",
                    "1 Blood on empty Altar + Ender Pearl (Tier II/III). Warns target 5s, then teleports them onto your Altar!", bx, y, bw);
            y = drawIconBullet(c, Items.MILK_BUCKET, "Sever Link (Direct)",
                    "Milk on empty Altar ends YOUR link (1 Blood + Milk breaks THEIR link, Tier I). Also cleanses Ritual Dolls.", bx, y, bw);
            return y + 2;
        });
    }

    private void renderChapterLinkAndTrance(Canvas c, int leftX, int rightX, int pageY, int mouseX, int mouseY) {
        int lx = leftX + 6;
        int w = PAGE_WIDTH - 12;
        c.text("VII. Soul Link Guide", lx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(lx, pageY + 15, lx + w, pageY + 16, COLOR_DIVIDER);

        renderScrollablePage(c, true, leftX, pageY + 18, pageY + PAGE_HEIGHT - 4, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, Items.SOUL_LANTERN, "Shared HP & Absorption",
                    "Linked souls share the HIGHEST base Max HP (200-500 HP Bosses!) AND golden Absorption hearts across players & mobs!", bx, y, bw);
            y = drawIconBullet(c, ModItems.wardTable(), "Doll Durability & Table",
                    "Soul Link Dolls slowly drain 1 dur / 5s in Inventory or on a Ward Table (pick higher tiers or Nether Star = permanent!).", bx, y, bw);
            y = drawIconBullet(c, Items.NETHER_STAR, "Quick Boss Example",
                    "1) Self-blood on empty Altar + tag a Warden. 2) Offer BOTH bloods FIRST. 3) Add Tier III Doll. 4) Click Soul Lantern or Nether Star!", bx, y, bw);
            y = drawIconBullet(c, Items.TOTEM_OF_UNDYING, "Shared Fate & Totem",
                    "Damage, hurt effects, healing & death mirror across all linked souls. A Totem defies shared death and breaks the link!", bx, y, bw);
            return y + 2;
        });

        int rx = rightX + 6;
        c.text("Puppet Possession", rx, pageY + 5, COLOR_GOLD_BRIGHT, true);
        c.fill(rx, pageY + 15, rx + w, pageY + 16, COLOR_DIVIDER);

        renderScrollablePage(c, false, rightX, pageY + 18, pageY + PAGE_HEIGHT - 4, mouseX, mouseY, (bx, by, bw) -> {
            int y = by;
            y = drawIconBullet(c, Items.ENDER_EYE, "How to Possess",
                    "Forge a Possession Doll (1 Blood + Doll + Eye of Ender on Tier II/III Altar), then right-click it anytime! Works on mobs, players & Bosses!", bx, y, bw);
            y = drawIconBullet(c, Items.BOW, "Controls, Mining & E",
                    "WASD/Look/Jump/Sneak. Scroll hotbar, press E for victim's Inventory, hold Left-Click to mine/attack, Right-Click to use items or mob powers!", bx, y, bw);
            y = drawIconBullet(c, ModItems.voodooAltar(), "Vulnerable Body",
                    "Your real body stays visible where you cast. Any damage breaks the trance with Nausea!", bx, y, bw);
            y = drawIconBullet(c, Items.ENDER_PEARL, "Exit & Cooldown",
                    "Press Drop (Q) anytime to return early. 2 min cooldown per target.", bx, y, bw);
            return y + 2;
        });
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

        // Layer slicer buttons row (dim layers that contain 0 blocks in this blueprint)
        for (PillRect pill : this.layerPills) {
            int targetLayer = LAYER_VALUES[pill.index()];
            boolean hasBlocks = targetLayer == LAYER_ALL;
            if (!hasBlocks) {
                for (RitualCircleDetector.BlueprintBlock b : blueprint) {
                    if (b.dy() == targetLayer) {
                        hasBlocks = true;
                        break;
                    }
                }
            }
            boolean active = targetLayer == this.layerSlice;
            boolean pillHover = pill.contains(mouseX, mouseY);
            int bg = active ? COLOR_PILL_ACTIVE
                    : (pillHover ? COLOR_PILL_HOVER : (hasBlocks ? COLOR_PILL_BG : COLOR_PILL_DIM_BG));
            int border = active ? COLOR_GOLD_BRIGHT : (pillHover ? COLOR_GOLD : COLOR_DIVIDER);
            int color = active ? COLOR_GOLD_BRIGHT
                    : (pillHover ? COLOR_TEXT_PRIMARY : (hasBlocks ? COLOR_TEXT_SUBTLE : COLOR_PILL_DIM_TEXT));
            c.fill(pill.x(), pill.y(), pill.x() + pill.w(), pill.y() + pill.h(), bg);
            c.outline(pill.x(), pill.y(), pill.w(), pill.h(), border);
            c.centeredText(pill.label(), pill.x() + pill.w() / 2, pill.y() + 3, color);
        }

        String shownText = "Blocks shown: " + projected.size() + " / " + blueprint.size();
        c.centeredText(shownText, vpX + VIEWPORT_WIDTH / 2, this.bookY + PAGE_OFFSET_Y + 162, COLOR_TEXT_SUBTLE);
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

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int pageY = this.bookY + PAGE_OFFSET_Y;
        if (mouseY >= pageY && mouseY < pageY + PAGE_HEIGHT) {
            int leftX = this.bookX + LEFT_PAGE_OFFSET_X;
            int rightX = this.bookX + RIGHT_PAGE_OFFSET_X;
            int delta = -(int) Math.round(scrollY * SCROLL_STEP_PX);
            if (delta != 0) {
                if (mouseX >= leftX && mouseX < leftX + PAGE_WIDTH && this.leftMaxScroll > 0) {
                    adjustPageScroll(true, delta);
                    return true;
                }
                if (mouseX >= rightX && mouseX < rightX + PAGE_WIDTH && this.rightMaxScroll > 0) {
                    adjustPageScroll(false, delta);
                    return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    //? if >=26.4 {
    private static boolean isPrimaryClick(MouseButtonEvent event) {
        return event.isLeftMouse();
    }
    //?} else if >=26.3 {
    /*private static boolean isPrimaryClick(MouseButtonEvent event) {
        return event.button() == 1;
    }
    *///?} else if >=1.21.11 {
    /*private static boolean isPrimaryClick(MouseButtonEvent event) {
        return event.button() == 0;
    }
    *///?}

    //? if >=1.21.11 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (handleMouseDown(event.x(), event.y(), isPrimaryClick(event))) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (handleMouseDrag(dx, dy, isPrimaryClick(event))) {
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (handleMouseUp(isPrimaryClick(event))) {
            return true;
        }
        return super.mouseReleased(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (handleMouseDown(mouseX, mouseY, button == 0)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (handleMouseDrag(dx, dy, button == 0)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (handleMouseUp(button == 0)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
    *///?}
}
