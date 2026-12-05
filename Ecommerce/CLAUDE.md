# CLAUDE.md

Guidance for Claude Code when working in this repository. Keep this file as the single source of project instructions — do not add CLAUDE.md files in subfolders; add a section here instead.

## Project overview

E-commerce platform built as Spring Boot microservices: auth-service, order-service, inventory-service, audit-service, and analytics-service. 

## Tech stack

- Language: Java 21
- Framework: Spring boot 4.x
- Database / storage: mysql for auth-service,order-service, inventory-service , mongodb for audit-service, and analytics-service.
- Package manager: maven

## Repository layout

Maven multi-module project: the root `pom.xml` is the parent and lists each service as a module.

```
pom.xml               parent POM (modules below)
auth-service/         MySQL
order-service/        MySQL
inventory-service/    MySQL
audit-service/        MongoDB
analytics-service/    MongoDB
docker-compose.yml    MySQL + MongoDB for local dev
docker/mysql/init/    creates auth_db, order_db, inventory_db on first start
.env.example          environment variables to copy into .env (never commit .env)
```

Every service has the same shared classes in `config/` (`SecurityConfig`, `JwtProperties`, `WebSecurityProperties`, `ServiceTokenProvider`, `AppConfig`) and `exception/` (`ApiException`, `GlobalExceptionHandler`, …). They are copied rather than shared through a library so services stay independent. **If you change one, change it in all five services.**

## Services and communication

| Service | Port | Database | Main endpoints |
|---|---|---|---|
| auth-service | 8081 | MySQL `auth_db` | `/api/v1/auth/register`, `/login`, `/refresh`, `/logout`; `/api/v1/users/me` |
| order-service | 8082 | MySQL `order_db` | `/api/v1/cart`, `/api/v1/cart/items`; `/api/v1/orders`, `/api/v1/orders/{id}/cancel` |
| inventory-service | 8083 | MySQL `inventory_db` | `/api/v1/products`, `/api/v1/categories`, `/api/v1/warehouses`, `/api/v1/stock` |
| audit-service | 8084 | MongoDB `audit_db` | `/api/v1/audit-events`, `/api/v1/security-events` |
| analytics-service | 8085 | MongoDB `analytics_db` | `/api/v1/analytics/sales/daily`, `/api/v1/analytics/products/top` |

**Authentication**
- auth-service issues a 15-minute JWT access token (HS256) plus a 7-day refresh token. Refresh tokens are stored only as SHA-256 hashes and are rotated on every refresh.
- All services validate JWTs with the same secret (`JWT_SECRET`, at least 32 characters). The token subject is the user id, and the `roles` claim becomes Spring authorities (`ROLE_CUSTOMER`, `ROLE_ADMIN`, `ROLE_SERVICE`).
- Login is locked for 15 minutes after 5 failed attempts (`login_attempts` table).
- New users get the `CUSTOMER` role. There is no endpoint to grant `ADMIN` yet; insert a row into `user_roles` manually.

**Service-to-service calls** (synchronous REST with Spring `RestClient`)
- A service calling another mints its own short-lived token with the `SERVICE` role (`ServiceTokenProvider`). Internal endpoints require `hasRole('SERVICE')`.
- order-service → inventory-service: reads products, reserves stock when an order is placed, and releases it on cancellation. A failed reservation (409) rolls back the whole order.
- auth-service and order-service → audit-service, and order-service → analytics-service: **best-effort** calls. Failures are logged and never fail the user's request.

**Known limitations** (deliberate for now)
- If order-service fails after inventory has reserved stock, the reservation is not undone automatically. A saga or outbox with a message broker is the next step.
- Sharing one HS256 secret means any service could mint user tokens. Move to RS256 (auth-service signs; others hold only the public key) before production.
- Payments, shipments, coupons, addresses, password reset, suppliers, purchase orders, product images and the remaining analytics collections exist in the schema but have no API yet.

## Data model

Proposed starting schema — update this section whenever a table or collection changes. Each service owns its own database; other services refer to its records **by ID only** (no cross-database joins or foreign keys).

### auth-service — MySQL (`auth_db`)

