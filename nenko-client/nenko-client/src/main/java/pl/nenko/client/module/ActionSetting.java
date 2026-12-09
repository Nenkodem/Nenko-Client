package pl.nenko.client.module;

/** "Ustawienie" bedace przyciskiem: klikniecie wykonuje akcje (np. otwiera edytor). Nic nie zapisuje w configu. */
public class ActionSetting extends Setting {
    private final String buttonLabel;
    private final Runnable action;

    public ActionSetting(String id, String label, String buttonLabel, Runnable action) {
        super(id, label);
        this.buttonLabel = buttonLabel;
        this.action = action;
    }

    public String getButtonLabel() {
        return buttonLabel;
    }

    public void run() {
        action.run();
    }
}
