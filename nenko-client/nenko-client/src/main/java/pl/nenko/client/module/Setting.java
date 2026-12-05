package pl.nenko.client.module;

/** Ustawienie funkcji pokazywane na ekranie ustawien (po kliknieciu w kafelek). */
public abstract class Setting {
    private final String id;
    private final String label;
    private String category;
    private java.util.function.BooleanSupplier visibleWhen = () -> true;

    protected Setting(String id, String label) {
        this.id = id;
        this.label = label;
    }

    /** Nazwa kategorii w menu ustawien (null = ogolne, bez naglowka). */
    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    /** Ustawienie pokazuje sie w menu tylko, gdy warunek jest spelniony (np. gdy inna opcja jest wlaczona). */
    public void setVisibleWhen(java.util.function.BooleanSupplier condition) {
        this.visibleWhen = condition;
    }

    public boolean isVisible() {
        return visibleWhen.getAsBoolean();
    }

    /** Stala nazwa uzywana w pliku konfiguracji. */
    public String getId() {
        return id;
    }

    /** Nazwa pokazywana w menu. */
    public String getLabel() {
        return pl.nenko.client.Lang.tr("setting." + id, label);
    }
}
