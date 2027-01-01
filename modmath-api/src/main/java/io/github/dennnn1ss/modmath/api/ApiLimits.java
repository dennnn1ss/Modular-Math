package io.github.dennnn1ss.modmath.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties("modmath.limits")
@Validated
public record ApiLimits(
        @DefaultValue("1048576") @Min(1) @Max(16777216) int bodyBytes,
        @DefaultValue("1000") @Min(1) @Max(10000) int integerDigits,
        @DefaultValue("128") @Min(1) @Max(512) int linearDimension,
        @DefaultValue("128") @Min(1) @Max(10000) int linearModulusDigits,
        @DefaultValue("128") @Min(1) @Max(1024) int crtCount,
        @DefaultValue("16384") @Min(1) @Max(1048576) int textLength,
        @DefaultValue("4096") @Min(1) @Max(1048576) int alphabetLength,
        @DefaultValue("4096") @Min(1) @Max(1048576) int keywordLength) {
    @Configuration
    @EnableConfigurationProperties(ApiLimits.class)
    static class ConfigurationRegistration {}

    void checkCipher(String text, String alphabet, String keyword) {
        checkLength("text", text, textLength);
        checkLength("alphabet", alphabet, alphabetLength);
        checkLength("keyword", keyword, keywordLength);
    }

    private static void checkLength(String name, String value, int limit) {
        if (value != null && value.length() > limit) {
            throw new IllegalArgumentException(name + " must have at most " + limit + " UTF-16 code units");
        }
    }
}
