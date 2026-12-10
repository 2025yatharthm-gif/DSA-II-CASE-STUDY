public class DoublyLinkedList {
    public static class Node {
        public int key;
        public int value;
        public Node previous;
        public Node next;

        public Node(int key, int value) {
            this.key = key;
            this.value = value;
        }
    }

    private final Node head = new Node(0, 0);
    private final Node tail = new Node(0, 0);
    private int nodeCount;

    public DoublyLinkedList() {
        head.next = tail;
        tail.previous = head;
    }

    public void addToFront(Node node) {
        node.next = head.next;
        node.previous = head;
        head.next.previous = node;
        head.next = node;
        nodeCount++;
    }

    public void removeNode(Node node) {
        node.previous.next = node.next;
        node.next.previous = node.previous;
        node.previous = null;
        node.next = null;
        nodeCount--;
    }

    public void moveToFront(Node node) {
        removeNode(node);
        addToFront(node);
    }

    public Node removeLRU() {
        if (tail.previous == head) {
            return null;
        }
        Node leastRecentlyUsed = tail.previous;
        removeNode(leastRecentlyUsed);
        return leastRecentlyUsed;
    }

    public int size() {
        return nodeCount;
    }

    public java.util.List<Integer> getKeysFromMRUToLRU() {
        java.util.ArrayList<Integer> keys = new java.util.ArrayList<>(nodeCount);
        Node current = head.next;
        while (current != tail) {
            keys.add(current.key);
            current = current.next;
        }
        return keys;
    }
}
