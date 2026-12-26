package pl.nenko.client.gui;

import pl.nenko.client.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Theme;
import pl.nenko.client.module.impl.WaypointModule;
import pl.nenko.client.module.Waypoint;
import pl.nenko.client.module.WaypointStyle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Duze menu waypointow: po lewej lista (z przelacznikiem widocznosci), po prawej edycja wybranego waypointu
 * (nazwa, wspolrzedne, wymiar, kolor, ikona z dowolnego przedmiotu), na dole dodawanie i usuwanie.
 */
public class WaypointScreen extends Screen {
    private static final int ROW_H = 26;
    private static final String[] DIM_IDS = {"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};
    private static final String[] DIM_NAMES = {"Overworld", "Nether", "End"};
    private static final String[] CURATED = {"compass", "recovery_compass", "red_bed", "chest", "ender_chest",
            "barrel", "crafting_table", "furnace", "anvil", "enchanting_table", "brewing_stand", "beacon",
            "diamond", "emerald", "gold_ingot", "iron_ingot", "netherite_ingot", "coal", "redstone",
            "ender_pearl", "ender_eye", "nether_star", "totem_of_undying", "elytra", "diamond_pickaxe",
            "diamond_sword", "bow", "shield", "tnt", "obsidian", "spawner", "lodestone", "map", "spyglass",
            "oak_sapling", "wheat", "bread", "golden_apple", "oak_log", "grass_block", "water_bucket",
            "lava_bucket", "oak_boat", "saddle", "name_tag", "bell", "campfire", "lantern"};

    private record IconEntry(Item item, String lowerName, ItemStack stack) {
    }

    private static List<IconEntry> allIcons;

    private final boolean fromMenu;
    private final WaypointModule module = WaypointModule.get();
    private Waypoint selected;
    private boolean confirmDelete;
    /** Kiedy (ms) zaczelo sie przytrzymywanie kosza (0 = nie trzymasz) i czy okno potwierdzenia jest otwarte. */
    private long holdStart;
    private boolean confirmAll;
    /** Kreator: duzy podglad waypointu na srodku ekranu z narzedziami na dole (jak edytor HUD). */
    private boolean creator;
    /** Wybrana czesc znacznika w kreatorze (WaypointModule.PART_*; 0 = nic), przeciagany uchwyt i menu "Add". */
    private int selPart;
    private int dragPart;
    private boolean addOpen;
    /** Waypoint edytowany w kreatorze (wybrany waypoint albo roboczy podglad stylu) i edytowany styl (null = zwykly waypoint). */
    private Waypoint target;
    private WaypointStyle editingStyle;
    /** Okno stylow: otwarte, zaznaczony styl, przewiniecie listy, potwierdzenie usuniecia. */
    private boolean stylesOpen;
    private int styleSel;
    private int styleScroll;
    private boolean confirmStyleDelete;
    private static final long HOLD_MS = 1000;
    private int listScroll;

    private EditBox nameBox;
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private EditBox nearBox;
    private EditBox sizeBox;
    private EditBox searchBox;
    private boolean syncing;
    private final ColorPopup colorPopup = new ColorPopup();

    private boolean pickingIcon;
    private List<IconEntry> results = new ArrayList<>();
    private int iconScroll;

    private final Screen parent;

    public WaypointScreen(boolean fromMenu) {
        this(fromMenu, null);
    }

    public WaypointScreen(boolean fromMenu, Screen parent) {
        super(Component.literal("Waypoints"));
        this.fromMenu = fromMenu;
        this.parent = parent;
    }

    /** X przycisku-zebatki w prawym gornym rogu. */
    private int hx(int index) {
        return px() + pw() - 34 - index * 26;
    }

    /** Zakladki u gory: 0 = Waypoints, 1 = Styles. */
    private int tabX(int index) {
        return px() + 166 + index * 88;
    }

    private int tabW(int index) {
        return index == 0 ? 84 : 64;
    }

    /** Pasek przyciskow-ikon nad lista waypointow (po lewej): 0 dodaj, 1 ukryj/pokaz, 2 usun wszystkie. */
    private int tbX(int index) {
        return listX() + index * 26;
    }

    private int tbY() {
        return py() + 40;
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

    private int listX() {
        return px() + 12;
    }

    private int listW() {
        return Math.max(150, (int) (pw() * 0.38));
    }

    private int rightX() {
        return listX() + listW() + 14;
    }

    private int rightW() {
        return px() + pw() - 12 - rightX();
    }

    private int listTop() {
        return py() + 66;
    }

    private int listBottom() {
        return py() + ph() - 42;
    }

    private int editTop() {
        return py() + 46;
    }

    private int bottomY() {
        return py() + ph() - 32;
    }

    // popup wyboru ikony
    private static final int POP_W = 292;
    private static final int POP_H = 216;
    private static final int CELL = 28;
    private static final int COLS = 9;
    private static final int ROWS = 5;

    private int popX() {
        return (this.width - POP_W) / 2;
    }

    private int popY() {
        return (this.height - POP_H) / 2;
    }

    private int gridX() {
        return popX() + (POP_W - COLS * CELL) / 2;
    }

    private int gridY() {
        return popY() + 52;
    }

    // ---------- init ----------

    @Override
    protected void init() {
        int bw = (rightW() - 8) / 3;
        nameBox = new EditBox(this.font, rightX(), editTop() + 34, rightW(), 18, Component.literal("Name"));
        nameBox.setMaxLength(32);
        nameBox.setResponder(value -> {
            if (!syncing && cur() != null) {
                cur().name = value;
            }
        });
        xBox = coordBox(rightX(), editTop() + 68, bw, 0);
        yBox = coordBox(rightX() + bw + 4, editTop() + 68, bw, 1);
        zBox = coordBox(rightX() + (bw + 4) * 2, editTop() + 68, bw, 2);
        nearBox = new EditBox(this.font, rightX() + rightW() - 36 - 6 - 40, editTop() + 189, 40, 18, Component.literal("Distance"));
        nearBox.setMaxLength(3);
        nearBox.setFilter(value -> value.matches("\\d*"));
        nearBox.setResponder(value -> {
            if (syncing || selected == null) {
                return;
            }
            try {
                selected.nearDistance = Math.max(1, Math.min(500, Integer.parseInt(value)));
            } catch (NumberFormatException ignored) {
                // puste pole - zostaje stara wartosc
            }
        });
        sizeBox = new EditBox(this.font, rightX() + (rightW() - 10) / 2 + 10, editTop() + 129, 50, 18, Component.literal("Size"));
        sizeBox.setMaxLength(3);
        sizeBox.setFilter(value -> value.matches("\\d*"));
        sizeBox.setResponder(value -> {
            if (syncing || selected == null) {
                return;
            }
            try {
                selected.size = Math.max(25, Math.min(800, Integer.parseInt(value)));
            } catch (NumberFormatException ignored) {
                // puste pole - zostaje stara wartosc
            }
        });
        searchBox = new EditBox(this.font, popX() + (POP_W - 252) / 2, popY() + 26, 252, 18, Component.literal("Search"));
        searchBox.setHint(Component.literal(Lang.t("Search items...")));
        searchBox.setMaxLength(32);
        searchBox.setResponder(value -> {
            iconScroll = 0;
            rebuildResults(value);
        });
        this.addRenderableWidget(nameBox);
        this.addRenderableWidget(xBox);
        this.addRenderableWidget(yBox);
        this.addRenderableWidget(zBox);
        this.addRenderableWidget(nearBox);
        this.addRenderableWidget(sizeBox);
        this.addWidget(searchBox);
        rebuildResults("");
        refreshBoxes();
    }

    private EditBox coordBox(int x, int y, int w, int axis) {
        EditBox box = new EditBox(this.font, x, y, w, 18, Component.literal(String.valueOf("XYZ".charAt(axis))));
        box.setMaxLength(9);
        box.setFilter(value -> value.matches("-?\\d*"));
        box.setResponder(value -> {
            if (syncing || selected == null) {
                return;
            }
            try {
                int number = Integer.parseInt(value);
                if (axis == 0) {
                    selected.x = number;
                } else if (axis == 1) {
                    selected.y = number;
                } else {
                    selected.z = number;
                }
            } catch (NumberFormatException ignored) {
                // puste albo sam minus - zostaje stara wartosc
            }
        });
        return box;
    }

    /** Ustawia zawartosc pol wg wybranego waypointu i pokazuje/chowa pola edycji. */
    private void refreshBoxes() {
        syncing = true;
        boolean editing = cur() != null && !pickingIcon && !stylesOpen;
        boolean panel = editing && !creator;
        nameBox.visible = editing;
        nameBox.active = editing;
        xBox.visible = panel;
        xBox.active = panel;
        yBox.visible = panel;
        yBox.active = panel;
        zBox.visible = panel;
        zBox.active = panel;
        nearBox.visible = panel;
        nearBox.active = panel;
        sizeBox.visible = panel;
        sizeBox.active = panel;
        if (creator) {
            nameBox.setX(toolX() + 12);
            nameBox.setY(toolY() + 10);
            nameBox.setWidth(toolW() - 24);
        } else {
            nameBox.setX(rightX());
            nameBox.setY(editTop() + 34);
            nameBox.setWidth(rightW());
        }
        searchBox.visible = pickingIcon;
        searchBox.active = pickingIcon;
        if (cur() != null) {
            nameBox.setValue(cur().name);
        }
        if (selected != null) {
            xBox.setValue(String.valueOf(selected.x));
            yBox.setValue(String.valueOf(selected.y));
            zBox.setValue(String.valueOf(selected.z));
            nearBox.setValue(String.valueOf(selected.nearDistance));
            sizeBox.setValue(String.valueOf(selected.size));
        }
        syncing = false;
    }

    /** Waypoint, ktorego dotycza pola edycji: w kreatorze edytowany cel, poza nim wybrany z listy. */
    private Waypoint cur() {
        return creator && target != null ? target : selected;
    }

    private void select(Waypoint waypoint) {
        selected = waypoint;
        confirmDelete = false;
        refreshBoxes();
    }

    // ---------- ikony przedmiotow ----------

    private static List<IconEntry> allIcons() {
        if (allIcons == null) {
            allIcons = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                ItemStack stack = item.getDefaultInstance();
                if (stack.isEmpty()) {
                    continue;
                }
                allIcons.add(new IconEntry(item, stack.getHoverName().getString().toLowerCase(Locale.ROOT), stack));
            }
        }
        return allIcons;
    }

    private void rebuildResults(String query) {
        results = new ArrayList<>();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            for (String id : CURATED) {
                ItemStack stack = Waypoint.resolve(id);
                if (!stack.isEmpty()) {
                    results.add(new IconEntry(stack.getItem(), id, stack));
                }
            }
            return;
        }
        for (IconEntry entry : allIcons()) {
            if (entry.lowerName().contains(needle)) {
                results.add(entry);
                if (results.size() >= 300) {
                    break;
                }
            }
        }
    }

