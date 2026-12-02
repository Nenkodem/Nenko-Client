package pl.nenko.client.module;

/** Ustawienie typu wlacz/wylacz (np. tryb "toggle" zamiast przytrzymania). Zapisuje sie w configu. */
public class BoolSetting extends Setting {
    private boolean value;

    public BoolSetting(String id, String label, boolean defaultValue) {
        super(id, label);
        this.value = defaultValue;
    }

    public boolean get() {
        return value;
    }

    public void set(boolean value) {
        this.value = value;
    }

    public void toggle() {
        value = !value;
    }
}
