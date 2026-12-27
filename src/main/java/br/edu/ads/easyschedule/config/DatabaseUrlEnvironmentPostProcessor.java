package br.edu.ads.easyschedule.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

/**
 * Adapta a conexão com o banco ao provedor de deploy (Fly.io, Render, Railway, Koyeb, Heroku, App Engine...).
 *
 * Ordem de prioridade:
 * 1. DB_URL (JDBC ou URL no formato mysql://, postgres://, postgresql://), com DB_USER / DB_PASS;
 * 2. DATABASE_URL, MYSQL_URL, JAWSDB_URL, CLEARDB_DATABASE_URL, POSTGRES_URL (JDBC ou URL com usuário e senha);
 * 3. Variáveis separadas MYSQLHOST/MYSQLPORT/... (Railway MySQL) ou PGHOST/PGPORT/... (Railway/Koyeb Postgres);
 * 4. Nenhuma das anteriores: interrompe a inicialização, a menos que APP_ALLOW_EPHEMERAL_DB=true.
 *
 * Também escolhe a pasta de migrations do Flyway compatível com o banco (mysql ou postgresql).
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String[] URL_VARS = {"DB_URL", "DATABASE_URL", "MYSQL_URL", "JAWSDB_URL", "CLEARDB_DATABASE_URL", "POSTGRES_URL"};
    private static final String H2_URL = "jdbc:h2:mem:easyschedule;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        if (env.acceptsProfiles(Profiles.of("test"))) return;
        Map<String, Object> props = new HashMap<>();

        boolean resolved = false;
        for (String var : URL_VARS) {
            String raw = trim(env.getProperty(var));
            if (raw == null) continue;
            resolved = apply(raw, props);
            if (resolved) break;
        }
        if (!resolved && hasText(env.getProperty("MYSQLHOST"))) {
            props.put("spring.datasource.url", "jdbc:mysql://" + env.getProperty("MYSQLHOST") + ":" + env.getProperty("MYSQLPORT", "3306")
                    + "/" + env.getProperty("MYSQLDATABASE", "easyschedule") + mysqlParams());
            props.put("spring.datasource.username", env.getProperty("MYSQLUSER", "root"));
            props.put("spring.datasource.password", env.getProperty("MYSQLPASSWORD", ""));
            resolved = true;
        }
        if (!resolved && hasText(env.getProperty("PGHOST"))) {
            props.put("spring.datasource.url", "jdbc:postgresql://" + env.getProperty("PGHOST") + ":" + env.getProperty("PGPORT", "5432")
                    + "/" + env.getProperty("PGDATABASE", "postgres") + pgParams(env.getProperty("PGSSLMODE")));
            props.put("spring.datasource.username", env.getProperty("PGUSER", "postgres"));
            props.put("spring.datasource.password", env.getProperty("PGPASSWORD", ""));
            resolved = true;
        }
        if (!resolved) {
            if (!Boolean.parseBoolean(env.getProperty("APP_ALLOW_EPHEMERAL_DB", "false"))) {
                throw new IllegalStateException("Banco de dados não configurado. Defina DB_URL/DATABASE_URL ou APP_ALLOW_EPHEMERAL_DB=true somente para desenvolvimento.");
            }
            props.put("spring.datasource.url", H2_URL);
            props.put("spring.datasource.username", "sa");
            props.put("spring.datasource.password", "");
            props.put("spring.datasource.driver-class-name", "org.h2.Driver");
        }

        String url = String.valueOf(props.getOrDefault("spring.datasource.url", env.getProperty("spring.datasource.url", "")));
        props.put("spring.flyway.locations", url.startsWith("jdbc:postgresql:") ? "classpath:db/migration/postgresql" : "classpath:db/migration/mysql");
        env.getPropertySources().addFirst(new MapPropertySource("deployDatabase", props));
    }

    /** Retorna true se a URL foi reconhecida. */
    private boolean apply(String raw, Map<String, Object> props) {
        if (raw.startsWith("jdbc:")) {
            props.put("spring.datasource.url", raw);
            return true;
        }
        if (raw.startsWith("mysql://") || raw.startsWith("mysql2://")) {
            URI uri = URI.create(raw.replaceFirst("^mysql2://", "mysql://"));
            int port = uri.getPort() > 0 ? uri.getPort() : 3306;
            props.put("spring.datasource.url", "jdbc:mysql://" + uri.getHost() + ":" + port + path(uri, "easyschedule") + mysqlParams());
            credentials(uri, props);
            return true;
        }
        if (raw.startsWith("postgres://") || raw.startsWith("postgresql://")) {
            URI uri = URI.create(raw.replaceFirst("^postgres://", "postgresql://"));
            int port = uri.getPort() > 0 ? uri.getPort() : 5432;
            String query = uri.getRawQuery();
            props.put("spring.datasource.url", "jdbc:postgresql://" + uri.getHost() + ":" + port + path(uri, "postgres") + (hasText(query) ? "?" + query : ""));
            credentials(uri, props);
            return true;
        }
        return false;
    }

    private static void credentials(URI uri, Map<String, Object> props) {
        String info = uri.getRawUserInfo();
        if (info == null) return;
        String[] parts = info.split(":", 2);
        props.put("spring.datasource.username", decode(parts[0]));
        props.put("spring.datasource.password", parts.length > 1 ? decode(parts[1]) : "");
    }

    private static String path(URI uri, String fallback) {
        String p = uri.getPath();
        return (p == null || p.isBlank() || p.equals("/")) ? "/" + fallback : p;
    }

    private static String mysqlParams() {
        return "?createDatabaseIfNotExist=true&serverTimezone=America/Sao_Paulo&allowPublicKeyRetrieval=true";
    }

    private static String pgParams(String sslMode) {
        return hasText(sslMode) ? "?sslmode=" + sslMode : "";
    }

    private static String decode(String s) { return URLDecoder.decode(s, StandardCharsets.UTF_8); }

    private static String trim(String s) { return hasText(s) ? s.trim() : null; }

    private static boolean hasText(String s) { return s != null && !s.isBlank(); }

    @Override
    public int getOrder() { return Ordered.LOWEST_PRECEDENCE; }
}
