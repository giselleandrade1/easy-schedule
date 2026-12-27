# EasySchedule

Aplicação web Java para organizar agendamentos de negócios de serviços. O projeto utiliza Spring Boot e Thymeleaf, com uma interface escura em preto e roxo e persistência relacional controlada por Flyway.

> **Estado do produto:** o repositório contém a aplicação Java descrita abaixo. O README anterior citava uma implementação React que não está presente neste workspace; ela não faz parte das instruções de execução ou dos testes deste projeto.

## Funcionalidades implementadas

- Página inicial pública em `/`, com apresentação da plataforma e catálogo dinâmico dos serviços ativos cadastrados no banco.
- Seção pública de contato que usa `PUBLIC_CONTACT_EMAIL` quando configurado; sem esse valor, orienta o visitante a procurar o estabelecimento sem inventar um canal de suporte.
- Login por formulário com senha armazenada em BCrypt, sessões protegidas e papéis `ADMIN`, `PROFESSIONAL` e `CLIENT`.
- Retorno ao destino solicitado depois do login quando permitido pelo papel; sem destino salvo, cada papel recebe seu próprio painel.
- Painel administrativo privado em `/admin`, com indicadores reais e telas para consultar clientes, profissionais, serviços, agendamentos, financeiro, relatórios e configurações.
- Áreas de cliente e profissional com dados limitados ao próprio perfil; navegação privada condicionada ao papel e logout com encerramento de sessão.
- Login responsivo com validação nativa, exibição opcional da senha e feedback de envio. O cadastro público e a recuperação de senha não estão habilitados.
- Cadastro de clientes; a listagem não inclui pesquisa, edição ou exclusão.
- Cadastro de profissionais pelo administrador, com senha inicial, especialidade, serviços associados e disponibilidade semanal recorrente.
- Cadastro e ativação/desativação de serviços.
- Solicitação de agendamento pelo cliente e criação pelo administrador.
- Validação no backend de horários futuros, duração, serviço ativo, oferta do serviço pelo profissional, disponibilidade semanal, slots e conflitos por cliente ou profissional.
- Bloqueio pessimista do cliente e do profissional durante a criação para serializar reservas concorrentes.
- Fluxo de status: pendente → confirmado → concluído ou cancelado. Profissionais só podem alterar os próprios agendamentos.
- Registro manual de pagamento e estorno antes do cancelamento de um agendamento pago.
- Cálculo de desconto de fidelidade, taxa percentual/fixa e valor líquido com `BigDecimal`.
- Totais financeiros separados em previsão, receita realizada, pagamentos recebidos e valores a receber.
- Exportação de todos os agendamentos em CSV com proteção contra fórmulas de planilha.
- Configuração de regras de fidelidade, taxas e intervalo de slots.
- Health check do Actuator em `/actuator/health`; `/health` permanece como rota de compatibilidade.

## Limites conhecidos

Esta versão ainda não oferece cadastro/edição/exclusão completos para todos os cadastros, edição de perfil, pesquisa de clientes, cadastro público de usuários, recuperação de senha, bloqueios por data, intervalos intradiários, reagendamento, visões semanal/mensal, filtros financeiros por período/profissional/serviço, paginação das listagens, impressão específica de relatórios ou trilha de auditoria persistida. A agenda oferece filtro diário; a disponibilidade configurada é semanal e recorrente.

O financeiro é calculado a partir dos agendamentos carregados pela aplicação, não de um módulo de pagamento integrado. Um agendamento concluído representa receita realizada; pagamento é um estado manual independente. Valores de demonstração são inseridos pela migração inicial em bancos novos.

## Tecnologias

- Java 21 e Maven.
- Spring Boot 3.5.0, Spring MVC, Spring Security, Spring Validation e Spring Data JPA/Hibernate.
- Thymeleaf, CSS responsivo e JavaScript local restrito à experiência de login; não há frontend React neste repositório.
- MySQL 8 e PostgreSQL com drivers e migrações Flyway próprios.
- H2 para testes e para execução efêmera explicitamente habilitada.
- JUnit 5, Mockito, Spring Boot Test e Spring Security Test.
- Docker multi-stage com build Maven e runtime Java 21 não privilegiado.

## Estrutura do projeto

```text
src/main/java/br/edu/ads/easyschedule/
  config/       Segurança, relógio, resolução de conexão do banco
  controller/   Rotas MVC e preparação dos modelos das páginas
  dto/          Formulários de entrada e validações
  exception/    Exceções de regra e tratamento centralizado
  model/        Entidades JPA e estados de agendamento
  repository/   Consultas Spring Data JPA
  service/      Regras de cadastro, agenda e cálculos financeiros
src/main/resources/
  db/migration/ Migrações Flyway por banco
  static/       CSS e JavaScript da tela de login
  templates/    Páginas Thymeleaf
  application*.properties
src/test/java/  Testes unitários, MVC e integração com H2
```

## Pré-requisitos

