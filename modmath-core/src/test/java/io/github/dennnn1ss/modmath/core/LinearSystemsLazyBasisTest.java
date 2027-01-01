package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LinearSystemsLazyBasisTest {
    @Test
    void preservesOrderedImmutableDirectionsForBothArithmeticPaths() {
        for (BigInteger mod : List.of(BigInteger.valueOf(7), BigInteger.TWO.pow(61).subtract(BigInteger.ONE))) {
            var row = new ArrayList<>(List.of(BigInteger.ONE, BigInteger.TWO, BigInteger.valueOf(3)));
            var solution = LinearSystems.solve(List.of(row), List.of(BigInteger.valueOf(4)), mod);
            row.set(1, BigInteger.ZERO);
            assertEquals(LinearSystems.Status.MULTIPLE, solution.status());
            assertEquals(List.of(BigInteger.valueOf(4), BigInteger.ZERO, BigInteger.ZERO), solution.particular());
            assertEquals(List.of(mod.subtract(BigInteger.TWO), BigInteger.ONE, BigInteger.ZERO),
                    solution.basis().get(0));
            assertEquals(List.of(mod.subtract(BigInteger.valueOf(3)), BigInteger.ZERO, BigInteger.ONE),
                    solution.basis().get(1));
            assertThrows(UnsupportedOperationException.class, () -> solution.basis().set(0, List.of()));
            assertThrows(UnsupportedOperationException.class, () -> solution.basis().get(0).set(0, BigInteger.ZERO));
            assertThrows(IndexOutOfBoundsException.class, () -> solution.basis().get(2));
            assertThrows(IndexOutOfBoundsException.class, () -> solution.basis().get(0).get(3));
            var particular = LinearSystems.solveParticular(List.of(List.of(BigInteger.ONE, BigInteger.TWO,
                    BigInteger.valueOf(3))), List.of(BigInteger.valueOf(4)), mod);
            assertEquals(solution.status(), particular.status());
            assertEquals(solution.particular(), particular.particular());
        }
    }

    @Test
    void externalSolutionListsAreDefensivelyCopied() {
        var direction = new ArrayList<>(List.of(BigInteger.ONE));
        var basis = new ArrayList<List<BigInteger>>(List.of(direction));
        var particular = new ArrayList<>(List.of(BigInteger.ZERO));
        var solution = new LinearSystems.Solution(LinearSystems.Status.MULTIPLE, particular, basis);
        direction.set(0, BigInteger.ZERO);
        basis.clear();
        particular.set(0, BigInteger.ONE);
        assertEquals(List.of(List.of(BigInteger.ONE)), solution.basis());
        assertEquals(List.of(BigInteger.ZERO), solution.particular());
    }

    @Test
    void particularModePreservesInconsistentAndUniqueStatuses() {
        var row = List.of(BigInteger.ONE);
        assertEquals(LinearSystems.Status.INCONSISTENT, LinearSystems.solveParticular(List.of(row, row),
                List.of(BigInteger.ZERO, BigInteger.ONE), BigInteger.TWO).status());
        assertEquals(LinearSystems.Status.UNIQUE, LinearSystems.solveParticular(List.of(row),
                List.of(BigInteger.ONE), BigInteger.TWO).status());
    }

    @Test
    void bigFieldHandlesUnitAndNonunitPivots() {
        BigInteger mod = BigInteger.TWO.pow(61).subtract(BigInteger.ONE);
        var solution = LinearSystems.solve(List.of(
                List.of(BigInteger.ONE, BigInteger.TWO, BigInteger.valueOf(3)),
                List.of(BigInteger.ZERO, BigInteger.TWO, BigInteger.ONE)),
                List.of(BigInteger.valueOf(4), BigInteger.valueOf(6)), mod);
        assertEquals(List.of(mod.subtract(BigInteger.TWO), BigInteger.valueOf(3), BigInteger.ZERO),
                solution.particular());
        assertEquals(List.of(List.of(mod.subtract(BigInteger.TWO), mod.subtract(BigInteger.TWO.modInverse(mod)),
                BigInteger.ONE)), solution.basis());
    }

    @Test
    void wideSystemFitsInSmallHeap() throws Exception {
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        String java = Path.of(System.getProperty("java.home"), "bin", executable).toString();
        String testClasses = Path.of(HeapProbe.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        String coreClasses = Path.of(LinearSystems.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        Process process = new ProcessBuilder(java, "-Xmx48m", "-cp", testClasses + System.getProperty("path.separator")
                + coreClasses, HeapProbe.class.getName()).redirectErrorStream(true).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Heap probe timed out");
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(0, process.exitValue(), output);
        } finally {
            process.destroyForcibly();
        }
    }

    public static final class HeapProbe {
        public static void main(String[] args) {
            int width = 20_000;
            var row = new ArrayList<>(Collections.nCopies(width, BigInteger.ONE));
            var solution = LinearSystems.solve(List.of(row), List.of(BigInteger.ZERO), BigInteger.valueOf(7));
            if (solution.basis().size() != width - 1
                    || !solution.basis().get(width - 2).get(0).equals(BigInteger.valueOf(6))
                    || !solution.basis().get(width - 2).get(width - 1).equals(BigInteger.ONE)
                    || !solution.basis().get(0).get(width - 1).equals(BigInteger.ZERO)) {
                throw new AssertionError("Unexpected lazy basis");
            }
        }
    }
}
