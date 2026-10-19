package com.kovian.api.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/**
 * Normalizes PostgreSQL database connection URLs across hosting providers (such as Render,
 * Heroku, Railway, Supabase, Neon, Fly.io) which provide {@code postgres://} or {@code postgresql://}
 * URI schemes instead of JDBC {@code jdbc:postgresql://...}.
 */
public final class DatabaseConnectionUrlNormalizer {

    private static final Pattern PG_URI_PATTERN = Pattern.compile(
        "^(?:postgres|postgresql)://(?:([^:@]+)(?::([^@]+))?@)?([^:/?#]+)(?::(\\d+))?(?:/([^?#]*))?(?:\\?(.*))?$"
    );

    public record NormalizedDatabaseConfig(
        String jdbcUrl,
        String username,
        String password
    ) {}

    private DatabaseConnectionUrlNormalizer() {}

    /**
     * Normalizes a raw database connection URL into a valid JDBC URL and extracts credentials
     * if embedded in the URI user-info segment.
     */
    public static NormalizedDatabaseConfig normalize(String rawUrl, String defaultUsername, String defaultPassword) {
        if (!StringUtils.hasText(rawUrl)) {
            return new NormalizedDatabaseConfig(rawUrl, defaultUsername, defaultPassword);
        }

        String trimmed = rawUrl.trim();

        if (trimmed.startsWith("jdbc:")) {
            return new NormalizedDatabaseConfig(trimmed, defaultUsername, defaultPassword);
        }

        if (trimmed.startsWith("postgres://") || trimmed.startsWith("postgresql://")) {
            // First attempt standard java.net.URI parsing
            try {
                URI uri = URI.create(trimmed);
                String host = uri.getHost();
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String path = uri.getPath();
                if (path != null && path.startsWith("/")) {
                    path = path.substring(1);
                }
                if (!StringUtils.hasText(path)) {
                    path = "kovian";
                }

                String extractedUser = defaultUsername;
                String extractedPassword = defaultPassword;

                String userInfo = uri.getUserInfo();
                if (StringUtils.hasText(userInfo)) {
                    String[] parts = userInfo.split(":", 2);
                    if (parts.length > 0 && StringUtils.hasText(parts[0])) {
                        extractedUser = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
                    }
                    if (parts.length > 1 && StringUtils.hasText(parts[1])) {
                        extractedPassword = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
                    }
                }

                String query = uri.getQuery();
                StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                    .append(host)
                    .append(":")
                    .append(port)
                    .append("/")
                    .append(path);

                if (StringUtils.hasText(query)) {
                    jdbcUrl.append("?").append(query);
                    if (!query.contains("sslmode=")) {
                        jdbcUrl.append("&sslmode=require");
                    }
                } else {
                    jdbcUrl.append("?sslmode=require");
                }

                return new NormalizedDatabaseConfig(jdbcUrl.toString(), extractedUser, extractedPassword);
            } catch (Exception ex) {
                // URI parse fallback using regex if URI contains unescaped special characters in password
                Matcher matcher = PG_URI_PATTERN.matcher(trimmed);
                if (matcher.matches()) {
                    String rawUser = matcher.group(1);
                    String rawPass = matcher.group(2);
                    String host = matcher.group(3);
                    String portStr = matcher.group(4);
                    String path = matcher.group(5);
                    String query = matcher.group(6);

                    int port = StringUtils.hasText(portStr) ? Integer.parseInt(portStr) : 5432;
                    if (!StringUtils.hasText(path)) {
                        path = "kovian";
                    }

                    String extractedUser = StringUtils.hasText(rawUser)
                        ? URLDecoder.decode(rawUser, StandardCharsets.UTF_8)
                        : defaultUsername;
                    String extractedPassword = StringUtils.hasText(rawPass)
                        ? URLDecoder.decode(rawPass, StandardCharsets.UTF_8)
                        : defaultPassword;

                    StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                        .append(host)
                        .append(":")
                        .append(port)
                        .append("/")
                        .append(path);

                    if (StringUtils.hasText(query)) {
                        jdbcUrl.append("?").append(query);
                        if (!query.contains("sslmode=")) {
                            jdbcUrl.append("&sslmode=require");
                        }
                    } else {
                        jdbcUrl.append("?sslmode=require");
                    }

                    return new NormalizedDatabaseConfig(jdbcUrl.toString(), extractedUser, extractedPassword);
                }

                String fallbackUrl = trimmed.replaceFirst("^(postgres|postgresql)://", "jdbc:postgresql://");
                return new NormalizedDatabaseConfig(fallbackUrl, defaultUsername, defaultPassword);
            }
        }

        return new NormalizedDatabaseConfig(trimmed, defaultUsername, defaultPassword);
    }

    public static String toJdbcUrl(String rawUrl) {
        NormalizedDatabaseConfig normalized = normalize(rawUrl, null, null);
        return normalized.jdbcUrl();
    }
}
