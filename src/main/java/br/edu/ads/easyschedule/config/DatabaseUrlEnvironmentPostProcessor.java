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

/**
 * Adapta a conexão com o banco ao provedor de deploy:
 * DB_URL (JDBC) tem prioridade; depois URLs no formato mysql://user:senha@host:porta/banco
 * (DATABASE_URL, MYSQL_URL, JAWSDB_URL, CLEARDB_DATABASE_URL); sem nenhuma, usa H2 em memória.
 */
public class DatabaseUrlEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String[] URL_VARS = {"DATABASE_URL", "MYSQL_URL", "JAWSDB_URL", "CLEARDB_DATABASE_URL"};

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        if (env.acceptsProfiles(org.springframework.core.env.Profiles.of("test"))) return;
        Map<String, Object> props = new HashMap<>();
        if (hasText(env.getProperty("DB_URL"))) return;
        for (String var : URL_VARS) {
            String raw = env.getProperty(var);
            if (hasText(raw) && raw.startsWith("mysql://")) {
                applyMysql(raw, props);
                env.getPropertySources().addFirst(new MapPropertySource("deployDatabase", props));
                return;
            }
            if (hasText(raw) && raw.startsWith("jdbc:")) {
                props.put("spring.datasource.url", raw);
                env.getPropertySources().addFirst(new MapPropertySource("deployDatabase", props));
                return;
            }
        }
        if (hasText(env.getProperty("MYSQLHOST"))) {
            String url = "jdbc:mysql://" + env.getProperty("MYSQLHOST") + ":" + env.getProperty("MYSQLPORT", "3306")
                    + "/" + env.getProperty("MYSQLDATABASE", "easyschedule") + params();
            props.put("spring.datasource.url", url);
            props.put("spring.datasource.username", env.getProperty("MYSQLUSER", "root"));
            props.put("spring.datasource.password", env.getProperty("MYSQLPASSWORD", ""));
        } else {
            props.put("spring.datasource.url", "jdbc:h2:mem:easyschedule;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
            props.put("spring.datasource.username", "sa");
            props.put("spring.datasource.password", "");
            props.put("spring.datasource.driver-class-name", "org.h2.Driver");
            props.put("spring.jpa.database-platform", "org.hibernate.dialect.H2Dialect");
        }
        env.getPropertySources().addFirst(new MapPropertySource("deployDatabase", props));
    }

    private void applyMysql(String raw, Map<String, Object> props) {
        URI uri = URI.create(raw);
        int port = uri.getPort() > 0 ? uri.getPort() : 3306;
        props.put("spring.datasource.url", "jdbc:mysql://" + uri.getHost() + ":" + port + uri.getPath() + params());
        String info = uri.getRawUserInfo();
        if (info != null) {
            String[] parts = info.split(":", 2);
            props.put("spring.datasource.username", decode(parts[0]));
            props.put("spring.datasource.password", parts.length > 1 ? decode(parts[1]) : "");
        }
    }

    private static String params() {
        return "?createDatabaseIfNotExist=true&serverTimezone=America/Sao_Paulo&useSSL=false&allowPublicKeyRetrieval=true";
    }

    private static String decode(String s) { return URLDecoder.decode(s, StandardCharsets.UTF_8); }

    private static boolean hasText(String s) { return s != null && !s.isBlank(); }

    @Override
    public int getOrder() { return Ordered.LOWEST_PRECEDENCE; }
}
