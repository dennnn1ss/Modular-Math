package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.Objects;

/** An immutable integer in Z/nZ, where n is greater than one. */
public final class ModInt implements Comparable<ModInt> {
    private final BigInteger value;
    private final BigInteger mod;

    public ModInt(BigInteger value, BigInteger mod) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(mod, "mod");
        if (mod.compareTo(BigInteger.ONE) <= 0) {
            throw new InvalidModError("Modulus must be greater than 1, got " + mod);
        }
        this.mod = mod;
        this.value = value.mod(mod);
    }

    public ModInt(long value, long mod) {
        this(BigInteger.valueOf(value), BigInteger.valueOf(mod));
    }

    public BigInteger value() {
        return value;
    }

    public BigInteger mod() {
        return mod;
    }

    private BigInteger checkedValue(ModInt other) {
        Objects.requireNonNull(other, "other");
        if (!mod.equals(other.mod)) {
            throw new InvalidModOperationError("Modulus must be the same, got " + mod + " and " + other.mod);
        }
        return other.value;
    }

    public ModInt add(BigInteger other) {
        return new ModInt(value.add(other), mod);
    }

    public ModInt add(ModInt other) {
        return add(checkedValue(other));
    }

    public ModInt subtract(BigInteger other) {
        return new ModInt(value.subtract(other), mod);
    }

    public ModInt subtract(ModInt other) {
        return subtract(checkedValue(other));
    }

    public ModInt negate() {
        return new ModInt(value.negate(), mod);
    }

    public ModInt multiply(BigInteger other) {
        return new ModInt(value.multiply(other), mod);
    }

    public ModInt multiply(ModInt other) {
        return multiply(checkedValue(other));
    }

    public ModInt divide(BigInteger other) {
        return multiply(new ModInt(other, mod).inverse());
    }

    public ModInt divide(ModInt other) {
        return divide(checkedValue(other));
    }

    public ModInt inverse() {
        ExtendedGcd result = egcd(value, mod);
        if (!result.gcd().equals(BigInteger.ONE)) {
            throw new InvalidInverseError("Value and modul must be coprime,got " + value + " and " + mod);
        }
        return new ModInt(result.x(), mod);
    }

    public ModInt pow(BigInteger exponent) {
        ModInt base = exponent.signum() < 0 ? inverse() : this;
        return new ModInt(base.value.modPow(exponent.abs(), mod), mod);
    }

    public static BigInteger gcd(BigInteger a, BigInteger b) {
        return a.gcd(b);
    }

    public record ExtendedGcd(BigInteger gcd, BigInteger x, BigInteger y) {}

    /**
     * Returns g, x and y such that ax + by = g, using floor division.
     * For signed inputs, g has the sign of the last nonzero divisor
     * (or of a when b is zero), and need not be nonnegative.
     */
    public static ExtendedGcd egcd(BigInteger a, BigInteger b) {
        BigInteger oldR = a;
        BigInteger r = b;
        BigInteger oldX = BigInteger.ONE;
        BigInteger x = BigInteger.ZERO;
        BigInteger oldY = BigInteger.ZERO;
        BigInteger y = BigInteger.ONE;
        while (r.signum() != 0) {
            BigInteger[] division = oldR.divideAndRemainder(r);
            BigInteger quotient = division[0];
            BigInteger nextR = division[1];
            if (nextR.signum() != 0 && nextR.signum() != r.signum()) {
                quotient = quotient.subtract(BigInteger.ONE);
                nextR = nextR.add(r);
            }
            BigInteger nextX = oldX.subtract(quotient.multiply(x));
            BigInteger nextY = oldY.subtract(quotient.multiply(y));
            oldR = r;
            r = nextR;
            oldX = x;
            x = nextX;
            oldY = y;
            y = nextY;
        }
        return new ExtendedGcd(oldR, oldX, oldY);
    }

    /** Computes Euler's totient by trial division. */
    public static BigInteger totient(BigInteger n) {
        if (n.signum() <= 0) {
            throw new IllegalArgumentException("totient function is only defined for positive integers");
        }
        BigInteger result = n;
        BigInteger factor = BigInteger.TWO;
        while (factor.multiply(factor).compareTo(n) <= 0) {
            if (n.mod(factor).signum() == 0) {
                do {
                    n = n.divide(factor);
                } while (n.mod(factor).signum() == 0);
                result = result.subtract(result.divide(factor));
            }
            factor = factor.equals(BigInteger.TWO) ? BigInteger.valueOf(3) : factor.add(BigInteger.TWO);
        }
        if (n.compareTo(BigInteger.ONE) > 0) {
            result = result.subtract(result.divide(n));
        }
        return result;
    }

    /**
     * Compares canonical representatives with the same modulus.
     * Different moduli are rejected.
     */
    @Override
    public int compareTo(ModInt other) {
        return value.compareTo(checkedValue(other));
    }

    public int compareTo(BigInteger other) {
        return value.compareTo(other.mod(mod));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ModInt number && value.equals(number.value) && mod.equals(number.mod);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, mod);
    }

    @Override
    public String toString() {
        return "(" + value + " % " + mod + ")";
    }
}