    private void openIconPicker() {
        pickingIcon = true;
        searchBox.setValue("");
        iconScroll = 0;
        rebuildResults("");
        refreshBoxes();
        this.setFocused(searchBox);
    }

    private void closeIconPicker() {
        pickingIcon = false;
        refreshBoxes();
    }

    // ---------- rysowanie ----------

    private int maxListScroll() {
        return Math.max(0, module.forWorld().size() * ROW_H - (listBottom() - listTop()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (creator && target != null) {
            renderCreator(graphics, mouseX, mouseY, delta);
            return;
        }
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        int px = px();
        int py = py();
        Ui.draw9(graphics, Ui.PANEL, px, py, pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw(), ph());
        pl.nenko.client.Icons.draw(graphics, "waypoints", px + 14, py + 12, 22, Theme.ACCENT);
        Ui.text(graphics, "Waypoints", px + 42, py + 13, 2.0f, Theme.TEXT);

        String tip = null;
        // zakladki: Waypoints / Styles
        String[] tabNames = {"Waypoints", "Styles"};
        for (int i = 0; i < 2; i++) {
            boolean active = (i == 1) == stylesOpen;
            Ui.button(graphics, tabX(i), py + 11, tabW(i), 20, tabNames[i],
                    Ui.inRect(mouseX, mouseY, tabX(i), py + 11, tabW(i), 20));
            if (active) {
                Ui.draw9(graphics, Ui.TILE_O_ON, tabX(i), py + 11, tabW(i), 20);
            }
        }
        // zebatka w rogu: ustawienia funkcji (bindy)
        boolean gearOver = Ui.inRect(mouseX, mouseY, hx(0), py + 10, 22, 22);
        Ui.draw9(graphics, gearOver ? Ui.BTN_HOVER : Ui.BTN, hx(0), py + 10, 22, 22);
        Ui.draw9(graphics, gearOver ? Ui.BTN_O_HOVER : Ui.BTN_O, hx(0), py + 10, 22, 22);
        pl.nenko.client.Icons.drawUi(graphics, "gear", hx(0) + 3, py + 13, 16, Theme.TEXT);
        if (gearOver) {
            tip = Lang.t("Settings");
        }

        int backX = px + pw() - 12 - 80;
        if (stylesOpen) {
            drawStylesTab(graphics, mouseX, mouseY);
        } else {
            // pasek ikon po lewej, nad lista: dodaj, ukryj/pokaz, usun wszystkie
            for (int i = 0; i < 3; i++) {
                int bx = tbX(i);
                int by = tbY();
                boolean over = Ui.inRect(mouseX, mouseY, bx, by, 22, 22);
                Ui.draw9(graphics, over ? Ui.BTN_HOVER : Ui.BTN, bx, by, 22, 22);
                Ui.draw9(graphics, over ? Ui.BTN_O_HOVER : Ui.BTN_O, bx, by, 22, 22);
                if (i == 0) {
                    pl.nenko.client.Icons.drawUi(graphics, "plus", bx + 3, by + 3, 16, Theme.TEXT);
                    if (over) {
                        tip = Lang.t("Add waypoint here");
                    }
                } else if (i == 1) {
                    // widoczne = otwarte oko (ta sama ikona co Free Look), ukryte = zamkniete oko
                    if (module.isHidden()) {
                        pl.nenko.client.Icons.drawUi(graphics, "eye_closed", bx + 3, by + 3, 16, Theme.ACCENT);
                    } else {
                        pl.nenko.client.Icons.draw(graphics, "freelook", bx + 3, by + 3, 16, Theme.TEXT);
                    }
                    if (over) {
                        tip = module.isHidden() ? Lang.t("Show waypoints") : Lang.t("Hide waypoints");
                    }
                } else {
                    // podczas przytrzymania ikona jest stopniowo zakrywana ciemna warstwa od lewej do prawej
                    float progress = holdStart == 0 ? 0f
                            : Math.min(1f, (System.currentTimeMillis() - holdStart) / (float) HOLD_MS);
                    pl.nenko.client.Icons.drawUi(graphics, "trash", bx + 3, by + 3, 16, Theme.TEXT);
                    if (progress > 0f) {
                        graphics.enableScissor(bx + 3, by + 3, bx + 3 + Math.round(16 * progress), by + 19);
                        pl.nenko.client.Icons.drawUi(graphics, "trash", bx + 3, by + 3, 16, 0xFF15151C);
                        graphics.disableScissor();
                    }
                    if (holdStart != 0) {
                        if (!over) {
                            holdStart = 0;
                        } else if (progress >= 1f) {
                            holdStart = 0;
                            confirmAll = true;
                        }
                    }
                    if (over) {
                        tip = Lang.t("Hold to delete all");
                    }
                }
            }

            drawList(graphics, mouseX, mouseY);
            drawEditor(graphics, mouseX, mouseY);

            // dol: edytor, usuwanie wybranego
            if (selected != null) {
                int delX = backX - 8 - 90;
                int editX = delX - 8 - 80;
                Ui.button(graphics, editX, bottomY(), 80, 20, Lang.t("Editor"),
                        Ui.inRect(mouseX, mouseY, editX, bottomY(), 80, 20));
                Ui.button(graphics, delX, bottomY(), 90, 20,
                        selected.locked ? Lang.t("Locked") : confirmDelete ? Lang.t("Confirm?") : Lang.t("Delete"),
                        !selected.locked && (Ui.inRect(mouseX, mouseY, delX, bottomY(), 90, 20) || confirmDelete));
            }
        }
        Ui.button(graphics, backX, bottomY(), 80, 20, fromMenu ? Lang.t("Back") : Lang.t("Close"),
                Ui.inRect(mouseX, mouseY, backX, bottomY(), 80, 20));

        // pola tekstowe (widoczne tylko podczas edycji; pole wyszukiwania rysuje okno wyboru ikony)
        nameBox.render(graphics, mouseX, mouseY, delta);
        xBox.render(graphics, mouseX, mouseY, delta);
        yBox.render(graphics, mouseX, mouseY, delta);
        zBox.render(graphics, mouseX, mouseY, delta);
        nearBox.render(graphics, mouseX, mouseY, delta);
        sizeBox.render(graphics, mouseX, mouseY, delta);
        if (pickingIcon) {
            drawIconPicker(graphics, mouseX, mouseY);
        }
        if (confirmAll) {
            drawConfirmAll(graphics, mouseX, mouseY);
        } else if (colorPopup.isOpen()) {
            colorPopup.render(graphics, this.font, this.width, this.height, mouseX, mouseY);
        } else if (tip != null && !pickingIcon && !confirmAll) {
            int tw = NenkoFont.width(this.font, tip);
            int tx = Math.min(mouseX + 8, this.width - tw - 8);
            graphics.fill(tx - 3, mouseY + 8, tx + tw + 3, mouseY + 21, 0xEE101018);
            NenkoFont.draw(graphics, this.font, tip, tx, mouseY + 11, Theme.TEXT);
        }
    }

    // ---------- kreator ----------

    private int toolW() {
        return Math.min(this.width - 16, 400);
    }

    private int toolH() {
        return 112;
    }

    private int toolX() {
        return (this.width - toolW()) / 2;
    }

    private int toolY() {
        return this.height - toolH() - 10;
    }

    /** Srodek podgladu (nad panelem narzedzi). */
    private int previewY() {
        return toolY() / 2;
    }

    private void startCreator() {
        selPart = 0;
        dragPart = 0;
        addOpen = false;
        creator = true;
        target = selected;
        editingStyle = null;
        confirmDelete = false;
        refreshBoxes();
        this.setFocused(nameBox);
    }

    /** Kreator stylu: edycja wygladu stylu na roboczym waypoincie na srodku ekranu. */
    private void startStyleCreator(WaypointStyle style) {
        stylesOpen = false;
        selPart = 0;
        dragPart = 0;
        addOpen = false;
        editingStyle = style;
        target = style.toWaypoint();
        creator = true;
        confirmDelete = false;
        refreshBoxes();
        this.setFocused(nameBox);
    }

    private void exitCreator() {
        if (editingStyle != null) {
            // zapis stylu: nazwa (unikalna) i wyglad z roboczego waypointu
            String name = target.name.trim().isEmpty() ? editingStyle.name : target.name.trim();
            editingStyle.name = name;
            editingStyle.copyLookFrom(target);
            editingStyle = null;
            stylesOpen = true;
            confirmStyleDelete = false;
        }
        creator = false;
        target = null;
        confirmDelete = false;
        refreshBoxes();
        module.save();
    }

    private static final int STEP_W = 16;

    /** Rysuje [-] wartosc [+] i zwraca nic; polozenie przyciskow wyznaczaja stepMinusX/stepPlusX. */
    private void drawStepper(GuiGraphics graphics, int x, int y, String label, int value, int mouseX, int mouseY) {
        NenkoFont.draw(graphics, this.font, label, x, y + 4, Theme.MUTED);
        int mx = stepMinusX(x);
        int px = stepPlusX(x);
        Ui.button(graphics, mx, y, STEP_W, STEP_W, "-", Ui.inRect(mouseX, mouseY, mx, y, STEP_W, STEP_W));
        String text = value + "%";
        NenkoFont.draw(graphics, this.font, text, mx + STEP_W + 3 + (36 - NenkoFont.width(this.font, text)) / 2, y + 4, Theme.TEXT);
        Ui.button(graphics, px, y, STEP_W, STEP_W, "+", Ui.inRect(mouseX, mouseY, px, y, STEP_W, STEP_W));
    }

    private int stepMinusX(int x) {
        return x + 62;
    }

    private int stepPlusX(int x) {
        return x + 62 + STEP_W + 3 + 36 + 3;
    }

    private static final int HANDLE = 8;
    private static final int GRAB = 7;
    private static final int CLOSE = 12;
    private static final int[] PARTS = {WaypointModule.PART_ICON, WaypointModule.PART_NAME, WaypointModule.PART_DIST};

    private static String partLabel(int part) {
        return part == WaypointModule.PART_ICON ? Lang.t("Icon") : part == WaypointModule.PART_NAME ? Lang.t("Name") : Lang.t("Distance");
    }

    private int[] bounds(int part) {
        return module.partBounds(target, part, this.width / 2, previewY());
    }

    /** Rog (0 = lewy gorny, 1 = prawy gorny, 2 = lewy dolny, 3 = prawy dolny) zaznaczonej czesci pod kursorem, -1 = zaden. */
    private int cornerAt(double mx, double my) {
        if (selPart == 0 || !WaypointModule.partShown(target, selPart)) {
            return -1;
        }
        int[] b = bounds(selPart);
        for (int c = 0; c < 4; c++) {
            int cx = (c & 1) == 0 ? b[0] : b[0] + b[2];
            int cy = (c & 2) == 0 ? b[1] : b[1] + b[3];
            if (Math.abs(mx - cx) <= GRAB && Math.abs(my - cy) <= GRAB) {
                return c;
            }
        }
        return -1;
    }

    private int closeX() {
        int[] b = bounds(selPart);
        return Math.min(b[0] + b[2] - CLOSE, this.width - CLOSE - 1);
    }

    private int closeY() {
        return Math.max(1, bounds(selPart)[1] - CLOSE - 6);
    }

    /** Plynna zmiana rozmiaru zaznaczonej czesci: rozmiar wynika z odleglosci kursora od srodka znacznika. */
    private void resizeTo(int mouseX, int mouseY) {
        int cx = this.width / 2;
        int cy = previewY();
        if (dragPart == WaypointModule.PART_ICON) {
            int half = Math.max(Math.abs(mouseX - cx), Math.abs(mouseY - cy));
            target.size = Math.max(25, Math.min(800, Math.round(half * 2 / 16f * 20f) * 5));
        } else {
            String text = dragPart == WaypointModule.PART_NAME ? target.name : WaypointModule.formatDistance(50.0);
            int base = Math.max(1, NenkoFont.width(this.font, text));
            target.textSize = Math.max(25, Math.min(400, Math.round(Math.abs(mouseX - cx) * 2f / base * 20f) * 5));
        }
    }

    private List<Integer> hiddenParts() {
        List<Integer> list = new ArrayList<>();
        for (int part : PARTS) {
            if (part == WaypointModule.PART_NAME ? !target.showName : !WaypointModule.partShown(target, part)) {
                list.add(part);
            }
        }
        return list;
    }

    private static final int ADD_X = 206;
    private static final int ADD_W = 50;

    private int addMenuX() {
        return toolX() + ADD_X;
    }

    private int addMenuH() {
        return Math.max(1, hiddenParts().size()) * 18 + 4;
    }

    private int addMenuY() {
        return toolY() - addMenuH() - 4;
    }

    private void renderCreator(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // lekkie przyciemnienie - swiat zostaje widoczny, jak w edytorze HUD
        graphics.fill(0, 0, this.width, this.height, 0x55000000);
        int cx = this.width / 2;
        int cy = previewY();
        if (dragPart != 0) {
            resizeTo(mouseX, mouseY);
        }
        // linie pomocnicze na srodku
        graphics.fill(cx, 0, cx + 1, toolY() - 6, 0x22FFFFFF);
        graphics.fill(0, cy, this.width, cy + 1, 0x22FFFFFF);
        module.drawPreview(graphics, target, cx, cy);

        // ramki czesci znacznika (ikona, nazwa, odleglosc) jak elementy w edytorze HUD
        for (int part : PARTS) {
            if (!(part == WaypointModule.PART_NAME ? target.showName : WaypointModule.partShown(target, part))) {
                continue;
            }
            int[] b = bounds(part);
            boolean hot = part == selPart || (dragPart == 0 && Ui.inRect(mouseX, mouseY, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6));
            Ui.outline(graphics, b[0] - 2, b[1] - 2, b[2] + 4, b[3] + 4,
                    part == selPart ? Theme.ACCENT : (hot ? Theme.ACCENT_SOFT : 0x66FFFFFF));
        }
        if (selPart != 0 && (selPart == WaypointModule.PART_NAME ? target.showName : WaypointModule.partShown(target, selPart))) {
            int[] b = bounds(selPart);
            for (int c = 0; c < 4; c++) {
                int hx = (c & 1) == 0 ? b[0] : b[0] + b[2];
                int hy = (c & 2) == 0 ? b[1] : b[1] + b[3];
                Ui.draw9(graphics, Ui.KNOB, hx - HANDLE / 2, hy - HANDLE / 2, HANDLE, HANDLE);
            }
            boolean over = Ui.inRect(mouseX, mouseY, closeX(), closeY(), CLOSE, CLOSE);
            Ui.draw9(graphics, over ? Ui.BTN_HOVER : Ui.BTN, closeX(), closeY(), CLOSE, CLOSE);
            Ui.draw9(graphics, over ? Ui.BTN_O_HOVER : Ui.BTN_O, closeX(), closeY(), CLOSE, CLOSE);
            Ui.centeredText(graphics, "x", closeX() + CLOSE / 2, closeY() + (CLOSE - 8) / 2, 1.0f, Theme.TEXT);
        }
        String hint = editingStyle != null ? "Editing style - the name box is the style name"
                : "Click an element: drag corners to resize, x removes it, Add brings it back";
        NenkoFont.draw(graphics, this.font, hint, cx - NenkoFont.width(this.font, hint) / 2, 8, Theme.MUTED);

        int x = toolX();
        int y = toolY();
        Ui.draw9(graphics, Ui.PANEL, x, y, toolW(), toolH());
        Ui.draw9(graphics, Ui.PANEL_O, x, y, toolW(), toolH());

        // wiersz 1: nazwa
        nameBox.render(graphics, mouseX, mouseY, delta);

        // wiersz 2: rozmiary
        drawStepper(graphics, x + 12, y + 36, "Icon size", target.size, mouseX, mouseY);
        drawStepper(graphics, x + toolW() / 2 + 6, y + 36, "Text size", target.textSize, mouseX, mouseY);

        // wiersz 3: kolor, ikona, reset, dodawanie czesci, styl
        boolean colorHover = Ui.inRect(mouseX, mouseY, x + 12, y + 60, 44, 16);
        graphics.fill(x + 12, y + 60, x + 56, y + 76, 0xFF000000 | target.color);
        Ui.outline(graphics, x + 11, y + 59, 46, 18, colorHover ? Theme.ACCENT : Theme.TEXT);
        Ui.button(graphics, x + 64, y + 59, 84, 18, Lang.t("Choose icon"), Ui.inRect(mouseX, mouseY, x + 64, y + 59, 84, 18));
        Ui.button(graphics, x + 152, y + 59, 50, 18, Lang.t("Reset"), Ui.inRect(mouseX, mouseY, x + 152, y + 59, 50, 18));
        Ui.button(graphics, x + ADD_X, y + 59, ADD_W, 18, "+ Add",
                Ui.inRect(mouseX, mouseY, x + ADD_X, y + 59, ADD_W, 18) || addOpen);
        if (editingStyle == null) {
            Ui.button(graphics, x + 260, y + 59, 50, 18, Lang.t("Style"), Ui.inRect(mouseX, mouseY, x + 260, y + 59, 50, 18));
            Ui.toggle(graphics, x + toolW() - 12 - 34, y + 61, 34, 14, target.visible);
            NenkoFont.draw(graphics, this.font, Lang.t("Visible"), x + toolW() - 12 - 34 - 6 - NenkoFont.width(this.font, Lang.t("Visible")), y + 63,
                    Theme.MUTED);
        }

        // wiersz 4: usun / gotowe
        Ui.button(graphics, x + 12, y + toolH() - 28, 90, 20,
                target.locked ? Lang.t("Locked") : confirmDelete ? Lang.t("Confirm?") : Lang.t("Delete"),
                !target.locked && (Ui.inRect(mouseX, mouseY, x + 12, y + toolH() - 28, 90, 20) || confirmDelete));
        Ui.button(graphics, x + toolW() - 12 - 90, y + toolH() - 28, 90, 20, Lang.t("Done"),
                Ui.inRect(mouseX, mouseY, x + toolW() - 12 - 90, y + toolH() - 28, 90, 20));

        if (addOpen) {
            pl.nenko.client.Compat.nextStratum(graphics);
            int mx0 = addMenuX();
            int my0 = addMenuY();
            Ui.draw9(graphics, Ui.PANEL, mx0 - 2, my0 - 2, 90, addMenuH() + 4);
            Ui.draw9(graphics, Ui.PANEL_O, mx0 - 2, my0 - 2, 90, addMenuH() + 4);
            List<Integer> hidden = hiddenParts();
            if (hidden.isEmpty()) {
                NenkoFont.draw(graphics, this.font, Lang.t("All shown"), mx0 + 8, my0 + 7, Theme.MUTED);
            }
            for (int i = 0; i < hidden.size(); i++) {
                int iy = my0 + 2 + i * 18;
                if (Ui.inRect(mouseX, mouseY, mx0, iy, 86, 18)) {
                    graphics.fill(mx0 + 2, iy, mx0 + 84, iy + 18, 0x33FFFFFF);
                }
                NenkoFont.draw(graphics, this.font, "+ " + partLabel(hidden.get(i)), mx0 + 8, iy + 5, Theme.TEXT);
            }
        }

        if (pickingIcon) {
            drawIconPicker(graphics, mouseX, mouseY);
        }
        if (colorPopup.isOpen()) {
            colorPopup.render(graphics, this.font, this.width, this.height, mouseX, mouseY);
        }
    }

    private boolean clickCreator(double mx, double my) {
        int x = toolX();
        int y = toolY();
        if (addOpen) {
            List<Integer> hidden = hiddenParts();
            for (int i = 0; i < hidden.size(); i++) {
                if (Ui.inRect(mx, my, addMenuX(), addMenuY() + 2 + i * 18, 86, 18)) {
                    int part = hidden.get(i);
                    WaypointModule.setPartShown(target, part, true);
                    selPart = part;
                    break;
                }
            }
            addOpen = false;
            return true;
        }
        if (my < toolY() - 2) {
            // uchwyty, X i czesci znacznika w podgladzie
            int corner = cornerAt(mx, my);
            if (corner >= 0) {
                dragPart = selPart;
                return true;
            }
            if (selPart != 0 && Ui.inRect(mx, my, closeX(), closeY(), CLOSE, CLOSE)) {
                WaypointModule.setPartShown(target, selPart, false);
                selPart = 0;
                return true;
            }
            for (int i = PARTS.length - 1; i >= 0; i--) {
                int part = PARTS[i];
                if (!(part == WaypointModule.PART_NAME ? target.showName : WaypointModule.partShown(target, part))) {
                    continue;
                }
                int[] b = bounds(part);
                if (Ui.inRect(mx, my, b[0] - 3, b[1] - 3, b[2] + 6, b[3] + 6)) {
                    selPart = part;
                    return true;
                }
            }
            selPart = 0;
            return false;
        }
        int lx = x + 12;
        int rx = x + toolW() / 2 + 6;
        int sy = y + 36;
        if (Ui.inRect(mx, my, stepMinusX(lx), sy, STEP_W, STEP_W)) {
            target.size = Math.max(25, target.size - 10);
            return true;
        }
        if (Ui.inRect(mx, my, stepPlusX(lx), sy, STEP_W, STEP_W)) {
            target.size = Math.min(800, target.size + 10);
            return true;
        }
        if (Ui.inRect(mx, my, stepMinusX(rx), sy, STEP_W, STEP_W)) {
            target.textSize = Math.max(25, target.textSize - 10);
            return true;
        }
        if (Ui.inRect(mx, my, stepPlusX(rx), sy, STEP_W, STEP_W)) {
            target.textSize = Math.min(400, target.textSize + 10);
            return true;
        }
        if (Ui.inRect(mx, my, x + 12, y + 60, 44, 16)) {
            final Waypoint edited = target;
            colorPopup.open("Color", edited.color, rgb -> edited.color = 0xFF000000 | rgb);
            return true;
        }
        if (Ui.inRect(mx, my, x + 64, y + 59, 84, 18)) {
            openIconPicker();
            return true;
        }
        if (Ui.inRect(mx, my, x + 152, y + 59, 50, 18)) {
            // reset wygladu do wbudowanego stylu (nazwa i pozycja zostaja)
            module.styles().get(0).applyTo(target);
            selPart = 0;
            return true;
        }
        if (Ui.inRect(mx, my, x + ADD_X, y + 59, ADD_W, 18)) {
            addOpen = true;
            return true;
        }
        if (editingStyle == null && Ui.inRect(mx, my, x + 260, y + 59, 50, 18)) {
            openStyles();
            return true;
        }
        if (editingStyle == null && Ui.inRect(mx, my, x + toolW() - 12 - 34 - 50, y + 58, 90, 18)) {
            target.visible = !target.visible;
            return true;
        }
        if (Ui.inRect(mx, my, x + 12, y + toolH() - 28, 90, 20)) {
            if (target.locked) {
                return true;
            }
            if (confirmDelete) {
                if (editingStyle != null) {
                    module.removeStyle(editingStyle);
                    editingStyle = null;
                    stylesOpen = true;
                    styleSel = 0;
                    confirmStyleDelete = false;
                } else {
                    module.remove(target);
                    select(null);
                }
                creator = false;
                target = null;
                refreshBoxes();
            } else {
                confirmDelete = true;
            }
            return true;
        }
        if (Ui.inRect(mx, my, x + toolW() - 12 - 90, y + toolH() - 28, 90, 20)) {
            exitCreator();
            return true;
        }
        return false;
    }

    // ---------- zakladka stylow ----------

    private static final int STYLE_ROW_H = 24;

    private int styleListTop() {
        return py() + 46;
    }

    private int styleRows() {
        return Math.max(1, (listBottom() - styleListTop()) / STYLE_ROW_H);
    }

    private void setTab(boolean styles) {
        stylesOpen = styles;
        confirmStyleDelete = false;
        confirmDelete = false;
        holdStart = 0;
        this.setFocused(null);
        refreshBoxes();
    }

    private void openStyles() {
        if (creator) {
            exitCreator();
        }
        setTab(true);
        styleScroll = 0;
        styleSel = Math.max(0, module.styles().indexOf(module.defaultStyle()));
    }

    /** Waypoint, na ktorym mozna teraz zmienic styl (wybrany na zakladce Waypoints). */
    private Waypoint styleTarget() {
        return creator ? (editingStyle == null ? target : null) : selected;
    }

    private long applyFlashUntil;

    private void drawStylesTab(GuiGraphics graphics, int mouseX, int mouseY) {
        List<WaypointStyle> styles = module.styles();
        int rows = styleRows();
        styleSel = Math.max(0, Math.min(styleSel, styles.size() - 1));
        styleScroll = Math.max(0, Math.min(styleScroll, Math.max(0, styles.size() - rows)));
        int top = styleListTop();
        graphics.fill(listX() - 2, top - 2, listX() + listW() + 2, top + rows * STYLE_ROW_H + 2, 0x33000000);
        for (int r = 0; r < rows; r++) {
            int index = styleScroll + r;
            if (index >= styles.size()) {
                break;
            }
            WaypointStyle style = styles.get(index);
            int ry = top + r * STYLE_ROW_H;
            boolean selectedRow = index == styleSel;
            boolean hover = Ui.inRect(mouseX, mouseY, listX(), ry, listW(), STYLE_ROW_H - 2);
            Ui.draw9(graphics, selectedRow || hover ? Ui.TILE_HOVER : Ui.TILE, listX(), ry, listW(), STYLE_ROW_H - 2);
            if (selectedRow) {
                Ui.draw9(graphics, Ui.TILE_O_ON, listX(), ry, listW(), STYLE_ROW_H - 2);
            }
            drawWaypointIcon(graphics, style.toWaypoint(), listX() + 4, ry + 3);
            NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, style.name, listW() - 120), listX() + 26, ry + 8,
                    Theme.TEXT);
            String tag = style == module.defaultStyle() ? Lang.t("default") : module.isBuiltIn(style) ? Lang.t("built-in") : "";
            if (!tag.isEmpty()) {
                NenkoFont.draw(graphics, this.font, tag, listX() + listW() - 6 - NenkoFont.width(this.font, tag), ry + 8,
                        style == module.defaultStyle() ? Theme.ACCENT : Theme.MUTED);
            }
        }

        WaypointStyle chosen = styles.get(styleSel);
        boolean builtIn = module.isBuiltIn(chosen);
        int rx = rightX();
        int rw = rightW();
        // podglad wybranego stylu
        Ui.draw9(graphics, Ui.TILE, rx, top, rw, 96);
        graphics.enableScissor(rx, top, rx + rw, top + 96);
        module.drawPreview(graphics, chosen.toWaypoint(), rx + rw / 2, top + 48);
        graphics.disableScissor();
        NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, chosen.name, rw - 70), rx, top + 102, Theme.TEXT);
        String tag = chosen == module.defaultStyle() ? Lang.t("default for new") : builtIn ? Lang.t("built-in") : "";
        if (!tag.isEmpty()) {
            NenkoFont.draw(graphics, this.font, tag, rx + rw - NenkoFont.width(this.font, tag), top + 102,
                    chosen == module.defaultStyle() ? Theme.ACCENT : Theme.MUTED);
        }

        int y0 = top + 118;
        boolean flash = System.currentTimeMillis() < applyFlashUntil;
        Ui.button(graphics, rx, y0, rw, 20, Lang.t("Use for new waypoints"), Ui.inRect(mouseX, mouseY, rx, y0, rw, 20));
        Ui.button(graphics, rx, y0 + 24, rw, 20, flash ? Lang.t("Applied!") : Lang.t("Apply to waypoint"),
                styleTarget() != null && Ui.inRect(mouseX, mouseY, rx, y0 + 24, rw, 20));
        int tw = (rw - 8) / 3;
        String[] labels = {Lang.t("New"), Lang.t("Edit"), confirmStyleDelete ? Lang.t("Confirm?") : Lang.t("Delete")};
        for (int i = 0; i < 3; i++) {
            int bx = rx + i * (tw + 4);
            boolean enabled = i == 0 || !builtIn;
            Ui.button(graphics, bx, y0 + 48, tw, 20, labels[i],
                    enabled && (Ui.inRect(mouseX, mouseY, bx, y0 + 48, tw, 20) || (i == 2 && confirmStyleDelete)));
        }
        String hint = selected != null ? "Apply goes to: " + selected.name
                : "Select a waypoint on the Waypoints tab to apply a style.";
        NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, hint, rw), rx, y0 + 74, Theme.MUTED);
        if (builtIn) {
            NenkoFont.draw(graphics, this.font, Lang.t("Built-in style cannot be edited or deleted."), rx, y0 + 86, Theme.MUTED);
        }
    }

    private boolean clickStyles(double mx, double my) {
        List<WaypointStyle> styles = module.styles();
        int top = styleListTop();
        int rows = styleRows();
        for (int r = 0; r < rows; r++) {
            int index = styleScroll + r;
            if (index < styles.size() && Ui.inRect(mx, my, listX(), top + r * STYLE_ROW_H, listW(), STYLE_ROW_H - 2)) {
                styleSel = index;
                confirmStyleDelete = false;
                return true;
            }
        }
        WaypointStyle chosen = styles.get(Math.max(0, Math.min(styleSel, styles.size() - 1)));
        boolean builtIn = module.isBuiltIn(chosen);
        int rx = rightX();
        int rw = rightW();
        int y0 = top + 118;
        if (Ui.inRect(mx, my, rx, y0, rw, 20)) {
            module.setDefaultStyle(chosen);
            return true;
        }
        if (Ui.inRect(mx, my, rx, y0 + 24, rw, 20)) {
            Waypoint apply = styleTarget();
            if (apply != null) {
                chosen.applyTo(apply);
                module.save();
                applyFlashUntil = System.currentTimeMillis() + 1200;
            }
            return true;
        }
        int tw = (rw - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int bx = rx + i * (tw + 4);
            if (!Ui.inRect(mx, my, bx, y0 + 48, tw, 20)) {
                continue;
            }
            if (i == 0) {
                startStyleCreator(module.addStyle(chosen));
            } else if (i == 1 && !builtIn) {
                startStyleCreator(chosen);
            } else if (i == 2 && !builtIn) {
                if (confirmStyleDelete) {
                    module.removeStyle(chosen);
                    styleSel = 0;
                    confirmStyleDelete = false;
                } else {
                    confirmStyleDelete = true;
                }
            }
            return true;
        }
        return false;
    }

    private int confirmW() {
        return 240;
    }

    private int confirmH() {
        return 84;
    }

    private int confirmX() {
        return (this.width - confirmW()) / 2;
    }

    private int confirmY() {
        return (this.height - confirmH()) / 2;
    }

    private int unlockedCount() {
        int n = 0;
        for (Waypoint waypoint : module.forWorld()) {
            if (!waypoint.locked) {
                n++;
            }
        }
        return n;
    }

    /** Okienko na srodku ekranu: czy na pewno usunac wszystkie (niezablokowane) waypointy. */
    private void drawConfirmAll(GuiGraphics graphics, int mouseX, int mouseY) {
        pl.nenko.client.Compat.nextStratum(graphics);
        graphics.fill(0, 0, this.width, this.height, 0xAA000000);
        int x = confirmX();
        int y = confirmY();
        Ui.draw9(graphics, Ui.PANEL, x, y, confirmW(), confirmH());
        Ui.draw9(graphics, Ui.PANEL_O, x, y, confirmW(), confirmH());
        String title = "Delete all waypoints?";
        NenkoFont.draw(graphics, this.font, title, x + (confirmW() - NenkoFont.width(this.font, title)) / 2, y + 12, Theme.TEXT);
        String info = unlockedCount() + " will be deleted.";
        NenkoFont.draw(graphics, this.font, info, x + (confirmW() - NenkoFont.width(this.font, info)) / 2, y + 28, Theme.MUTED);
        int bw = 90;
        int by = y + confirmH() - 30;
        Ui.button(graphics, x + confirmW() / 2 - bw - 6, by, bw, 20, Lang.t("Delete all"),
                Ui.inRect(mouseX, mouseY, x + confirmW() / 2 - bw - 6, by, bw, 20));
        Ui.button(graphics, x + confirmW() / 2 + 6, by, bw, 20, Lang.t("Cancel"),
                Ui.inRect(mouseX, mouseY, x + confirmW() / 2 + 6, by, bw, 20));
    }

    private void drawList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Waypoint> list = module.forWorld();
        int top = listTop();
        graphics.fill(listX() - 2, top - 2, listX() + listW() + 2, listBottom() + 2, 0x33000000);
        listScroll = Math.max(0, Math.min(listScroll, maxListScroll()));
        graphics.enableScissor(listX() - 2, top - 2, listX() + listW() + 2, listBottom() + 2);
        if (list.isEmpty()) {
            NenkoFont.draw(graphics, this.font, Lang.t("No waypoints yet."), listX() + 6, top + 8, Theme.MUTED);
        }
        String dimension = WaypointModule.dimension();
        for (int i = 0; i < list.size(); i++) {
            Waypoint waypoint = list.get(i);
            int y = top + i * ROW_H - listScroll;
            boolean isSelected = waypoint == selected;
            boolean hover = Ui.inRect(mouseX, mouseY, listX(), y, listW(), ROW_H - 2);
            Ui.draw9(graphics, isSelected || hover ? Ui.TILE_HOVER : Ui.TILE, listX(), y, listW(), ROW_H - 2);
            if (isSelected) {
                Ui.draw9(graphics, Ui.TILE_O_ON, listX(), y, listW(), ROW_H - 2);
            }
            drawWaypointIcon(graphics, waypoint, listX() + 6, y + 4);
            NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, waypoint.name, listW() - 96), listX() + 28, y + 4,
                    waypoint.visible ? Theme.TEXT : Theme.MUTED);
            String sub = waypoint.x + ", " + waypoint.y + ", " + waypoint.z;
            if (dimension.equals(waypoint.dimension) && Minecraft.getInstance().player != null) {
                double dx = waypoint.x + 0.5 - Minecraft.getInstance().player.getX();
                double dy = waypoint.y + 0.5 - Minecraft.getInstance().player.getY();
                double dz = waypoint.z + 0.5 - Minecraft.getInstance().player.getZ();
                sub += "  " + WaypointModule.formatDistance(Math.sqrt(dx * dx + dy * dy + dz * dz));
            } else {
                sub += "  " + dimensionName(waypoint.dimension);
            }
            NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, sub, listW() - 96), listX() + 28, y + 14,
                    Theme.MUTED);
            Ui.toggle(graphics, listX() + listW() - 36, y + 5, 30, 12, waypoint.visible);
            if (waypoint.locked) {
                pl.nenko.client.Icons.drawUi(graphics, "lock", listX() + listW() - 48, y + 14, 9, Theme.MUTED);
            }
        }
        graphics.disableScissor();
    }

    private void drawWaypointIcon(GuiGraphics graphics, Waypoint waypoint, int x, int y) {
        if (waypoint.isSkull()) {
            Waypoint.drawSkull(graphics, x, y);
        } else if (waypoint.stack().isEmpty()) {
            String letter = WaypointModule.letter(waypoint);
            graphics.pose().pushMatrix();
            graphics.pose().translate(x + 8f, y + 8f);
            graphics.pose().scale(1.6f, 1.6f);
            NenkoFont.draw(graphics, this.font, letter, -NenkoFont.width(this.font, letter) / 2, -4, waypoint.color | 0xFF000000, true);
            graphics.pose().popMatrix();
        } else {
            graphics.renderItem(waypoint.stack(), x, y);
        }
    }

    private static String dimensionName(String id) {
        for (int i = 0; i < DIM_IDS.length; i++) {
            if (DIM_IDS[i].equals(id)) {
                return DIM_NAMES[i];
            }
        }
        return id;
    }

    private void drawEditor(GuiGraphics graphics, int mouseX, int mouseY) {
        int rx = rightX();
        int ey = editTop();
        if (selected == null) {
            NenkoFont.draw(graphics, this.font, Lang.t("Select a waypoint on the left or add a new one."), rx, ey + 8, Theme.MUTED);
            return;
        }
        // na samej gorze: widocznosc i blokada
        int half = (rightW() - 10) / 2;
        NenkoFont.draw(graphics, this.font, Lang.t("Visible"), rx, ey + 3, Theme.TEXT);
        Ui.toggle(graphics, rx + half - 34, ey + 1, 34, 14, selected.visible);
        NenkoFont.draw(graphics, this.font, Lang.t("Locked"), rx + half + 10, ey + 3, Theme.TEXT);
        Ui.toggle(graphics, rx + rightW() - 34, ey + 1, 34, 14, selected.locked);

        NenkoFont.draw(graphics, this.font, Lang.t("Name"), rx, ey + 24, Theme.MUTED);
        int showW = NenkoFont.width(this.font, "Show name");
        NenkoFont.draw(graphics, this.font, Lang.t("Show name"), rx + rightW() - 34 - 6 - showW, ey + 24, Theme.MUTED);
        Ui.toggle(graphics, rx + rightW() - 34, ey + 21, 34, 12, selected.showName);
        int bw = (rightW() - 8) / 3;
        NenkoFont.draw(graphics, this.font, "X", rx, ey + 58, Theme.MUTED);
        NenkoFont.draw(graphics, this.font, "Y", rx + bw + 4, ey + 58, Theme.MUTED);
        NenkoFont.draw(graphics, this.font, "Z", rx + (bw + 4) * 2, ey + 58, Theme.MUTED);

        // wymiar + przycisk "Here"
        int dimW = rightW() - 70;
        Ui.button(graphics, rx, ey + 92, dimW, 18, "Dimension: " + dimensionName(selected.dimension),
                Ui.inRect(mouseX, mouseY, rx, ey + 92, dimW, 18));
        Ui.button(graphics, rx + dimW + 4, ey + 92, 66, 18, Lang.t("Here"),
                Ui.inRect(mouseX, mouseY, rx + dimW + 4, ey + 92, 66, 18));

        // kolor
        NenkoFont.draw(graphics, this.font, Lang.t("Color"), rx, ey + 118, Theme.MUTED);
        NenkoFont.draw(graphics, this.font, "Icon size (%)", rx + half + 10, ey + 118, Theme.MUTED);
        boolean colorHover = Ui.inRect(mouseX, mouseY, rx, ey + 130, 44, 16);
        graphics.fill(rx, ey + 130, rx + 44, ey + 146, 0xFF000000 | selected.color);
        Ui.outline(graphics, rx - 1, ey + 129, 46, 18, colorHover ? Theme.ACCENT : Theme.TEXT);

        // ikona
        NenkoFont.draw(graphics, this.font, Lang.t("Icon"), rx, ey + 152, Theme.MUTED);
        Ui.draw9(graphics, Ui.TILE, rx, ey + 162, 24, 24);
        drawWaypointIcon(graphics, selected, rx + 4, ey + 166);
        Ui.button(graphics, rx + 30, ey + 164, 100, 18, Lang.t("Choose icon"),
                Ui.inRect(mouseX, mouseY, rx + 30, ey + 164, 100, 18));
        Ui.button(graphics, rx + 134, ey + 164, 50, 18, Lang.t("Letter"),
                Ui.inRect(mouseX, mouseY, rx + 134, ey + 164, 50, 18));

        // ukrywanie tego waypointu przy zblizeniu
        NenkoFont.draw(graphics, this.font, "Hide within (m)", rx, ey + 195, Theme.TEXT);
        Ui.toggle(graphics, rx + rightW() - 36, ey + 192, 36, 14, selected.hideNear);
    }

    private void drawIconPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        pl.nenko.client.Compat.nextStratum(graphics);
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        Ui.draw9(graphics, Ui.PANEL, popX(), popY(), POP_W, POP_H);
        Ui.draw9(graphics, Ui.PANEL_O, popX(), popY(), POP_W, POP_H);
        NenkoFont.draw(graphics, this.font, Lang.t("Choose icon"), popX() + 14, popY() + 10, Theme.TEXT);
        if (pl.nenko.client.ClientSettings.minecraftFont) {
            searchBox.render(graphics, mouseX, mouseY, 0f);
        } else {
            Ui.draw9(graphics, Ui.BTN, searchBox.getX(), searchBox.getY(), searchBox.getWidth(), 18);
            NenkoFont.drawInput(graphics, this.font, searchBox, Lang.t("Search items..."), searchBox.getX() + 6,
                    searchBox.getY() + 5, searchBox.getWidth() - 12);
        }

        IconEntry hovered = null;
        int totalRows = (results.size() + COLS - 1) / COLS;
        iconScroll = Math.max(0, Math.min(iconScroll, Math.max(0, totalRows - ROWS)));
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int index = (iconScroll + r) * COLS + c;
                if (index >= results.size()) {
                    continue;
                }
                IconEntry entry = results.get(index);
                int x = gridX() + c * CELL;
                int y = gridY() + r * CELL;
                boolean over = Ui.inRect(mouseX, mouseY, x, y, CELL - 2, CELL - 2);
                Ui.draw9(graphics, over ? Ui.TILE_HOVER : Ui.TILE, x, y, CELL - 2, CELL - 2);
                graphics.renderItem(entry.stack(), x + 5, y + 5);
                if (over) {
                    hovered = entry;
                }
            }
        }
        if (results.isEmpty()) {
            NenkoFont.draw(graphics, this.font, Lang.t("No items found."), gridX() + 4, gridY() + 8, Theme.MUTED);
        }
        if (hovered != null) {
            NenkoFont.draw(graphics, this.font, hovered.stack().getHoverName().getString(), popX() + 14,
                    popY() + POP_H - 16, Theme.ACCENT);
        }
    }

    // ---------- klikniecia ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();

        if (confirmAll) {
            if (event.button() == 0) {
                int bw = 90;
                int by = confirmY() + confirmH() - 30;
                if (Ui.inRect(mx, my, confirmX() + confirmW() / 2 - bw - 6, by, bw, 20)) {
                    module.removeUnlocked();
                    if (selected != null && !module.forWorld().contains(selected)) {
                        select(null);
                    }
                    confirmAll = false;
                } else if (Ui.inRect(mx, my, confirmX() + confirmW() / 2 + 6, by, bw, 20)
                        || !Ui.inRect(mx, my, confirmX(), confirmY(), confirmW(), confirmH())) {
                    confirmAll = false;
                }
            }
            return true;
        }
        if (colorPopup.isOpen()) {
            return event.button() != 0 || colorPopup.mouseClicked(mx, my);
        }
        if (pickingIcon) {
            if (event.button() == 0) {
                if (!Ui.inRect(mx, my, popX(), popY(), POP_W, POP_H)) {
                    closeIconPicker();
                    return true;
                }
                for (int r = 0; r < ROWS; r++) {
                    for (int c = 0; c < COLS; c++) {
                        int index = (iconScroll + r) * COLS + c;
                        if (index < results.size()
                                && Ui.inRect(mx, my, gridX() + c * CELL, gridY() + r * CELL, CELL - 2, CELL - 2)) {
                            if (cur() != null) {
                                cur().icon = Waypoint.idOf(results.get(index).item());
                            }
                            closeIconPicker();
                            return true;
                        }
                    }
                }
            }
            return super.mouseClicked(event, doubleClick); // pole wyszukiwania
        }

        if (creator && target != null) {
            if (event.button() == 0 && clickCreator(mx, my)) {
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        if (event.button() == 0) {
            int px = px();
            int py = py();
            // zebatka: ustawienia funkcji (bindy)
            if (Ui.inRect(mx, my, hx(0), py + 10, 22, 22)) {
                module.save();
                Minecraft.getInstance().setScreen(new ModuleSettingsScreen(module, this));
                return true;
            }
            // zakladki
            for (int i = 0; i < 2; i++) {
                if (Ui.inRect(mx, my, tabX(i), py + 11, tabW(i), 20)) {
                    setTab(i == 1);
                    if (i == 1) {
                        styleScroll = 0;
                        styleSel = Math.max(0, module.styles().indexOf(module.defaultStyle()));
                    }
                    return true;
                }
            }
            int backX = px + pw() - 12 - 80;
            if (Ui.inRect(mx, my, backX, bottomY(), 80, 20)) {
                onClose();
                return true;
            }
            if (stylesOpen) {
                if (clickStyles(mx, my)) {
                    return true;
                }
                return super.mouseClicked(event, doubleClick);
            }
            // pasek ikon nad lista: dodaj, ukryj/pokaz, usun wszystkie (przytrzymanie)
            if (Ui.inRect(mx, my, tbX(0), tbY(), 22, 22)) {
                select(module.addHere());
                startCreator();
                return true;
            }
            if (Ui.inRect(mx, my, tbX(1), tbY(), 22, 22)) {
                module.toggleHidden();
                return true;
            }
            if (Ui.inRect(mx, my, tbX(2), tbY(), 22, 22)) {
                holdStart = System.currentTimeMillis(); // okno potwierdzenia po sekundzie przytrzymania
                return true;
            }
            if (selected != null && Ui.inRect(mx, my, backX - 8 - 90 - 8 - 80, bottomY(), 80, 20)) {
                startCreator();
                return true;
            }
            if (selected != null && !selected.locked && Ui.inRect(mx, my, backX - 8 - 90, bottomY(), 90, 20)) {
                if (confirmDelete) {
                    module.remove(selected);
                    select(null);
                } else {
                    confirmDelete = true;
                }
                return true;
            }
            // lista
            if (my >= listTop() && my < listBottom() && mx >= listX() && mx < listX() + listW()) {
                List<Waypoint> list = module.forWorld();
                int index = (int) ((my - listTop() + listScroll) / ROW_H);
                if (index >= 0 && index < list.size()) {
                    Waypoint waypoint = list.get(index);
                    int rowY = listTop() + index * ROW_H - listScroll;
                    if (Ui.inRect(mx, my, listX() + listW() - 40, rowY, 40, ROW_H)) {
                        waypoint.visible = !waypoint.visible;
                    } else {
                        select(waypoint);
                        if (doubleClick) {
                            startCreator();
                        }
                    }
                    return true;
                }
            }
            if (selected != null && clickEditor(mx, my)) {
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickEditor(double mx, double my) {
        int rx = rightX();
        int ey = editTop();
        int half = (rightW() - 10) / 2;
        if (Ui.inRect(mx, my, rx, ey, half, 18)) {
            selected.visible = !selected.visible;
            return true;
        }
        if (Ui.inRect(mx, my, rx + half + 10, ey, half, 18)) {
            selected.locked = !selected.locked;
            confirmDelete = false;
            return true;
        }
        int showW = NenkoFont.width(this.font, "Show name");
        if (Ui.inRect(mx, my, rx + rightW() - 34 - 6 - showW, ey + 20, showW + 40, 14)) {
            selected.showName = !selected.showName;
            return true;
        }
        int dimW = rightW() - 70;
        if (Ui.inRect(mx, my, rx, ey + 92, dimW, 18)) {
            int index = 0;
            for (int i = 0; i < DIM_IDS.length; i++) {
                if (DIM_IDS[i].equals(selected.dimension)) {
                    index = i + 1;
                }
            }
            selected.dimension = DIM_IDS[index % DIM_IDS.length];
            return true;
        }
        if (Ui.inRect(mx, my, rx + dimW + 4, ey + 92, 66, 18) && Minecraft.getInstance().player != null) {
            selected.x = Minecraft.getInstance().player.getBlockX();
            selected.y = Minecraft.getInstance().player.getBlockY();
            selected.z = Minecraft.getInstance().player.getBlockZ();
            selected.dimension = WaypointModule.dimension();
            refreshBoxes();
            return true;
        }
        if (Ui.inRect(mx, my, rx, ey + 130, 44, 16)) {
            final Waypoint target = selected;
            colorPopup.open("Color", target.color, rgb -> target.color = 0xFF000000 | rgb);
            return true;
        }
        if (Ui.inRect(mx, my, rx + 30, ey + 164, 100, 18)) {
            openIconPicker();
            return true;
        }
        if (Ui.inRect(mx, my, rx + 134, ey + 164, 50, 18)) {
            selected.icon = "";
            return true;
        }
        if (Ui.inRect(mx, my, rx + rightW() - 40, ey + 190, 40, 22)) {
            selected.hideNear = !selected.hideNear;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        holdStart = 0;
        if (dragPart != 0) {
            dragPart = 0;
            module.save();
            return true;
        }
        if (colorPopup.mouseReleased()) {
            module.save();
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (confirmAll) {
            return true;
        }
        if (stylesOpen) {
            int total = module.styles().size();
            styleScroll = Math.max(0, Math.min(Math.max(0, total - styleRows()), styleScroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (colorPopup.isOpen()) {
            return true;
        }
        if (creator && target != null) {
            // kolko myszy nad podgladem zmienia rozmiar ikony
            if (!pickingIcon && Math.abs(mouseX - this.width / 2.0) < 160 && Math.abs(mouseY - previewY()) < 100) {
                int dir = -(int) Math.signum(scrollY) * 10;
                if (selPart == WaypointModule.PART_NAME || selPart == WaypointModule.PART_DIST) {
                    target.textSize = Math.max(25, Math.min(400, target.textSize + dir));
                } else {
                    target.size = Math.max(25, Math.min(800, target.size + dir));
                }
                return true;
            }
            if (!pickingIcon) {
                return true;
            }
        }
        int step = (int) -Math.signum(scrollY);
        if (pickingIcon) {
            iconScroll += step;
            return true;
        }
        if (mouseX < rightX()) {
            listScroll = Math.max(0, Math.min(maxListScroll(), listScroll + step * 16));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (confirmAll) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                confirmAll = false;
            }
            return true;
        }
        if (colorPopup.isOpen()) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_ENTER) {
                colorPopup.close();
                module.save();
            }
            return true;
        }
        if (stylesOpen && !creator) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                setTab(false);
                return true;
            }
            return super.keyPressed(event);
        }
        if (creator && !pickingIcon && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            exitCreator();
            return true;
        }
        if (pickingIcon && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            closeIconPicker();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent != null ? parent : fromMenu ? new ClickGuiScreen() : null);
    }

    @Override
    public void removed() {
        module.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
