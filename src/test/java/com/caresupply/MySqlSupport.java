package com.caresupply;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;

abstract class MySqlSupport {
    private static MySQLContainer<?> container;
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        String url=System.getenv("TEST_DB_URL");
        if(url==null || url.isBlank()) {
            container=new MySQLContainer<>("mysql:8.4").withDatabaseName("caresupply_test");
            container.start();
            properties.add("spring.datasource.url",container::getJdbcUrl);
            properties.add("spring.datasource.username",container::getUsername);
            properties.add("spring.datasource.password",container::getPassword);
        } else {
            if(!url.matches("jdbc:mysql://[^/]+/caresupply_test(?:\\?.*)?"))
                throw new IllegalArgumentException("Tests require a dedicated database named caresupply_test.");
            properties.add("spring.datasource.url",()->url);
            properties.add("spring.datasource.username",()->System.getenv().getOrDefault("DB_USER","caresupply"));
            properties.add("spring.datasource.password",()->System.getenv().getOrDefault("DB_PASSWORD",""));
        }
        properties.add("app.seed-demo",()->false);
        properties.add("app.ai-enabled",()->false);
        properties.add("spring.ai.model.chat",()->"none");
    }
}
