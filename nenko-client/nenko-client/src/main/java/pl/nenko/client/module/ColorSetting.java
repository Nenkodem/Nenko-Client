package pl.nenko.client.module;

/** Ustawienie koloru wybierane z gotowej palety (ARGB). Zapisuje sie w configu jako liczba szesnastkowa. */
public class ColorSetting extends Setting {
    private final int[] presets;
    private final int defaultValue;
    private int value;

    public ColorSetting(String id, String label, int defaultValue, int... presets) {
        super(id, label);
        setCategory("Colors");
        this.presets = presets;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public boolean isDefault() {
        return value == defaultValue;
    }

    public void reset() {
        value = defaultValue;
    }

    public int get() {
        return value;
    }

    public void set(int value) {
        this.value = value;
    }

    /** Gotowe kolory do wyboru w menu. */
    public int[] getPresets() {
        return presets;
    }
}
