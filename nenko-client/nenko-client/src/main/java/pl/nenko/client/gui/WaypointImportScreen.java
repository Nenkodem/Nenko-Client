package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Theme;
import pl.nenko.client.Toasts;
import pl.nenko.client.XaeroImport;
import pl.nenko.client.module.Waypoint;
import pl.nenko.client.module.impl.WaypointModule;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Import waypointow z innych modow (na razie Xaero's Minimap / World Map) do aktualnego swiata. */
public class WaypointImportScreen extends Screen {
    private static final int W = 320;
    private static final int ROW_H = 26;
    private static final int MAX_ROWS = 8;

    private record Entry(Path path, int count) {
    }

    private final Screen previous;
    private final List<Entry> entries = new ArrayList<>();

    public WaypointImportScreen(Screen previous) {
        super(Component.literal("Import waypoints"));
        this.previous = previous;
        for (Path world : XaeroImport.worlds()) {
            entries.add(new Entry(world, XaeroImport.read(world).size()));
        }
    }

    private boolean inWorld() {
        return Minecraft.getInstance().level != null;
    }

    private int h() {
        return 96 + Math.max(1, Math.min(entries.size(), MAX_ROWS)) * ROW_H;
    }

    private int x() {
        return (this.width - W) / 2;
    }

    private int y() {
        return (this.height - h()) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        Ui.draw9(graphics, Ui.PANEL, x(), y(), W, h());
        Ui.draw9(graphics, Ui.PANEL_O, x(), y(), W, h());
        Ui.text(graphics, "Import waypoints", x() + 16, y() + 14, 1.3f, Theme.TEXT);
        String hint = inWorld() ? "Xaero's Minimap -> this world (" + WaypointModule.worldKey() + ")"
                : "Join a world or server first - waypoints are imported into it.";
        while (hint.length() > 1 && this.font.width(hint) > W - 32) {
            hint = hint.substring(0, hint.length() - 2) + "..";
            if (this.font.width(hint) <= W - 32) {
                break;
            }
        }
        graphics.drawString(this.font, hint, x() + 16, y() + 32, Theme.MUTED);

        int top = y() + 50;
        if (entries.isEmpty()) {
            graphics.drawString(this.font, "No Xaero's Minimap waypoints found (xaero/minimap).", x() + 16, top + 6,
                    Theme.MUTED);
        }
        for (int i = 0; i < entries.size() && i < MAX_ROWS; i++) {
            int ry = top + i * ROW_H;
            Entry e = entries.get(i);
            graphics.fill(x() + 12, ry, x() + W - 12, ry + ROW_H - 3, 0x22FFFFFF);
            String name = e.path().getFileName().toString();
            while (name.length() > 1 && this.font.width(name) > W - 150) {
                name = name.substring(0, name.length() - 1);
            }
            graphics.drawString(this.font, name, x() + 18, ry + 4, Theme.TEXT);
            graphics.drawString(this.font, e.count() + " waypoints", x() + 18, ry + 14, Theme.MUTED);
            boolean enabled = inWorld() && e.count() > 0;
            Ui.button(graphics, x() + W - 12 - 70, ry + 2, 64, 18, "Import",
                    enabled && Ui.inRect(mouseX, mouseY, x() + W - 12 - 70, ry + 2, 64, 18));
        }
        int by = y() + h() - 30;
        Ui.button(graphics, x() + (W - 90) / 2, by, 90, 20, "Back", Ui.inRect(mouseX, mouseY, x() + (W - 90) / 2, by, 90, 20));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            int top = y() + 50;
            for (int i = 0; i < entries.size() && i < MAX_ROWS; i++) {
                int ry = top + i * ROW_H;
                if (inWorld() && entries.get(i).count() > 0
                        && Ui.inRect(mx, my, x() + W - 12 - 70, ry + 2, 64, 18)) {
                    List<Waypoint> list = XaeroImport.read(entries.get(i).path());
                    int added = WaypointModule.get().importWaypoints(list);
                    Toasts.push("Imported " + added + " of " + list.size() + " waypoints");
                    return true;
                }
            }
            int by = y() + h() - 30;
            if (Ui.inRect(mx, my, x() + (W - 90) / 2, by, 90, 20)) {
                onClose();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
