package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Profiles;
import pl.nenko.client.Theme;
import pl.nenko.client.module.Module;

import java.util.List;

/**
 * Profile wlasne: po lewej lista profili, po prawej nazwa wybranego profilu, przyciski
 * (aktywuj / usun) i lista naszych funkcji z przelacznikami dla tego profilu.
 * Okno jest mniejsze niz menu waypointow, ale wyraznie wieksze niz zwykle menu.
 */
public class ProfilesScreen extends Screen {
    private static final int PAD = 12;
    private static final int LEFT_W = 150;
    private static final int ROW_H = 22;
    private static final int GAP = 4;
    private static final int BTN_W = 78;

    private Profiles.Profile sel = Profiles.active();
    private EditBox nameBox;
    private int nameColor = 0xFFFFFFFF;
    private boolean syncing;
    private int profileScroll;
    private int moduleScroll;
    private long deleteArmed;

    private final Screen parent;

    public ProfilesScreen() {
        this(null);
    }

    public ProfilesScreen(Screen parent) {
        super(Component.literal("Profiles"));
        this.parent = parent;
    }

    // ---------- uklad ----------

    private int px() {
        return Math.max(8, this.width / 8);
    }

    private int py() {
        return Math.max(6, this.height / 9);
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

    private int listTop() {
        return py() + 44;
    }

    private int newBtnY() {
        return py() + ph() - PAD - 20;
    }

    private int listBottom() {
        return newBtnY() - 8;
    }

    private int rightX() {
        return leftX() + LEFT_W + PAD;
    }

    private int rightW() {
        return px() + pw() - PAD - rightX();
    }

    private int gridTop() {
        return py() + 88;
    }

    private int gridBottom() {
        return py() + ph() - PAD;
    }

    private int cols() {
        return Math.max(1, (rightW() + GAP) / (200 + GAP));
    }

    private int cellW() {
        return (rightW() - (cols() - 1) * GAP) / cols();
    }

    private List<Module> modules() {
        return NenkoClient.MODULES.getModules();
    }

    private int moduleRows() {
        return (modules().size() + cols() - 1) / cols();
    }

    private int maxModuleScroll() {
        int content = moduleRows() * (ROW_H + GAP);
        return Math.max(0, content - (gridBottom() - gridTop()));
    }

    private int maxProfileScroll() {
        int content = Profiles.list().size() * (ROW_H + GAP);
        return Math.max(0, content - (listBottom() - listTop()));
    }

    private int activateX() {
        return rightX() + rightW() - BTN_W * 2 - GAP;
    }

    private int deleteX() {
        return rightX() + rightW() - BTN_W;
    }

    private int boxY() {
        return py() + 46;
    }

    // ---------- init ----------

    @Override
    protected void init() {
        nameBox = new EditBox(this.font, rightX(), boxY(), Math.max(40, activateX() - GAP - rightX()), 18,
                Component.literal("Name"));
        nameBox.setMaxLength(24);
        nameBox.setResponder(value -> {
            if (!syncing && sel != null) {
                Profiles.rename(sel, value);
                nameColor = Profiles.canRename(sel, value) ? 0xFFFFFFFF : 0xFFFF5555;
            }
        });
        this.addRenderableWidget(nameBox);
        syncName();
    }

    private void syncName() {
        if (nameBox == null) {
            return;
        }
        syncing = true;
        nameBox.setValue(sel == null ? "" : sel.name);
        nameColor = 0xFFFFFFFF;
        syncing = false;
    }

    private void select(Profiles.Profile p) {
        sel = p;
        moduleScroll = 0;
        deleteArmed = 0;
        syncName();
    }

    // ---------- rysowanie ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        int px = px();
        int py = py();
        Ui.draw9(graphics, Ui.PANEL, px, py, pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw(), ph());

        Ui.text(graphics, Lang.tr("ui.profiles", "Profiles"), px + PAD, py + 12, 2.0f, Theme.TEXT);

        drawList(graphics, mouseX, mouseY);

        if (sel != null) {
            NenkoFont.draw(graphics, this.font, Lang.tr("profile.name", "Name"), rightX(), py + 34, Theme.MUTED);
            boolean isActive = Profiles.isActive(sel);
            boolean hovAct = !isActive && Ui.inRect(mouseX, mouseY, activateX(), boxY(), BTN_W, 18);
            if (isActive) {
                Ui.draw9(graphics, Ui.BTN, activateX(), boxY(), BTN_W, 18);
                Ui.draw9(graphics, Ui.TILE_O_ON, activateX(), boxY(), BTN_W, 18);
                Ui.centeredText(graphics, Lang.tr("profile.active", "Active"), activateX() + BTN_W / 2, boxY() + 5, 1.0f,
                        Theme.ACCENT);
            } else {
                Ui.button(graphics, activateX(), boxY(), BTN_W, 18, Lang.tr("profile.activate", "Activate"), hovAct);
            }
            boolean canDelete = Profiles.list().size() > 1;
            if (canDelete) {
                Ui.button(graphics, deleteX(), boxY(), BTN_W, 18,
                        Lang.tr("profile.delete", "Delete"),
                        Ui.inRect(mouseX, mouseY, deleteX(), boxY(), BTN_W, 18));
            } else {
                Ui.draw9(graphics, Ui.BTN, deleteX(), boxY(), BTN_W, 18);
                String delete = Lang.tr("profile.delete", "Delete");
                if (!Ui.iconText(graphics, delete, deleteX(), boxY(), BTN_W, 18, 1f, Theme.OFF)) {
                    Ui.centeredText(graphics, delete, deleteX() + BTN_W / 2, boxY() + 5, 1.0f, Theme.OFF);
                }
            }

            NenkoFont.draw(graphics, this.font, Lang.tr("profile.modules", "Modules in this profile"), rightX(),
                    py + 74, Theme.MUTED);
            drawModules(graphics, mouseX, mouseY);
        }
        NenkoFont.field(graphics, this.font, nameBox, "", nameColor);
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftX();
        int top = listTop();
        int bottom = listBottom();
        graphics.enableScissor(x, top, x + LEFT_W, bottom);
        List<Profiles.Profile> list = Profiles.list();
        for (int i = 0; i < list.size(); i++) {
            Profiles.Profile p = list.get(i);
            int y = top + i * (ROW_H + GAP) - profileScroll;
            if (y + ROW_H < top || y > bottom) {
                continue;
            }
            boolean hov = Ui.inRect(mouseX, mouseY, x, y, LEFT_W, ROW_H) && mouseY >= top && mouseY < bottom;
            Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, x, y, LEFT_W, ROW_H);
            if (p == sel) {
                Ui.draw9(graphics, Ui.TILE_O_ON, x, y, LEFT_W, ROW_H);
            }
            boolean act = Profiles.isActive(p);
            String name = p.name;
            int maxW = LEFT_W - 16 - (act ? 8 : 0);
            while (name.length() > 1 && NenkoFont.width(this.font, name) > maxW) {
                name = name.substring(0, name.length() - 1);
            }
            NenkoFont.draw(graphics, this.font, name, x + 8, y + 7, p == sel ? Theme.ACCENT : Theme.TEXT);
            if (act) {
                graphics.fill(x + LEFT_W - 14, y + 8, x + LEFT_W - 8, y + 14, Theme.ACCENT);
            }
        }
        graphics.disableScissor();
        Ui.button(graphics, x, newBtnY(), LEFT_W, 20, "+ " + Lang.tr("profile.create", "New profile"),
                Ui.inRect(mouseX, mouseY, x, newBtnY(), LEFT_W, 20));
    }

    private void drawModules(GuiGraphics graphics, int mouseX, int mouseY) {
        int top = gridTop();
        int bottom = gridBottom();
        int cw = cellW();
        List<Module> mods = modules();
        graphics.enableScissor(rightX(), top, rightX() + rightW(), bottom);
        for (int i = 0; i < mods.size(); i++) {
            Module m = mods.get(i);
            int x = rightX() + (i % cols()) * (cw + GAP);
            int y = top + (i / cols()) * (ROW_H + GAP) - moduleScroll;
            if (y + ROW_H < top || y > bottom) {
                continue;
            }
            boolean on = Profiles.isModuleEnabled(sel, m);
            boolean hov = Ui.inRect(mouseX, mouseY, x, y, cw, ROW_H) && mouseY >= top && mouseY < bottom;
            Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, x, y, cw, ROW_H);
            if (on) {
                Ui.draw9(graphics, Ui.TILE_O_ON, x, y, cw, ROW_H);
            }
            Icons.draw(graphics, m.getId(), x + 6, y + 4, 14, on ? Theme.ACCENT : Theme.OFF);
            String name = m.getName();
            int maxW = cw - 26 - 40 - 12;
            while (name.length() > 1 && NenkoFont.width(this.font, name) > maxW) {
                name = name.substring(0, name.length() - 1);
            }
            NenkoFont.draw(graphics, this.font, name, x + 26, y + 7, Theme.TEXT);
            Ui.toggle(graphics, x + cw - 40 - 6, y + (ROW_H - 14) / 2, 40, 14, on);
        }
        graphics.disableScissor();
    }

    // ---------- myszka ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();

            // nowy profil
            if (Ui.inRect(mx, my, leftX(), newBtnY(), LEFT_W, 20)) {
                select(Profiles.create());
                profileScroll = maxProfileScroll();
                return true;
            }
            // lista profili
            if (my >= listTop() && my < listBottom() && mx >= leftX() && mx < leftX() + LEFT_W) {
                List<Profiles.Profile> list = Profiles.list();
                for (int i = 0; i < list.size(); i++) {
                    int y = listTop() + i * (ROW_H + GAP) - profileScroll;
                    if (Ui.inRect(mx, my, leftX(), y, LEFT_W, ROW_H)) {
                        select(list.get(i));
                        return true;
                    }
                }
            }
            if (sel != null) {
                if (!Profiles.isActive(sel) && Ui.inRect(mx, my, activateX(), boxY(), BTN_W, 18)) {
                    Profiles.activate(sel);
                    return true;
                }
                if (Profiles.list().size() > 1 && Ui.inRect(mx, my, deleteX(), boxY(), BTN_W, 18)) {
                    final String delName = sel.name;
                    final var delSel = sel;
                    net.minecraft.client.Minecraft.getInstance().setScreen(new ConfirmScreen(this,
                            Lang.tr("profile.deletetitle", "Delete profile?"),
                            Ui.ellipsize(this.font, delName, 200) + " " + Lang.tr("profile.deletemsg", "will be deleted."),
                            Lang.tr("profile.delete", "Delete"), () -> {
                                Profiles.delete(delSel);
                                select(Profiles.active());
                            }));
                    return true;
                }
                // przelaczniki funkcji
                if (my >= gridTop() && my < gridBottom()) {
                    List<Module> mods = modules();
                    for (int i = 0; i < mods.size(); i++) {
                        int x = rightX() + (i % cols()) * (cellW() + GAP);
                        int y = gridTop() + (i / cols()) * (ROW_H + GAP) - moduleScroll;
                        if (Ui.inRect(mx, my, x, y, cellW(), ROW_H)) {
                            Module m = mods.get(i);
                            Profiles.setModuleEnabled(sel, m, !Profiles.isModuleEnabled(sel, m));
                            return true;
                        }
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = (int) -Math.signum(scrollY) * 16;
        if (mouseX < rightX()) {
            profileScroll = Math.max(0, Math.min(maxProfileScroll(), profileScroll + step));
        } else {
            moduleScroll = Math.max(0, Math.min(maxModuleScroll(), moduleScroll + step));
        }
        return true;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
