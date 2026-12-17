package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.nenko.client.CapeManager;

/** Podglad modelu gracza (z peleryna Nenko) w oknie kosmetykow; obraca sie jak na talerzu. */
public final class SkinPreview {
    private SkinPreview() {
    }

    /** Czy mozna narysowac model (potrzebny gracz w swiecie). */
    public static boolean available() {
        return Minecraft.getInstance().player != null;
    }

    /** Rysuje gracza w prostokacie x0,y0 - x1,y1; yaw w stopniach (0 = widok od tylu). */
    public static void draw(GuiGraphics g, int x0, int y0, int x1, int y1, int scale, float yaw) {
        LivingEntity e = Minecraft.getInstance().player;
        if (e == null) {
            return;
        }
        float body = e.yBodyRot;
        float rotY = e.getYRot();
        float rotX = e.getXRot();
        float headO = e.yHeadRotO;
        float head = e.yHeadRot;
        e.yBodyRot = yaw;
        e.setYRot(yaw);
        e.setXRot(0f);
        e.yHeadRot = yaw;
        e.yHeadRotO = yaw;
        float s = e.getScale();
        Vector3f translation = new Vector3f(0f, e.getBbHeight() / 2f + 0.0625f * s, 0f);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        CapeManager.previewForce = true;
        try {
            InventoryScreen.renderEntityInInventory(g, (x0 + x1) / 2f, (y0 + y1) / 2f, scale / s, translation,
                    rotation, null, e);
        } finally {
            CapeManager.previewForce = false;
            e.yBodyRot = body;
            e.setYRot(rotY);
            e.setXRot(rotX);
            e.yHeadRotO = headO;
            e.yHeadRot = head;
        }
    }
}
