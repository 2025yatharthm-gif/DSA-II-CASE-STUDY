import java.util.ArrayList;

public class ListBasedLRU implements LRUCache {
    private final int capacity;
    private final ArrayList<Record> records = new ArrayList<>();
    private int evictionCount;

    public ListBasedLRU(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative");
        }
        this.capacity = capacity;
    }

    @Override
    public int get(int key) {
        for (int i = 0; i < records.size(); i++) {
            Record record = records.get(i);
            if (record.key == key) {
                records.remove(i);
                records.add(0, record);
                return record.value;
            }
        }
        return -1;
    }

    @Override
    public void put(int key, int value) {
        if (capacity == 0) {
            return;
        }
        for (int i = 0; i < records.size(); i++) {
            if (records.get(i).key == key) {
                records.remove(i);
                records.add(0, new Record(key, value));
                return;
            }
        }
        records.add(0, new Record(key, value));
        if (records.size() > capacity) {
            records.remove(records.size() - 1);
            evictionCount++;
        }
    }

    @Override
    public int size() {
        return records.size();
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    /**
     * Read-only lookup used by the demonstration: returns the stored value
     * without changing recency, or -1 when the key is absent.
     */
    public int peek(int key) {
        for (Record record : records) {
            if (record.key == key) {
                return record.value;
            }
        }
        return -1;
    }

    public int getEvictionCount() {
        return evictionCount;
    }

    public java.util.List<Integer> getRecencyOrder() {
        java.util.ArrayList<Integer> keys = new java.util.ArrayList<>(records.size());
        for (Record record : records) {
            keys.add(record.key);
        }
        return keys;
    }

    public boolean validateInvariants() {
        if (records.size() > capacity) return false;
        java.util.HashSet<Integer> keys = new java.util.HashSet<>();
        for (Record record : records) {
            if (!keys.add(record.key)) return false;
        }
        return true;
    }
}
