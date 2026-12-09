package pl.nenko.client.compat;

/** Zastepuje net.minecraft.client.input.MouseButtonEvent (nie istnieje przed 1.21.9). */
public record MouseButtonEvent(double x, double y, int button) {
}
