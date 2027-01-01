package io.github.dennnn1ss.modmath.core;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Algorithms for linear congruences and simultaneous congruences. */
public final class NumberTheory {
    private NumberTheory() {}

    /**
     * Represents all integers of the form {@code remainder + k * period}.
     * Results returned by this class have a positive period and a remainder in
     * the range {@code 0 <= remainder < period}.
     * @param remainder canonical representative
     * @param period positive spacing between solutions
     */
    public record CongruenceSolution(BigInteger remainder, BigInteger period) {}

    /**
     * Solves ax ≡ b (mod modulus). When a solution exists, every solution is
     * congruent to the returned remainder modulo the returned period.
     * @param a coefficient, possibly negative
     * @param b right-hand side, possibly negative
     * @param modulus modulus greater than one
     * @return the solution class, or empty if no solution exists
     * @throws InvalidModError if the modulus is at most one
     */
    public static Optional<CongruenceSolution> solveLinearCongruence(BigInteger a, BigInteger b,
                                                                    BigInteger modulus) {
        if (modulus.compareTo(BigInteger.ONE) <= 0) {
            throw new InvalidModError("Modulus must be greater than 1, got " + modulus);
        }
        var bezout = ModInt.egcd(a, modulus);
        BigInteger[] quotientAndRemainder = b.divideAndRemainder(bezout.gcd());
        if (quotientAndRemainder[1].signum() != 0) {
            return Optional.empty();
        }
        BigInteger period = modulus.divide(bezout.gcd());
        BigInteger remainder = bezout.x().multiply(quotientAndRemainder[0]).mod(period);
        return Optional.of(new CongruenceSolution(remainder, period));
    }

    /**
     * Solves simultaneous congruences with arbitrary moduli greater than one.
     * Returns an empty result when the congruences are incompatible.
     * The period is the least common multiple of the moduli.
     * @param remainders signed residues, in equation order
     * @param moduli corresponding moduli
     * @return the combined solution class, or empty if incompatible
     * @throws IllegalArgumentException if the lists are null, empty, unequal in size,
     *         or contain a null remainder
     * @throws InvalidModError if a modulus is null or at most one
     */
    public static Optional<CongruenceSolution> solveChineseRemainder(List<BigInteger> remainders,
                                                                      List<BigInteger> moduli) {
        validateCrtLists(remainders, moduli);
        // Validate the entire input before attempting a merge, even if an
        // earlier pair is incompatible. Iterators also support linked lists.
        var remainderIterator = remainders.iterator();
        for (BigInteger modulus : moduli) {
            validateCrtEntry(remainderIterator.next(), modulus);
        }

        remainderIterator = remainders.iterator();
        var modulusIterator = moduli.iterator();
        BigInteger period = modulusIterator.next();
        BigInteger remainder = remainderIterator.next().mod(period);
        while (modulusIterator.hasNext()) {
            // Write x = remainder + period * k and solve for k modulo the next modulus.
            BigInteger modulus = modulusIterator.next();
            var step = solveLinearCongruence(period, remainderIterator.next().subtract(remainder), modulus);
            if (step.isEmpty()) {
                return Optional.empty();
            }
            remainder = remainder.add(period.multiply(step.get().remainder()));
            period = period.multiply(step.get().period());
            // Both the old remainder and k are canonical, so the sum is
            // already in [0, oldPeriod * stepPeriod).
        }
        return Optional.of(new CongruenceSolution(remainder, period));
    }

    private static void validateCrtLists(List<BigInteger> remainders, List<BigInteger> moduli) {
        if (remainders == null || moduli == null) {
            throw new IllegalArgumentException("Remainders and moduli lists cannot be null");
        }
        if (remainders.size() != moduli.size()) {
            throw new IllegalArgumentException("Remainders and moduli lists must have the same length");
        }
        if (moduli.isEmpty()) {
            throw new IllegalArgumentException("Moduli list cannot be empty");
        }
    }

    private static void validateCrtEntry(BigInteger remainder, BigInteger modulus) {
        if (modulus == null || modulus.compareTo(BigInteger.ONE) <= 0) {
            throw new InvalidModError("Modulus must be greater than 1, got " + modulus);
        }
        if (remainder == null) {
            throw new IllegalArgumentException("Remainders cannot contain null");
        }
    }

    /**
     * Returns the canonical representative for pairwise coprime moduli.
     * @param remainders signed residues, in equation order
     * @param moduli corresponding pairwise coprime moduli greater than one
     * @return the least nonnegative solution
     * @throws IllegalArgumentException if the lists are invalid or moduli are not coprime
     * @throws InvalidModError if a modulus is null or at most one
     */
    public static BigInteger chineseRemainderTheorem(List<BigInteger> remainders, List<BigInteger> moduli) {
        return solveCoprimeChineseRemainder(remainders, moduli).remainder();
    }

    /**
     * Solves simultaneous congruences with pairwise coprime moduli.
     * @param remainders signed residues, in equation order
     * @param moduli corresponding pairwise coprime moduli greater than one
     * @return the canonical representative and the product of the moduli as period
     * @throws IllegalArgumentException if the lists are invalid or moduli are not coprime
     * @throws InvalidModError if a modulus is null or at most one
     */
    public static CongruenceSolution solveCoprimeChineseRemainder(List<BigInteger> remainders, List<BigInteger> moduli) {
        validateCrtLists(remainders, moduli);
        var inputRemainders = remainders.iterator();
        // Index the validated prefix for pairwise checks without repeated
        // random access to a potentially linked input list.
        List<BigInteger> previous = new ArrayList<>(moduli.size());
        BigInteger totalModulus = BigInteger.ONE;
        for (BigInteger modulus : moduli) {
            validateCrtEntry(inputRemainders.next(), modulus);
            // A modulus is coprime to the prefix product exactly when it is
            // coprime to every modulus in that prefix.
            if (!modulus.gcd(totalModulus).equals(BigInteger.ONE)) {
                // Find the first offending pair for the existing diagnostic.
                for (BigInteger earlier : previous) {
                    if (!modulus.gcd(earlier).equals(BigInteger.ONE)) {
                        throw new IllegalArgumentException("Moduli must be pairwise coprime, but gcd("
                                + earlier + ", " + modulus + ") != 1");
                    }
                }
            }
            previous.add(modulus);
            totalModulus = totalModulus.multiply(modulus);
        }
        BigInteger result = BigInteger.ZERO;
        var remainderIterator = remainders.iterator();
        for (BigInteger modulus : previous) {
            BigInteger partialModulus = totalModulus.divide(modulus);
            BigInteger inverse = partialModulus.modInverse(modulus);
            result = result.add(remainderIterator.next().multiply(partialModulus).multiply(inverse));
        }
        return new CongruenceSolution(result.mod(totalModulus), totalModulus);
    }
}
