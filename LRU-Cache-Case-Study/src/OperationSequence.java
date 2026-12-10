public class OperationSequence {
    public final boolean[] gets;
    public final int[] keys;
    public final int[] values;

    public OperationSequence(int operationCount) {
        gets = new boolean[operationCount];
        keys = new int[operationCount];
        values = new int[operationCount];
    }
}