- Java 21 para execução local e testes.
- Docker Engine e Docker Compose para executar a stack local conteinerizada.
- Um banco MySQL ou PostgreSQL para preservar dados fora de testes/demonstrações.
- Não é necessário instalar Maven: use o Maven Wrapper (`./mvnw`).

## Banco de dados e migrações

`spring.jpa.hibernate.ddl-auto=validate` impede que o Hibernate crie ou remova o esquema. Flyway aplica as migrações no início da aplicação:

- `V1__schema_e_dados_iniciais.sql`: esquema inicial e registros de demonstração em banco novo.
- `V2__indices_relacionais.sql`: índices adicionais.
- `mysql/` é usado por MySQL e H2; `postgresql/` por PostgreSQL.

Não edite migrações já aplicadas em ambientes compartilhados. Crie uma migração numerada nova para alterações futuras. O teste de integração executa as migrações em H2; a aplicação também foi iniciada contra MySQL 8.4 e PostgreSQL 16 durante a validação local.

### Variáveis de conexão

O processador de ambiente converte URLs comuns dos provedores em propriedades JDBC. A precedência é:

1. `DB_URL`
2. `DATABASE_URL`, `MYSQL_URL`, `JAWSDB_URL`, `CLEARDB_DATABASE_URL` ou `POSTGRES_URL`
3. Variáveis separadas `MYSQLHOST`/`MYSQLPORT`/`MYSQLDATABASE`/`MYSQLUSER`/`MYSQLPASSWORD` ou `PGHOST`/`PGPORT`/`PGDATABASE`/`PGUSER`/`PGPASSWORD`/`PGSSLMODE`

URLs JDBC (`jdbc:mysql://...` e `jdbc:postgresql://...`) e URLs de provedor como `mysql://...`, `postgres://...` e `postgresql://...` são aceitas. Para uma URL JDBC, configure também `DB_USER` e `DB_PASS` quando necessários. Credenciais em URLs devem estar percent-encoded quando contiverem caracteres reservados.

## Execução local

### Com MySQL local

Crie o banco `easyschedule` e configure as variáveis sem colocá-las no código:

```bash
export DB_URL='jdbc:mysql://localhost:3306/easyschedule?serverTimezone=America/Sao_Paulo'
export DB_USER='easyschedule'
export DB_PASS='<senha-do-banco>'
export ADMIN_PASSWORD='<senha-forte-com-12-ou-mais-bytes>'
export SESSION_COOKIE_SECURE=false
./mvnw spring-boot:run
```

Abra `http://localhost:8080`. O usuário administrativo padrão é `admin@easyschedule.app`; a senha é somente a definida por `ADMIN_PASSWORD`. A aplicação não imprime senhas no log. O valor de `SESSION_COOKIE_SECURE=false` é apenas para desenvolvimento local HTTP.

### Demonstração efêmera com H2

```bash
export APP_ALLOW_EPHEMERAL_DB=true
export ADMIN_PASSWORD='<senha-forte-com-12-ou-mais-bytes>'
export SESSION_COOKIE_SECURE=false
./mvnw spring-boot:run
```

H2 em memória perde todos os dados ao encerrar o processo. A opção é recusada por padrão e não deve ser usada em produção.

## Execução com Docker Compose

O Compose sobe MySQL e a aplicação. O volume nomeado `mysql_data` preserva o banco após reinicializações do container. Defina as três senhas antes de iniciar:

```bash
export MYSQL_PASSWORD='<senha-do-usuario-mysql>'
export MYSQL_ROOT_PASSWORD='<senha-root-mysql>'
export ADMIN_PASSWORD='<senha-forte-com-12-ou-mais-bytes>'
docker compose up --build
```

Abra `http://localhost:8080`; saúde em `http://localhost:8080/actuator/health`. Para HTTP local, o Compose desativa `Secure` no cookie de sessão; em um ambiente HTTPS, defina `SESSION_COOKIE_SECURE=true`. Para encerrar, use `Ctrl+C` e `docker compose down`. Não use `docker compose down -v` se quiser preservar o volume de dados.

Para construir somente a imagem:

```bash
docker build -t easyschedule:local .
```

O estágio de build executa `mvn package`, incluindo os testes; não os ignora. O container final roda como usuário `app`, publica a porta padrão 8080 e respeita a variável `PORT`.

## Testes e empacotamento

```bash
./mvnw clean test
./mvnw clean package
```

Os testes cobrem migrações H2, login, rotas protegidas, CSRF, cabeçalhos, papéis, restrição de acesso a dados de cliente, reserva concorrente do mesmo profissional/horário, regras de disponibilidade, transições de estado e cálculos financeiros. H2 é usado nos testes; as conexões MySQL/PostgreSQL foram verificadas separadamente em containers locais.

## Variáveis de ambiente

