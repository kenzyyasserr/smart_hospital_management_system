package managers;

import design.Entity;
import java.util.ArrayList;
import java.util.List;

public abstract class EntityManager<T extends Entity> {
    protected final List<T> items = new ArrayList<>();

    public int nextId() {
        int max = 0;
        for (T item : items) {
            if (item.getId() > max) max = item.getId();
        }
        return max + 1;
    }

    public T getById(int id) {
        for (T item : items) {
            if (item.getId() == id) return item;
        }
        return null;
    }

    public List<T> getAll() {
        return List.copyOf(items);
    }

    // every manager saves to its own file
    public abstract void save();
}