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
