package sut;

// sestoft@itu.dk * 2025-05-22

// Based on 2014 TestHashMapSolution.java

//!!! NOT THREADSAFE!!!

//This class is only intended for bug injection and is not correctly implemented. 

//The bug in question for this class is found in the field ItemNode that should be volatile.

import java.util.function.BiConsumer;

// A hash map that permits thread-safe concurrent operations, using
// lock striping (intrinsic locks on Objects created for the purpose).

// The bucketCount must be a multiple of the number lockCount of
// stripes, so that h % lockCount == (h % bucketCount) % lockCount and
// so that h % lockCount is invariant under doubling the number of
// buckets in method reallocateBuckets.  Otherwise there is a risk of
// locking a stripe, only to have the relevant entry moved to a
// different stripe by an intervening call to reallocateBuckets.

public class WrongStripedMap6<K, V> implements OurMap<K, V> {
    // Synchronization policy:
    //   buckets[hash] is guarded by locks[hash%lockCount]
    //   sizes[s]      is guarded by locks[s]

    //!!!This is intentionally wrong!!!
    //the field ItemNode should be volatile
    private ItemNode<K, V>[] buckets;
    private final int lockCount;
    private final Object[] locks;
    private final int[] sizes;

    public WrongStripedMap6(int lockCount) {
        int bucketCount = lockCount; // Must be a multiple of lockCount
        this.lockCount = lockCount;
        this.buckets = makeBuckets(bucketCount);
        this.locks = new Object[lockCount];
        this.sizes = new int[lockCount];
        for (int s = 0; s < lockCount; s++)
            this.locks[s] = new Object();
    }

    @SuppressWarnings("unchecked")
    private static <K, V> ItemNode<K, V>[] makeBuckets(int size) {
        // Java's @$#@?!! type system requires this unsafe cast
        return (ItemNode<K, V>[]) new ItemNode[size];
    }

    // Protect against poor hash functions and make non-negative
    private static <K> int getHash(K k) {
        final int kh = k.hashCode();
        return (kh ^ (kh >>> 16)) & 0x7FFFFFFF;
    }

    // Return true if key k is in map, else false
    public boolean containsKey(K k) {
        final int h = getHash(k), s = h % lockCount;
        synchronized (locks[s]) {
            final int hash = h % buckets.length;
            return ItemNode.search(buckets[hash], k) != null;
        }
    }

    // Return value v associated with key k, or null
    public V get(K k) {
        final int h = getHash(k), s = h % lockCount;
        synchronized (locks[s]) {
            final int hash = h % buckets.length;
            ItemNode<K, V> node = ItemNode.search(buckets[hash], k);
            if (node != null)
                return node.v;
            else
                return null;
        }
    }

    public int size() {
        int result = 0;
        for (int s = 0; s < lockCount; s++)
            synchronized (locks[s]) {
                result += sizes[s];
            }
        return result;
    }

    // Put v at key k, or update if already present.  The logic here has
    // become more contorted because we must not hold the stripe lock
    // when calling reallocateBuckets, otherwise there will be deadlock
    // when two threads working on different stripes try to reallocate
    // at the same time.

    public V put(K k, V v) {
        final int h = getHash(k), s = h % lockCount;
        int afterSize = 0;
        V old = null;
        synchronized (locks[s]) {
            final int hash = h % buckets.length;
            final ItemNode<K, V> node = ItemNode.search(buckets[hash], k);
            if (node != null) {
                old = node.v;
                node.v = v;
            } else {
                buckets[hash] = new ItemNode<K, V>(k, v, buckets[hash]);
                afterSize = ++sizes[s];
            }
        }
        if (afterSize * lockCount > buckets.length)
            reallocateBuckets();
        return old;
    }

    // Remove and return the value at key k if any, else return null
    public V remove(K k) {
        final int h = getHash(k), s = h % lockCount;
        synchronized (locks[s]) {
            final int hash = h % buckets.length;
            ItemNode<K, V> prev = buckets[hash];
            if (prev == null)
                return null;
            else if (k.equals(prev.k)) {      // Delete first ItemNode
                V old = prev.v;
                sizes[s]--;
                buckets[hash] = prev.next;
                return old;
            } else {                          // Search later ItemNodes
                while (prev.next != null && !k.equals(prev.next.k))
                    prev = prev.next;
                // Now prev.next == null || k.equals(prev.next.k)
                if (prev.next != null) {        // Delete ItemNode prev.next
                    V old = prev.next.v;
                    sizes[s]--;
                    prev.next = prev.next.next;
                    return old;
                } else
                    return null;
            }
        }
    }

    // Iterate over the hashmap's entries one stripe at a time; less locking
    public void forEach(BiConsumer<K, V> consumer) {
        final ItemNode<K, V>[] bs = buckets;
        for (int s = 0; s < lockCount; s++)
            synchronized (locks[s]) {
                for (int hash = s; hash < bs.length; hash += lockCount) {
                    ItemNode<K, V> node = bs[hash];
                    while (node != null) {
                        consumer.accept(node.k, node.v);
                        node = node.next;
                    }
                }
            }
    }
    public void reallocateBuckets(){
        lockAllAndThen();
    }
    

    // First lock all stripes.  Then double bucket table size, rehash,
    // and redistribute entries.  Since the number of stripes does not
    // change, and since buckets.length is a multiple of lockCount, a
    // key that belongs to stripe s because (getHash(k) % N) %
    // lockCount == s will continue to belong to stripe s.  Hence the
    // sizes array need not be recomputed.

