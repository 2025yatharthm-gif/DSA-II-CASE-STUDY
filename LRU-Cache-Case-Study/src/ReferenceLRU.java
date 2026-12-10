import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class ReferenceLRU implements LRUCache {
    private final int capacity;
    private final LinkedHashMap<Integer, Integer> data = new LinkedHashMap<>(16, 0.75f, true);
    private int evictionCount;

    public ReferenceLRU(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative");
        }
        this.capacity = capacity;
    }

    @Override
    public int get(int key) {
        return data.getOrDefault(key, -1);
    }

    @Override
    public void put(int key, int value) {
        if (capacity == 0) return;
        data.put(key, value);
        if (data.size() > capacity) {
            Integer oldestKey = data.entrySet().iterator().next().getKey();
            data.remove(oldestKey);
            evictionCount++;
        }
    }

    @Override
    public int size() {
        return data.size();
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    public int getEvictionCount() {
        return evictionCount;
    }

    public ArrayList<Integer> getRecencyOrder() {
        ArrayList<Integer> result = new ArrayList<>(data.size());
        for (Map.Entry<Integer, Integer> entry : data.entrySet()) {
            result.add(0, entry.getKey());
        }
        return result;
    }

    public boolean validateInvariants() {
        return data.size() <= capacity && data.size() == new java.util.HashSet<>(data.keySet()).size();
    }
}