| Variável | Obrigatória | Uso |
|---|---:|---|
| `ADMIN_PASSWORD` | Sim, fora do perfil `test` | Senha inicial/atualizada do administrador; 12 a 72 bytes UTF-8 |
| `DB_URL` | Em produção, uma URL de banco é necessária | URL JDBC ou URL de conexão MySQL/PostgreSQL |
| `DB_USER`, `DB_PASS` | Depende da URL | Credenciais para URL JDBC |
| `CLIENT_EMAIL`, `CLIENT_PASSWORD` | Não | Criam conta inicial de cliente somente quando ambas estão definidas; a senha respeita os limites BCrypt |
| `PUBLIC_CONTACT_EMAIL` | Não | E-mail público real de contato, exibido na página inicial somente quando configurado |
| `APP_ALLOW_EPHEMERAL_DB` | Não | `true` habilita H2 volátil somente para desenvolvimento/demonstração |
| `APP_ZONE` | Não | Fuso para validação de horários; padrão `America/Sao_Paulo` |
| `SESSION_COOKIE_SECURE` | Não | Cookie `Secure`; padrão da aplicação `true`; o Compose local usa `false` para HTTP |
| `DB_POOL_SIZE` | Não | Tamanho máximo do pool Hikari; padrão 5 |
| `PORT` | Não | Porta HTTP; padrão 8080 |
| `THYMELEAF_CACHE` | Não | Cache dos templates; padrão `true` |

## Segurança

- Todas as rotas administrativas são protegidas por `ADMIN`; as rotas de cliente e profissional têm autorização por papel.
- A página inicial e o catálogo público exibem apenas conteúdo público; dashboards e dados de negócio não são servidos nessas rotas.
- Serviços validam papéis e propriedade dos dados protegidos, além das regras na camada web.
- CSRF continua ativo nos formulários. Senhas são codificadas com BCrypt.
- A restauração de destino após login verifica o papel antes de redirecionar; o cliente ou profissional nunca recebe um destino administrativo não permitido.
- Cookies são `HttpOnly`, `SameSite=Lax` e `Secure` por padrão. A sessão expira após 30 minutos.
- CSP, `X-Frame-Options` e `Permissions-Policy` reduzem riscos no navegador. Mensagens de erro não incluem stack traces.
- O Actuator expõe somente o health check e não revela detalhes do banco.
- Não há fluxo implementado de recuperação de senha ou auto-registro. Credenciais de produção devem ser configuradas como secrets no provedor e nunca versionadas.

## Deploy

### Fly.io

O projeto mantém [fly.toml](./fly.toml) e [Dockerfile](./Dockerfile). A configuração usa a porta 8080 e verifica `/actuator/health`. Configure `ADMIN_PASSWORD` e uma URL de banco persistente como secrets antes de publicar; H2 em memória não é uma opção de produção.

Antes de trocar ou iniciar máquinas, o `release_command` sobe o mesmo contexto servlet da aplicação em uma porta efêmera e o encerra depois da inicialização. Isso verifica secrets e conectividade do banco, aplica as migrações Flyway e inicializa o administrador. Se alguma etapa falhar, o Fly.io interrompe o deploy antes do rollout e mostra o erro de inicialização nos logs. A imagem também encaminha corretamente o comando de release pelo entrypoint.

O erro já observado, `trial has ended`, indica restrição de cobrança/conta do Fly.io, não falha do Java ou do Docker. A proprietária da conta deve regularizar a situação diretamente com o provedor. Nenhuma tentativa de contornar essa restrição foi feita e nenhum deploy externo foi realizado nesta validação.

### Alternativas

Render é a alternativa a avaliar primeiro porque há um `render.yaml` e a aplicação aceita URLs PostgreSQL. Use um banco PostgreSQL persistente e confira preços, armazenamento, backups, suspensão e disponibilidade atuais antes de escolher o plano. Railway e Koyeb também têm configurações no repositório; Google Cloud Run pode executar a imagem com um banco externo. As condições comerciais dos provedores mudam e não há promessa de hospedagem gratuita, banco persistente gratuito ou serviço sempre ativo.

## Solução de problemas

- **“Banco de dados não configurado”**: configure `DB_URL`/`DATABASE_URL` ou as variáveis do provedor. H2 requer opt-in explícito e não persiste dados.
- **Falha de autenticação do administrador**: confirme `ADMIN_PASSWORD`, entre como `admin@easyschedule.app` e valide o secret no provedor; senhas não são registradas em logs.
- **`/actuator/health` indica DOWN**: verifique conectividade, credenciais, firewall e disponibilidade do banco. Detalhes não são expostos publicamente.
- **Migração Flyway falha**: confira os logs do processo e o histórico `flyway_schema_history`; não apague tabelas nem altere migrações já executadas sem plano de migração/backup.
- **Cookie de sessão não funciona em HTTP local**: configure `SESSION_COOKIE_SECURE=false` somente durante desenvolvimento local e volte a `true` em produção HTTPS.
- **Conta Fly.io bloqueada**: resolva a restrição de cobrança com o provedor; use Docker local para validar a aplicação enquanto isso.

## Créditos

EasySchedule foi desenvolvido por Giselle Andrade. A aplicação Java deste repositório mantém o propósito original: facilitar a gestão de serviços e agendamentos com uma interface escura e detalhes em roxo.