    // In any case, do not reallocate if the buckets field was updated
    // since the need for reallocation was discovered. CAN THIS HAPPEN?

    private void reallocateHelper(final ItemNode<K,V>[] oldBuckets){
        final ItemNode<K, V>[] bs = buckets;
                // if (oldBuckets == bs){
                 if(oldBuckets == bs){
                    // System.out.printf("Reallocating from %d buckets%n", buckets.length);
                    final ItemNode<K, V>[] newBuckets = makeBuckets(2 * bs.length);
                    for (int hash = 0; hash < bs.length; hash++) {
                        ItemNode<K, V> node = bs[hash];
                        while (node != null) {
                            final int newHash = getHash(node.k) % newBuckets.length;
                            ItemNode<K, V> next = node.next;
                            node.next = newBuckets[newHash];
                            newBuckets[newHash] = node;
                            node = next;
                        }
                    }
                    buckets = newBuckets;
                }
    }

    // Lock all stripes, perform the action, then unlock all stripes
    private void lockAllAndThen() {
        lockAllAndThen(0);
    }

    private void lockAllAndThen(int nextStripe) {
        if (nextStripe >= lockCount){
            reallocateHelper(buckets);
    }else
            synchronized (locks[nextStripe]) {
                lockAllAndThen(nextStripe + 1);
            }
    }

    static class ItemNode<K, V> {
        private final K k;
        private V v;
        private ItemNode<K, V> next;

        public ItemNode(K k, V v, ItemNode<K, V> next) {
            this.k = k;
            this.v = v;
            this.next = next;
        }

        // Assumes locks[getHash(k) % lockCount] is held by the thread
        public static <K, V> ItemNode<K, V> search(ItemNode<K, V> node, K k) {
            while (node != null && !k.equals(node.k))
                node = node.next;
            return node;
        }
    }

    public static void main(String[] args) throws InterruptedException {

            int threadCount = 5;
            int range = 7;
            int perThread = 50;

            WrongStripedMap6<Integer, String> map = new WrongStripedMap6<>(4);
            // StripedMap<Integer, String> map = new StripedMap<>(4);
            final Thread[] threads = new Thread[threadCount];
        final long[] keySumPerThread = new long[threadCount];
        final int[][] addedByPerThread = new int[threadCount][threadCount];


        for (int t = 0; t < threadCount; t++) {
            final int myThread = t;
            threads[t] = new Thread(() -> {

//                System.out.println("hello");


                final int[] addedBy = new int[threadCount];
                // Sum of keys added, minus sum of keys removed, by the thread in question
                long keySum = 0;


                for (int i = 0; i < perThread; i++) {

                    // Make them all operate on the x-range so there's potential for higher contention
                    int key = (myThread + i) % range;

                    final String value = String.format("%02d:%d", myThread, key);
                    // 	  System.out.print(value + " ");
                    if (!map.containsKey(key)) {
                        String oldValue = map.put(key, value);
                        if (oldValue == null) {
                            // add to the sum if it wasnt in the map previously
                            keySum += key;
                            addedBy[myThread]++;

                        } else {
                            // if it is already there, remove old value, add new
                            int oldThread = Integer.parseInt(oldValue.substring(0, 2));
                            addedBy[oldThread]--;
                            addedBy[myThread]++;
                        }
                    } else {

                        String v = map.get(key);
                        if (v != null) {
                            final int valueKey = Integer.parseInt(v.substring(3));
                            assert key == valueKey : "mid-run key/value mismatch";
                        }

                    }


                    if ((i & 7) == 0) { // so we churn the set eery 8th operation
                        String old = map.remove(key);
                        if (old != null) {
                            keySum -= key;
                            int oldT = Integer.parseInt(old.substring(0, 2));
                            addedBy[oldT]--;
                        }
                    }
                }
                keySumPerThread[myThread] = keySum;
                System.arraycopy(addedBy, 0, addedByPerThread[myThread], 0, threadCount);


            }, "t" + (myThread + 1)); // names: t1,t2,... (so we can use it with uniform scheduler names);
        }


        // Start & join (JPF mode: no barrier needed; JVM stress: optionally add a latch like peter did)
        for (Thread th : threads) th.start();
        for (Thread th : threads) th.join();

        long totalKeySum = 0L;
        int[] totalAddedBy = new int[threadCount];
        for (int t = 0; t < threadCount; t++) {
            totalKeySum += keySumPerThread[t];
            for (int u = 0; u < threadCount; u++) {
                totalAddedBy[u] += addedByPerThread[t][u];
            }
        }


        final long[] actualKeySum = new long[1],
                actualSize = new long[1];

        final int[] actualAddedBy = new int[threadCount];


        map.forEach((k, v) -> {
            actualKeySum[0] += k;
            actualSize[0]++;
            int madeBy = Integer.parseInt(v.substring(0, 2));
            int valueKey = Integer.parseInt(v.substring(3));
            assert k == valueKey : "end key/value mismatch";
            actualAddedBy[madeBy]++;
        });


        assert actualSize[0] == map.size() : "Actual size mismatch";

        assert actualKeySum[0] == totalKeySum : "Keysum mismatch";

        for (int t = 0; t < threadCount; t++) {
            assert totalAddedBy[t] == actualAddedBy[t] : "addedBy mismatch t=" + t;
        }

    }
}

