public class BloomFilterTest {
    static void check(boolean c, String msg) { if (!c) throw new AssertionError(msg); }
    public static void main(String[] a) {
        BloomFilter f = new BloomFilter(10_000, 0.01);
        for (int i = 0; i < 10_000; i++) f.add("key-" + i);
        for (int i = 0; i < 10_000; i++) check(f.mightContain("key-" + i), "false negative at " + i);
        int fp = 0, trials = 100_000;
        for (int i = 0; i < trials; i++) if (f.mightContain("absent-" + i)) fp++;
        double rate = (double) fp / trials;
        check(rate < 0.015, "false positive rate too high: " + rate);
        check(BloomFilter.optimalBits(1000, 0.01) == 9586, "size formula");
        check(BloomFilter.optimalHashes(9586, 1000) == 7, "hash count formula");
        System.out.println("OK: no false negatives, measured fpp=" + rate);
    }
}
