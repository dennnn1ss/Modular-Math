package io.github.dennnn1ss.modmath.benchmarks;

import io.github.dennnn1ss.modmath.core.LinearSystems;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.math.BigInteger;
import java.util.List;
import java.util.Random;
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
public class ReduceBigBenchmark {
    private static final BigInteger MOD = BigInteger.ONE.shiftLeft(127).subtract(BigInteger.ONE);
    private static final MethodHandle REDUCE_BIG = reducer();

    @Param({"16", "48"})
    public int size;

    @Param({"1", "2"})
    public int pivot;

    private BigInteger[][] original;

    private static MethodHandle reducer() {
        try {
            var lookup = MethodHandles.privateLookupIn(LinearSystems.class, MethodHandles.lookup());
            return lookup.findStatic(LinearSystems.class, "reduceBig",
                    MethodType.methodType(List.class, BigInteger[][].class, BigInteger.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Setup
    public void setup() {
        // L * U has the requested pivot at each elimination step.
        var random = new Random(42);
        var lower = new BigInteger[size][size];
        var upper = new BigInteger[size][size + 1];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                lower[i][j] = j < i ? BigInteger.valueOf(1 + random.nextInt(1000))
                        : j == i ? BigInteger.ONE : BigInteger.ZERO;
                upper[i][j] = j > i ? BigInteger.valueOf(1 + random.nextInt(1000))
                        : j == i ? BigInteger.valueOf(pivot) : BigInteger.ZERO;
            }
            upper[i][size] = BigInteger.valueOf(random.nextInt(1000));
        }
        original = new BigInteger[size][size + 1];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j <= size; j++) {
                BigInteger sum = BigInteger.ZERO;
                for (int k = 0; k <= i; k++) {
                    sum = sum.add(lower[i][k].multiply(upper[k][j]));
                }
                original[i][j] = sum.mod(MOD);
            }
        }
    }

    @Benchmark
    @SuppressWarnings("unchecked")
    public List<Integer> reduceBig() throws Throwable {
        // Reduction mutates the matrix, so each invocation gets a fresh copy.
        BigInteger[][] matrix = new BigInteger[size][];
        for (int i = 0; i < size; i++) {
            matrix[i] = original[i].clone();
        }
        return (List<Integer>) REDUCE_BIG.invokeExact(matrix, MOD);
    }
}
