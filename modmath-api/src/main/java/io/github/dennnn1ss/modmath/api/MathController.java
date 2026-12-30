package io.github.dennnn1ss.modmath.api;

import io.github.dennnn1ss.modmath.core.LinearSystems;
import io.github.dennnn1ss.modmath.core.ModInt;
import io.github.dennnn1ss.modmath.core.NumberTheory;
import jakarta.validation.Valid;
import java.math.BigInteger;
import java.util.Locale;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import static io.github.dennnn1ss.modmath.api.ApiModels.*;

@RestController
public class MathController {

    @PostMapping("/op/add")
    public ModMathResponse add(@Valid @RequestBody Operation data) {
        return response(new ModInt(data.op1(), data.mod()).add(data.op2()));
    }

    @PostMapping("/op/sub")
    public ModMathResponse subtract(@Valid @RequestBody Operation data) {
        return response(new ModInt(data.op1(), data.mod()).subtract(data.op2()));
    }

    @PostMapping("/op/mul")
    public ModMathResponse multiply(@Valid @RequestBody Operation data) {
        return response(new ModInt(data.op1(), data.mod()).multiply(data.op2()));
    }

    @PostMapping("/op/div")
    public ModMathResponse divide(@Valid @RequestBody Operation data) {
        return response(new ModInt(data.op1(), data.mod()).divide(data.op2()));
    }

    @PostMapping("/op/pow")
    public ModMathResponse power(@Valid @RequestBody Operation data) {
        return response(new ModInt(data.op1(), data.mod()).pow(data.op2()));
    }

    @PostMapping("/op/normalize")
    public ModMathResponse normalize(@Valid @RequestBody UnaryOperation data) {
        return response(new ModInt(data.op1(), data.mod()));
    }

    @PostMapping("/op/inverse")
    public ModMathResponse inverse(@Valid @RequestBody UnaryOperation data) {
        return response(new ModInt(data.op1(), data.mod()).inverse());
    }

    @PostMapping("/op/gcd")
    public IntResponse gcd(@Valid @RequestBody IntOperation data) {
        return new IntResponse(ModInt.gcd(data.op1(), data.op2()));
    }

    @PostMapping("/op/egcd")
    @io.swagger.v3.oas.annotations.Operation(description = "Uses floor division. The returned gcd has the sign of op2 when op2 is nonzero, and of op1 when op2 is zero. The coefficients satisfy op1*x + op2*y = gcd.")
    public EgcdResponse egcd(@Valid @RequestBody IntOperation data) {
        var result = ModInt.egcd(data.op1(), data.op2());
        return new EgcdResponse(result.gcd(), result.x(), result.y());
    }

    @PostMapping("/op/crt")
    public CRTResponse crt(@Valid @RequestBody CRTRequest data) {
        BigInteger result = NumberTheory.chineseRemainderTheorem(data.remainders(), data.moduli());
        BigInteger modulus = data.moduli().stream().reduce(BigInteger.ONE, BigInteger::multiply);
        return new CRTResponse(result, modulus);
    }

    @PostMapping("/op/crt/generalized")
    public LinearCongruenceResponse generalizedCrt(@Valid @RequestBody CRTRequest data) {
        var solution = NumberTheory.solveChineseRemainder(data.remainders(), data.moduli());
        return new LinearCongruenceResponse(solution.orElse(null));
    }

    @PostMapping("/op/linear-congruence")
    public LinearCongruenceResponse linearCongruence(@Valid @RequestBody LinearCongruenceRequest data) {
        var solution = NumberTheory.solveLinearCongruence(data.a(), data.b(), data.mod());
        return new LinearCongruenceResponse(solution.orElse(null));
    }

    @PostMapping("/op/linear-system")
    public LinearSystemResponse linearSystem(@Valid @RequestBody LinearSystemRequest data) {
        if (data.coefficients().size() > MAX_LINEAR_SYSTEM_DIMENSION
                || data.coefficients().stream().anyMatch(row -> row.size() > MAX_LINEAR_SYSTEM_DIMENSION)) {
            throw new IllegalArgumentException("Linear system must have at most "
                    + MAX_LINEAR_SYSTEM_DIMENSION + " rows and columns");
        }
        var solution = LinearSystems.solve(data.coefficients(), data.constants(), data.mod());
        return new LinearSystemResponse(solution.status().name().toLowerCase(Locale.ROOT),
                solution.particular(), solution.basis());
    }

    private ModMathResponse response(ModInt result) {
        return new ModMathResponse(result.value(), result.mod());
    }
}
