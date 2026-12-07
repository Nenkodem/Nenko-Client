package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Znajomi: tak duze okno jak menu waypointow. Po lewej pole "dodaj po nicku" i lista
 * (zaproszenia, znajomi, wyslane), po prawej wybrany znajomy.
 */
public class FriendsScreen extends Screen {
    private static final int PAD = 12;
    private static final int LEFT_W = 240;
    private static final int ROW_H = 22;
    private static final int HEAD_H = 16;
    private static final int SMALL = 18;

    private enum Kind { HEADER, FRIEND, INCOMING, OUTGOING }

    private record Row(Kind kind, String title, NenkoNet.Friend friend) {
    }

    private EditBox nickBox;
    private int scroll;
    private String selected;
    private String info = "";
    private int infoColor = Theme.MUTED;
    private long removeArmed;

    public FriendsScreen() {
        super(Component.literal("Friends"));
    }

    // ---------- uklad ----------

    private int px() {
        return Math.max(8, this.width / 14);
    }

    private int py() {
        return Math.max(6, this.height / 14);
    }

    private int pw() {
        return this.width - px() * 2;
    }

    private int ph() {
        return this.height - py() * 2;
    }

    private int leftX() {
        return px() + PAD;
    }

    private int addY() {
        return py() + 44;
    }

    private int listTop() {
        return addY() + 28;
    }

    private int listBottom() {
        return py() + ph() - PAD;
    }

    private int rightX() {
        return leftX() + LEFT_W + PAD;
    }

    private int rightW() {
        return px() + pw() - PAD - rightX();
    }

    private int addBtnW() {
        return 56;
    }

    // ---------- dane ----------

    private List<Row> rows() {
        NenkoNet.FriendsData d = NenkoNet.friends();
        List<Row> rows = new ArrayList<>();
        if (!d.incoming().isEmpty()) {
            rows.add(new Row(Kind.HEADER, Lang.tr("friends.requests", "Requests") + " (" + d.incoming().size() + ")", null));
            for (NenkoNet.Friend f : d.incoming()) {
                rows.add(new Row(Kind.INCOMING, f.name(), f));
            }
        }
        long online = d.friends().stream().filter(NenkoNet.Friend::online).count();
        rows.add(new Row(Kind.HEADER, Lang.tr("friends.friends", "Friends") + " (" + online + "/" + d.friends().size() + ")", null));
        List<NenkoNet.Friend> sorted = new ArrayList<>(d.friends());
        sorted.sort((a, b) -> a.online() != b.online() ? (a.online() ? -1 : 1) : a.name().compareToIgnoreCase(b.name()));
        for (NenkoNet.Friend f : sorted) {
            rows.add(new Row(Kind.FRIEND, f.name(), f));
        }
        if (!d.outgoing().isEmpty()) {
            rows.add(new Row(Kind.HEADER, Lang.tr("friends.sent", "Sent requests"), null));
            for (NenkoNet.Friend f : d.outgoing()) {
                rows.add(new Row(Kind.OUTGOING, f.name(), f));
            }
        }
        return rows;
    }

    private static int rowHeight(Row r) {
        return (r.kind() == Kind.HEADER ? HEAD_H : ROW_H) + 2;
    }

    private int contentHeight(List<Row> rows) {
        int h = 0;
        for (Row r : rows) {
            h += rowHeight(r);
        }
        return h;
    }

    private int maxScroll(List<Row> rows) {
        return Math.max(0, contentHeight(rows) - (listBottom() - listTop()));
    }

    private NenkoNet.Friend selectedFriend() {
        if (selected == null) {
            return null;
        }
        for (NenkoNet.Friend f : NenkoNet.friends().friends()) {
            if (f.uuid().equals(selected)) {
                return f;
            }
        }
        return null;
    }

    // ---------- init ----------

    @Override
    protected void init() {
        nickBox = new EditBox(this.font, leftX(), addY(), LEFT_W - addBtnW() - 6, 18, Component.literal("Nick"));
        nickBox.setMaxLength(16);
        nickBox.setHint(Component.literal(Lang.tr("friends.addhint", "Add by nickname...")));
        this.addRenderableWidget(nickBox);
        NenkoNet.refreshFriends();
    }

