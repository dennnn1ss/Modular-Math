package io.github.dennnn1ss.modmath.api;

import io.github.dennnn1ss.modmath.cipher.AffineCipher;
import io.github.dennnn1ss.modmath.cipher.CaesarCipher;
import io.github.dennnn1ss.modmath.cipher.VigenereCipher;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import static io.github.dennnn1ss.modmath.api.ApiModels.*;

@RestController
public class CipherController {
    private final ApiLimits limits;

    public CipherController(ApiLimits limits) {
        this.limits = limits;
    }
    @PostMapping("/crypto/caesar/encrypt")
    public CipherResponse caesarEncrypt(@Valid @RequestBody CaesarRequest data) {
        limits.checkCipher(data.text, data.alphabet, null);
        return new CipherResponse(new CaesarCipher(data.key, data.alphabet).encrypt(data.text));
    }

    @PostMapping("/crypto/caesar/decrypt")
    public CipherResponse caesarDecrypt(@Valid @RequestBody CaesarRequest data) {
        limits.checkCipher(data.text, data.alphabet, null);
        return new CipherResponse(new CaesarCipher(data.key, data.alphabet).decrypt(data.text));
    }

    @PostMapping("/crypto/affine/encrypt")
    public CipherResponse affineEncrypt(@Valid @RequestBody AffineRequest data) {
        limits.checkCipher(data.text, data.alphabet, null);
        return new CipherResponse(new AffineCipher(data.a, data.b, data.alphabet).encrypt(data.text));
    }

    @PostMapping("/crypto/affine/decrypt")
    public CipherResponse affineDecrypt(@Valid @RequestBody AffineRequest data) {
        limits.checkCipher(data.text, data.alphabet, null);
        return new CipherResponse(new AffineCipher(data.a, data.b, data.alphabet).decrypt(data.text));
    }

    @PostMapping("/crypto/vigenere/encrypt")
    public CipherResponse vigenereEncrypt(@Valid @RequestBody VigenereRequest data) {
        limits.checkCipher(data.text, data.alphabet, data.keyword);
        return new CipherResponse(new VigenereCipher(data.keyword, data.alphabet).encrypt(data.text));
    }

    @PostMapping("/crypto/vigenere/decrypt")
    public CipherResponse vigenereDecrypt(@Valid @RequestBody VigenereRequest data) {
        limits.checkCipher(data.text, data.alphabet, data.keyword);
        return new CipherResponse(new VigenereCipher(data.keyword, data.alphabet).decrypt(data.text));
    }
}
