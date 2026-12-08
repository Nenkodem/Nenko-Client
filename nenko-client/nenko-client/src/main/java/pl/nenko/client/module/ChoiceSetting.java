package pl.nenko.client.module;

/** Ustawienie z lista wartosci (liczb): klikniecie przelacza na kolejna. W configu zapisuje sie sama wartosc. */
public class ChoiceSetting extends Setting {
    private final int[] values;
    private final String[] labels;
    private int index;

    public ChoiceSetting(String id, String label, int[] values, String[] labels, int defaultIndex) {
        super(id, label);
        this.values = values;
        this.labels = labels;
        this.index = defaultIndex;
    }

    public int get() {
        return values[index];
    }

    /** Ustawia wartosc, jesli jest na liscie (w przeciwnym razie nic nie robi). */
    public void set(int value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] == value) {
                index = i;
                return;
            }
        }
    }

    public int size() {
        return values.length;
    }

    public int selectedIndex() {
        return index;
    }

    public void selectIndex(int i) {
        if (i >= 0 && i < values.length) {
            index = i;
        }
    }

    public String labelAt(int i) {
        return labels[i];
    }

    public void cycle() {
        index = (index + 1) % values.length;
    }

    public String getValueLabel() {
        return labels[index];
    }
}
