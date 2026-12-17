# Sistema de Chamados IFRN

API REST para registrar e acompanhar solicitações de suporte no IFRN. O sistema organiza chamados por categoria e setor responsável, permite que técnicos acompanhem o atendimento e mantém as interações registradas no histórico.

## Visão geral

O projeto contempla cinco recursos principais:

- **Setores** e **categorias** para organizar as áreas responsáveis pelos atendimentos.
- **Usuários**, classificados como `ADMIN`, `SOLICITANTE` ou `TECNICO`.
- **Chamados**, com prioridade, status, local, datas e solução.
- **Interações**, que registram as mensagens do solicitante e do técnico atribuído.

Um chamado começa em `ABERTO`. Um técnico do setor responsável pode assumi-lo, alterando o status para `EM_ATENDIMENTO`, e depois resolvê-lo com uma solução registrada. O solicitante pode cancelar enquanto o chamado estiver aberto. O histórico acompanha o atendimento.

## Tecnologias

- Java 21 e Spring Boot 4
- Spring Web MVC, Spring Data JPA, Bean Validation, MapStruct e Spring Security com JWT
- PostgreSQL 17
- Flyway para versionamento do esquema do banco
- Docker e Docker Compose

## Como executar

Requisitos: Docker Engine ou Docker Desktop com Docker Compose v2.

Na raiz do projeto, execute:

```bash
docker compose up --build
```

Quando os serviços iniciarem, a API estará disponível em <http://localhost:8080>. O PostgreSQL fica acessível na porta `5433` do computador e os dados são mantidos no volume Docker `postgres_data`.

O Compose já fornece configurações locais padrão. Se desejar personalizá-las, defina `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD` no ambiente ou em um arquivo `.env` na raiz.

Para parar os serviços, use `Ctrl+C` no terminal. Para iniciar em segundo plano:

```bash
docker compose up --build -d
```

E para pará-los:

```bash
docker compose down
```

Na primeira inicialização, o Flyway executa as migrations e cria as tabelas e os dados de demonstração. Os registros de inicialização podem ser acompanhados com:

```bash
docker compose logs -f api
```

## Demonstração da versão 2

Em um clone novo, basta executar `docker compose up`. Aguarde a mensagem de inicialização da API. Se já usou a v1, execute `docker compose up --build` para reconstruir a imagem mantendo o volume.

| Perfil | E-mail | Senha local |
|---|---|---|
| ADMIN | admin@ifrn.edu.br | `AdminLocal!2026` |
| SOLICITANTE | solicitante@ifrn.edu.br ou aluno@ifrn.edu.br | `DemoLocal!2026` |
| TECNICO do setor COTIC | tecnico.cotic@ifrn.edu.br | `DemoLocal!2026` |
| TECNICO do setor MANUT | tecnico.manut@ifrn.edu.br | `DemoLocal!2026` |

Essas credenciais públicas servem apenas para desenvolvimento local. O Compose aceita `ADMIN_EMAIL`, `ADMIN_PASSWORD` e `DEMO_PASSWORD` antes da primeira inicialização. O seed grava hashes BCrypt e preserva as senhas nos próximos inícios. Contas personalizadas da v1 recebem senhas aleatórias desconhecidas. O admin pode definir uma nova senha para técnicos via PUT. Solicitantes antigos personalizados precisam de recuperação administrativa no banco.

O token dura `JWT_EXPIRATION_SECONDS` (padrão 3600). Sem `JWT_SECRET`, o contêiner gera uma chave aleatória a cada início e invalida tokens anteriores. Para manter a chave, configure um segredo aleatório de pelo menos 32 bytes no ambiente. Mantenha o arquivo `.env` fora do Git.

### Fluxo de cinco minutos

Importe [a coleção do Postman](requests/chamados.postman_collection.json). Execute **Run collection** na ordem em um banco de teste. Se alterou as credenciais locais, ajuste `adminEmail`, `adminSenha` e `senhaDemo`. A coleção salva IDs e tokens automaticamente. A cada execução ficam cadastrados dados de demonstração e o técnico criado termina desativado.

