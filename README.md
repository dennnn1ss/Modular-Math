# modMath

[![Java CI](https://github.com/dennnn1ss/Modular-Math/actions/workflows/java.yml/badge.svg)](https://github.com/dennnn1ss/Modular-Math/actions/workflows/java.yml)

modMath is a Java library for modular arithmetic, the Chinese remainder theorem, and the classical Caesar, Affine, and Vigenère ciphers. A Spring Boot application exposes the same operations over HTTP. The math library uses `BigInteger` and is independent of Spring. The classical ciphers are intended for learning.

## Build and run

Install JDK 21 or later. The included Maven Wrapper downloads Maven on first use.

```sh
git clone https://github.com/dennnn1ss/Modular-Math.git
cd Modular-Math
./mvnw verify
./mvnw spring-boot:run
```

On Windows PowerShell, use `./mvnw.cmd verify` and `./mvnw.cmd spring-boot:run`. To start the packaged application after `verify`, run `java -jar target/modmath-1.0.0-SNAPSHOT.jar`.

## Java library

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

The default alphabet is `ABCDEFGHIJKLMNOPQRSTUVWXYZ`.

The linear congruence endpoint solves `a × x ≡ b (mod mod)`. For
`{"a":6,"b":8,"mod":14}` it returns `{"solution":{"remainder":6,"period":7}}`.
All solutions have the form `6 + 7k` for integer `k`. An inconsistent
congruence returns `{"solution":null}`.

The generalized CRT endpoint accepts moduli that share factors. For
`{"remainders":[2,5],"moduli":[6,9]}` it returns
`{"solution":{"remainder":14,"period":18}}`. Incompatible systems return
`{"solution":null}`.