    private void sendRequest() {
        String name = nickBox.getValue().trim();
        if (name.isEmpty()) {
            return;
        }
        NenkoNet.friendAction("/friends/add", "name", name, result -> {
            switch (result) {
                case "sent" -> say(Lang.tr("friends.msg.sent", "Request sent."), Theme.ACCENT);
                case "accepted" -> say(Lang.tr("friends.msg.accepted", "You are now friends."), Theme.ACCENT);
                case "already" -> say(Lang.tr("friends.msg.already", "Already your friend."), Theme.MUTED);
                case "not_found" -> say(Lang.tr("friends.msg.notfound",
                        "Player not found (they must have used Nenko Client)."), 0xFFFF5555);
                case "self" -> say(Lang.tr("friends.msg.self", "That is you."), 0xFFFF5555);
                case "offline" -> say(Lang.tr("friends.msg.offline", "No connection."), 0xFFFF5555);
                default -> say(Lang.tr("friends.msg.error", "Something went wrong."), 0xFFFF5555);
            }
        });
        nickBox.setValue("");
    }

    private void say(String text, int color) {
        info = text;
        infoColor = color;
    }

    private void act(String path, String uuid) {
        NenkoNet.friendAction(path, "uuid", uuid, result -> {
            if ("offline".equals(result) || "error".equals(result)) {
                say(Lang.tr("friends.msg.error", "Something went wrong."), 0xFFFF5555);
            }
        });
    }

    // ---------- rysowanie ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), pw(), ph());
        Ui.text(graphics, Lang.tr("ui.friends", "Friends"), px() + PAD, py() + 12, 2.0f, Theme.TEXT);

        if (!NenkoNet.isConnected()) {
            Ui.centeredText(graphics, Lang.tr("friends.notconnected", "Not connected to Nenko servers."),
                    this.width / 2, this.height / 2 - 10, 1.0f, Theme.TEXT);
            Ui.centeredText(graphics, Lang.tr("friends.notconnected2",
                            "Needs a premium account and \"Online features\" turned on in settings."),
                    this.width / 2, this.height / 2 + 4, 1.0f, Theme.MUTED);
            int ly = this.height / 2 + 22;
            for (net.minecraft.util.FormattedCharSequence line : this.font.split(
                    Component.literal(NenkoNet.status()), Math.min(this.width - 40, 420))) {
                graphics.drawString(this.font, line, this.width / 2 - 210 > 10 ? this.width / 2 - 210 : 20, ly, 0xFFFF5555);
                ly += 11;
            }
            return;
        }

        // pole dodawania
        nickBox.render(graphics, mouseX, mouseY, delta);
        int bx = leftX() + LEFT_W - addBtnW();
        Ui.button(graphics, bx, addY(), addBtnW(), 18, Lang.tr("friends.add", "Add"),
                Ui.inRect(mouseX, mouseY, bx, addY(), addBtnW(), 18));
        if (!info.isEmpty()) {
            String shown = info;
            while (shown.length() > 1 && this.font.width(shown) > LEFT_W) {
                shown = shown.substring(0, shown.length() - 1);
            }
            graphics.drawString(this.font, shown, leftX(), addY() + 21, infoColor);
        }

