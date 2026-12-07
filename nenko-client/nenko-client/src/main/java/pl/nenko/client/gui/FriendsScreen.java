package pl.nenko.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Znajomi (rozmiar jak menu waypointow), dwie zakladki:
 * 1) Friends: po lewej lista znajomych, po prawej czat z wybranym znajomym,
 * 2) Add friend: dodawanie po nicku, zaproszenia do nas (przyjmij/odrzuc) i wyslane (anuluj).
 */
public class FriendsScreen extends Screen {
    private static final int PAD = 12;
    private static final int LEFT_W = 220;
    private static final int ROW_H = 22;
    private static final int HEAD_H = 16;
    private static final int SMALL = 18;
    private static final int TAB_W = 104;
    private static final long POLL_MS = 3000;

    private enum Kind { HEADER, FRIEND, INCOMING, OUTGOING }

    private record Row(Kind kind, String title, NenkoNet.Friend friend) {
    }

    private record Msg(long id, boolean mine, String text) {
    }

    private int tab; // 0 = Friends, 1 = Add friend
    private EditBox nickBox;
    private EditBox chatBox;
    private int listScroll;
    private int addScroll;
    private String selected;
    private String info = "";
    private int infoColor = Theme.MUTED;
    private long removeArmed;

    // czat
    private final List<Msg> msgs = new ArrayList<>();
    private String chatUuid;
    private long lastId;
    private long lastPoll;
    private boolean polling;
    private int chatScroll; // odleglosc od dolu (0 = na dole)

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

    private int contentTop() {
        return py() + 48;
    }

    private int contentBottom() {
        return py() + ph() - PAD;
    }

    private int rightX() {
        return leftX() + LEFT_W + PAD;
    }

    private int rightW() {
        return px() + pw() - PAD - rightX();
    }

    private int tabX(int i) {
        return px() + PAD + i * (TAB_W + 4);
    }

    private int tabY() {
        return py() + 12;
    }

    private int removeX() {
        return rightX() + rightW() - 104;
    }

    private int msgTop() {
        return contentTop() + 34;
    }

    private int msgBottom() {
        return contentBottom() - 28;
    }

    private int sendW() {
        return 56;
    }

    // ---------- dane ----------

    private List<NenkoNet.Friend> sortedFriends() {
        List<NenkoNet.Friend> sorted = new ArrayList<>(NenkoNet.friends().friends());
        sorted.sort((a, b) -> a.online() != b.online() ? (a.online() ? -1 : 1) : a.name().compareToIgnoreCase(b.name()));
        return sorted;
    }

    private List<Row> addRows() {
        NenkoNet.FriendsData d = NenkoNet.friends();
        List<Row> rows = new ArrayList<>();
        rows.add(new Row(Kind.HEADER, Lang.tr("friends.requests", "Requests") + " (" + d.incoming().size() + ")", null));
        for (NenkoNet.Friend f : d.incoming()) {
            rows.add(new Row(Kind.INCOMING, f.name(), f));
        }
        rows.add(new Row(Kind.HEADER, Lang.tr("friends.sent", "Sent requests") + " (" + d.outgoing().size() + ")", null));
        for (NenkoNet.Friend f : d.outgoing()) {
            rows.add(new Row(Kind.OUTGOING, f.name(), f));
        }
        return rows;
    }

    private static int rowHeight(Row r) {
        return (r.kind() == Kind.HEADER ? HEAD_H : ROW_H) + 2;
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
        nickBox = new EditBox(this.font, leftX(), contentTop() + 14, LEFT_W - 62, 18, Component.literal("Nick"));
        nickBox.setMaxLength(16);
        nickBox.setHint(Component.literal(Lang.tr("friends.addhint", "Nickname...")));
        chatBox = new EditBox(this.font, rightX(), contentBottom() - 20, 100, 18, Component.literal("Message"));
        chatBox.setMaxLength(300);
        chatBox.setHint(Component.literal(Lang.tr("friends.chathint", "Write a message...")));
        this.addRenderableWidget(nickBox);
        this.addRenderableWidget(chatBox);
        NenkoNet.refreshFriends();
        layoutBoxes();
    }