| Table | Key columns | Notes |
|---|---|---|
| `users` | `id` (PK), `email` (unique), `password_hash`, `full_name`, `status`, `created_at`, `updated_at` | `status`: ACTIVE, LOCKED, DISABLED. Never store plain passwords. |
| `roles` | `id` (PK), `name` (unique) | e.g. CUSTOMER, ADMIN |
| `user_roles` | `user_id` (FK → users), `role_id` (FK → roles) | Composite PK |
| `refresh_tokens` | `id` (PK), `user_id` (FK → users), `token_hash`, `expires_at`, `revoked` | |
| `user_addresses` | `id` (PK), `user_id` (FK → users), `type`, `line1`, `line2`, `city`, `state`, `postal_code`, `country`, `is_default` | `type`: SHIPPING, BILLING |
| `password_reset_tokens` | `id` (PK), `user_id` (FK → users), `token_hash`, `expires_at`, `used_at` | Single use |
| `login_attempts` | `id` (PK), `email`, `ip_address`, `success`, `attempted_at` | Used to lock accounts after repeated failures |

### order-service — MySQL (`order_db`)

| Table | Key columns | Notes |
|---|---|---|
| `orders` | `id` (PK), `user_id`, `status`, `total_amount`, `currency`, `shipping_address`, `created_at`, `updated_at` | `user_id` refers to auth-service. `status`: PENDING, CONFIRMED, SHIPPED, DELIVERED, CANCELLED |
| `order_items` | `id` (PK), `order_id` (FK → orders), `product_id`, `quantity`, `unit_price` | `product_id` refers to inventory-service. Price is copied at order time. |
| `order_status_history` | `id` (PK), `order_id` (FK → orders), `from_status`, `to_status`, `changed_by`, `changed_at` | One row per status change |
| `carts` | `id` (PK), `user_id` (unique), `created_at`, `updated_at` | One active cart per user |
| `cart_items` | `id` (PK), `cart_id` (FK → carts), `product_id`, `quantity`, `added_at` | Unique on `cart_id + product_id` |
| `payments` | `id` (PK), `order_id` (FK → orders), `amount`, `currency`, `method`, `status`, `provider_ref`, `created_at` | `status`: PENDING, SUCCEEDED, FAILED, REFUNDED. Never store card numbers. |
| `shipments` | `id` (PK), `order_id` (FK → orders), `carrier`, `tracking_number`, `status`, `shipped_at`, `delivered_at` | |
| `coupons` | `id` (PK), `code` (unique), `discount_type`, `discount_value`, `valid_from`, `valid_to`, `max_uses`, `times_used` | `discount_type`: PERCENT, FIXED |

### inventory-service — MySQL (`inventory_db`)

| Table | Key columns | Notes |
|---|---|---|
| `categories` | `id` (PK), `name`, `slug` (unique), `parent_id` (FK → categories, nullable) | Self-reference for sub-categories |
| `products` | `id` (PK), `sku` (unique), `category_id` (FK → categories), `name`, `description`, `price`, `currency`, `active`, `created_at`, `updated_at` | |
| `product_images` | `id` (PK), `product_id` (FK → products), `url`, `sort_order`, `is_primary` | |
| `suppliers` | `id` (PK), `name`, `contact_email`, `phone` | |
| `warehouses` | `id` (PK), `code` (unique), `name`, `city`, `country` | |
| `stock` | `product_id` (FK → products), `warehouse_id` (FK → warehouses), `quantity_available`, `quantity_reserved`, `reorder_level`, `version` | Composite PK `product_id + warehouse_id`. `version` for optimistic locking |
| `stock_movements` | `id` (PK), `product_id` (FK → products), `warehouse_id` (FK → warehouses), `change`, `reason`, `order_id`, `created_at` | `reason`: RESTOCK, RESERVE, RELEASE, SALE |
| `purchase_orders` | `id` (PK), `supplier_id` (FK → suppliers), `warehouse_id` (FK → warehouses), `status`, `ordered_at`, `received_at` | Restocking from suppliers |
| `purchase_order_items` | `id` (PK), `purchase_order_id` (FK → purchase_orders), `product_id` (FK → products), `quantity`, `unit_cost` | |

### audit-service — MongoDB (`audit_db`)

