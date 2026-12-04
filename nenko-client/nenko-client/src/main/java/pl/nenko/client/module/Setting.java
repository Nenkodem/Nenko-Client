package pl.nenko.client.module;

/** Ustawienie funkcji pokazywane na ekranie ustawien (po kliknieciu w kafelek). */
public abstract class Setting {
    private final String id;
    private final String label;

    protected Setting(String id, String label) {
        this.id = id;
        this.label = label;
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
