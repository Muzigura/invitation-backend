# Invitely – Spring Boot + GraphQL backend

1. Create the database: `createdb invitely`
2. Add a Flyway migration `src/main/resources/db/migration/V1__init.sql`
   (or temporarily set `ddl-auto: update` and `flyway.enabled: false` in dev).
3. `./mvnw spring-boot:run` (or `mvn spring-boot:run`)
4. Open http://localhost:8080/graphiql

Example query:
    { categories { name slug } templates(categorySlug: "graduation") { title previewUrl premium } }
# invitation-backend
