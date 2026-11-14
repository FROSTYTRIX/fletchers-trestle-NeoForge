package net.frostytrix.fletcherstrestle.client;

import net.frostytrix.fletcherstrestle.FletcherTrestle;
import net.frostytrix.fletcherstrestle.component.GarrisonOrders;
import net.frostytrix.fletcherstrestle.item.custom.GarrisonOrdersItem;
import net.frostytrix.fletcherstrestle.network.OrdersEditPacket;
import net.frostytrix.fletcherstrestle.network.OrdersLookupPacket;
import net.frostytrix.fletcherstrestle.network.OrdersLookupPayload;
import net.frostytrix.fletcherstrestle.network.OrdersScreenPayload;
import net.frostytrix.fletcherstrestle.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Writing Garrison Orders: the names on the sheet, each a friend or a foe (click
 * the tag to change it), and what wardens do about everyone else. Names complete
 * from the players online. Each name is checked with the server as it's added: one
 * nobody has played under there gets a red question mark, as it may be a typo.
 * Closing the screen sends the sheet to the server, which looks every name up again.
 */
public class GarrisonOrdersScreen extends Screen {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FletcherTrestle.MOD_ID, "textures/gui/garrison_orders.png");

    // The sheet and its ruled lines are in the texture.
    private static final int W = 192, H = 240;
    private static final int LIST_X = 12, LIST_Y = 24, LIST_W = 168, ROW_H = 13, ROWS = 8;
    private static final int TAG_W = 34;
    private static final int FIELD_Y = 133, FIELD_W = 120, LABEL_Y = 158, OTHERS_Y = 168, WARNING_Y = 192, DONE_Y = 214;

    private static final int INK = 0xFF3B2A1A;
    private static final int FAINT = 0xFF85725C;
    private static final int FRIEND = 0xFF3E7A2E;
    private static final int FOE = 0xFFA3342B;
    private static final int HOVER = 0x183B2A1A;

    /** A name on the sheet. */
    private static final class Row {
        String name;
        Optional<UUID> id;
        boolean foe;
        /** Whether the server knows the name, or null while it's being asked. */
        @Nullable
        Boolean known;

        Row(String name, Optional<UUID> id, boolean foe) {
            this.name = name;
            this.id = id;
            this.foe = foe;
            this.known = id.isPresent() ? Boolean.TRUE : null;
        }
    }

    private final boolean mainHand;
    private final boolean onSightAllowed;
    private final List<Row> rows = new ArrayList<>();
    private boolean othersOnSight;
    private boolean changed;
    private int scroll;
    private int left;
    private int top;
    private EditBox nameBox;
    private Button addButton;
    /** The online player the typed name would complete to. */
    @Nullable
    private String completion;

    /** Opens the sheet in this hand, if it's still there. */
    public static void open(OrdersScreenPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        ItemStack sheet = minecraft.player.getItemInHand(payload.mainHand() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
        if (sheet.getItem() instanceof GarrisonOrdersItem) {
            minecraft.setScreen(new GarrisonOrdersScreen(payload, GarrisonOrdersItem.orders(sheet)));
        }
    }

    public static void lookedUp(OrdersLookupPayload payload) {
        if (Minecraft.getInstance().screen instanceof GarrisonOrdersScreen screen) {
            screen.found(payload);
        }
    }

    private GarrisonOrdersScreen(OrdersScreenPayload payload, GarrisonOrders orders) {
        super(Component.translatable("screen.fletcherstrestle.orders.title"));
        this.mainHand = payload.mainHand();
        this.onSightAllowed = payload.onSightAllowed();
        this.othersOnSight = orders.othersOnSight();
        for (GarrisonOrders.Entry entry : orders.players()) {
            Row row = new Row(entry.name(), entry.id(), entry.foe());
            rows.add(row);
            // Names the server didn't know when they were written: they may have played since.
            if (row.known == null) ask(row);
        }
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        nameBox = new EditBox(font, left + LIST_X, top + FIELD_Y, FIELD_W, 18, Component.translatable("screen.fletcherstrestle.orders.name"));
        nameBox.setMaxLength(16);
        nameBox.setFilter(text -> text.chars().allMatch(c -> c > 32 && c < 127));
        nameBox.setHint(Component.translatable("screen.fletcherstrestle.orders.name"));
        nameBox.setResponder(text -> suggest());
        addRenderableWidget(nameBox);
        addButton = addRenderableWidget(Button.builder(Component.translatable("screen.fletcherstrestle.orders.add"), button -> add())
                .bounds(left + LIST_X + FIELD_W + 4, top + FIELD_Y - 1, LIST_W - FIELD_W - 4, 20).build());
        addRenderableWidget(CycleButton.booleanBuilder(Component.translatable("screen.fletcherstrestle.orders.on_sight"),
                        Component.translatable("screen.fletcherstrestle.orders.if_attacked"))
                .displayOnlyValue()
                .withInitialValue(othersOnSight)
                .withTooltip(onSight -> Tooltip.create(Component.translatable(onSight
                        ? "screen.fletcherstrestle.orders.on_sight.tooltip" : "screen.fletcherstrestle.orders.if_attacked.tooltip")))
                .create(left + LIST_X, top + OTHERS_Y, LIST_W, 20, Component.translatable("screen.fletcherstrestle.orders.others"),
                        (button, onSight) -> {
                            othersOnSight = onSight;
                            changed = true;
                        }));
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(left + (W - 80) / 2, top + DONE_Y, 80, 20).build());
        setInitialFocus(nameBox);
        suggest();
    }

    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        String typed = nameBox.getValue();
        super.resize(minecraft, width, height);
        nameBox.setValue(typed);
    }

    // ---------------- names ----------------

    private void add() {
        String name = nameBox.getValue().trim();
        if (!canAdd(name)) return;
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).name.equalsIgnoreCase(name)) {
                scrollTo(i);
                nameBox.setValue("");
                return;
            }
        }
        // A new name takes the side the switch leaves open: a friend when everyone else is shot on sight, else a foe.
        Row row = new Row(name, Optional.empty(), !othersOnSight);
        rows.add(row);
        ask(row);
        changed = true;
        nameBox.setValue("");
        scrollTo(rows.size() - 1);
    }

    private boolean canAdd(String name) {
        return !name.isEmpty() && StringUtil.isValidPlayerName(name) && rows.size() < GarrisonOrders.MAX_PLAYERS;
    }

    /** Looks the name up: among the players online, else with the server. */
    private void ask(Row row) {
        for (PlayerInfo player : onlinePlayers()) {
            if (player.getProfile().getName().equalsIgnoreCase(row.name)) {
                row.name = player.getProfile().getName();
                row.id = Optional.of(player.getProfile().getId());
                row.known = true;
                return;
            }
        }
        row.known = null;
        Services.NETWORK.sendToServer(new OrdersLookupPacket(row.name));
    }

    private void found(OrdersLookupPayload payload) {
        for (Row row : rows) {
            if (row.known == null && row.name.equalsIgnoreCase(payload.asked())) {
                row.known = payload.id().isPresent();
                if (payload.id().isPresent()) {
                    row.id = payload.id();
                    row.name = payload.name();
                }
            }
        }
    }

    private List<PlayerInfo> onlinePlayers() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null ? new ArrayList<>(connection.getOnlinePlayers()) : List.of();
    }

    /** Offers to complete the typed name to an online player's who isn't on the sheet yet (Tab takes it). */
    private void suggest() {
        String typed = nameBox.getValue();
        completion = null;
        if (!typed.isEmpty() && nameBox.getCursorPosition() == typed.length()) {
            completion = onlinePlayers().stream().map(player -> player.getProfile().getName())
                    .filter(name -> name.length() > typed.length() && name.regionMatches(true, 0, typed, 0, typed.length()))
                    .filter(name -> rows.stream().noneMatch(row -> row.name.equalsIgnoreCase(name)))
                    .sorted(String.CASE_INSENSITIVE_ORDER)
                    .findFirst().orElse(null);
        }
        nameBox.setSuggestion(completion != null ? completion.substring(typed.length()) : null);
        addButton.active = canAdd(typed.trim());
        addButton.setTooltip(rows.size() >= GarrisonOrders.MAX_PLAYERS
                ? Tooltip.create(Component.translatable("screen.fletcherstrestle.orders.full")) : null);
    }

    private void scrollTo(int index) {
        if (index < scroll) {
            scroll = index;
        } else if (index >= scroll + ROWS) {
            scroll = index - ROWS + 1;
        }
        clampScroll();
    }

    private void clampScroll() {
        scroll = Mth.clamp(scroll, 0, Math.max(0, rows.size() - ROWS));
    }

    // ---------------- input ----------------

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (nameBox.isFocused()) {
            if (key == GLFW.GLFW_KEY_TAB && completion != null) {
                nameBox.setValue(completion);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                add();
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = rowAt(mouseX, mouseY);
        if (button == 0 && index >= 0) {
            int x = (int) mouseX - left - LIST_X;
            if (x < TAG_W) {
                Row row = rows.get(index);
                row.foe = !row.foe;
                changed = true;
                click();
                return true;
            }
            if (x >= LIST_W - 10) {
                rows.remove(index);
                clampScroll();
                changed = true;
                suggest();
                click();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inList(mouseX, mouseY) && rows.size() > ROWS) {
            scroll -= (int) Math.signum(scrollY);
            clampScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private boolean inList(double mouseX, double mouseY) {
        return mouseX >= left + LIST_X && mouseX < left + LIST_X + LIST_W
                && mouseY >= top + LIST_Y && mouseY < top + LIST_Y + ROWS * ROW_H;
    }

    /** The index of the row under the mouse, or -1. */
    private int rowAt(double mouseX, double mouseY) {
        if (!inList(mouseX, mouseY)) return -1;
        int index = scroll + (int) (mouseY - top - LIST_Y) / ROW_H;
        return index < rows.size() ? index : -1;
    }

    private void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    // ---------------- drawing ----------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.blit(TEXTURE, left, top, 0, 0, W, H);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawString(font, title, left + (W - font.width(title)) / 2, top + 9, INK, false);
        g.drawString(font, Component.translatable("screen.fletcherstrestle.orders.others"), left + LIST_X, top + LABEL_Y, INK, false);

        int hovered = rowAt(mouseX, mouseY);
        List<FormattedCharSequence> tooltip = null;
        if (rows.isEmpty()) {
            int y = top + LIST_Y + 3;
            for (FormattedCharSequence line : font.split(Component.translatable("screen.fletcherstrestle.orders.empty"), LIST_W - 4)) {
                g.drawString(font, line, left + LIST_X + 2, y, FAINT, false);
                y += ROW_H;
            }
        }
        for (int i = 0; i < ROWS && scroll + i < rows.size(); i++) {
            Row row = rows.get(scroll + i);
            int x = left + LIST_X;
            int y = top + LIST_Y + i * ROW_H;
            boolean hover = scroll + i == hovered;
            if (hover) {
                g.fill(x - 2, y, x + LIST_W, y + ROW_H - 1, HOVER);
            }
            // The tag: friend or foe.
            boolean onTag = hover && mouseX < x + TAG_W;
            g.fill(x, y + 1, x + TAG_W, y + ROW_H - 2, onTag ? lighter(row.foe ? FOE : FRIEND) : row.foe ? FOE : FRIEND);
            Component side = Component.translatable(row.foe ? "screen.fletcherstrestle.orders.foe" : "screen.fletcherstrestle.orders.friend");
            g.drawString(font, side, x + (TAG_W - font.width(side)) / 2, y + 2, 0xFFFFFFFF, false);
            // The name, with a question mark if nobody by that name has played on the server.
            int nameX = x + TAG_W + 6;
            g.drawString(font, row.name, nameX, y + 2, row.known == null ? FAINT : INK, false);
            boolean unknown = Boolean.FALSE.equals(row.known);
            int nameEnd = nameX + font.width(row.name);
            if (unknown) {
                g.drawString(font, "?", nameEnd + 2, y + 2, FOE, true);
            }
            if (hover) {
                cross(g, x + LIST_W - 9, y + 3, mouseX >= x + LIST_W - 10 ? FOE : FAINT);
            }
            if (onTag) {
                tooltip = font.split(Component.translatable(row.foe ? "screen.fletcherstrestle.orders.foe.tooltip"
                        : "screen.fletcherstrestle.orders.friend.tooltip"), 170);
            } else if (hover && mouseX >= x + LIST_W - 10) {
                tooltip = font.split(Component.translatable("screen.fletcherstrestle.orders.remove"), 170);
            } else if (hover && unknown && mouseX >= nameX && mouseX < nameEnd + 8) {
                tooltip = font.split(Component.translatable("screen.fletcherstrestle.orders.unknown"), 170);
            }
        }
        if (rows.size() > ROWS) {
            int trackX = left + LIST_X + LIST_W + 2;
            int trackY = top + LIST_Y;
            int trackH = ROWS * ROW_H;
            int barH = Math.max(8, trackH * ROWS / rows.size());
            int barY = trackY + (trackH - barH) * scroll / (rows.size() - ROWS);
            g.fill(trackX, trackY, trackX + 3, trackY + trackH, 0x303B2A1A);
            g.fill(trackX, barY, trackX + 3, barY + barH, 0xFF8A6A48);
        }
        if (!onSightAllowed && (othersOnSight || rows.stream().anyMatch(row -> row.foe))) {
            int y = top + WARNING_Y;
            for (FormattedCharSequence line : font.split(Component.translatable("screen.fletcherstrestle.orders.not_on_sight"), LIST_W)) {
                g.drawString(font, line, left + (W - font.width(line)) / 2, y, FOE, false);
                y += 10;
            }
        }
        if (tooltip != null) {
            g.renderTooltip(font, tooltip, mouseX, mouseY);
        }
    }

    private static int lighter(int colour) {
        int r = Math.min(255, (colour >> 16 & 0xFF) + 28);
        int gr = Math.min(255, (colour >> 8 & 0xFF) + 28);
        int b = Math.min(255, (colour & 0xFF) + 28);
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    /** A small x, five pixels across. */
    private static void cross(GuiGraphics g, int x, int y, int colour) {
        for (int i = 0; i < 5; i++) {
            g.fill(x + i, y + i, x + i + 1, y + i + 1, colour);
            g.fill(x + 4 - i, y + i, x + 5 - i, y + i + 1, colour);
        }
    }

    // ---------------- saving ----------------

    @Override
    public void removed() {
        if (changed && Minecraft.getInstance().getConnection() != null) {
            changed = false;
            List<GarrisonOrders.Entry> entries = rows.stream()
                    .map(row -> new GarrisonOrders.Entry(row.name, row.id, row.foe)).toList();
            Services.NETWORK.sendToServer(new OrdersEditPacket(mainHand, new GarrisonOrders(entries, othersOnSight)));
        }
        super.removed();
    }
}
