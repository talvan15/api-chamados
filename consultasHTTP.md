> **Guia histórico da v1.** Para a v2 com JWT, use o [README](README.md) e a [coleção atualizada](requests/chamados.postman_collection.json).

# Testes HTTP da API no Postman

Este guia cobre todos os endpoints implementados, com exemplos para executar manualmente no Postman. A API não exige autenticação.

## 1. Preparar a API e o Postman

1. Inicie o projeto na raiz:

   ```bash
   docker compose up --build
   ```

2. No Postman, crie uma collection chamada **Chamados IFRN**.
3. Na collection, crie a variável `baseUrl` com valor `http://localhost:8080`. Use `{{baseUrl}}` nas URLs abaixo.
4. Para requisições com corpo, selecione **Body → raw → JSON**. O Postman enviará `Content-Type: application/json`; confira esse cabeçalho na aba **Headers**.
5. Para parâmetros de filtro, paginação ou ordenação, use a aba **Params**. Os exemplos abaixo mostram a query string completa.
6. Selecione o método HTTP informado, cole a URL e, quando aplicável, o JSON no corpo. Clique **Send** e confira status e resposta.

Na primeira inicialização, as migrations carregam dados de demonstração:

| ID | Recurso | Valor de demonstração |
|---:|---|---|
| 1, 2 | Setores | COTIC, MANUT |
| 1 a 4 | Categorias | Computadores, Rede, Projetores, Instalações |
| 1, 2 | Solicitantes | Solicitante Demonstração, Aluno Demonstração |
| 3, 4 | Técnicos | Técnico COTIC (setor 1), Técnico Manutenção (setor 2) |

Os IDs podem mudar se os dados do banco forem alterados. Use os IDs retornados nas respostas e confirme que as relações (setor, categoria e usuário) são compatíveis.

## 2. Setores

### Criar setor

- Método: `POST`
- URL: `{{baseUrl}}/setores`
- Body → raw → JSON:

  ```json
  {
    "nome": "Biblioteca",
    "sigla": "BIB"
  }
  ```

Esperado: `201 Created`, com o setor criado. `nome` e `sigla` são obrigatórios; a sigla deve ser única.

### Listar setores, filtrar, paginar e ordenar

- Método: `GET`
- URL: `{{baseUrl}}/setores?nome=tec&page=0&size=10&sort=nome,asc`

Todos os parâmetros são opcionais. `nome` filtra por nome; `page` começa em zero, `size` é a quantidade por página (máximo 50) e `sort` aceita campo e direção, por exemplo `nome,desc`. Padrão: 10 por página, ordenado por nome.

### Obter setor

- Método: `GET`
- URL: `{{baseUrl}}/setores/1`

Substitua `1` pelo ID desejado. Esperado: `200 OK` e os dados do setor.

### Listar categorias do setor

- Método: `GET`
- URL: `{{baseUrl}}/setores/1/categorias?page=0&size=10&sort=nome,asc`

Retorna as categorias associadas ao setor com paginação. `page`, `size` e `sort` são opcionais.

### Atualizar setor

- Método: `PUT`
- URL: `{{baseUrl}}/setores/1`
- Body → raw → JSON:

  ```json
  {
    "nome": "Coordenação de Tecnologia da Informação e Comunicação",
    "sigla": "COTIC"
  }
  ```

`PUT` envia o objeto completo. Esperado: `200 OK` com o setor atualizado.

### Excluir setor

- Método: `DELETE`
- URL: `{{baseUrl}}/setores/5`

Use um setor que não tenha categorias ou outras referências. Esperado: `204 No Content` (sem corpo). Com referências, a API pode responder `409 Conflict`.

## 3. Categorias

### Criar categoria

- Método: `POST`
- URL: `{{baseUrl}}/categorias`
- Body → raw → JSON:

  ```json
  {
    "nome": "Sistemas institucionais",
    "descricao": "Acesso e falhas em sistemas",
    "setorId": 1
  }
  ```

`nome` e `setorId` são obrigatórios; `descricao` é opcional. Esperado: `201 Created`.

### Listar categorias com filtros

