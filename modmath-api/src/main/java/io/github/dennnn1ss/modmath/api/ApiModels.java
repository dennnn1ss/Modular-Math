package io.github.dennnn1ss.modmath.api;

import io.github.dennnn1ss.modmath.core.NumberTheory.CongruenceSolution;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigInteger;
import java.util.List;

public final class ApiModels {
    private ApiModels() {}
    public static final int MAX_LINEAR_SYSTEM_DIMENSION = 128;

    public record Operation(@NotNull BigInteger op1, @NotNull BigInteger op2,
                            @NotNull @DecimalMin(value = "1", inclusive = false) BigInteger mod) {}
    public record UnaryOperation(@NotNull BigInteger op1,
                                 @NotNull @DecimalMin(value = "1", inclusive = false) BigInteger mod) {}
    public record IntOperation(@NotNull BigInteger op1, @NotNull BigInteger op2) {}
    public record CRTRequest(@NotNull List<@NotNull BigInteger> remainders,
                             @NotNull List<@NotNull BigInteger> moduli) {}
    public record LinearCongruenceRequest(@NotNull BigInteger a, @NotNull BigInteger b,
                                          @NotNull @DecimalMin(value = "1", inclusive = false) BigInteger mod) {}
    public record LinearSystemRequest(@NotNull @Schema(description = "At most " + MAX_LINEAR_SYSTEM_DIMENSION + " rows, each with at most " + MAX_LINEAR_SYSTEM_DIMENSION + " coefficients.") List<@NotNull List<@NotNull BigInteger>> coefficients,
                                      @NotNull @Schema(description = "One constant per row, at most " + MAX_LINEAR_SYSTEM_DIMENSION + ".") List<@NotNull BigInteger> constants,
                                      @NotNull @DecimalMin(value = "1", inclusive = false) BigInteger mod) {}

    public static class CaesarRequest {
        @NotNull public String text;
        @NotNull public BigInteger key;
        @Schema(defaultValue = "ABCDEFGHIJKLMNOPQRSTUVWXYZ") public String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    }

    public static class AffineRequest {
        @NotNull public String text;
        @NotNull public BigInteger a;
        @NotNull public BigInteger b;
        @Schema(defaultValue = "ABCDEFGHIJKLMNOPQRSTUVWXYZ") public String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    }

    public static class VigenereRequest {
        @NotNull public String text;
        @NotNull public String keyword;
        @Schema(defaultValue = "ABCDEFGHIJKLMNOPQRSTUVWXYZ") public String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    }

    public record ModMathResponse(BigInteger result, BigInteger mod) {}
    public record IntResponse(BigInteger result) {}
    public record EgcdResponse(BigInteger gcd, BigInteger x, BigInteger y) {}
    public record CipherResponse(String result) {}
    public record CRTResponse(BigInteger result, BigInteger modulus) {}
    public record LinearCongruenceResponse(CongruenceSolution solution) {}
    public record LinearSystemResponse(@Schema(allowableValues = {"unique", "multiple", "inconsistent"}) String status,
                                       List<BigInteger> particular, List<List<BigInteger>> basis) {}
    public record ErrorResponse(String error, String detail) {}
}
