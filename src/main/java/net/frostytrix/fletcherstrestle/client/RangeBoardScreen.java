package net.frostytrix.fletcherstrestle.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.block.entity.RangePostBlockEntity;
import net.frostytrix.fletcherstrestle.network.RangeBoardPayload;
import net.frostytrix.fletcherstrestle.network.RangeBoardRequestPacket;
import net.frostytrix.fletcherstrestle.tournament.TargetFace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A Range Post's board, opened with an empty hand on the post. The Range tab
 * shows the targets it found (and why any others don't count), its best rounds,
 * the medal scores, the village record and today's prize, with a button to
 * enter; the Scorecard tab shows the player's last round here, every arrow
 * plotted on the face. The server sends it fresh each second while it's open.
 */
public class RangeBoardScreen extends Screen {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "textures/gui/range_post.png");
    /** The Archery Target screen's texture: its canvas is a target face, edge to edge. */
    private static final ResourceLocation FACE =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "textures/gui/archery_target_gui.png");
    private static final int FACE_U = 17, FACE_V = 15, FACE_SIZE = 134;

    private static final int W = 248, H = 184;
    private static final int TAB_W = 72, TAB_H = 22, TAB_RISE = 19;
    private static final int CANVAS = 104;
    /** How far from the post the board stays open: as far as the server will answer it. */
    private static final double REACH = RangeBoardRequestPacket.REACH;

    private static final int TEXT = 0x404040;
    private static final int SOFT = 0x7A7A7A;
    private static final int TAB_IDLE = 0x5A5A5A;
    private static final int GOOD = 0x2E7D32;
    private static final int BAD = 0xB03A2E;
    private static final int[] MULTIPLIER_COLOURS = {TEXT, 0x2E6DB4, 0xB07A00};
    /** Bronze, silver and gold: each a base, a lit top edge and a shaded bottom. */
    private static final int[][] MEDAL_COLOURS = {
            {0xFFB86A2E, 0xFFE8A468, 0xFF7A4012},
            {0xFFB9C3CC, 0xFFF4F8FB, 0xFF7C8792},
            {0xFFF0B820, 0xFFFFEC8A, 0xFFA87400}};
    private static final int[] END_COLOURS = {0xFF29D8F0, 0xFF8BE23A, 0xFFFF5C9A};
    private static final String[] MEDALS = RangePostBlockEntity.MEDALS;
    private static final float[] MEDAL_SHARE = {0.5f, 0.7f, 0.85f};

    private RangeBoardPayload board;
    private boolean scorecard;
    private int left;
    private int top;
    private int ticks;
    private Button enter;

    public RangeBoardScreen(RangeBoardPayload board) {
        super(Component.translatable("block.fletcherstrestle.range_post"));
        this.board = board;
    }

    /** A board from the server: refreshes the open one for that post, or opens it when asked. */
    public static void receive(RangeBoardPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof RangeBoardScreen screen && screen.board.pos().equals(payload.pos())) {
            screen.board = payload;
            screen.updateEnter();
        } else if (payload.open()) {
            minecraft.setScreen(new RangeBoardScreen(payload));
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H + TAB_RISE) / 2;
        enter = addRenderableWidget(Button.builder(Component.empty(),
                        button -> PacketDistributor.sendToServer(new RangeBoardRequestPacket(board.pos(), true)))
                .bounds(left + 8, top + H - 28, 120, 20).build());
        updateEnter();
    }

    @Override
    public void tick() {
        // Out of the post's reach, the server stops answering: close rather than show stale news.
        if (minecraft != null && minecraft.player != null
                && minecraft.player.distanceToSqr(board.pos().getCenter()) > REACH * REACH) {
            onClose();
            return;
        }
        if (++ticks % 20 == 0) {
            PacketDistributor.sendToServer(new RangeBoardRequestPacket(board.pos(), false));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int tab = 0; tab < 2; tab++) {
            int x = tabX(tab);
            if (mx >= x && mx < x + TAB_W && my >= top - TAB_RISE && my < top) {
                if ((tab == 1) != scorecard && minecraft != null) {
                    scorecard = tab == 1;
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                }
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private int tabX(int tab) {
        return left + 6 + tab * (TAB_W + 2);
    }

    // ---------------------------------------------------------------- the enter button

    private void updateEnter() {
        if (enter == null) return;
        Component why = whyNot();
        enter.active = why == null;
        enter.setTooltip(why == null || board.joined() ? null : Tooltip.create(why));
        enter.setMessage(Component.translatable(board.joined()
                ? "gui.fletcherstrestle.range.entered" : "gui.fletcherstrestle.range.enter"));
    }

    /** Why this player can't enter now, or null if they can. */
    @Nullable
    private Component whyNot() {
        if (board.joined()) return Component.translatable("gui.fletcherstrestle.range.entered");
        if (board.phase() == RangeBoardPayload.SHOOTING || board.phase() == RangeBoardPayload.BETWEEN) {
            return Component.translatable("gui.fletcherstrestle.range.why.under_way");
        }
        if (board.entrants().size() >= RangePostBlockEntity.MAX_ARCHERS) {
            return Component.translatable("gui.fletcherstrestle.range.why.full");
        }
        if (board.max() == 0) return Component.translatable("gui.fletcherstrestle.range.why.no_targets");
        if (minecraft != null && minecraft.player != null && !minecraft.player.hasInfiniteMaterials()
                && !minecraft.player.getInventory().contains(new ItemStack(Items.EMERALD))) {
            return Component.translatable("gui.fletcherstrestle.range.why.no_emerald");
        }
        return null;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        int selected = scorecard ? 1 : 0;
        // The other tab sits behind the panel, the open one joins it.
        g.blit(TEXTURE, tabX(1 - selected), top - TAB_RISE + 2, 76, 188, TAB_W, TAB_H - 2);
        g.blit(TEXTURE, left, top, 0, 0, W, H);
        g.blit(TEXTURE, tabX(selected), top - TAB_RISE, 0, 188, TAB_W, TAB_H);
        String[] tabs = {"gui.fletcherstrestle.range.tab.range", "gui.fletcherstrestle.range.tab.scorecard"};
        for (int tab = 0; tab < 2; tab++) {
            Component label = Component.translatable(tabs[tab]);
            g.drawString(font, label, tabX(tab) + (TAB_W - font.width(label)) / 2, top - TAB_RISE + 7,
                    tab == selected ? TEXT : TAB_IDLE, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        g.renderItem(new ItemStack(Items.EMERALD), enter.getX() + 3, enter.getY() + 2);
        drawStatus(g);
        if (scorecard) {
            drawScorecard(g, mx, my);
        } else {
            drawRange(g);
        }
    }

    private void text(GuiGraphics g, Component text, int x, int y, int colour) {
        g.drawString(font, text, left + x, top + y, colour, false);
    }

    private void textRight(GuiGraphics g, Component text, int right, int y, int colour) {
        g.drawString(font, text, left + right - font.width(text), top + y, colour, false);
    }

    private void wrapped(GuiGraphics g, Component text, int x, int y, int width, int colour) {
        for (FormattedCharSequence line : font.split(text, width)) {
            g.drawString(font, line, left + x, top + y, colour, false);
            y += 10;
        }
    }

    /** A thin engraved line across the panel. */
    private void rule(GuiGraphics g, int x0, int x1, int y) {
        g.fill(left + x0, top + y, left + x1, top + y + 1, 0xFF8B8B8B);
        g.fill(left + x0, top + y + 1, left + x1, top + y + 2, 0xFFFFFFFF);
    }

    private void pip(GuiGraphics g, int x, int y, int colour) {
        g.fill(left + x, top + y, left + x + 7, top + y + 7, 0xFF373737);
        g.fill(left + x + 1, top + y + 1, left + x + 6, top + y + 6, colour);
    }

    /** A medal: a small disc with a lit edge on top and a shaded one below. */
    private void medal(GuiGraphics g, int x, int y, int medal) {
        int[] c = MEDAL_COLOURS[medal - 1];
        int x0 = left + x;
        int y0 = top + y;
        g.fill(x0 + 2, y0, x0 + 6, y0 + 8, 0xFF373737);
        g.fill(x0 + 1, y0 + 1, x0 + 7, y0 + 7, 0xFF373737);
        g.fill(x0, y0 + 2, x0 + 8, y0 + 6, 0xFF373737);
        g.fill(x0 + 2, y0 + 1, x0 + 6, y0 + 7, c[0]);
        g.fill(x0 + 1, y0 + 2, x0 + 7, y0 + 6, c[0]);
        g.fill(x0 + 2, y0 + 1, x0 + 6, y0 + 2, c[1]);
        g.fill(x0 + 1, y0 + 2, x0 + 2, y0 + 4, c[1]);
        g.fill(x0 + 2, y0 + 6, x0 + 6, y0 + 7, c[2]);
        g.fill(x0 + 6, y0 + 4, x0 + 7, y0 + 6, c[2]);
    }

    private void face(GuiGraphics g, int x, int y, int size) {
        g.blit(FACE, left + x, top + y, size, size, FACE_U, FACE_V, FACE_SIZE, FACE_SIZE, 256, 256);
    }

    private static Component medalName(int medal) {
        return Component.translatable("gui.fletcherstrestle.range.medal." + MEDALS[medal - 1]);
    }

    // ---------------------------------------------------------------- the Range tab

    private void drawRange(GuiGraphics g) {
        text(g, Component.translatable("gui.fletcherstrestle.range.targets"), 8, 8, TEXT);
        List<RangeBoardPayload.TargetRow> rows = board.targets();
        if (rows.isEmpty()) {
            wrapped(g, Component.translatable("gui.fletcherstrestle.range.no_targets"), 8, 21, W - 16, BAD);
        }
        for (int i = 0; i < rows.size(); i++) {
            RangeBoardPayload.TargetRow row = rows.get(i);
            int y = 20 + i * 10;
            g.blit(FACE, left + 8, top + y, 8, 8, FACE_U + 17, FACE_V + 17, FACE_SIZE - 34, FACE_SIZE - 34, 256, 256);
            text(g, Component.translatable("gui.fletcherstrestle.range.blocks", row.distance()), 20, y, TEXT);
            text(g, Component.literal("x" + row.multiplier()), 70, y, MULTIPLIER_COLOURS[row.multiplier() - 1]);
            text(g, status(row), 88, y, row.status() == RangeBoardPayload.TargetRow.USED ? GOOD
                    : row.status() == RangeBoardPayload.TargetRow.SPARE ? SOFT : BAD);
        }
        rule(g, 8, W - 8, 71);

        text(g, Component.translatable("gui.fletcherstrestle.range.best"), 8, 77, TEXT);
        if (board.best().isEmpty()) {
            text(g, Component.translatable("gui.fletcherstrestle.range.no_rounds"), 8, 89, SOFT);
        }
        for (int i = 0; i < board.best().size(); i++) {
            RangePostBlockEntity.Best best = board.best().get(i);
            int y = 89 + i * 11;
            if (best.medal() > 0) {
                medal(g, 8, y, best.medal());
            } else {
                text(g, Component.literal("-"), 10, y, SOFT);
            }
            text(g, Component.literal(font.plainSubstrByWidth(best.name(), 70)), 19, y, TEXT);
            textRight(g, Component.literal(String.valueOf(best.score())), 118, y, TEXT);
        }

        text(g, Component.translatable("gui.fletcherstrestle.range.prize"), 8, 126, TEXT);
        text(g, Component.translatable(board.prizeTaken()
                ? "gui.fletcherstrestle.range.prize_taken" : "gui.fletcherstrestle.range.prize_ready"), 8, 138,
                board.prizeTaken() ? SOFT : GOOD);

        text(g, Component.translatable("gui.fletcherstrestle.range.medals"), 128, 77, TEXT);
        if (board.max() > 0) {
            for (int m = 0; m < 3; m++) {
                int x = 128 + m * 38;
                medal(g, x, 88, m + 1);
                text(g, Component.literal(String.valueOf((int) Math.ceil(board.max() * MEDAL_SHARE[m]))), x + 10, 89, TEXT);
            }
            text(g, Component.translatable("gui.fletcherstrestle.range.out_of", board.max()), 128, 100, SOFT);
        } else {
            text(g, Component.literal("-"), 128, 89, SOFT);
        }

        text(g, Component.translatable("gui.fletcherstrestle.range.record"), 128, 115, TEXT);
        if (!board.fletcher()) {
            wrapped(g, Component.translatable("gui.fletcherstrestle.range.no_fletcher"), 128, 127, 112, SOFT);
        } else if (board.record() < 0) {
            wrapped(g, Component.translatable("gui.fletcherstrestle.range.record_open"), 128, 127, 112, SOFT);
        } else {
            Component holder = board.recordHolder().isEmpty()
                    ? Component.translatable("tournament.fletcherstrestle.the_fletcher")
                    : Component.literal(board.recordHolder());
            text(g, Component.translatable("gui.fletcherstrestle.range.points", board.record()), 128, 127, TEXT);
            text(g, Component.translatable("gui.fletcherstrestle.range.held_by", holder), 128, 138, SOFT);
        }
    }

    private Component status(RangeBoardPayload.TargetRow row) {
        return switch (row.status()) {
            case RangeBoardPayload.TargetRow.USED -> ends(row.ends());
            case RangeBoardPayload.TargetRow.SPARE -> Component.translatable("gui.fletcherstrestle.range.spare");
            case RangeBoardPayload.TargetRow.TOO_CLOSE -> Component.translatable("gui.fletcherstrestle.range.too_close");
            case RangeBoardPayload.TargetRow.OFF_LINE -> Component.translatable("gui.fletcherstrestle.range.off_line");
            default -> Component.translatable("gui.fletcherstrestle.range.facing_away");
        };
    }

    /** "End 2", or "Ends 2-3" for the last of a short range. */
    private static Component ends(int mask) {
        int first = Integer.numberOfTrailingZeros(mask) + 1;
        int last = 32 - Integer.numberOfLeadingZeros(mask);
        return first == last ? Component.translatable("gui.fletcherstrestle.range.end", first)
                : Component.translatable("gui.fletcherstrestle.range.ends", first, last);
    }

    /** Beside the enter button: what the post is doing and who's in. */
    private void drawStatus(GuiGraphics g) {
        int y = H - 26;
        Component first = switch (board.phase()) {
            case RangeBoardPayload.LOBBY -> Component.translatable("gui.fletcherstrestle.range.status.lobby", board.seconds());
            case RangeBoardPayload.SHOOTING -> Component.translatable("gui.fletcherstrestle.range.status.shooting",
                    board.shooter(), board.end(), RangePostBlockEntity.ENDS);
            case RangeBoardPayload.BETWEEN -> Component.translatable("gui.fletcherstrestle.range.status.between");
            default -> Component.translatable("gui.fletcherstrestle.range.status.idle");
        };
        Component second = board.entrants().isEmpty()
                ? Component.translatable("gui.fletcherstrestle.range.status.up_to", RangePostBlockEntity.MAX_ARCHERS)
                : Component.translatable("gui.fletcherstrestle.range.status.archers", String.join(", ", board.entrants()));
        text(g, Component.literal(font.plainSubstrByWidth(first.getString(), W - 144)), 136, y, TEXT);
        text(g, Component.literal(font.plainSubstrByWidth(second.getString(), W - 144)), 136, y + 10, SOFT);
    }

    // ---------------------------------------------------------------- the Scorecard tab

    private void drawScorecard(GuiGraphics g, int mx, int my) {
        if (board.card().isEmpty()) {
            wrapped(g, Component.translatable("gui.fletcherstrestle.range.card.none"), 24, 60, W - 48, SOFT);
            return;
        }
        RangeBoardPayload.Card card = board.card().get();

        // The face, every hit on it in its end's colour.
        g.fill(left + 7, top + 7, left + 9 + CANVAS, top + 9 + CANVAS, 0xFF373737);
        g.fill(left + 8, top + 8, left + 9 + CANVAS, top + 9 + CANVAS, 0xFFFFFFFF);
        face(g, 8, 8, CANVAS);
        float[] marks = card.marks();
        Component hover = null;
        for (int i = 0; i + 2 < marks.length; i += 3) {
            int end = (int) marks[i];
            int px = left + 8 + Math.round(marks[i + 1] * (CANVAS - 1));
            int py = top + 8 + Math.round(marks[i + 2] * (CANVAS - 1));
            g.fill(px - 2, py - 2, px + 3, py + 3, 0xFF000000);
            g.fill(px - 1, py - 1, px + 2, py + 2, END_COLOURS[Math.min(end, END_COLOURS.length - 1)]);
            if (Math.abs(mx - px) <= 2 && Math.abs(my - py) <= 2) {
                int ring = TargetFace.ring(marks[i + 1], marks[i + 2]);
                int multiplier = end < card.multipliers().length ? card.multipliers()[end] : 1;
                hover = Component.translatable("gui.fletcherstrestle.range.card.mark", end + 1, ring, multiplier,
                        ring * multiplier);
            }
        }
        int legend = 8;
        for (int e = 0; e < RangePostBlockEntity.ENDS; e++) {
            Component label = Component.translatable("gui.fletcherstrestle.range.end", e + 1);
            pip(g, legend, CANVAS + 14, END_COLOURS[e]);
            text(g, label, legend + 9, CANVAS + 14, TEXT);
            legend += 9 + font.width(label) + 6;
        }

        // The card itself.
        int x0 = 122;
        int target = x0 + 13;
        int arrows = x0 + 50;
        text(g, Component.literal("#"), x0 + 2, 8, SOFT);
        text(g, Component.translatable("gui.fletcherstrestle.range.card.target"), target, 8, SOFT);
        text(g, Component.translatable("gui.fletcherstrestle.range.card.arrows"), arrows, 8, SOFT);
        textRight(g, Component.translatable("gui.fletcherstrestle.range.card.score"), W - 8, 8, SOFT);
        rule(g, x0, W - 8, 18);
        for (int e = 0; e < RangePostBlockEntity.ENDS; e++) {
            int y = 24 + e * 14;
            text(g, Component.literal(String.valueOf(e + 1)), x0 + 2, y + 1, TEXT);
            int multiplier = card.multipliers()[e];
            text(g, Component.literal(String.valueOf(card.distances()[e])), target, y + 1, TEXT);
            text(g, Component.literal("x" + multiplier), target + 17, y + 1, MULTIPLIER_COLOURS[multiplier - 1]);
            int sum = 0;
            boolean done = true;
            for (int a = 0; a < RangePostBlockEntity.ARROWS; a++) {
                int ring = card.rings()[e * RangePostBlockEntity.ARROWS + a];
                chip(g, arrows + a * 14, y, ring);
                if (ring < 0) {
                    done = false;
                } else {
                    sum += ring;
                }
            }
            textRight(g, Component.literal(done || sum > 0 ? String.valueOf(sum * multiplier) : "-"), W - 8, y + 1,
                    TEXT);
        }
        rule(g, x0, W - 8, 67);
        text(g, Component.translatable("gui.fletcherstrestle.range.card.total"), x0, 74, TEXT);
        textRight(g, Component.translatable("gui.fletcherstrestle.range.card.of", card.total(), card.max()), W - 8, 74,
                TEXT);
        if (card.live()) {
            text(g, Component.translatable("gui.fletcherstrestle.range.card.live"), x0, 88, GOOD);
        } else if (card.medal() > 0) {
            medal(g, x0, 87, card.medal());
            text(g, medalName(card.medal()), x0 + 10, 88, TEXT);
        } else {
            text(g, Component.translatable("gui.fletcherstrestle.range.card.no_medal"), x0, 88, SOFT);
        }
        if (!card.live()) {
            text(g, Component.translatable("gui.fletcherstrestle.range.card.last"), x0, 102, SOFT);
        }

        if (hover != null) {
            g.renderTooltip(font, hover, mx, my);
        }
    }

    /** One arrow on the card, coloured like the ring it hit: gold, red, blue, black, white, or grey for a miss. */
    private void chip(GuiGraphics g, int x, int y, int ring) {
        int bg;
        int fg;
        String label;
        if (ring < 0) {
            text(g, Component.literal("·"), x + 5, y + 1, SOFT);
            return;
        } else if (ring == 0) {
            bg = 0xFF9E9E9E;
            fg = 0xFFFFFF;
            label = "M";
        } else {
            label = String.valueOf(ring);
            if (ring >= 9) {
                bg = 0xFFF2C744;
                fg = 0x3A2A00;
            } else if (ring >= 7) {
                bg = 0xFFD94B4B;
                fg = 0xFFFFFF;
            } else if (ring >= 5) {
                bg = 0xFF4E86D6;
                fg = 0xFFFFFF;
            } else if (ring >= 3) {
                bg = 0xFF2E2E2E;
                fg = 0xFFFFFF;
            } else {
                bg = 0xFFF4F4F4;
                fg = TEXT;
            }
        }
        g.fill(left + x, top + y - 1, left + x + 13, top + y + 9, 0xFF373737);
        g.fill(left + x + 1, top + y, left + x + 12, top + y + 8, bg);
        g.drawString(font, label, left + x + 7 - font.width(label) / 2, top + y, fg, false);
    }
}