| Collection | Fields | Notes |
|---|---|---|
| `audit_events` | `_id`, `service`, `action`, `entityType`, `entityId`, `userId`, `timestamp`, `details` (object) | Append-only: never update or delete. Index on `entityType + entityId` and `timestamp`. |
| `security_events` | `_id`, `userId`, `eventType`, `ipAddress`, `userAgent`, `timestamp` | Logins, logouts, password changes, role changes. Append-only. |
| `data_change_log` | `_id`, `service`, `entityType`, `entityId`, `before` (object), `after` (object), `changedBy`, `timestamp` | Field-level history. Append-only. |

### analytics-service — MongoDB (`analytics_db`)

| Collection | Fields | Notes |
|---|---|---|
| `daily_sales` | `_id`, `date`, `totalOrders`, `totalRevenue`, `currency` | One document per day |
| `product_sales` | `_id`, `productId`, `date`, `quantitySold`, `revenue` | Index on `productId + date` |
| `user_activity` | `_id`, `userId`, `eventType`, `timestamp`, `metadata` (object) | |
| `category_sales` | `_id`, `categoryId`, `date`, `quantitySold`, `revenue` | Index on `categoryId + date` |
| `inventory_snapshots` | `_id`, `productId`, `warehouseId`, `date`, `quantityAvailable` | Daily stock level for trend reports |
| `cart_abandonment` | `_id`, `userId`, `cartValue`, `itemCount`, `abandonedAt` | Carts idle for 24 h without an order |
| `search_queries` | `_id`, `query`, `userId`, `resultsCount`, `timestamp` | |

Conventions:
- MySQL: snake_case table and column names, `BIGINT` auto-increment `id`, `DECIMAL(12,2)` for money, `created_at` / `updated_at` on every table.
- MongoDB: camelCase field names.
- Schema changes in MySQL go through migration scripts (e.g. Flyway in `src/main/resources/db/migration`) — never edit an applied migration.

## Commands

```bash
# Build all services (also downloads dependencies). Runs *IT tests, which need Docker running.
mvn clean install

# Build without the Docker-based integration tests
mvn clean install -DskipITs

# Run integration tests (*IT, Testcontainers - needs Docker)
mvn verify

# Start databases (MySQL + MongoDB)
docker compose up -d

# Run a service locally
mvn -pl auth-service spring-boot:run
mvn -pl order-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl audit-service spring-boot:run
mvn -pl analytics-service spring-boot:run

# Run all tests
mvn test

# Run tests for one service
mvn -pl order-service test
```

## Code style and conventions

Follow the existing style of the file you are editing. Where the code doesn't settle it, use these rules.

### Package structure

Base package: `com.ecommerce.<service>` (e.g. `com.ecommerce.order`). Organise each service by layer:

```
com.ecommerce.order
├── OrderServiceApplication.java
├── controller/     REST endpoints only — no business logic
├── service/        business logic and transactions
├── repository/     Spring Data JPA / MongoDB repositories
├── entity/         JPA entities (MySQL) or @Document classes (MongoDB)
├── dto/            request and response objects
├── mapper/         entity ↔ DTO conversion
├── client/         calls to other services
├── config/         @Configuration classes
└── exception/      custom exceptions and the global handler
```

### Naming

| Element | Convention | Example |
|---|---|---|
| Classes, records, enums | PascalCase | `OrderService`, `OrderStatus` |
| Methods, variables, fields | camelCase | `findByUserId`, `totalAmount` |
| Constants | UPPER_SNAKE_CASE | `MAX_CART_ITEMS` |
| Packages | lowercase, no underscores | `com.ecommerce.inventory` |
| REST paths | lowercase, plural nouns, kebab-case | `/api/v1/orders`, `/api/v1/purchase-orders` |
| JSON fields | camelCase | `"totalAmount"` |
| Class suffixes | by role | `OrderController`, `OrderService`, `OrderRepository`, `CreateOrderRequest`, `OrderResponse`, `OrderNotFoundException` |

### Layering rules

- Controller → Service → Repository. Controllers never call repositories directly.
- Never return entities from a controller; always map to a response DTO.
- Use Java `record`s for DTOs. Validate requests with Jakarta Bean Validation (`@Valid`, `@NotNull`, `@Positive`, …).
- Put `@Transactional` on service methods, not on controllers or repositories. Mark read-only methods `@Transactional(readOnly = true)`.
- Use constructor injection with `final` fields. Do not use `@Autowired` on fields.
- Inject configuration with `@ConfigurationProperties` classes, not scattered `@Value` strings.

