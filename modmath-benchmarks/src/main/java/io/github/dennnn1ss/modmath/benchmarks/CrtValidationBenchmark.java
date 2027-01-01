package io.github.dennnn1ss.modmath.benchmarks;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;

@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
public class CrtValidationBenchmark {
    @Param({"16", "64", "256"})
    public int size;

    private List<BigInteger> moduli;

    @Setup
    public void setup() {
        var values = new ArrayList<BigInteger>(size);
        BigInteger next = BigInteger.valueOf(1000);
        for (int i = 0; i < size; i++) {
            next = next.nextProbablePrime();
            values.add(next);
        }
        moduli = List.copyOf(values);
    }

    @Benchmark
    public BigInteger cumulative() {
        BigInteger product = BigInteger.ONE;
        for (BigInteger modulus : moduli) {
            if (!modulus.gcd(product).equals(BigInteger.ONE)) {
                throw new IllegalArgumentException("Moduli must be pairwise coprime");
            }
            product = product.multiply(modulus);
        }
        return product;
    }

    @Benchmark
    public BigInteger pairwise() {
        BigInteger product = BigInteger.ONE;
        for (int i = 0; i < moduli.size(); i++) {
            BigInteger modulus = moduli.get(i);
            for (int j = 0; j < i; j++) {
                if (!modulus.gcd(moduli.get(j)).equals(BigInteger.ONE)) {
                    throw new IllegalArgumentException("Moduli must be pairwise coprime");
                }
            }
            product = product.multiply(modulus);
        }
        return product;
    }
}
