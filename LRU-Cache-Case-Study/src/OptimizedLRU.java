import java.util.HashMap;
import java.util.HashSet;

public class OptimizedLRU implements LRUCache {
    private final int capacity;
    private final HashMap<Integer, DoublyLinkedList.Node> map = new HashMap<>();
    private final DoublyLinkedList list = new DoublyLinkedList();
    private int evictionCount;

    public OptimizedLRU(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("Capacity cannot be negative");
        }
        this.capacity = capacity;
    }

    @Override
    public int get(int key) {
        DoublyLinkedList.Node node = map.get(key);
        if (node == null) {
            return -1;
        }
        list.moveToFront(node);
        return node.value;
    }

    @Override
    public void put(int key, int value) {
        if (capacity == 0) {
            return;
        }
        DoublyLinkedList.Node node = map.get(key);
        if (node != null) {
            node.value = value;
            list.moveToFront(node);
            return;
        }
        node = new DoublyLinkedList.Node(key, value);
        list.addToFront(node);
        map.put(key, node);
        if (map.size() > capacity) {
            DoublyLinkedList.Node removed = list.removeLRU();
            if (removed != null) {
                map.remove(removed.key);
                evictionCount++;
            }
        }
    }

    @Override
    public int size() {
        return map.size();
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    /**
     * Read-only lookup used by the demonstration: returns the stored value
     * without moving the node, or -1 when the key is absent.
     */
    public int peek(int key) {
        DoublyLinkedList.Node node = map.get(key);
        return node == null ? -1 : node.value;
    }

    public int getEvictionCount() {
        return evictionCount;
    }

    public java.util.List<Integer> getRecencyOrder() {
        return list.getKeysFromMRUToLRU();
    }

    public boolean validateInvariants() {
        if (map.size() > capacity || map.size() != list.size()) return false;
        HashSet<Integer> keys = new HashSet<>();
        java.util.List<Integer> order = getRecencyOrder();
        if (order.size() != map.size()) return false;
        for (Integer key : order) {
            if (!map.containsKey(key) || !keys.add(key)) return false;
        }
        return keys.size() == map.size();
    }
}
