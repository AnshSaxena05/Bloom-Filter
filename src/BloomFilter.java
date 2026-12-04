/**
 * Bloom filter backed by a long[] bit array.
 * Sizing: m = -n ln p / (ln 2)^2, k = round(m/n ln 2).
 * Hashing: one 128-bit style mix (murmur3 finalizer on two seeds) combined with
 * Kirsch-Mitzenmacher double hashing: g_i(x) = h1 + i*h2.
 */
public final class BloomFilter {
    private final long[] bits;
    private final long m;
    private final int k;
    private long added;

    public BloomFilter(int expectedItems, double falsePositiveRate) {
        if (expectedItems <= 0 || falsePositiveRate <= 0 || falsePositiveRate >= 1)
            throw new IllegalArgumentException("bad parameters");
        this.m = optimalBits(expectedItems, falsePositiveRate);
        this.k = optimalHashes(m, expectedItems);
        this.bits = new long[(int) ((m + 63) >>> 6)];
    }

    public static long optimalBits(int n, double p) {
        return (long) Math.ceil(-n * Math.log(p) / (Math.log(2) * Math.log(2)));
    }

    public static int optimalHashes(long m, int n) {
        return Math.max(1, (int) Math.round((double) m / n * Math.log(2)));
    }

    private static long mix(long z) {
        z ^= z >>> 33; z *= 0xff51afd7ed558ccdL;
        z ^= z >>> 33; z *= 0xc4ceb9fe1a85ec53L;
        z ^= z >>> 33;
        return z;
    }

    private static long fnv(String s) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0, len = s.length(); i < len; i++) { h ^= s.charAt(i); h *= 0x100000001b3L; }
        return h;
    }

    public void add(String item) {
        long h = fnv(item);
        long h1 = mix(h), h2 = mix(h ^ 0x9e3779b97f4a7c15L) | 1L;
        for (int i = 0; i < k; i++) {
            long idx = ((h1 + i * h2) >>> 1) % m;
            bits[(int) (idx >>> 6)] |= 1L << (idx & 63);
        }
        added++;
    }

    public boolean mightContain(String item) {
        long h = fnv(item);
        long h1 = mix(h), h2 = mix(h ^ 0x9e3779b97f4a7c15L) | 1L;
        for (int i = 0; i < k; i++) {
            long idx = ((h1 + i * h2) >>> 1) % m;
            if ((bits[(int) (idx >>> 6)] & (1L << (idx & 63))) == 0) return false;
        }
        return true;
    }

    public long bitSize() { return m; }
    public int hashCount() { return k; }
    public long size() { return added; }
    public long memoryBytes() { return (long) bits.length * 8; }

    /** Expected false-positive rate given the items added so far: (1 - e^(-kn/m))^k. */
    public double expectedFpp() {
        return Math.pow(1 - Math.exp(-(double) k * added / m), k);
    }
}
