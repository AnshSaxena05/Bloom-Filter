import java.util.HashSet;

/** Measures false-positive rate, lookup throughput and memory vs HashSet. Plain timing loop, no JMH. */
public class BloomBenchmark {
    static volatile long sink;

    public static void main(String[] args) {
        int n = 1_000_000;
        System.out.println("n=" + n + " items");
        System.out.printf("%-8s %-6s %-12s %-12s %-14s %-12s%n", "target", "k", "bits/item", "measured", "expected", "MiB");
        for (double p : new double[]{0.1, 0.01, 0.001, 0.0001}) {
            BloomFilter f = new BloomFilter(n, p);
            for (int i = 0; i < n; i++) f.add("user:" + i);
            int fp = 0, trials = 2_000_000;
            for (int i = 0; i < trials; i++) if (f.mightContain("miss:" + i)) fp++;
            System.out.printf("%-8s %-6d %-12.2f %-12.5f %-14.5f %-12.2f%n", p, f.hashCount(),
                (double) f.bitSize() / n, (double) fp / trials, f.expectedFpp(), f.memoryBytes() / 1048576.0);
        }

        BloomFilter f = new BloomFilter(n, 0.01);
        String[] keys = new String[n];
        for (int i = 0; i < n; i++) { keys[i] = "user:" + i; f.add(keys[i]); }
        System.gc();
        long before = rtUsed();
        HashSet<String> set = new HashSet<>(2 * n);
        for (int i = 0; i < n; i++) set.add(keys[i]);
        System.gc();
        double setMiB = (rtUsed() - before) / 1048576.0;
        String[] miss = new String[n];
        for (int i = 0; i < n; i++) miss[i] = "miss:" + i;

        for (int w = 0; w < 3; w++) { run(f, set, keys, miss, false); }
        System.out.println("\nLookup throughput, 1M keys, best of 5 (ns/op):");
        double bh = 1e9, bs = 1e9, bhm = 1e9, bsm = 1e9;
        for (int r = 0; r < 5; r++) {
            double[] x = run(f, set, keys, miss, true);
            bh = Math.min(bh, x[0]); bs = Math.min(bs, x[1]); bhm = Math.min(bhm, x[2]); bsm = Math.min(bsm, x[3]);
        }
        System.out.printf("Bloom   hit  %.1f ns/op | miss %.1f ns/op%n", bh, bhm);
        System.out.printf("HashSet hit  %.1f ns/op | miss %.1f ns/op%n", bs, bsm);
        System.out.printf("HashSet overhead (table + entries, keys shared with the array): %.2f MiB%n", setMiB);
        System.out.printf("Bloom filter memory: %.2f MiB for %d items at p=0.01%n", f.memoryBytes() / 1048576.0, n);
    }

    static long rtUsed() { Runtime r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory(); }

    static double[] run(BloomFilter f, HashSet<String> s, String[] keys, String[] miss, boolean time) {
        int n = keys.length; long c = 0;
        long t0 = System.nanoTime(); for (String k : keys) if (f.mightContain(k)) c++;
        double bh = (System.nanoTime() - t0) / (double) n;
        t0 = System.nanoTime(); for (String k : keys) if (s.contains(k)) c++;
        double sh = (System.nanoTime() - t0) / (double) n;
        t0 = System.nanoTime(); for (String k : miss) if (f.mightContain(k)) c++;
        double bm = (System.nanoTime() - t0) / (double) n;
        t0 = System.nanoTime(); for (String k : miss) if (s.contains(k)) c++;
        double sm = (System.nanoTime() - t0) / (double) n;
        sink = c;
        return new double[]{bh, sh, bm, sm};
    }
}
