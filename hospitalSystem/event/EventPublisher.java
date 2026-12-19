package event;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Observer pattern (the subject). The facade publishes an event after every change,
// and every open screen that subscribed refreshes itself, so the dashboard, queue and
// schedule always show the same data.
// (It is a Singleton so every screen talks to the same publisher. A Singleton does not
// count towards the five required patterns.)
public class EventPublisher {
    private static final EventPublisher INSTANCE = new EventPublisher();

    // copy-on-write list: a screen can subscribe or unsubscribe while an event is being sent
    private final List<AppListener> listeners = new CopyOnWriteArrayList<>();

    private EventPublisher() {}

    public static EventPublisher getInstance() { return INSTANCE; }

    public void subscribe(AppListener listener) {
        if (listener != null && !listeners.contains(listener)) listeners.add(listener);
    }

    public void unsubscribe(AppListener listener) {
        listeners.remove(listener);
    }

    public void publish(EventType type) {
        for (AppListener listener : listeners) {
            try {
                listener.onDataChanged(type);
            } catch (RuntimeException e) {
                // one broken screen must not stop the others from refreshing
                System.err.println("A listener failed on " + type + ": " + e.getMessage());
            }
        }
    }
}