- Método: `GET`
- URL: `{{baseUrl}}/categorias?nome=rede&setorId=1&page=0&size=10&sort=nome,asc`

Filtros opcionais: `nome`, `setorId`. Paginação e ordenação seguem o formato `page`, `size`, `sort`; padrão de ordenação `nome`.

### Obter categoria

- Método: `GET`
- URL: `{{baseUrl}}/categorias/1`

Esperado: `200 OK` e os dados da categoria.

### Atualizar categoria

- Método: `PUT`
- URL: `{{baseUrl}}/categorias/1`
- Body → raw → JSON:

  ```json
  {
    "nome": "Computadores e periféricos",
    "descricao": "Computadores, teclados, mouses e impressoras",
    "setorId": 1
  }
  ```

Envie os campos do objeto, inclusive `setorId`. Esperado: `200 OK`.

### Excluir categoria

- Método: `DELETE`
- URL: `{{baseUrl}}/categorias/5`

Use uma categoria sem chamados relacionados. Esperado: `204 No Content`; se houver referências, pode retornar `409 Conflict`.

## 4. Usuários

### Criar solicitante

- Método: `POST`
- URL: `{{baseUrl}}/usuarios`
- Body → raw → JSON:

  ```json
  {
    "nome": "Nova pessoa",
    "email": "nova.pessoa@ifrn.edu.br",
    "matricula": "DEMO-SOL-003",
    "tipo": "SOLICITANTE"
  }
  ```

`nome`, `email`, `matricula` e `tipo` são obrigatórios. `tipo` aceita `SOLICITANTE` ou `TECNICO`; email e matrícula devem ser únicos. Para técnico, informe também `setorId` existente, por exemplo `"setorId": 1`. Esperado: `201 Created`.

### Listar usuários com filtros

- Método: `GET`
- URL: `{{baseUrl}}/usuarios?nome=tecnico&tipo=TECNICO&setorId=1&page=0&size=10&sort=nome,asc`

Filtros opcionais: `nome`, `tipo` (`SOLICITANTE` ou `TECNICO`), `setorId`. Também aceita `page`, `size` e `sort`; padrão é nome crescente.

### Obter usuário

- Método: `GET`
- URL: `{{baseUrl}}/usuarios/1`

Esperado: `200 OK` e os dados do usuário.

### Atualizar usuário

- Método: `PUT`
- URL: `{{baseUrl}}/usuarios/1`
- Body → raw → JSON:

  ```json
  {
    "nome": "Solicitante Demonstração",
    "email": "solicitante@ifrn.edu.br",
    "matricula": "DEMO-SOL-001",
    "tipo": "SOLICITANTE"
  }
  ```

Envie o objeto completo. Para atualizar um técnico, informe `setorId`. Esperado: `200 OK`.

### Listar chamados de um usuário

- Método: `GET`
- URL: `{{baseUrl}}/usuarios/1/chamados?status=ABERTO&page=0&size=10&sort=dataAbertura,desc`

`status` é opcional e aceita `ABERTO`, `EM_ATENDIMENTO`, `RESOLVIDO` ou `CANCELADO`. A listagem é paginada e ordena por data de abertura decrescente por padrão.

## 5. Chamados e atendimento

### Abrir chamado

- Método: `POST`
- URL: `{{baseUrl}}/chamados`
- Body → raw → JSON:

  ```json
  {
    "titulo": "Projetor da sala 4 sem imagem",
    "descricao": "O equipamento liga, mas não exibe imagem.",
    "local": "Bloco A, sala 4",
    "categoriaId": 3,
    "solicitanteId": 1,
    "prioridade": "MEDIA"
  }
  ```

`titulo`, `descricao`, `local`, `categoriaId` e `solicitanteId` são obrigatórios. Prioridade aceita `BAIXA`, `MEDIA` ou `ALTA`; se omitida, usa `MEDIA`. Esperado: `201 Created`. Anote o `id` retornado para as operações seguintes.

### Listar chamados com filtros

- Método: `GET`
- URL: `{{baseUrl}}/chamados?status=ABERTO&prioridade=MEDIA&setorId=1&categoriaId=3&solicitanteId=1&tecnicoId=3&dataInicio=2026-01-01&dataFim=2026-12-31&page=0&size=10&sort=dataAbertura,desc`

