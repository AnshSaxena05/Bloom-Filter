import java.util.BitSet;

public class Main{
    private final BitSet bitset;
    private final int bitsetSize;
    private final int hashCount;

    public Main(int expectedItems, double falsePositiveProb) {
        this.bitsetSize = getSize(expectedItems, falsePositiveProb);
        this.hashCount = getHashCount(bitsetSize, expectedItems);
        this.bitset = new BitSet(bitsetSize);
    }

    // Add item
    public void add(String item) {
        int[] hashes = getHashes(item, hashCount, bitsetSize);
        for (int h : hashes) {
            bitset.set(h);
        }
    }

    // Check item
    public boolean check(String item) {
        int[] hashes = getHashes(item, hashCount, bitsetSize);
        for (int h : hashes) {
            if (!bitset.get(h)) {
                return false;
            }
        }
        return true;
    }

    // Generate multiple hash values (double hashing)
    private int[]  getHashes(String item, int hashCount, int bitsetSize) {
        int[] hashes = new int[hashCount];

        int h1 = item.hashCode();
        int h2 = Integer.rotateLeft(h1, 16); // second hash function

        for (int i = 0; i < hashCount; i++) {
            int combinedHash = h1 + i * h2;
            if (combinedHash < 0) combinedHash = ~combinedHash;
            hashes[i] = combinedHash % bitsetSize;
        }

        return hashes;
    }

    // Formula for size of bit array
    public static int getSize(int n, double p) {
        return (int) Math.ceil(-(n * Math.log(p)) / (Math.pow(Math.log(2), 2)));
    }

    // Formula for number of hash functions required
    public static int getHashCount(int m, int n) {
        int count = (int) Math.round(((double) m / n) * Math.log(2));
        System.out.println("Number of hashes required "+count);
        return count;
    }

    public static void main(String[] args) {
        int n = 1000; // expected number of items
        double p = 0.01; // false positive probability

        Main bloom = new Main(n, p);

        bloom.add("apple");
        bloom.add("banana");
        bloom.add("cherry");

        System.out.println("apple -> " + bloom.check("apple"));   // true
        System.out.println("banana -> " + bloom.check("banana")); // true
        System.out.println("mango -> " + bloom.check("mango"));   // probably false
    }
}