        drawList(graphics, mouseX, mouseY);
        drawRight(graphics, mouseX, mouseY);
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Row> rows = rows();
        scroll = Math.max(0, Math.min(maxScroll(rows), scroll));
        int top = listTop() + 14;
        int bottom = listBottom();
        graphics.enableScissor(leftX(), top, leftX() + LEFT_W, bottom);
        int y = top - scroll;
        for (Row r : rows) {
            int h = rowHeight(r) - 2;
            if (y + h >= top && y <= bottom) {
                drawRow(graphics, r, y, mouseX, mouseY, top, bottom);
            }
            y += h + 2;
        }
        graphics.disableScissor();
        if (rows.size() == 1 && rows.get(0).kind() == Kind.HEADER) {
            graphics.drawString(this.font, Lang.tr("friends.empty", "No friends yet - add someone by nickname."),
                    leftX() + 4, top + HEAD_H + 8, Theme.MUTED);
        }
    }

    private void drawRow(GuiGraphics graphics, Row r, int y, int mouseX, int mouseY, int top, int bottom) {
        int x = leftX();
        if (r.kind() == Kind.HEADER) {
            graphics.drawString(this.font, r.title(), x + 2, y + 4, Theme.MUTED);
            return;
        }
        boolean hov = Ui.inRect(mouseX, mouseY, x, y, LEFT_W, ROW_H) && mouseY >= top && mouseY < bottom;
        boolean sel = r.kind() == Kind.FRIEND && r.friend().uuid().equals(selected);
        Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, x, y, LEFT_W, ROW_H);
        if (sel) {
            Ui.draw9(graphics, Ui.TILE_O_ON, x, y, LEFT_W, ROW_H);
        }
        boolean online = r.kind() == Kind.FRIEND && r.friend().online();
        if (r.kind() == Kind.FRIEND) {
            graphics.fill(x + 8, y + 8, x + 14, y + 14, online ? Theme.ACCENT : Theme.OFF);
        }
        int textX = r.kind() == Kind.FRIEND ? x + 20 : x + 8;
        String name = r.title();
        int maxW = LEFT_W - (textX - x) - (r.kind() == Kind.INCOMING ? SMALL * 2 + 14 : r.kind() == Kind.OUTGOING ? SMALL + 10 : 8);
        while (name.length() > 1 && this.font.width(name) > maxW) {
            name = name.substring(0, name.length() - 1);
        }
        graphics.drawString(this.font, name, textX, y + 7, online || r.kind() != Kind.FRIEND ? Theme.TEXT : Theme.MUTED);
        if (r.kind() == Kind.INCOMING) {
            Ui.button(graphics, x + LEFT_W - SMALL * 2 - 8, y + 2, SMALL, SMALL, "+",
                    Ui.inRect(mouseX, mouseY, x + LEFT_W - SMALL * 2 - 8, y + 2, SMALL, SMALL));
            Ui.button(graphics, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL, "x",
                    Ui.inRect(mouseX, mouseY, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL));
        } else if (r.kind() == Kind.OUTGOING) {
            Ui.button(graphics, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL, "x",
                    Ui.inRect(mouseX, mouseY, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL));
        }
    }

    private void drawRight(GuiGraphics graphics, int mouseX, int mouseY) {
        NenkoNet.Friend f = selectedFriend();
        int x = rightX();
        if (f == null) {
            graphics.drawString(this.font, Lang.tr("friends.select", "Select a friend on the left."), x, py() + 52,
                    Theme.MUTED);
            return;
        }
        Ui.text(graphics, f.name(), x, py() + 46, 2.0f, Theme.TEXT);
        graphics.fill(x, py() + 70, x + 8, py() + 78, f.online() ? Theme.ACCENT : Theme.OFF);
        graphics.drawString(this.font, f.online() ? Lang.tr("friends.online", "Online") : Lang.tr("friends.offline", "Offline"),
                x + 14, py() + 70, f.online() ? Theme.ACCENT : Theme.MUTED);
        boolean armed = removeArmed != 0 && System.currentTimeMillis() - removeArmed < 3000;
        int by = py() + 92;
        Ui.button(graphics, x, by, 110, 20, armed ? Lang.tr("friends.sure", "Sure?") : Lang.tr("friends.remove", "Remove friend"),
                Ui.inRect(mouseX, mouseY, x, by, 110, 20));
    }

    // ---------- myszka / klawisze ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && NenkoNet.isConnected()) {
            double mx = event.x();
            double my = event.y();
            int bx = leftX() + LEFT_W - addBtnW();
            if (Ui.inRect(mx, my, bx, addY(), addBtnW(), 18)) {
                sendRequest();
                return true;
            }
            // lista
            int top = listTop() + 14;
            if (my >= top && my < listBottom() && mx >= leftX() && mx < leftX() + LEFT_W) {
                int y = top - scroll;
                for (Row r : rows()) {
                    int h = rowHeight(r) - 2;
                    if (r.kind() != Kind.HEADER && Ui.inRect(mx, my, leftX(), y, LEFT_W, h)) {
                        int x = leftX();
                        if (r.kind() == Kind.INCOMING) {
                            if (Ui.inRect(mx, my, x + LEFT_W - SMALL * 2 - 8, y + 2, SMALL, SMALL)) {
                                act("/friends/accept", r.friend().uuid());
                            } else if (Ui.inRect(mx, my, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL)) {
                                act("/friends/remove", r.friend().uuid());
                            }
                        } else if (r.kind() == Kind.OUTGOING) {
                            if (Ui.inRect(mx, my, x + LEFT_W - SMALL - 4, y + 2, SMALL, SMALL)) {
                                act("/friends/remove", r.friend().uuid());
                            }
                        } else {
                            selected = r.friend().uuid();
                            removeArmed = 0;
                        }
                        return true;
                    }
                    y += h + 2;
                }
            }
            // usuwanie wybranego znajomego (drugie klikniecie potwierdza)
            NenkoNet.Friend f = selectedFriend();
            if (f != null && Ui.inRect(mx, my, rightX(), py() + 92, 110, 20)) {
                boolean armed = removeArmed != 0 && System.currentTimeMillis() - removeArmed < 3000;
                if (armed) {
                    act("/friends/remove", f.uuid());
                    selected = null;
                    removeArmed = 0;
                } else {
                    removeArmed = System.currentTimeMillis();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (nickBox != null && nickBox.isFocused()
                && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            sendRequest();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < rightX()) {
            scroll = Math.max(0, Math.min(maxScroll(rows()), scroll - (int) Math.signum(scrollY) * 16));
        }
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(new ClickGuiScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
