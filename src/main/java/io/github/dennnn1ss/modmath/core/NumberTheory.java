package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.List;

public final class NumberTheory {
    private NumberTheory() {}

    /** Solves simultaneous congruences with pairwise coprime moduli. */
    public static BigInteger chineseRemainderTheorem(List<BigInteger> remainders, List<BigInteger> moduli) {
        if (remainders.size() != moduli.size()) {
            throw new IllegalArgumentException("Remainders and moduli lists must have the same length");
        }
        if (moduli.isEmpty()) {
            throw new IllegalArgumentException("Moduli list cannot be empty");
        }
        BigInteger totalModulus = BigInteger.ONE;
        for (int i = 0; i < moduli.size(); i++) {
            BigInteger modulus = moduli.get(i);
            if (modulus.compareTo(BigInteger.ONE) <= 0) {
                throw new InvalidModError("Modulus must be greater than 1, got " + modulus);
            }
            for (int j = 0; j < i; j++) {
                if (!modulus.gcd(moduli.get(j)).equals(BigInteger.ONE)) {
                    throw new IllegalArgumentException("Moduli must be pairwise coprime, but gcd("
                            + moduli.get(j) + ", " + modulus + ") != 1");
                }
            }
            totalModulus = totalModulus.multiply(modulus);
        }
        BigInteger result = BigInteger.ZERO;
        for (int i = 0; i < moduli.size(); i++) {
            BigInteger modulus = moduli.get(i);
            BigInteger partialModulus = totalModulus.divide(modulus);
            BigInteger inverse = partialModulus.modInverse(modulus);
            result = result.add(remainders.get(i).multiply(partialModulus).multiply(inverse));
        }
        return result.mod(totalModulus);
    }
}
