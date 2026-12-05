package pl.nenko.client.module;

/** Ustawienie liczbowe wpisywane z klawiatury (z gornym i dolnym limitem). Zapisuje sie w configu. */
public class NumberSetting extends Setting {
    private final int min;
    private final int max;
    private int value;

    public NumberSetting(String id, String label, int min, int max, int defaultValue) {
        super(id, label);
        this.min = min;
        this.max = max;
        this.value = Math.max(min, Math.min(max, defaultValue));
    }

    public int get() {
        return value;
    }

    /** Ustawia wartosc, przycinajac ja do dozwolonego zakresu. */
    public void set(int value) {
        this.value = Math.max(min, Math.min(max, value));
    }

    public int getMin() {
        return min;
    }

    public int getMax() {
        return max;
    }
}
