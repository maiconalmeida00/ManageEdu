# ManageEdu — CRM Educacional

![Java](https://img.shields.io/badge/Java-21-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![HTML/CSS/JS](https://img.shields.io/badge/Frontend-HTML%20%7C%20CSS%20%7C%20JS-38bdf8)
![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36)

Sistema completo de **CRM Educacional** para gerenciamento de cursos, leads/candidatos, oportunidades de matrícula, usuários, fotos, anexos e auditoria de atividades. Implementado com **back-end em Java 21 + Spring Boot** seguindo **Clean Architecture / Arquitetura Hexagonal**, persistência relacional em **MySQL 8** e **front-end web desacoplado** em HTML, CSS e JavaScript puros.

---

## Visão geral

O ManageEdu organiza a captação de interessados e acompanha oportunidades de matrícula em instituições de ensino. Equipes de captação e administradores controlam cursos, leads, documentos e o funil de matrícula por meio de uma interface web integrada a uma API REST segura com autenticação por sessão, proteção CSRF e controle de acesso por perfil.

---

## Funcionalidades

- **Autenticação, Autocadastro e Controle de Acesso por Perfil (`Administrador` e `OperadorCaptacao`)**:
  - Login com sessão HTTP (`JSESSIONID`), proteção CSRF (`XSRF-TOKEN`) e senhas criptografadas com **BCrypt** (`BCryptPasswordEncoder`).
  - Autocadastro público na página inicial (`POST /api/cadastro`), criando contas com perfil `OPERADOR_CAPTACAO`.
  - Controle de acesso aplicado na camada de negócio por meio de polimorfismo (`Usuario` → `Administrador` / `OperadorCaptacao`) e reforçado no Spring Security:
    - `OperadorCaptacao`: não pode confirmar matrícula (`MATRICULA_CONFIRMADA`), não pode reabrir oportunidades em `DESISTENCIA` e não acessa a gestão de usuários.
    - `Administrador`: permissão total no funil, reabertura com justificativa obrigatória e gestão completa de usuários.
- **Cursos**: cadastro, listagem, consulta por ID, atualização e remoção (bloqueada se houver leads ou oportunidades vinculados).
- **Leads / Candidatos**: cadastro, listagem, consulta por ID, atualização, remoção (bloqueada se houver oportunidades vinculadas), foto do lead e anexos. Validação estrita de e-mail, telefone (10 a 11 dígitos), classificação (`FRIO`, `MORNO`, `QUENTE`) e curso de interesse obrigatório.
- **Oportunidades de Matrícula e Funil Visual**: criação, listagem geral, filtro por status, visão do funil agrupada por etapa, atualização cadastral, alteração orientada de status, reabertura com histórico e anexos.
  ```text
  NOVO_LEAD -> CONTATO -> DOCUMENTACAO -> MATRICULA_CONFIRMADA
       |            |             |
       +----------> DESISTENCIA <-+
                           |
                reabertura (Administrador)
                           v
                        CONTATO
  ```
- **Upload de Fotos e Anexos**:
  - Foto do lead (`JPG`, `PNG` ou `WEBP`, até 5 MB) com substituição automática de fotos anteriores e exibição na interface.
  - Anexos para leads e oportunidades (`PDF`, `JPG` ou `PNG`, até 10 MB) com upload, download e remoção.
  - Arquivos salvos em disco com nome interno UUID e metadados/vínculos persistidos na tabela `anexos`.
- **Logs de Atividades em Arquivo**:
  - Gravação automática em `backend/logs/atividades.log` (com rotação diária via `logback-spring.xml`) registrando data/hora, responsável e ação para login, logout, falhas de login, CRUD de entidades, mudanças de status, reaberturas, uploads e remoções.
- **Persistência Relacional em MySQL**: tabelas `cursos`, `leads`, `oportunidades`, `reaberturas_oportunidade`, `usuarios` e `anexos`.

---

## Tecnologias

- **Back-end**: Java 21, Spring Boot 3.5 (Spring Web, Spring Data JPA, Spring Security, Spring Validation), MySQL 8, Hibernate/JPA, Logback/SLF4J, Springdoc OpenAPI (Swagger UI) e Maven Wrapper.
- **Front-end**: HTML5, CSS3 e JavaScript puro (sem framework e sem build), servido por Node.js (`frontend/servidor.js`).

---

## Pré-requisitos

- **JDK 21** ou superior;
- **MySQL 8** em execução;
- **Node.js** (para executar o servidor estático do front-end);
- Portas `8080` (API) e `5173` (front-end) liberadas.

---

## Configuração do Banco de Dados

O back-end carrega as configurações de `backend/.env` (via `spring.config.import=optional:file:./.env[.properties]`) ou de variáveis de ambiente, conforme [application.properties](backend/src/main/resources/application.properties):

```properties
MANAGEEDU_DB_HOST=localhost:3306
MANAGEEDU_DB_NAME=manageedu
MANAGEEDU_DB_USER=root
MANAGEEDU_DB_PASSWORD=sua_senha
```

- Caso o banco `manageedu` ainda não exista, ele é criado automaticamente na primeira execução (`createDatabaseIfNotExist=true`).
- O uso do prefixo `MANAGEEDU_DB_*` evita conflitos com variáveis globais (`DB_HOST`, `DB_NAME`) de outros projetos no sistema operacional.
- O arquivo `backend/.env` está no `.gitignore` e não deve ser versionado.

---

## Como executar

### 1. Back-end (porta `8080`)

No diretório `backend`:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Ou empacotando e executando o JAR:

```powershell
cd backend
.\mvnw.cmd clean package -DskipTests
java -jar target/ManageEdu-0.0.1-SNAPSHOT.jar
```

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Logs de atividades: `backend/logs/atividades.log`

### 2. Front-end (porta `5173`)

Em outro terminal, no diretório `frontend`:

```powershell
cd frontend
npm start
```

Acesse **http://localhost:5173** no navegador (origem CORS padrão configurada em `app.cors.allowed-origin`, podendo ser alterada via propriedade ou variável de ambiente). Use `localhost`, e não `127.0.0.1`, para manter o compartilhamento dos cookies de sessão e CSRF. Para parar o servidor do front-end, pressione `Ctrl + C`.

#### Como o front-end se integra ao back-end

- Toda requisição usa `credentials: "include"` para enviar o cookie de sessão `JSESSIONID`.
- Antes de `POST`, `PUT`, `PATCH` e `DELETE`, o front-end lê o cookie `XSRF-TOKEN` e o envia no cabeçalho `X-XSRF-TOKEN` (buscando `GET /api/csrf-token` automaticamente quando necessário).
- Erros da API (`ErrorResponseDTO`) são exibidos como avisos na tela utilizando o campo `mensagem`, e respostas `401` redirecionam para `index.html`.
- A interface adapta os controles conforme o perfil autenticado (`OperadorCaptacao` não vê botões de confirmar matrícula, reabrir oportunidade nem o menu **Usuários**), mantendo a validação definitiva na camada de negócio do back-end.

### 3. Primeiro acesso

- **Operador de Captação**: pode criar conta diretamente pela aba **Criar conta** na página inicial (`http://localhost:5173`).
- **Administrador**: para criar o primeiro administrador, insira diretamente no MySQL com a senha criptografada em BCrypt (ou promova uma conta já criada alterando `perfil = 'ADMINISTRADOR'`):

```sql
UPDATE manageedu.usuarios
SET perfil = 'ADMINISTRADOR'
WHERE email = 'seu_email@instituicao.com';
```

---

## Endpoints da API

> Todos os endpoints (exceto `POST /api/sessoes`, `DELETE /api/sessoes/atual`, `POST /api/cadastro`, `GET /api/csrf-token` e Swagger) exigem sessão autenticada (`JSESSIONID`). Requisições de escrita exigem o cabeçalho `X-XSRF-TOKEN` obtido via cookie `XSRF-TOKEN`.

### 1. Autenticação, Sessão e Autocadastro

| Método   | Endpoint             | Descrição                                       | Acesso      | Status           |
| -------- | -------------------- | ----------------------------------------------- | ----------- | ---------------- |
| `POST`   | `/api/cadastro`      | Autocadastro público (cria `OPERADOR_CAPTACAO`) | Público     | `201 Created`    |
| `POST`   | `/api/sessoes`       | Login (cria sessão `JSESSIONID`)                | Público     | `201 Created`    |
| `GET`    | `/api/sessoes/atual` | Retorna o usuário autenticado                   | Autenticado | `200 OK`         |
| `DELETE` | `/api/sessoes/atual` | Logout (invalida sessão)                        | Público     | `204 No Content` |
| `GET`    | `/api/csrf-token`    | Emite cookie `XSRF-TOKEN`                       | Público     | `204 No Content` |

### 2. Usuários (`/api/usuarios`) — Somente `ADMINISTRADOR`

| Método  | Endpoint             | Descrição                                                  | Status        |
| ------- | -------------------- | ---------------------------------------------------------- | ------------- |
| `POST`  | `/api/usuarios`      | Cadastrar usuário (`ADMINISTRADOR` ou `OPERADOR_CAPTACAO`) | `201 Created` |
| `GET`   | `/api/usuarios`      | Listar todos os usuários                                   | `200 OK`      |
| `GET`   | `/api/usuarios/{id}` | Buscar usuário por ID                                      | `200 OK`      |
| `PUT`   | `/api/usuarios/{id}` | Atualizar usuário                                          | `200 OK`      |
| `PATCH` | `/api/usuarios/{id}` | Ativar/desativar usuário (`{ "ativo": true/false }`)       | `200 OK`      |

### 3. Cursos (`/api/cursos`)

| Método   | Endpoint           | Descrição                                   | Status           |
| -------- | ------------------ | ------------------------------------------- | ---------------- |
| `POST`   | `/api/cursos`      | Cadastrar novo curso                        | `201 Created`    |
| `GET`    | `/api/cursos`      | Listar todos os cursos                      | `200 OK`         |
| `GET`    | `/api/cursos/{id}` | Buscar curso por ID                         | `200 OK`         |
| `PUT`    | `/api/cursos/{id}` | Atualizar dados do curso                    | `200 OK`         |
| `DELETE` | `/api/cursos/{id}` | Excluir curso (bloqueado se houver vínculo) | `204 No Content` |

_Modalidades aceitas:_ `PRESENCIAL`, `EAD`, `HIBRIDO`.  
_Turnos aceitos:_ `MATUTINO`, `VESPERTINO`, `NOTURNO`, `INTEGRAL`.

### 4. Leads / Candidatos (`/api/leads`)

| Método   | Endpoint          | Descrição                                        | Status           |
| -------- | ----------------- | ------------------------------------------------ | ---------------- |
| `POST`   | `/api/leads`      | Cadastrar lead                                   | `201 Created`    |
| `GET`    | `/api/leads`      | Listar todos os leads                            | `200 OK`         |
| `GET`    | `/api/leads/{id}` | Buscar lead por ID                               | `200 OK`         |
| `PUT`    | `/api/leads/{id}` | Atualizar lead                                   | `200 OK`         |
| `DELETE` | `/api/leads/{id}` | Excluir lead (bloqueado se houver oportunidades) | `204 No Content` |

_Classificações aceitas:_ `FRIO`, `MORNO`, `QUENTE`.

### 5. Oportunidades de Matrícula (`/api/oportunidades`)

| Método           | Endpoint                              | Descrição                                                     | Status           |
| ---------------- | ------------------------------------- | ------------------------------------------------------------- | ---------------- |
| `POST`           | `/api/oportunidades`                  | Criar oportunidade (status inicial `NOVO_LEAD`)               | `201 Created`    |
| `GET`            | `/api/oportunidades`                  | Listar oportunidades (opcional `?status=...`)                 | `200 OK`         |
| `GET`            | `/api/oportunidades/funil`            | Visão agrupada do funil por status                            | `200 OK`         |
| `GET`            | `/api/oportunidades/{id}`             | Buscar oportunidade por ID                                    | `200 OK`         |
| `PUT`            | `/api/oportunidades/{id}`             | Atualizar dados cadastrais da oportunidade                    | `200 OK`         |
| `PATCH` ou `PUT` | `/api/oportunidades/{id}/status`      | Alterar etapa/status no funil                                 | `200 OK`         |
| `POST`           | `/api/oportunidades/{id}/reaberturas` | Reabrir oportunidade em desistência (somente `ADMINISTRADOR`) | `201 Created`    |
| `DELETE`         | `/api/oportunidades/{id}`             | Excluir oportunidade                                          | `204 No Content` |

### 6. Fotos e Anexos (`/api/leads/...`, `/api/oportunidades/...`, `/api/anexos/...`)

| Método   | Endpoint                                     | Descrição                                                               | Status           |
| -------- | -------------------------------------------- | ----------------------------------------------------------------------- | ---------------- |
| `POST`   | `/api/leads/{leadId}/foto`                   | Enviar/substituir foto do lead (`multipart/form-data`, campo `arquivo`) | `201 Created`    |
| `GET`    | `/api/leads/{leadId}/foto`                   | Exibir foto atual do lead (`inline`)                                    | `200 OK`         |
| `POST`   | `/api/leads/{leadId}/anexos`                 | Enviar anexo vinculado ao lead                                          | `201 Created`    |
| `GET`    | `/api/leads/{leadId}/anexos`                 | Listar anexos do lead                                                   | `200 OK`         |
| `POST`   | `/api/oportunidades/{oportunidadeId}/anexos` | Enviar anexo vinculado à oportunidade                                   | `201 Created`    |
| `GET`    | `/api/oportunidades/{oportunidadeId}/anexos` | Listar anexos da oportunidade                                           | `200 OK`         |
| `GET`    | `/api/anexos/{id}/arquivo`                   | Baixar arquivo do anexo (`attachment`)                                  | `200 OK`         |
| `DELETE` | `/api/anexos/{id}`                           | Remover anexo do banco e do disco                                       | `204 No Content` |

---

## Arquitetura do Sistema

O projeto segue **Clean Architecture / Arquitetura Hexagonal**, com o núcleo (`domain` e `application`) **100% em Java puro** (zero imports de Spring, JPA, SLF4J ou Jackson):

```text
ManageEdu/
├── frontend/                                     -> Camada de Apresentação (HTML, CSS e JS puros)
│   ├── index.html, painel.html, cursos.html, leads.html, oportunidades.html, usuarios.html
│   ├── servidor.js                               -> Servidor local Node.js (porta 5173)
│   ├── css/style.css
│   └── js/                                       -> api.js, comum.js e scripts por tela
└── backend/
    └── src/main/
        ├── resources/
        │   ├── application.properties            -> Configurações da API e MySQL
        │   └── logback-spring.xml                -> Gravação de logs em logs/atividades.log
        └── java/com/enterprise/manageedu/
            ├── ManageEduApplication.java         -> Ponto de entrada Spring Boot
            ├── domain/                           -> Núcleo de domínio (Java puro)
            │   ├── exception/                    -> RegraDeNegocioException, ResourceNotFoundException
            │   ├── model/                        -> Curso, LeadCandidato, OportunidadeMatricula, ReaberturaOportunidade, Usuario, Administrador, OperadorCaptacao, Anexo, enums
            │   └── repository/                   -> Portas de saída de persistência (interfaces)
            ├── application/                      -> Casos de uso, DTOs e portas (Java puro)
            │   ├── dto/                          -> Request/Response DTOs e DTOs de arquivo
            │   ├── port/                         -> ArmazenamentoArquivo, CriptografiaSenha, RegistradorLogAtividade
            │   └── usecase/                      -> CursoUseCase, LeadCandidatoUseCase, OportunidadeMatriculaUseCase, UsuarioUseCase, AnexoUseCase
            ├── infrastructure/                   -> Adaptadores de saída e configuração técnica
            │   ├── config/                       -> UseCaseConfig (Composition Root), SecurityConfig, CustomUserDetailsService, BcryptCriptografiaSenha
            │   ├── logging/                      -> Slf4jRegistradorLogAtividade
            │   ├── storage/                      -> ArmazenamentoLocalArquivo
            │   └── persistence/                  -> Implementações *RepositoryImpl
            │       ├── entity/                   -> Entidades JPA (*JpaEntity)
            │       └── repository/               -> Interfaces Spring Data JPA
            └── adapters/
                └── rest/                         -> Adaptadores de entrada REST (Controllers e GlobalExceptionHandler)
```