    private void layoutBoxes() {
        if (nickBox == null) {
            return;
        }
        if (tab == 1) {
            nickBox.setX(leftX());
            nickBox.setY(contentTop() + 14);
            chatBox.setX(-2000);
        } else {
            nickBox.setX(-2000);
            chatBox.setX(rightX());
            chatBox.setY(contentBottom() - 20);
            chatBox.setWidth(Math.max(40, rightW() - sendW() - 6));
        }
    }

    private void setTab(int t) {
        tab = t;
        nickBox.setFocused(false);
        chatBox.setFocused(false);
        if (t == 1) {
            NenkoNet.setChatOpen(null);
        } else if (selected != null) {
            NenkoNet.setChatOpen(selected);
        }
        layoutBoxes();
    }

    private void say(String text, int color) {
        info = text;
        infoColor = color;
    }

    // ---------- akcje ----------

    private void sendRequest() {
        String name = nickBox.getValue().trim();
        if (name.isEmpty()) {
            return;
        }
        say(Lang.tr("friends.msg.checking", "Checking..."), Theme.MUTED);
        NenkoNet.addFriendByName(name, result -> {
            switch (result) {
                case "sent" -> say(Lang.tr("friends.msg.sent", "Request sent."), Theme.ACCENT);
                case "accepted" -> say(Lang.tr("friends.msg.accepted", "You are now friends."), Theme.ACCENT);
                case "already" -> say(Lang.tr("friends.msg.already", "Already your friend."), Theme.MUTED);
                case "not_found" -> say(Lang.tr("friends.msg.notfound", "No Minecraft player with that name."), 0xFFFF5555);
                case "self" -> say(Lang.tr("friends.msg.self", "That is you."), 0xFFFF5555);
                case "offline" -> say(Lang.tr("friends.msg.offline", "No connection."), 0xFFFF5555);
                default -> say(Lang.tr("friends.msg.error", "Something went wrong."), 0xFFFF5555);
            }
        });
        nickBox.setValue("");
    }

    private void act(String path, String uuid) {
        NenkoNet.friendAction(path, "uuid", uuid, result -> {
            if ("offline".equals(result) || "error".equals(result)) {
                say(Lang.tr("friends.msg.error", "Something went wrong."), 0xFFFF5555);
            }
        });
    }

    private void select(String uuid) {
        selected = uuid;
        removeArmed = 0;
        msgs.clear();
        chatUuid = uuid;
        lastId = 0;
        lastPoll = 0;
        chatScroll = 0;
        polling = false;
        NenkoNet.setChatOpen(uuid);
    }

