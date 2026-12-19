package event;

// Observer: a screen implements this and is told when data it shows has changed
public interface AppListener {
    void onDataChanged(EventType type);
}
