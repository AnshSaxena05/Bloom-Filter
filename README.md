# Bloom-Filter

From-scratch Bloom filter in Java: a space-efficient probabilistic data structure for set-membership testing. No dependencies.

## Code

| File | What it is |
| --- | --- |
| `src/BloomFilter.java` | `long[]` bit array, optimal sizing, murmur3-style mixing with Kirsch-Mitzenmacher double hashing |
| `src/BloomFilterTest.java` | No false negatives, measured false-positive rate under bound, sizing formulas |
| `src/BloomBenchmark.java` | False-positive rate vs target, lookup time and memory vs `HashSet<String>` |
| `src/Main.java` | The original first version (kept for history) |

Sizing: `m = -n ln p / (ln 2)^2` bits, `k = round(m / n * ln 2)` hashes.

## Run

```
mkdir out
javac -d out src/BloomFilter.java src/BloomFilterTest.java src/BloomBenchmark.java
java -cp out BloomFilterTest
java -Xmx2g -cp out BloomBenchmark
```

## Results (1,000,000 items)

Measured on OpenJDK 11.0.30, Intel Xeon Platinum 8375C @ 2.90GHz, 1 vCPU container, plain timing loop (not JMH), best of 5 after warm-up. Raw output in `BENCHMARKS.txt`.

| Target false-positive rate | Hashes (k) | Bits per item | Measured | Memory |
| --- | --- | --- | --- | --- |
| 0.1 | 3 | 4.79 | 0.10069 | 0.57 MiB |
| 0.01 | 7 | 9.59 | 0.01004 | 1.14 MiB |
| 0.001 | 10 | 14.38 | 0.00101 | 1.71 MiB |
| 0.0001 | 13 | 19.17 | 0.00010 | 2.29 MiB |

False positives were counted over 2,000,000 keys that were never added. Measured rates match the theoretical `(1 - e^(-kn/m))^k`.

At p = 0.01, 1M items:

| | Memory | Lookup (hit) | Lookup (miss) |
| --- | --- | --- | --- |
| Bloom filter | 1.14 MiB | 39.4 ns | 49.6 ns |
| `HashSet<String>` | 37.17 MiB (table and entries only, keys not counted) | 10.0 ns | 9.9 ns |

About 33x less memory. Lookups are about 4-5x slower here: `HashSet` reuses the `String` hash cached in each key, while the filter hashes every character on each lookup. The trade is memory for a small, tunable false-positive rate.