Para demonstrar manualmente, use [chamados.http](requests/chamados.http) em um cliente compatível com scripts HTTP do IntelliJ. Também é possível obter o token pelo terminal.

```bash
curl -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"solicitante@ifrn.edu.br","senha":"DemoLocal!2026"}'
```

Copie o campo `token` da resposta para a variável abaixo.

```bash
TOKEN='cole-o-token-aqui'
curl -X POST http://localhost:8080/chamados \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"titulo":"Projetor sem imagem","descricao":"A tela fica preta","local":"Sala 4","categoriaId":3}'
curl -H "Authorization: Bearer $TOKEN" 'http://localhost:8080/chamados?status=ABERTO&page=0&size=10&sort=dataAbertura,desc'
```

## Permissões

A identidade de quem executa a ação vem do JWT. O filtro valida a assinatura e a expiração e consulta a conta para verificar o ID, o perfil e a situação atual. O servidor não cria sessão.

| Método e rota | Acesso |
|---|---|
| POST /auth/registrar | Público. Cria sempre SOLICITANTE com nome, email, matrícula e senha |
| POST /auth/login | Público. Retorna token e expiraEm |
| GET /setores, /setores/{id}, /setores/{id}/categorias | Todos os autenticados |
| GET /categorias, /categorias/{id} | Todos os autenticados |
| POST /setores, /categorias | ADMIN |
| PUT e DELETE /setores/{id}, /categorias/{id} | ADMIN |
| GET /usuarios, /usuarios/{id} | ADMIN |
| POST /usuarios, PUT /usuarios/{id}, PATCH /usuarios/{id}/desativar | ADMIN, somente para técnicos com setor. Senha obrigatória na criação e opcional na edição |
| GET /usuarios/{id}/chamados | ADMIN ou o próprio usuário, respeitando o setor do técnico |
| POST /chamados | SOLICITANTE |
| GET /chamados, /chamados/{id} | ADMIN vê todos, SOLICITANTE vê os próprios e TECNICO vê os do seu setor |
| PATCH /chamados/{id}/assumir | TECNICO do setor, sem corpo |
| POST /chamados/{id}/interacoes | Solicitante do chamado ou técnico atribuído, com `texto` |
| PATCH /chamados/{id}/resolver | Técnico atribuído do setor, com `solucao` |
| PATCH /chamados/{id}/cancelar | Solicitante do chamado aberto, sem corpo. Mantido da v1 |

Para preservar o atendimento, a API bloqueia troca de setor e desativação de técnico com atendimento em curso. Categorias com chamados vinculados permanecem no setor original.

As listas aceitam `page` a partir de zero, `size` padrão 10 e máximo 50 e `sort`. Setores aceitam `nome`, categorias também `setorId` e usuários também `tipo`. Chamados aceitam `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio` e `dataFim` (AAAA-MM-DD). Chamados por usuário aceitam `status`.

Erros incluem `timestamp`, `status`, `mensagem` e `caminho`. Dados inválidos retornam 400, autenticação ausente ou inválida 401, acesso proibido 403, recurso inexistente 404 e conflito de negócio 409.

## Persistência e código

O Flyway registra versão, descrição, checksum e resultado de cada migration em `flyway_schema_history`. Alterar o conteúdo de uma migration aplicada pode mudar seu checksum e interromper a próxima inicialização na validação. Correções entram em uma nova versão. O Hibernate usa `ddl-auto=validate` para conferir o mapeamento. Com `update`, a alteração automática do esquema dependeria do estado de cada banco, dificultando auditoria e reprodução em produção.

Em `src/main/java/br/edu/ifrn/chamados`, os controllers recebem DTOs, os services aplicam as regras e os repositories acessam as entidades de `model`. Para a entrevista, consulte `security/JwtFilter.java`, `security/SecurityConfig.java` e os métodos `escopo` e `verificarAcesso` de `service/ChamadoService.java`. Os contratos de conversão ficam em `mapper`. Com Java 21, execute `./mvnw compile` para ver as implementações em `target/generated-sources/annotations/br/edu/ifrn/chamados/mapper`.