    private void pollChat() {
        if (tab != 0 || selected == null || polling) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastPoll < POLL_MS) {
            return;
        }
        lastPoll = now;
        polling = true;
        final String uuid = selected;
        final long after = lastId;
        JsonObject body = new JsonObject();
        body.addProperty("uuid", uuid);
        body.addProperty("after", after);
        NenkoNet.callJson("/chat/history", body, json -> {
            polling = false;
            if (json == null || !uuid.equals(chatUuid) || !json.has("messages")) {
                return;
            }
            JsonArray arr = json.getAsJsonArray("messages");
            for (JsonElement e : arr) {
                JsonObject o = e.getAsJsonObject();
                long id = o.get("id").getAsLong();
                if (id > lastId) {
                    msgs.add(new Msg(id, o.get("mine").getAsBoolean(), o.get("text").getAsString()));
                    lastId = id;
                }
            }
        });
    }

    private void sendMessage() {
        String text = chatBox.getValue().trim();
        if (text.isEmpty() || selected == null) {
            return;
        }
        JsonObject body = new JsonObject();
        body.addProperty("uuid", selected);
        body.addProperty("text", text);
        NenkoNet.callJson("/chat/send", body, json -> {
            if (json == null) {
                say(Lang.tr("friends.msg.sendfail", "Message not sent."), 0xFFFF5555);
            } else {
                lastPoll = 0;
                chatScroll = 0;
            }
        });
        chatBox.setValue("");
    }

    // ---------- rysowanie ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), pw(), ph());
        drawTabs(graphics, mouseX, mouseY);

        if (!NenkoNet.isConnected()) {
            Ui.centeredText(graphics, Lang.tr("friends.notconnected", "Not connected to Nenko servers."),
                    this.width / 2, this.height / 2 - 10, 1.0f, Theme.TEXT);
            Ui.centeredText(graphics, Lang.tr("friends.notconnected2",
                            "Needs a premium account and \"Online features\" turned on in settings."),
                    this.width / 2, this.height / 2 + 4, 1.0f, Theme.MUTED);
            int ly = this.height / 2 + 22;
            for (FormattedCharSequence line : this.font.split(
                    Component.literal(NenkoNet.status()), Math.min(this.width - 40, 420))) {
                graphics.drawString(this.font, line, Math.max(20, this.width / 2 - 210), ly, 0xFFFF5555);
                ly += 11;
            }
            nickBox.setX(-2000);
            chatBox.setX(-2000);
            return;
        }
        layoutBoxes();
        if (tab == 0) {
            drawFriendsTab(graphics, mouseX, mouseY, delta);
        } else {
            drawAddTab(graphics, mouseX, mouseY, delta);
        }
    }

    private void drawTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        int incoming = NenkoNet.friends().incoming().size();
        String[] names = {Lang.tr("friends.tab.friends", "Friends"),
                Lang.tr("friends.tab.add", "Add friend") + (incoming > 0 ? " (" + incoming + ")" : "")};
        for (int i = 0; i < 2; i++) {
            int x = tabX(i);
            boolean sel = tab == i;
            boolean hov = Ui.inRect(mouseX, mouseY, x, tabY(), TAB_W, 22);
            if (sel || hov) {
                Ui.draw9(graphics, Ui.TAB, x, tabY(), TAB_W, 22);
            }
            if (sel) {
                graphics.fill(x + 8, tabY() + 20, x + TAB_W - 8, tabY() + 22, Theme.ACCENT);
            }
            Ui.centeredText(graphics, names[i], x + TAB_W / 2, tabY() + 7, 1.0f, sel ? Theme.ACCENT : Theme.TEXT);
        }
        graphics.fill(px() + PAD, py() + 40, px() + pw() - PAD, py() + 41, 0x33FFFFFF);
    }

    // --- zakladka 1: znajomi + czat ---

    private void drawFriendsTab(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        List<NenkoNet.Friend> friends = sortedFriends();
        int top = contentTop();
        int bottom = contentBottom();
        int content = friends.size() * (ROW_H + 2);
        listScroll = Math.max(0, Math.min(Math.max(0, content - (bottom - top)), listScroll));

        graphics.enableScissor(leftX(), top, leftX() + LEFT_W, bottom);
        for (int i = 0; i < friends.size(); i++) {
            NenkoNet.Friend f = friends.get(i);
            int y = top + i * (ROW_H + 2) - listScroll;
            if (y + ROW_H < top || y > bottom) {
                continue;
            }
            boolean hov = Ui.inRect(mouseX, mouseY, leftX(), y, LEFT_W, ROW_H) && mouseY >= top && mouseY < bottom;
            Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, leftX(), y, LEFT_W, ROW_H);
            if (f.uuid().equals(selected)) {
                Ui.draw9(graphics, Ui.TILE_O_ON, leftX(), y, LEFT_W, ROW_H);
            }
            graphics.fill(leftX() + 8, y + 8, leftX() + 14, y + 14, f.online() ? Theme.ACCENT : Theme.OFF);
            String name = f.name();
            int maxW = LEFT_W - 20 - 8 - (f.unread() > 0 ? 24 : 0);
            while (name.length() > 1 && this.font.width(name) > maxW) {
                name = name.substring(0, name.length() - 1);
            }
            graphics.drawString(this.font, name, leftX() + 20, y + 7, f.online() ? Theme.TEXT : Theme.MUTED);
            if (f.unread() > 0) {
                String n = f.unread() > 99 ? "99+" : String.valueOf(f.unread());
                int bw = this.font.width(n) + 8;
                graphics.fill(leftX() + LEFT_W - bw - 6, y + 5, leftX() + LEFT_W - 6, y + 17, Theme.ACCENT);
                graphics.drawString(this.font, n, leftX() + LEFT_W - bw - 2, y + 7, 0xFF08140D);
            }
        }
        graphics.disableScissor();
        if (friends.isEmpty()) {
            graphics.drawString(this.font, Lang.tr("friends.empty", "No friends yet."), leftX() + 4, top + 6, Theme.MUTED);
            graphics.drawString(this.font, Lang.tr("friends.empty2", "Use the \"Add friend\" tab."), leftX() + 4, top + 18,
                    Theme.MUTED);
        }

        NenkoNet.Friend f = selectedFriend();
        if (f == null) {
            graphics.drawString(this.font, Lang.tr("friends.select", "Select a friend to chat."), rightX(), top + 6,
                    Theme.MUTED);
            chatBox.setX(-2000);
            return;
        }
        pollChat();
        drawChatHeader(graphics, f, mouseX, mouseY);
        drawMessages(graphics);
        chatBox.render(graphics, mouseX, mouseY, delta);
        int sx = rightX() + rightW() - sendW();
        Ui.button(graphics, sx, contentBottom() - 20, sendW(), 18, Lang.tr("friends.send", "Send"),
                Ui.inRect(mouseX, mouseY, sx, contentBottom() - 20, sendW(), 18));
        if (!info.isEmpty()) {
            graphics.drawString(this.font, info, rightX(), contentBottom() - 34 + 0, infoColor);
        }
    }

    private void drawChatHeader(GuiGraphics graphics, NenkoNet.Friend f, int mouseX, int mouseY) {
        int x = rightX();
        int y = contentTop();
        Ui.text(graphics, f.name(), x, y + 2, 1.5f, Theme.TEXT);
        graphics.fill(x, y + 20, x + 6, y + 26, f.online() ? Theme.ACCENT : Theme.OFF);
        graphics.drawString(this.font, f.online() ? Lang.tr("friends.online", "Online") : Lang.tr("friends.offline", "Offline"),
                x + 10, y + 19, f.online() ? Theme.ACCENT : Theme.MUTED);
        boolean armed = removeArmed != 0 && System.currentTimeMillis() - removeArmed < 3000;
        Ui.button(graphics, removeX(), y + 2, 104, 18,
                armed ? Lang.tr("friends.sure", "Sure?") : Lang.tr("friends.remove", "Remove friend"),
                Ui.inRect(mouseX, mouseY, removeX(), y + 2, 104, 18));
    }

    private int bubbleMaxW() {
        return Math.max(80, rightW() * 2 / 3 - 12);
    }

    private int totalHeight() {
        int h = 0;
        for (Msg m : msgs) {
            h += this.font.split(Component.literal(m.text()), bubbleMaxW()).size() * 10 + 10 + 4;
        }
        return h;
    }

    private void drawMessages(GuiGraphics graphics) {
        int top = msgTop();
        int bottom = msgBottom();
        int view = bottom - top;
        int total = totalHeight();
        int maxScroll = Math.max(0, total - view);
        chatScroll = Math.max(0, Math.min(maxScroll, chatScroll));
        int y = total > view ? bottom - total + chatScroll : top;
        graphics.fill(rightX(), top - 2, rightX() + rightW(), bottom + 2, 0x33000000);
        graphics.enableScissor(rightX(), top, rightX() + rightW(), bottom);
        if (msgs.isEmpty()) {
            graphics.drawString(this.font, Lang.tr("friends.nomsgs", "No messages yet."), rightX() + 6, top + 6, Theme.MUTED);
        }
        for (Msg m : msgs) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(m.text()), bubbleMaxW());
            int w = 0;
            for (FormattedCharSequence l : lines) {
                w = Math.max(w, this.font.width(l));
            }
            w += 10;
            int h = lines.size() * 10 + 10;
            int x = m.mine() ? rightX() + rightW() - w - 6 : rightX() + 6;
            if (y + h >= top && y <= bottom) {
                graphics.fill(x, y, x + w, y + h, m.mine() ? 0xCC1F6B3F : 0xCC2C322F);
                int ty = y + 5;
                for (FormattedCharSequence l : lines) {
                    graphics.drawString(this.font, l, x + 5, ty, Theme.TEXT);
                    ty += 10;
                }
            }
            y += h + 4;
        }
        graphics.disableScissor();
    }

    // --- zakladka 2: dodawanie, zaproszenia ---

    private void drawAddTab(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = leftX();
        int top = contentTop();
        graphics.drawString(this.font, Lang.tr("friends.addtitle", "Add by nickname"), x, top, Theme.MUTED);
        nickBox.render(graphics, mouseX, mouseY, delta);
        int bx = x + LEFT_W - 56;
        Ui.button(graphics, bx, top + 14, 56, 18, Lang.tr("friends.add", "Add"),
                Ui.inRect(mouseX, mouseY, bx, top + 14, 56, 18));
        graphics.drawString(this.font, Lang.tr("friends.addnote", "They don't need Nenko Client."), x, top + 38, Theme.MUTED);
        if (!info.isEmpty()) {
            String shown = info;
            while (shown.length() > 1 && this.font.width(shown) > LEFT_W) {
                shown = shown.substring(0, shown.length() - 1);
            }
            graphics.drawString(this.font, shown, x, top + 52, infoColor);
        }

        // zaproszenia po prawej
        List<Row> rows = addRows();
        int listTop = top;
        int bottom = contentBottom();
        int total = 0;
        for (Row r : rows) {
            total += rowHeight(r);
        }
        addScroll = Math.max(0, Math.min(Math.max(0, total - (bottom - listTop)), addScroll));
        int w = rightW();
        graphics.enableScissor(rightX(), listTop, rightX() + w, bottom);
        int y = listTop - addScroll;
        for (Row r : rows) {
            int h = rowHeight(r) - 2;
            if (y + h >= listTop && y <= bottom) {
                drawAddRow(graphics, r, rightX(), y, w, mouseX, mouseY, listTop, bottom);
            }
            y += h + 2;
        }
        graphics.disableScissor();
    }

    private void drawAddRow(GuiGraphics graphics, Row r, int x, int y, int w, int mouseX, int mouseY, int top, int bottom) {
        if (r.kind() == Kind.HEADER) {
            graphics.drawString(this.font, r.title(), x + 2, y + 4, Theme.MUTED);
            return;
        }
        boolean hov = Ui.inRect(mouseX, mouseY, x, y, w, ROW_H) && mouseY >= top && mouseY < bottom;
        Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, x, y, w, ROW_H);
        String name = r.title();
        int maxW = w - 16 - (r.kind() == Kind.INCOMING ? SMALL * 2 + 14 : SMALL + 10);
        while (name.length() > 1 && this.font.width(name) > maxW) {
            name = name.substring(0, name.length() - 1);
        }
        graphics.drawString(this.font, name, x + 8, y + 7, Theme.TEXT);
        if (r.kind() == Kind.INCOMING) {
            Ui.button(graphics, x + w - SMALL * 2 - 8, y + 2, SMALL, SMALL, "+",
                    Ui.inRect(mouseX, mouseY, x + w - SMALL * 2 - 8, y + 2, SMALL, SMALL));
        }
        Ui.button(graphics, x + w - SMALL - 4, y + 2, SMALL, SMALL, "x",
                Ui.inRect(mouseX, mouseY, x + w - SMALL - 4, y + 2, SMALL, SMALL));
    }

    // ---------- myszka / klawisze ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            for (int i = 0; i < 2; i++) {
                if (Ui.inRect(mx, my, tabX(i), tabY(), TAB_W, 22)) {
                    setTab(i);
                    return true;
                }
            }
            if (NenkoNet.isConnected()) {
                if (tab == 0 && clickFriendsTab(mx, my)) {
                    return true;
                }
                if (tab == 1 && clickAddTab(mx, my)) {
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickFriendsTab(double mx, double my) {
        List<NenkoNet.Friend> friends = sortedFriends();
        int top = contentTop();
        if (my >= top && my < contentBottom() && mx >= leftX() && mx < leftX() + LEFT_W) {
            for (int i = 0; i < friends.size(); i++) {
                int y = top + i * (ROW_H + 2) - listScroll;
                if (Ui.inRect(mx, my, leftX(), y, LEFT_W, ROW_H)) {
                    select(friends.get(i).uuid());
                    return true;
                }
            }
        }
        NenkoNet.Friend f = selectedFriend();
        if (f == null) {
            return false;
        }
        if (Ui.inRect(mx, my, removeX(), contentTop() + 2, 104, 18)) {
            boolean armed = removeArmed != 0 && System.currentTimeMillis() - removeArmed < 3000;
            if (armed) {
                act("/friends/remove", f.uuid());
                selected = null;
                NenkoNet.setChatOpen(null);
                removeArmed = 0;
            } else {
                removeArmed = System.currentTimeMillis();
            }
            return true;
        }
        int sx = rightX() + rightW() - sendW();
        if (Ui.inRect(mx, my, sx, contentBottom() - 20, sendW(), 18)) {
            sendMessage();
            return true;
        }
        return false;
    }

    private boolean clickAddTab(double mx, double my) {
        int top = contentTop();
        int bx = leftX() + LEFT_W - 56;
        if (Ui.inRect(mx, my, bx, top + 14, 56, 18)) {
            sendRequest();
            return true;
        }
        if (my < top || my >= contentBottom() || mx < rightX()) {
            return false;
        }
        int w = rightW();
        int y = top - addScroll;
        for (Row r : addRows()) {
            int h = rowHeight(r) - 2;
            if (r.kind() != Kind.HEADER && Ui.inRect(mx, my, rightX(), y, w, h)) {
                if (r.kind() == Kind.INCOMING && Ui.inRect(mx, my, rightX() + w - SMALL * 2 - 8, y + 2, SMALL, SMALL)) {
                    act("/friends/accept", r.friend().uuid());
                } else if (Ui.inRect(mx, my, rightX() + w - SMALL - 4, y + 2, SMALL, SMALL)) {
                    act("/friends/remove", r.friend().uuid());
                }
                return true;
            }
            y += h + 2;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean enter = event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER;
        if (enter && tab == 1 && nickBox.isFocused()) {
            sendRequest();
            return true;
        }
        if (enter && tab == 0 && chatBox.isFocused()) {
            sendMessage();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) Math.signum(scrollY) * 16;
        if (tab == 0) {
            if (mouseX < rightX()) {
                listScroll = Math.max(0, listScroll - step);
            } else {
                chatScroll = Math.max(0, chatScroll + step);
            }
        } else if (mouseX >= rightX()) {
            addScroll = Math.max(0, addScroll - step);
        }
        return true;
    }

    @Override
    public void onClose() {
        NenkoNet.setChatOpen(null);
        Minecraft.getInstance().setScreen(new ClickGuiScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