Filtros opcionais e combináveis: `status`, `prioridade`, `setorId`, `categoriaId`, `solicitanteId`, `tecnicoId`, `dataInicio` e `dataFim` (datas no formato `AAAA-MM-DD`). Paginação: `page` (zero-based), `size` (máximo 50) e `sort`; padrão é data de abertura decrescente.

### Obter chamado e histórico

- Método: `GET`
- URL: `{{baseUrl}}/chamados/1`

Esperado: `200 OK` com os dados do chamado e suas interações.

### Assumir chamado

- Método: `PATCH`
- URL: `{{baseUrl}}/chamados/1/assumir`
- Body → raw → JSON:

  ```json
  {
    "tecnicoId": 3
  }
  ```

O técnico precisa pertencer ao setor da categoria do chamado; o chamado deve estar aberto. Esperado: `200 OK`, status `EM_ATENDIMENTO` e técnico atribuído.

### Registrar interação

- Método: `POST`
- URL: `{{baseUrl}}/chamados/1/interacoes`
- Body → raw → JSON:

  ```json
  {
    "autorId": 1,
    "texto": "Posso apresentar mais detalhes se necessário."
  }
  ```

O autor pode ser o solicitante do chamado ou o técnico atribuído. `autorId` e `texto` são obrigatórios. Esperado: `201 Created` com a interação. Para testar como técnico, repita com `"autorId": 3` após assumir o chamado.

### Resolver chamado

- Método: `PATCH`
- URL: `{{baseUrl}}/chamados/1/resolver`
- Body → raw → JSON:

  ```json
  {
    "tecnicoId": 3,
    "solucao": "Cabo HDMI substituído e imagem validada com o solicitante."
  }
  ```

O técnico deve ser o que assumiu o chamado, que precisa estar em atendimento. Esperado: `200 OK`, status `RESOLVIDO` e solução registrada.

### Cancelar chamado

- Método: `PATCH`
- URL: `{{baseUrl}}/chamados/2/cancelar`
- Body → raw → JSON:

  ```json
  {
    "solicitanteId": 2
  }
  ```

O solicitante deve ser dono do chamado e ele deve continuar aberto. Esperado: `200 OK` e status `CANCELADO`. Para testar, abra antes um segundo chamado para o solicitante 2; um chamado resolvido ou em atendimento não serve para este fluxo.

## 6. Sequência sugerida para testar o atendimento

Use a sequência abaixo para percorrer o ciclo normal. Confira e substitua os IDs retornados onde necessário.

1. `POST /chamados` para abrir um chamado, usando `categoriaId: 3` e `solicitanteId: 1`.
2. `GET /chamados` para localizar o novo chamado; anote o ID.
3. `GET /chamados/{id}` para consultar detalhes e histórico.
4. `PATCH /chamados/{id}/assumir` com `tecnicoId: 3` (técnico do setor 1).
5. `POST /chamados/{id}/interacoes` com `autorId: 1` e, opcionalmente, outra interação com `autorId: 3`.
6. `PATCH /chamados/{id}/resolver` com `tecnicoId: 3` e uma solução.
7. Abra outro chamado para o solicitante 2 e teste `PATCH /chamados/{outroId}/cancelar` com `solicitanteId: 2`.

Os passos de assumir, resolver e cancelar alteram o estado do registro. Não reutilize um chamado já resolvido/cancelado para repetir a mesma transição; crie outro chamado.

## 7. Respostas e erros comuns

- `200 OK`: consulta, atualização ou transição concluída.
- `201 Created`: registro criado.
- `204 No Content`: exclusão concluída, sem JSON de resposta.
- `400 Bad Request`: JSON inválido, campo obrigatório ausente, enum desconhecido, data inválida ou parâmetros incorretos.
- `404 Not Found`: ID de setor, categoria, usuário ou chamado inexistente.
- `409 Conflict`: conflito de regra de negócio, como sigla/email/matrícula duplicada, tentativa de excluir registro referenciado ou transição incompatível com o estado atual.

Erros são devolvidos como JSON com horário, código HTTP, mensagem e caminho da requisição.
