# Auto Rent

Auto Rent é um sistema de gestão de frotas e locação de veículos desenvolvido em **Java** com **Jakarta EE**, oferecendo interface web responsiva (JSF) e um cliente Java SE para consumo de serviços. O objetivo é simplificar o controle de agências, veículos, acessórios e locações, permitindo a administração completa de usuários, permissões e relatórios.

### Dashboard
![Dashboard](assets/dashboard.png)

### Veículos
![Veículos](assets/vehicles.png)

### Locações
![Locações](assets/rentals.png)

## Tecnologias usadas

- **Java**: 21 (LTS)
- **Jakarta EE**: 10 (Jakarta Faces 4.0, Jakarta Persistence 3.1, EJB 4.0)
- **Servidor de Aplicação**: **WildFly 27** (ou superior compatível com Jakarta EE 10)
- **Frontend Web**: JSF (Facelets), CSS3 customizado, Bootstrap Icons
- **Cliente Desktop**: Java SE (com chamadas remotas via EJB Client)
- **Ferramenta de Build**: Maven 3.9.x
- **Banco de Dados**: PostgreSQL 16 (scripts SQL incluídos)

## Como rodar localmente

Siga o passo a passo abaixo para configurar e executar o projeto no seu ambiente de desenvolvimento:

### 1. Clonar o Repositório
```bash
git clone [https://github.com/tainararcs/auto-rent.git](https://github.com/tainararcs/auto-rent.git)
cd auto-rent
```
2. Configurar o Banco de Dados
   1. Crie uma base de dados no PostgreSQL chamada autorent
   ```
   createdb autorent
   ```
   2. Importe o script de dump com a estrutura e os dados iniciais:   
   ```
   -d autorent -f db/autorent_dump.sql
   ```
