package io.github.dennnn1ss.modmath.cli;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.AbstractList;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StreamingJsonTest {
    @Test
    void streamsLazyValuesWithoutClosingTheCallerOutput() {
        var reads = new AtomicInteger();
        var written = new AtomicInteger();
        var closed = new boolean[1];
        var firstWriteAfter = new AtomicInteger(-1);
        var values = lazyValues(50_000, reads);
        OutputStream sink = new OutputStream() {
            @Override public void write(int value) {
                firstWriteAfter.compareAndSet(-1, reads.get());
                written.incrementAndGet();
            }
            @Override public void write(byte[] bytes, int offset, int length) {
                firstWriteAfter.compareAndSet(-1, reads.get());
                written.addAndGet(length);
            }
            @Override public void close() { closed[0] = true; }
        };
        var out = new PrintStream(sink, true, StandardCharsets.UTF_16LE);
        assertEquals(0, JsonOutput.writeJsonLine(out, new JsonOutput.ResultEnvelope(values), 0));
        assertEquals(50_000, reads.get());
        assertTrue(firstWriteAfter.get() < 50_000);
        assertTrue(written.get() > 100_000);
        assertFalse(closed[0]);
    }

    @Test
    void stopsTraversingLazyValuesWhenOutputFails() {
        var reads = new AtomicInteger();
        var values = lazyValues(50_000, reads);
        var out = new PrintStream(new OutputStream() {
            @Override public void write(int value) throws IOException { throw new IOException("failed"); }
        }, true, StandardCharsets.UTF_8);
        assertEquals(1, JsonOutput.writeJsonLine(out, new JsonOutput.ResultEnvelope(values), 0));
        assertTrue(reads.get() < 50_000);
    }

    @Test
    void streamsLargeLinearSystemBasisThroughTheCli() {
        String coefficients = String.join(",", Collections.nCopies(500, "0"));
        var bytes = new AtomicInteger();
        var out = new PrintStream(new OutputStream() {
            @Override public void write(int value) { bytes.incrementAndGet(); }
            @Override public void write(byte[] buffer, int offset, int length) { bytes.addAndGet(length); }
        }, true, StandardCharsets.UTF_8);
        assertEquals(0, ModMathCli.run(new String[]{"--json", "linear-system", coefficients, "0", "7"}, out, out));
        assertTrue(bytes.get() > 500_000);
    }

    private static AbstractList<Integer> lazyValues(int size, AtomicInteger reads) {
        return new AbstractList<>() {
            @Override public Integer get(int index) {
                if (index < 0 || index >= size) throw new IndexOutOfBoundsException(index);
                reads.incrementAndGet();
                return index;
            }
            @Override public int size() { return size; }
        };
    }
}
