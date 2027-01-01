package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.Objects;

/**
 * An immutable residue in {@code Z/nZ}, where {@code n > 1}. Values are stored
 * in the canonical range {@code 0 <= value < n}. Arithmetic returns new residues.
 * Division and negative powers require invertible operands.
 */
public final class ModInt implements Comparable<ModInt> {
    private final BigInteger value;
    private final BigInteger mod;

    /**
     * Creates a residue from any signed integer.
     * @param value integer to normalize
     * @param mod modulus greater than one
     * @throws NullPointerException if either argument is null
     * @throws InvalidModError if the modulus is at most one
     */
    public ModInt(BigInteger value, BigInteger mod) {
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(mod, "mod");
        if (mod.compareTo(BigInteger.ONE) <= 0) {
            throw new InvalidModError("Modulus must be greater than 1, got " + mod);
        }
        this.mod = mod;
        this.value = value.mod(mod);
    }

    /**
     * Creates a residue from signed long values.
     * @param value integer to normalize
     * @param mod modulus greater than one
     * @throws InvalidModError if the modulus is at most one
     */
    public ModInt(long value, long mod) {
        this(BigInteger.valueOf(value), BigInteger.valueOf(mod));
    }

    /**
     * Returns the canonical nonnegative representative.
     * @return the stored value
     */
    public BigInteger value() {
        return value;
    }

    /**
     * Returns the modulus.
     * @return the stored modulus
     */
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

    /**
     * Adds an integer modulo this modulus.
     * @param other integer to add
     * @return the sum
     */
    public ModInt add(BigInteger other) {
        return new ModInt(value.add(other), mod);
    }

    /**
     * Adds a residue with the same modulus.
     * @param other residue to add
     * @return the sum
     * @throws InvalidModOperationError if the moduli differ
     */
    public ModInt add(ModInt other) {
        return add(checkedValue(other));
    }

    /**
     * Subtracts an integer modulo this modulus.
     * @param other integer to subtract
     * @return the difference
     */
    public ModInt subtract(BigInteger other) {
        return new ModInt(value.subtract(other), mod);
    }

    /**
     * Subtracts a residue with the same modulus.
     * @param other residue to subtract
     * @return the difference
     * @throws InvalidModOperationError if the moduli differ
     */
    public ModInt subtract(ModInt other) {
        return subtract(checkedValue(other));
    }

    /**
     * Negates this residue.
     * @return the additive inverse
     */
    public ModInt negate() {
        return new ModInt(value.negate(), mod);
    }

    /**
     * Multiplies by an integer modulo this modulus.
     * @param other integer to multiply by
     * @return the product
     */
    public ModInt multiply(BigInteger other) {
        return new ModInt(value.multiply(other), mod);
    }

    /**
     * Multiplies by a residue with the same modulus.
     * @param other residue to multiply by
     * @return the product
     * @throws InvalidModOperationError if the moduli differ
     */
    public ModInt multiply(ModInt other) {
        return multiply(checkedValue(other));
    }

    /**
     * Divides by an integer through its modular inverse.
     * @param other divisor
     * @return the quotient
     * @throws InvalidInverseError if the divisor is not coprime to the modulus
     */
    public ModInt divide(BigInteger other) {
        return multiply(new ModInt(other, mod).inverse());
    }

    /**
     * Divides by a residue with the same modulus.
     * @param other divisor
     * @return the quotient
     * @throws InvalidModOperationError if the moduli differ
     * @throws InvalidInverseError if the divisor is not invertible
     */
    public ModInt divide(ModInt other) {
        return divide(checkedValue(other));
    }

    /**
     * Computes the multiplicative inverse.
     * @return a residue whose product with this residue is one
     * @throws InvalidInverseError if the value and modulus are not coprime
     */
    public ModInt inverse() {
        ExtendedGcd result = egcd(value, mod);
        if (!result.gcd().equals(BigInteger.ONE)) {
            throw new InvalidInverseError("Value and modulus must be coprime, got " + value + " and " + mod);
        }
        return new ModInt(result.x(), mod);
    }

    /**
     * Raises this residue to an integer power. Negative exponents use the inverse.
     * @param exponent signed exponent
     * @return the modular power
     * @throws InvalidInverseError if the exponent is negative and this residue is not invertible
     */
    public ModInt pow(BigInteger exponent) {
        ModInt base = exponent.signum() < 0 ? inverse() : this;
        return new ModInt(base.value.modPow(exponent.abs(), mod), mod);
    }

    /**
     * Computes the nonnegative greatest common divisor.
     * @param a first integer
     * @param b second integer
     * @return the gcd, or zero when both inputs are zero
     */
    public static BigInteger gcd(BigInteger a, BigInteger b) {
        return a.gcd(b);
    }

    /**
     * A Bézout identity for the inputs to {@link #egcd}.
     * @param gcd signed greatest common divisor
     * @param x coefficient of the first input
     * @param y coefficient of the second input
     */
    public record ExtendedGcd(BigInteger gcd, BigInteger x, BigInteger y) {}

    /**
     * Returns g, x and y such that ax + by = g, using floor division.
     * For signed inputs, g has the sign of the last nonzero divisor
     * (or of a when b is zero), and need not be nonnegative.
     * @param a first integer
     * @param b second integer
     * @return the signed gcd and Bézout coefficients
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

    /**
     * Computes Euler's totient by trial division. Large prime inputs can require
     * testing divisors up to the square root of the input.
     * @param n positive integer
     * @return the number of integers in {@code [1, n]} coprime to {@code n}
     * @throws IllegalArgumentException if {@code n <= 0}
     */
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
     * @param other residue to compare
     * @return the comparison of canonical representatives
     * @throws InvalidModOperationError if the moduli differ
     */
    @Override
    public int compareTo(ModInt other) {
        return value.compareTo(checkedValue(other));
    }

    /**
     * Compares this residue with the canonical representative of an integer.
     * @param other integer to normalize and compare
     * @return the comparison of canonical representatives
     */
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
