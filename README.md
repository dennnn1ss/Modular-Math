# modMath

[![Java CI](https://github.com/dennnn1ss/Modular-Math/actions/workflows/java.yml/badge.svg)](https://github.com/dennnn1ss/Modular-Math/actions/workflows/java.yml)

modMath provides modular arithmetic, linear congruences, linear systems modulo a prime, the Chinese remainder theorem, and the classical Caesar, Affine, and Vigenère ciphers. The math library uses `BigInteger` and is independent of Spring. The classical ciphers are intended for learning.

| Maven module | Purpose |
| --- | --- |
| `modmath-core` | Reusable Java library for modular arithmetic, number theory, and classical ciphers |
| `modmath-api` | Spring Boot REST API with Swagger UI and OpenAPI |
| `modmath-cli` | Standalone command-line calculator for modular arithmetic and congruences |

## Build and run

Install JDK 21 or later. The included Maven Wrapper downloads Maven on first use.

```sh
git clone https://github.com/dennnn1ss/Modular-Math.git
cd Modular-Math
./mvnw verify
java -jar modmath-api/target/modmath-api-1.0.0-SNAPSHOT.jar
```

On Windows PowerShell, use `./mvnw.cmd verify`. The same `java -jar` command starts the API.
On Unix, the Maven Wrapper can unpack either the ZIP with `unzip` or the
TAR.GZ with `tar`. Each archive is checked against its own SHA-256 digest.

CI runs the Maven tests and checks both executable JARs. After building, you can run the packaged checks from the project root with `bash .github/scripts/smoke-test.sh`.

## Command line

After building from the project root, run the CLI directly with Java.

```sh
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar help
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar inverse 3 7
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar linear 6 8 14
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar linear-system '2,3;1,1' '6,5' 7
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar crt-generalized '2,5' '6,9'
```

In plain-text mode, incompatible congruences print `no solution`. Invalid arguments print an error to stderr and return exit code 2.

### JSON output and batch input

Put `--json` before a calculation command to get one UTF-8 JSON object. Successful
calculations return `{"result":...}`. Invalid arguments return
`{"error":"..."}` and exit with code 2.

```sh
java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar --json linear-system '2,3;1,1' '6,5' 7
# {"result":{"status":"unique","particular":[2,3],"basis":[]}}
```

Batch mode reads a UTF-8 JSON array from a file or from stdin with `batch -`.
Each entry has a `command` and an `args` array of strings, using the same
arguments as the corresponding CLI command.

```sh
printf '%s\n' '[{"command":"inverse","args":["3","7"]},{"command":"linear","args":["2","1","4"]}]' \
  | java -jar modmath-cli/target/modmath-cli-1.0.0-SNAPSHOT.jar batch -
# [{"result":5},{"result":null}]
```

Batch results follow input order. An invalid entry produces its own error and
the other entries still run. If any entry fails, the process exits with code 2.
Failure to write standard output or use the batch temporary file exits with code 1.
An incompatible congruence is a valid calculation with a null result. An
incompatible linear system has the status `inconsistent`.

## Java library

Run `./mvnw install` from the project root, or `./mvnw.cmd install` on Windows, to make the snapshot available in your local Maven repository. Then add the dependency to your project's POM.

```xml
<dependency>
    <groupId>io.github.dennnn1ss</groupId>
    <artifactId>modmath-core</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

```java
import io.github.dennnn1ss.modmath.core.ModInt;
import io.github.dennnn1ss.modmath.core.NumberTheory;

import java.math.BigInteger;
import java.util.List;

var a = new ModInt(BigInteger.valueOf(5), BigInteger.valueOf(7));
System.out.println(a.divide(BigInteger.valueOf(4)).value()); // 3

var remainders = List.of(BigInteger.TWO, BigInteger.valueOf(3), BigInteger.TWO);
var moduli = List.of(BigInteger.valueOf(3), BigInteger.valueOf(5), BigInteger.valueOf(7));
System.out.println(NumberTheory.chineseRemainderTheorem(remainders, moduli)); // 23
```

`ModInt.compareTo` compares residues within the same modulus. To sort values
from different moduli, supply a comparator such as
`Comparator.comparing(ModInt::mod).thenComparing(ModInt::value)`.

`gcd` returns a nonnegative result. The extended algorithm `egcd` uses floor
division and returns coefficients satisfying `a × x + b × y = gcd`. Its
reported `gcd` has the sign of `b` when `b` is nonzero, or the sign of `a`
when `b` is zero. This also applies to the CLI and REST extended GCD operations.

### Mathematical contracts

All integer inputs in the Java API use `BigInteger` unless an overload accepts
`long`. The core targets Java 21 and has no Spring dependency. Signed inputs
are accepted where noted below.

#### Modular arithmetic

`new ModInt(a, n)` requires `n > 1` and stores the representative
`a mod n` in `[0, n)`. The modulus may be composite. Addition, subtraction,
negation and multiplication return new values. Division requires the divisor
to be coprime to `n`. A negative exponent also requires an inverse.
Operations on two `ModInt` values require the same modulus.

```java
var x = new ModInt(-2, 7);
System.out.println(x.value());                      // 5
System.out.println(x.pow(BigInteger.valueOf(-1)).value()); // 3
```

Invalid moduli, noninvertible values and mismatched moduli raise
`InvalidModError`, `InvalidInverseError` and `InvalidModOperationError`,
respectively. These classes extend `ModIntException`, a runtime exception.
`ModInt.gcd` returns a nonnegative gcd. `ModInt.egcd` uses floor division
and returns `gcd, x, y` satisfying `a*x + b*y = gcd`. For signed inputs,
the gcd has the sign of `b` when `b != 0`, or the sign of `a` otherwise.

`ModInt.totient(n)` requires `n > 0` and computes Euler's totient by
trial division. For a large prime it may test divisors up to `sqrt(n)`,
so it is unsuitable for large cryptographic inputs. The implementation
does not use a fast factorization algorithm.

#### Congruences and CRT

`NumberTheory.solveLinearCongruence(a, b, n)` solves `a*x ≡ b (mod n)`
for `n > 1`. It returns an empty `Optional` if there is no solution.
Otherwise every solution is `remainder + k*period` for integer `k`,
with `0 <= remainder < period` and `period = n / gcd(a, n)`.
For example, `6*x ≡ 8 (mod 14)` gives `x = 6 + 7k`.

`solveChineseRemainder` accepts nonempty equally sized lists of signed
remainders and moduli greater than one. It supports noncoprime moduli and
returns an empty `Optional` for incompatible equations. Its period is the
least common multiple of the moduli. For remainders `[2, 5]` and moduli
`[6, 9]`, the result is `14 mod 18`.

`solveCoprimeChineseRemainder` requires pairwise coprime moduli and returns
the canonical remainder and their product as the period.
`chineseRemainderTheorem` returns only that remainder. Invalid inputs and
noncoprime moduli in these two methods raise an exception.

#### Linear systems

`LinearSystems.solve(A, b, p)` solves `A*x = b (mod p)` over a prime
field. Supply a nonempty rectangular matrix, one constant per row and a
positive probable prime modulus. Entries may be negative. The modulus is
tested with `BigInteger.isProbablePrime(100)`.

```java
import io.github.dennnn1ss.modmath.core.LinearSystems;
import java.math.BigInteger;
import java.util.List;

var solution = LinearSystems.solve(
    List.of(List.of(BigInteger.ONE, BigInteger.TWO, BigInteger.valueOf(3))),
    List.of(BigInteger.valueOf(4)), BigInteger.valueOf(7));
// MULTIPLE, particular [4, 0, 0], basis [[5, 1, 0], [4, 0, 1]]
```

For `UNIQUE`, the particular vector is the only solution and the basis is
empty. For `MULTIPLE`, add any field-linear combination of the basis
vectors to the particular vector. For `INCONSISTENT`, both lists are empty.
Basis vectors are ordered by increasing free column. The returned basis and
its vectors are immutable lazy lists with constant-time indexed access.
`solveParticular(A, b, p)` returns the status and particular vector without
building the basis. The existing `solve` method and CLI and REST system
responses continue to include the full basis.

For `r` rows and `c` columns, elimination uses up to
`O(r*c*min(r,c))` field operations and a dense augmented matrix of
`O(r*(c+1))` entries. The lazy basis stores the coefficients connecting
pivot and free columns. Reading or serializing the entire basis still visits
every coordinate, so large underdetermined systems can produce very large
output. Integer arithmetic costs also depend on the modulus size. The core
does not impose the HTTP dimension limits listed below.

### Tests and benchmarks

Run `./mvnw -pl modmath-core test` for the core tests. Surefire runs both
JUnit tests and jqwik property tests, including comparisons against small
exhaustive oracles and cipher round trips. Failed generated cases can be
reproduced using the seed printed by jqwik.

The optional JMH profile builds benchmarks for big-integer elimination and
CRT validation. Build and list them with

```sh
./mvnw -Pbenchmarks -pl modmath-benchmarks -am package -DskipTests
java -jar modmath-benchmarks/target/modmath-benchmarks.jar -l
```

Run the same JAR without `-l` to execute the benchmarks. Measurements
depend on the JVM and hardware.

## REST API

The server listens on port 8000 by default. See [Swagger UI](http://localhost:8000/docs) and the [OpenAPI document](http://localhost:8000/openapi.json).

| POST route | JSON request fields | JSON response fields |
| --- | --- | --- |
| `/op/add`, `/op/sub`, `/op/mul`, `/op/div`, `/op/pow` | `op1`, `op2`, `mod` | `result`, `mod` |
| `/op/normalize`, `/op/inverse` | `op1`, `mod` | `result`, `mod` |
| `/op/gcd` | `op1`, `op2` | `result` |
| `/op/egcd` | `op1`, `op2` | `gcd`, `x`, `y` |
| `/op/crt` | `remainders`, `moduli` | `result`, `modulus` |
| `/op/crt/generalized` | `remainders`, `moduli` | `solution` |
| `/op/linear-congruence` | `a`, `b`, `mod` | `solution` |
| `/op/linear-system` | `coefficients`, `constants`, `mod` | `status`, `particular`, `basis` |
| `/crypto/caesar/encrypt`, `/crypto/caesar/decrypt` | `text`, `key`, optional `alphabet` | `result` |
| `/crypto/affine/encrypt`, `/crypto/affine/decrypt` | `text`, `a`, `b`, optional `alphabet` | `result` |
| `/crypto/vigenere/encrypt`, `/crypto/vigenere/decrypt` | `text`, `keyword`, optional `alphabet` | `result` |

```sh
curl -H 'Content-Type: application/json' \
  -d '{"remainders":[2,3,2],"moduli":[3,5,7]}' \
  http://localhost:8000/op/crt
# {"result":23,"modulus":105}
```

```sh
curl -H 'Content-Type: application/json' \
  -d '{"text":"HELLO","key":3}' \
  http://localhost:8000/crypto/caesar/encrypt
# {"result":"KHOOR"}
```

The default alphabet is `ABCDEFGHIJKLMNOPQRSTUVWXYZ`. A custom alphabet must
contain distinct Unicode code points. Text, alphabets, and Vigenère keywords
must use valid Unicode characters. An isolated UTF-16 surrogate is rejected.

The linear congruence endpoint solves `a × x ≡ b (mod mod)`. For
`{"a":6,"b":8,"mod":14}` it returns `{"solution":{"remainder":6,"period":7}}`.
All solutions have the form `6 + 7k` for integer `k`. An inconsistent
congruence returns `{"solution":null}`.

The generalized CRT endpoint accepts moduli that share factors. For
`{"remainders":[2,5],"moduli":[6,9]}` it returns
`{"solution":{"remainder":14,"period":18}}`. Incompatible systems return
`{"solution":null}`.

The linear system endpoint solves `A × x ≡ b` for a prime modulus. Each row
of `coefficients` is one equation and has one corresponding entry in
`constants`. The HTTP endpoint accepts up to 128 rows and 128 columns and
returns HTTP 400 for larger matrices. The Java entry point is
`LinearSystems.solve`.

```sh
curl -H 'Content-Type: application/json' \
  -d '{"coefficients":[[2,3],[1,1]],"constants":[6,5],"mod":7}' \
  http://localhost:8000/op/linear-system
# {"status":"unique","particular":[2,3],"basis":[]}
```

For `multiple`, add any linear combination of the `basis` vectors to
`particular` modulo `mod` to obtain all solutions. For `inconsistent`, both
arrays are empty.

### REST request limits

Configure the following Spring properties in `application.properties` or through
Spring Boot environment variables (for example `MODMATH_LIMITS_BODYBYTES`).
These limits apply to the HTTP API. The Java library has its own contracts.

| Property | Default | Allowed configuration range |
| --- | ---: | ---: |
| `modmath.limits.body-bytes` | 1048576 | 1–16777216 |
| `modmath.limits.integer-digits` | 1000 | 1–10000 |
| `modmath.limits.linear-dimension` | 128 | 1–512 |
| `modmath.limits.linear-modulus-digits` | 128 | 1–10000 |
| `modmath.limits.crt-count` | 128 | 1–1024 |
| `modmath.limits.text-length` | 16384 | 1–1048576 |
| `modmath.limits.alphabet-length` | 4096 | 1–1048576 |
| `modmath.limits.keyword-length` | 4096 | 1–1048576 |

Duplicate JSON field names are rejected with HTTP 422, including when the
values agree.

The body limit counts bytes, including requests sent with chunked transfer
encoding. Oversized bodies return HTTP 413 with `PayloadTooLarge`. Cipher
lengths count UTF-16 code units. The linear dimension also bounds the number
of constants. The linear-system modulus has a separate decimal digit limit,
also subject to the general integer limit. Both CRT lists are bounded by
`crt-count`. These field limits
return HTTP 400 with `ValidationError`.

Integer fields, including the prime modulus for linear systems, accept JSON
integers, integral decimal numbers, numeric strings and booleans (`true` is 1
and `false` is 0). The digit limit bounds the mantissa digits and the expanded
integer digits, excluding the sign. Exponent magnitude must also be at most
the digit limit. Invalid or oversized numbers return HTTP 422 before integer
expansion. JSON parser constraints are adjusted with the configured digit
limit. The body limit can impose a tighter bound on a request containing
many numbers. OpenAPI documents the configured field limits and error responses.

If `alphabet-length` is configured below 26, provide a custom alphabet
within that limit. The default 26-letter alphabet is also validated.
