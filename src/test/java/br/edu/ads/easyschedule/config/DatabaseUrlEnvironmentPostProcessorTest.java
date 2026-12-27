package br.edu.ads.easyschedule.config;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import static org.junit.jupiter.api.Assertions.*;
class DatabaseUrlEnvironmentPostProcessorTest {
 MockEnvironment env(String... kv){MockEnvironment e=new MockEnvironment();for(int i=0;i<kv.length;i+=2)e.setProperty(kv[i],kv[i+1]);new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(e,null);return e;}
 @Test void postgresDoRenderOuFly(){var e=env("DATABASE_URL","postgres://usr:p%40ss@db.host:6543/app?sslmode=require");
  assertEquals("jdbc:postgresql://db.host:6543/app?sslmode=require",e.getProperty("spring.datasource.url"));
  assertEquals("usr",e.getProperty("spring.datasource.username"));assertEquals("p@ss",e.getProperty("spring.datasource.password"));
  assertEquals("classpath:db/migration/postgresql",e.getProperty("spring.flyway.locations"));}
 @Test void mysqlDoRailway(){var e=env("MYSQL_URL","mysql://root:abc@mysql.railway.internal:3306/railway");
  assertTrue(e.getProperty("spring.datasource.url").startsWith("jdbc:mysql://mysql.railway.internal:3306/railway?"));
  assertEquals("root",e.getProperty("spring.datasource.username"));assertEquals("classpath:db/migration/mysql",e.getProperty("spring.flyway.locations"));}
 @Test void dbUrlJdbcTemPrioridade(){var e=env("DB_URL","jdbc:postgresql://h:5432/x","DATABASE_URL","mysql://a:b@c/d");
  assertEquals("jdbc:postgresql://h:5432/x",e.getProperty("spring.datasource.url"));assertEquals("classpath:db/migration/postgresql",e.getProperty("spring.flyway.locations"));}
 @Test void variaveisSeparadasDoPostgres(){var e=env("PGHOST","pg","PGUSER","u","PGPASSWORD","s","PGDATABASE","base");
  assertEquals("jdbc:postgresql://pg:5432/base",e.getProperty("spring.datasource.url"));assertEquals("u",e.getProperty("spring.datasource.username"));}
 @Test void semBancoFalhaSemOptInParaBancoVolatil(){var e=new MockEnvironment();assertThrows(IllegalStateException.class,()->new DatabaseUrlEnvironmentPostProcessor().postProcessEnvironment(e,null));}
 @Test void h2VolatilExigeOptInExplicito(){var e=env("APP_ALLOW_EPHEMERAL_DB","true");assertTrue(e.getProperty("spring.datasource.url").startsWith("jdbc:h2:mem:"));assertEquals("classpath:db/migration/mysql",e.getProperty("spring.flyway.locations"));}
}
