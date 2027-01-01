package io.github.dennnn1ss.modmath.api;

import java.math.BigDecimal;
import java.math.BigInteger;
import org.springframework.boot.jackson.autoconfigure.JsonFactoryBuilderCustomizer;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

@Configuration
public class JsonConfiguration {
    @Bean
    JsonFactoryBuilderCustomizer requestReadConstraints(ApiLimits limits) {
        return factory -> factory.enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .streamReadConstraints(StreamReadConstraints.builder()
                .maxNumberLength(limits.integerDigits() + 32)
                .maxStringLength(Math.max(limits.bodyBytes(), limits.integerDigits() + 32))
                .build());
    }

    @Bean
    JsonMapperBuilderCustomizer requestTypes(ApiLimits limits) {
        return builder -> {
            builder.enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
            var module = new SimpleModule().addDeserializer(BigInteger.class, new IntegerDeserializer(limits.integerDigits()));
            builder.addModule(module);
            builder.withCoercionConfig(LogicalType.Textual, config -> config
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
        };
    }

    private static class IntegerDeserializer extends ValueDeserializer<BigInteger> {
        private final int maxDigits;

        IntegerDeserializer(int maxDigits) {
            this.maxDigits = maxDigits;
        }

        @Override
        public BigInteger deserialize(JsonParser parser, DeserializationContext context) {
            JsonToken token = parser.currentToken();
            if (token == JsonToken.VALUE_TRUE) return BigInteger.ONE;
            if (token == JsonToken.VALUE_FALSE) return BigInteger.ZERO;
            if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT
                    || token == JsonToken.VALUE_STRING) {
                String input = parser.getString().trim();
                if (input.length() > maxDigits + 32) {
                    return context.reportInputMismatch(BigInteger.class, "Integer input is too long");
                }
                int exponentAt = Math.max(input.indexOf('e'), input.indexOf('E'));
                String mantissa = exponentAt < 0 ? input : input.substring(0, exponentAt);
                long digits = mantissa.chars().filter(c -> c >= '0' && c <= '9').count();
                if (digits > maxDigits) {
                    return context.reportInputMismatch(BigInteger.class, "Integer input has too many digits");
                }
                try {
                    if (exponentAt >= 0) {
                        int exponent = Integer.parseInt(input.substring(exponentAt + 1));
                        if (Math.abs((long) exponent) > maxDigits) {
                            return context.reportInputMismatch(BigInteger.class, "Integer exponent is too large");
                        }
                    }
                    BigDecimal decimal = new BigDecimal(input);
                    long expandedDigits = (long) decimal.precision() - decimal.scale();
                    if (expandedDigits > maxDigits && decimal.signum() != 0) {
                        return context.reportInputMismatch(BigInteger.class, "Expanded integer has too many digits");
                    }
                    if (decimal.signum() == 0) return BigInteger.ZERO;
                    if (decimal.scale() >= decimal.precision()) {
                        return context.reportInputMismatch(BigInteger.class, "Expected a whole number");
                    }
                    return decimal.toBigIntegerExact();
                } catch (NumberFormatException | ArithmeticException exception) {
                    return context.reportInputMismatch(BigInteger.class, "Expected a whole number");
                }
            }
            return (BigInteger) context.handleUnexpectedToken(BigInteger.class, parser);
        }
    }
}
