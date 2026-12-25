package com.electrofurniture.retail.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
@Data
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private Licensing licensing = new Licensing();
    private Cors cors = new Cors();

    @Data
    public static class Jwt {
        private String secret;
        private long accessTokenExpiryMs = 900_000L;
        private long refreshTokenExpiryMs = 604_800_000L;
    }

    @Data
    public static class Storage {
        private String basePath = "./storage";
    }

    @Data
    public static class Licensing {
        private String serverUrl;
        private String productCode = "ELECTRO_FURNITURE";
        private int gracePeriodDays = 7;
    }

    @Data
    public static class Cors {
        private String allowedOrigins = "http://localhost:3000";
    }
}
