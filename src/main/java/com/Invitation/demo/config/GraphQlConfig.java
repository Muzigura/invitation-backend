package com.Invitation.demo.config;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.scalars.ExtendedScalars;
import graphql.schema.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.time.LocalDateTime;
import java.util.Locale;

@Configuration
public class GraphQlConfig {

    @Bean
    public RuntimeWiringConfigurer scalars() {
        return builder -> builder
                .scalar(localDateTimeScalar())
                .scalar(ExtendedScalars.Json);
    }

    /** GraphQL "DateTime" <-> java.time.LocalDateTime (ISO-8601 string). */
    private GraphQLScalarType localDateTimeScalar() {
        return GraphQLScalarType.newScalar()
                .name("DateTime")
                .description("ISO-8601 local date-time, e.g. 2026-05-16T18:30:00")
                .coercing(new Coercing<LocalDateTime, String>() {
                    @Override
                    public String serialize(Object o, GraphQLContext c, Locale l) {
                        if (o instanceof LocalDateTime t) return t.toString();
                        throw new CoercingSerializeException("Expected LocalDateTime");
                    }
                    @Override
                    public LocalDateTime parseValue(Object o, GraphQLContext c, Locale l) {
                        try { return LocalDateTime.parse(String.valueOf(o)); }
                        catch (Exception e) { throw new CoercingParseValueException("Invalid DateTime"); }
                    }
                    @Override
                    public LocalDateTime parseLiteral(Value<?> v, CoercedVariables vars,
                                                      GraphQLContext c, Locale l) {
                        if (v instanceof StringValue s) {
                            try { return LocalDateTime.parse(s.getValue()); }
                            catch (Exception e) { /* fall through */ }
                        }
                        throw new CoercingParseLiteralException("Invalid DateTime");
                    }
                })
                .build();
    }
}