3. Configurar o Datasource no WildFlyInicie o seu servidor WildFly
- Acesse o painel de administração web do WildFly (geralmente em http://localhost:9990).
- Certifique-se de que o driver do PostgreSQL (postgresql-42.x.x.jar) está instalado.
- Crie um Datasource com o nome JNDI java:/PostgresDS associado à base de dados autorent, configurando corretamente as credenciais de acesso (user e password).
- **Use o perfil `standalone-full.xml`** (necessário para a mensageria da Parte 4). No Eclipse: duplo clique no servidor → *Runtime Environment* / *Configuration file* → `standalone-full.xml`. O datasource `java:/PostgresDS` precisa existir também nesse perfil.
4. Compilar o projeto 
- Atalho na IDE: Ctrl + F11
- cliente abrirá um console que permite autenticar usando as credenciais acima e executar operações de CRUD via JPA.
   
## API GraphQL (AutoRentGraphQL)

Módulo **Spring Boot** separado (Spring for GraphQL, schema-first em `src/main/resources/graphql/schema.graphqls` e resolvers com `@QueryMapping`/`@MutationMapping`). Consome os EJBs remotos do `AutoRentEAR` via JNDI.

| Operação | Tipo | Descrição |
|---|---|---|
| `veiculoByPlaca(placa)` | Query | Veículo pela placa, com a agência |
| `veiculosDisponiveis(filtro: {agenciaId, categoria})` | Query | Disponíveis, filtros opcionais e combináveis |
| `locacoesAtivasCliente(clienteId)` | Query | Locações `ACTIVE` do cliente com veículo e agências |
| `dashboardFrota` | Query | Totais da frota em **uma** consulta `GROUP BY status` |
| `cadastrarVeiculo(veiculo: VeiculoInput)` | Mutation | Cadastro com placa única e status inicial `AVAILABLE` |
| `alterarStatusVeiculo(veiculoId, status)` | Mutation | Só `AVAILABLE ↔ MAINTENANCE`; `RESERVED`/`RENTED` apenas pelo fluxo de locação |

Como rodar (com o WildFly já no ar e o `AutoRentEAR` publicado):
- Executar /AutoRentGraphQL/src/main/java/trcs/autorent/graphql/AutoRentGraphQLApplication.java
- GraphiQL: http://localhost:8081/graphiql — endpoint: `POST http://localhost:8081/graphql`

## Mensageria para notificações assíncronas (AutoRentNotfication)

### Veículo disponível

```mermaid
sequenceDiagram
    autonumber
    participant C as Cliente Web/REST/GraphQL
    participant SB as RentalSB / VehicleSB
    participant AN as AvailabilityNotifier
    participant NP as NotificationPublisher
    participant Q as Fila JMS
    participant MDB as NotificationMDB
    participant DB as PostgreSQL

    C->>SB: devolução / MAINTENANCE→AVAILABLE / novo veículo
    SB->>DB: veículo passa para AVAILABLE (transação)
    SB->>AN: vehicleBecameAvailable(veículo)
    AN->>DB: outros disponíveis da categoria na agência? interessados vigentes?
    AN-->>NP: Event.fire(VehicleAvailableMessage) por interessado
    SB-->>C: resposta (não espera a mensageria)
    Note over NP: só após o COMMIT (AFTER_SUCCESS),<br/>em outra thread (@Asynchronous)
    NP->>Q: TextMessage JSON + propriedade eventType
    Q->>MDB: onMessage (assíncrono)
    MDB->>DB: INSERT notification_history
    MDB->>MDB: log [NOTIFICATION] (simula o envio)
```

### Locação em atraso

`POST /api/locacoes/atrasos/verificacao` (ou o `OverdueScheduler`, de hora em hora) chama
`RentalSB.checkOverdueRentals()`, que seleciona as locações `ACTIVE` com `dueDate < hoje`,
`returnDate IS NULL` e `overdueNotifiedAt IS NULL`, marca `overdueNotifiedAt` e dispara um
`RentalOverdueMessage` para cada uma. A partir daí o caminho é o mesmo: `NotificationPublisher`, fila e MDB.

### Garantias adotadas

- **Desacoplamento:** os EJBs de negócio não conhecem JMS; só disparam eventos CDI. O consumidor só conhece a fila e os `record`s das mensagens.
- **Consistência:** a publicação ocorre apenas se a transação principal for confirmada (`TransactionPhase.AFTER_SUCCESS`).
- **Não bloqueio:** o envio à fila é `@Asynchronous`, fora da transação, e falhas são apenas registradas em log.
- **Sem duplicidade:** cada atraso é marcado uma única vez (`overdueNotifiedAt`, com bloqueio pessimista), e o consumidor ignora mensagens reentregues (`messageId` único no histórico).
- **Persistência:** as mensagens são persistentes no broker (padrão JMS) e sobrevivem a um reinício antes de serem consumidas.

**Tecnologias:** Jakarta Messaging 3.1 (JMS) com o **ActiveMQ Artemis** embutido no WildFly, Message-Driven Bean, eventos CDI transacionais, EJB `@Asynchronous` e `@Schedule`, JSON-B. Nenhuma dependência externa: tudo é fornecido pelo WildFly no perfil `standalone-full`.

| Peça | Onde | O que faz |
|---|---|---|
| Interesse por disponibilidade | `InterestSB` + tela web **Avise-me** (`interesse.xhtml` / `InterestMB`, também oferecida em *Listar Veículos* quando não há veículo da categoria na agência) | O usuário logado informa agência, categoria, data de retirada e data prevista de devolução (`dataInscricao` é automática). Recusado se já houver veículo disponível da categoria na agência ou se o interesse for repetido. |
| Produtor `VEICULO_DISPONIVEL` | `AvailabilityNotifier` (chamado por `VehicleSB.create/changeStatus/updateStatus` e `RentalSB.registerReturn`) | Quando um veículo passa para `AVAILABLE`, publica **somente se** não havia outro disponível da mesma categoria na agência **e** há interessado vigente. Uma mensagem por usuário. |
| Produtor `LOCACAO_EM_ATRASO` | `RentalSB.checkOverdueRentals()` + `OverdueScheduler` (de hora em hora) + `POST /api/locacoes/atrasos/verificacao` | Locação `ACTIVE` com `dueDate < hoje` e sem devolução. Cada atraso é notificado uma única vez (`rental.overdueNotifiedAt`). |
| Publicação | `NotificationPublisher` | Observa os eventos CDI e, após o **commit** (`AFTER_SUCCESS`), envia de forma `@Asynchronous` um `TextMessage` JSON com a propriedade `eventType` para `java:/jms/queue/AutoRentNotifications`. Falhas de envio não afetam a operação. |
| Consumidor | módulo **AutoRentNotification**: `NotificationMDB` → `NotificationService` | Grava em `notification_history`, registra `[NOTIFICATION] ...` no log do servidor (simulação do envio ao usuário). Não altera veículos nem locações. Também declara a fila (`@JMSDestinationDefinition`). |

Contrato das mensagens (`AutoRentClient/ejbModule/trcs/autorent/event`): `VehicleAvailableMessage` e `RentalOverdueMessage` (`record`s), com os campos do enunciado mais os dados do destinatário (`usuarioId`, `nomeUsuario`, `emailUsuario`).

### Configuração do WildFly

1. No Eclipse, troque o arquivo de configuração do servidor para `standalone-full.xml` (*Runtime Environment* → *Configuration file*) e confira se o datasource `java:/PostgresDS` existe nesse perfil.
2. Importe o projeto `AutoRentNotification` (*File → Import → Existing Projects into Workspace*).
3. Publique o `AutoRentEAR`. A fila é criada no deploy (`@JMSDestinationDefinition`), e as tabelas `availability_interest`, `notification_history` e a coluna `rental.overdueNotifiedAt` são criadas pelo Hibernate (script equivalente em `db/parte4_mensageria.sql`).

### Como testar

1. **Interesse:** logado como cliente (ex.: `bruno@gmail.com`), em *Listar Veículos* filtre **Carro** + **Uai Loc** e clique em **Avise-me** (ou use o item *Avise-me* do menu). Informe as datas e confirme.
2. **Veículo disponível:** devolva um carro nessa agência; publica `VEICULO_DISPONIVEL` para quem cadastrou interesse.
   ```bash
   curl -X PATCH "http://localhost:8080/AutoRentWeb/api/locacoes/4/devolucao?agenciaDevolucaoId=3"
   ```
3. **Atraso:** roda sozinho a cada hora cheia, ou na hora com o comando abaixo. A segunda chamada retorna 0, porque cada atraso é notificado uma única vez.
   ```bash
   curl -X POST http://localhost:8080/AutoRentWeb/api/locacoes/atrasos/verificacao
   ```

No log do servidor aparecem as linhas `[MESSAGING] Published ...` (produtor) e `[NOTIFICATION] ...` (consumidor). O histórico fica em `SELECT * FROM notification_history;`.

## Credenciais padrão para testes

| Usuário | Senha | Papel |
|---------|-------|-------|
| `admin` | `1111` | Administrador (acesso total) |
| `ana` | `2222` | Usuário comum (visualização limitada) |
| `bruno` | `3333` | Usuário comum (visualização limitada) |


## Lista de JPQL implementadas e como testá‑las

| Nome da Query | JPQL | Descrição | Como testar |
|---------------|------|-----------|-------------|
| `findAllRentals` | `SELECT r FROM Rental r` | Recupera todas as locações. | Acesse a página **Listar Locação** (`/listrental.xhtml`) ou use o cliente SE com o método `rentalService.findAll()`. |
| `findRentalsByAgency` | `SELECT r FROM Rental r WHERE r.agency.id = :agencyId` | Locações de uma agência específica. | Na UI, selecione a agência no filtro da lista de locações. |
| `findVehiclesAvailable` | `SELECT v FROM Vehicle v WHERE v.status = 'AVAILABLE'` | Veículos disponíveis para locação. | Na página **Listar Veículos**, use o filtro "Disponíveis". |
| `findAgencyByName` | `SELECT a FROM Agency a WHERE LOWER(a.name) LIKE LOWER(CONCAT('%', :name, '%'))` | Busca agência por nome (case‑insensitive). | No menu **Agências**, utilize a busca por nome. |
| `findAccessoriesByCategory` | `SELECT a FROM Accessory a WHERE a.category = :category` | Acessórios de uma categoria. | Na página **Listar Acessórios**, escolha a categoria no filtro. |
| `findRentalsByUser` | `SELECT r FROM Rental r WHERE r.user.username = :username` | Locações feitas por um usuário. | No cliente SE, chame `rentalService.findByUser(username)`. |
| `findOverdueRentals` | `SELECT r FROM Rental r WHERE r.dueDate < CURRENT_DATE AND r.returned = FALSE` | Locações vencidas ainda não devolvidas. | Na UI, acesse a seção **Relatórios** → *Locações em atraso*. |
| `findTotalRevenue` | `SELECT SUM(r.totalPrice) FROM Rental r WHERE r.startDate BETWEEN :start AND :end` | Receita total em um período. | Use o cliente SE ou a página de **Dashboard** que exibe o total do mês. |

---