### Java style

- Java 21 features are welcome: records, `switch` expressions, pattern matching, text blocks.
- Use `Optional` as a return type only, never for fields or parameters.
- Use `BigDecimal` for money (never `double` / `float`) and `Instant` for timestamps (stored in UTC).
- Keep methods small and focused; prefer clear names over comments. Comment *why*, not *what*.
- 4-space indentation, max line length 120, no wildcard imports.
- Logging: SLF4J (`private static final Logger log = LoggerFactory.getLogger(...)`). Use placeholders (`log.info("Order {} created", id)`), never log passwords, tokens or payment details.

### REST API and errors

- Version every endpoint under `/api/v1/...`.
- Status codes: `200` read/update, `201` create (with `Location` header), `204` delete, `400` validation, `401`/`403` auth, `404` not found, `409` conflict (e.g. insufficient stock).
- Each service has one `@RestControllerAdvice` that returns errors as RFC 9457 `ProblemDetail`. Don't catch exceptions in controllers just to build error responses.
- Paginated list endpoints accept `page`, `size`, `sort` and return Spring's `Page` metadata.

### Testing

- JUnit 5 + Mockito + AssertJ.
- Unit tests for services (mock repositories and clients). Name test classes `<ClassName>Test`.
- Controller tests with `@WebMvcTest`; repository tests with `@DataJpaTest` / `@DataMongoTest`.
- Integration tests with Testcontainers (real MySQL / MongoDB), named `<ClassName>IT`.
- Test method names describe behaviour: `shouldRejectOrderWhenStockIsInsufficient()`.
- Add or update tests alongside any behaviour change.

## Workflow

### Branches

- `main` is always releasable. Never commit or push directly to `main`.
- Create a short-lived branch from `main` for every change, named `<type>/<service>-<short-description>`:

| Type | Use for | Example |
|---|---|---|
| `feature/` | new functionality | `feature/order-coupon-support` |
| `fix/` | bug fixes | `fix/inventory-negative-stock` |
| `refactor/` | code changes with no behaviour change | `refactor/auth-token-service` |
| `docs/` | documentation only | `docs/claude-md-workflow` |
| `chore/` | build, dependencies, config | `chore/upgrade-spring-boot` |

- Use `common` instead of a service name when a change spans several services (e.g. `chore/common-docker-compose`).

### Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/) with the service as the scope:

```
<type>(<scope>): <short summary in imperative mood>

<optional body: what changed and why>
```

- Types: `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `perf`.
- Scope: the service name (`auth`, `order`, `inventory`, `audit`, `analytics`) or `common`.
- Summary: under 72 characters, no trailing full stop.
- Examples:
  - `feat(order): add coupon discount to checkout`
  - `fix(inventory): prevent stock going below zero on concurrent reservations`
  - `test(auth): cover account lock after failed logins`
- One logical change per commit. Don't mix refactoring with behaviour changes.

### Before committing

1. `mvn -pl <service> test` passes for every service you changed (or `mvn test` for changes in `common` or the parent POM).
2. New or changed behaviour has tests.
3. Any MySQL schema change has a new Flyway migration, and the **Data model** section above is updated.
4. No secrets, `.env` files, or local config are staged.

### Pull requests

- Open a PR into `main`; keep it focused on one feature or fix.
- Title follows the commit format (e.g. `feat(order): add coupon discount to checkout`).
- Description covers: what changed, why, how it was tested, and any API, schema, or config changes.
- At least one approving review and a green build are required before merging.
- Squash-merge, then delete the branch.

### API and schema changes

- Breaking REST API changes need a new version path (`/api/v2/...`); keep `/api/v1` working until all callers have moved.
- Database changes must be backward compatible with the currently deployed code (add columns first, remove them in a later release).

### Working with Claude

- Claude may create branches and commits locally, but must ask before pushing, opening a PR, or merging.
- Claude must not use `--no-verify`, force-push, or rewrite shared history.

## Do not

- Commit secrets, `.env` files, or credentials.
- Edit generated files or vendored dependencies directly.
- TODO: add project-specific rules.

## Notes for Claude

- Ask before making large refactors or adding new dependencies.
- When unsure about a convention, check existing code first, then ask.
