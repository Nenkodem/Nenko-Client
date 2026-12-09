package pl.nenko.client.compat;

/** Zastepuje net.minecraft.client.input.KeyEvent (nie istnieje przed 1.21.9). */
public record KeyEvent(int key, int scancode, int modifiers) {
}
