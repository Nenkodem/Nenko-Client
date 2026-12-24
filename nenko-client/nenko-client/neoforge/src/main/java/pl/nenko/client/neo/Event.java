package pl.nenko.client.neo;

import java.util.ArrayList;
import java.util.List;

/** Lista zarejestrowanych funkcji; wywoluje je NenkoNeoForge albo mixiny z tego pakietu. */
public final class Event<T> {
    private final List<T> listeners = new ArrayList<>();

    public void register(T listener) {
        listeners.add(listener);
    }

    public List<T> listeners() {
        return List.copyOf(listeners);
    }

    public void clear() {
        listeners.clear();
    }
}
