package org.mysite.ticketing.global.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** application.yml의 app.cors.* 값 */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {
}
