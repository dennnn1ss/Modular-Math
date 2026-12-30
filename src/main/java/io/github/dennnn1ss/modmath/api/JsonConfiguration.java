package io.github.dennnn1ss.modmath.api;

import java.math.BigDecimal;
import java.math.BigInteger;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

@Configuration
public class JsonConfiguration {
    @Bean
    JsonMapperBuilderCustomizer requestTypes() {
        return builder -> {
            var module = new SimpleModule().addDeserializer(BigInteger.class, new IntegerDeserializer());
            builder.addModule(module);
            builder.withCoercionConfig(LogicalType.Textual, config -> config
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail));
        };
    }

    private static class IntegerDeserializer extends ValueDeserializer<BigInteger> {
        @Override
        public BigInteger deserialize(JsonParser parser, DeserializationContext context) {
            JsonToken token = parser.currentToken();
            if (token == JsonToken.VALUE_TRUE) {
                return BigInteger.ONE;
            }
            if (token == JsonToken.VALUE_FALSE) {
                return BigInteger.ZERO;
            }
            if (token == JsonToken.VALUE_NUMBER_INT) {
                return parser.getBigIntegerValue();
            }
            if (token == JsonToken.VALUE_NUMBER_FLOAT || token == JsonToken.VALUE_STRING) {
                try {
                    BigDecimal decimal = new BigDecimal(parser.getString().trim());
                    if (decimal.scale() < -10000) {
                        return context.reportInputMismatch(BigInteger.class, "Integer exponent is too large");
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
