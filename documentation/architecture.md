# Architecture — WacDO

Supporting document for the jury. It explains how the application is built, why each
dependency was chosen, and how it is meant to be deployed.

- Functional scope and acceptance criteria: `documentation/reference/backlog.html`
- Data model: `documentation/reference/wacdo.puml`
- UI mockup: `documentation/reference/wacdo_interface_example.html`
- Story-by-story implementation status: `documentation/backlog-trace.md`

---

## 1. Target and constraints

| Constraint | Consequence |
|---|---|
| Educational project, defended before a jury | Every choice must be explainable; nothing exotic |
| Must be fast to use | Small pages, minimal data exchanged, pagination everywhere |
| MVC with Thymeleaf | Server-rendered HTML, no SPA, no REST layer |
| H2 in development, PostgreSQL in stage/production | Two profiles, one schema definition |
| French interface | Every label and message in French |
| English source code | Identifiers, comments and commit messages in English |

---

## 2. Layers

```
net.exitvert.wacdo
├── WacdoApplication          entry point, @SpringBootApplication
├── models                    JPA entities (mirror of wacdo.puml)
├── repositories              Spring Data repositories + Specifications
├── services                  @Service classes: the business logic
├── controllers               @Controller classes, one per screen
└── views                     helpers building the view URLs (FilterPanel, NavBar)
```

The application is split into three layers, and the dependency between them only ever goes one
way:

```
controllers (Controller)  →  services (@Service)  →  repositories (Spring Data)  →  database
```

`models` and `views` are helper packages rather than layers: `models` holds the data the three
layers manipulate, `views` holds the helpers a controller uses to fill its view. Every leaf
package is plural — `models`, `repositories`, `services`, `controllers`, `views` — the root
`net.exitvert.wacdo` being the only exception, since it holds sub-packages.

| Package | Annotation | Responsibility |
|---|---|---|
| `net.exitvert.wacdo.models` | `@Entity` | The data model, mirroring `wacdo.puml`, plus the derived accessors that restate its state (`stateOn(date)`, `isDeleted()`) |
| `net.exitvert.wacdo.repositories` | Spring Data interfaces | Talk to the database |
| `net.exitvert.wacdo.services` | `@Service` | **The business logic** |
| `net.exitvert.wacdo.controllers` | `@Controller` | HTTP: read the request, call the service, choose the view |
| `net.exitvert.wacdo.views` | — | Build the view URLs (filter panel, main menu) |

**The business rules live in the service layer, and nowhere else.** A controller never queries
a repository, and a repository never decides what is visible. Concretely:

- A controller reads the request parameters, calls one method of the service, puts the result
  in the model and returns the name of the view. It contains no rule.
- A service decides *what* the rules are: which rows are visible, how the criteria combine,
  how the results are paginated, and what a deletion is allowed to do. It is annotated
  `@Transactional` and orchestrates the repositories.
- A repository only executes the query and maps the rows.

This is what makes the rules testable without HTTP and reusable across screens. The rules the
backlog describes — a restaurant with an active assignment cannot be deleted, an assignment that
has not ended yet is still running, only the active restaurants are listed — belong in
`services/`.

The service returns **read models** (`RestaurantSummary`, `RestaurantDetail`, `EmployeeSummary`,
`EmployeeDetail`, `JobPositionSummary`, `AssignmentSummary`, `CollaboratorAssignmentSummary`,
`EditableAssignment`) rather than JPA entities, so the templates never depend on the persistence
model and only the data actually displayed is loaded. A screen has its own read model when it
displays something the other screens do not: the listing of the restaurants carries
`RestaurantSummary`, and its detail carries `RestaurantDetail`, which adds the technical
timestamps.

### The write flows

The screens that create or edit a row follow the same three steps, and each of them stays in
its layer:

| Step | Layer | What it does |
|---|---|---|
| The form | `controllers` | `JobPositionForm`, `RestaurantForm`, `EmployeeForm`, `AssignmentForm`, `EmployeeAssignmentForm` and `AssignmentEditForm` hold the fields the browser sends, with the validation annotations and their French messages |
| The rule | `services` | The service decides whether the operation is allowed, and raises a domain exception when it is not |
| The outcome | `controllers` | The controller catches the exception, puts the reason on the field and displays the form again |

A business failure is a **domain exception** (`DuplicateJobPositionTitleException`,
`DuplicateRestaurantNameException`, `DuplicateEmployeeEmailException`,
`MissingAdminPasswordException`, `JobPositionNotFoundException`, `RestaurantNotFoundException`,
`EmployeeNotFoundException`, `MissingStartDateException`, `StartDateBeforeHireDateException`,
`EndDateBeforeStartDateException`, `DuplicateAssignmentException`, `AssignmentNotFoundException`,
`ClosedAssignmentException`, `HireDateAfterFirstAssignmentException`),
not an HTTP status: the service raises it, and the controller decides what the client receives —
a field error, or a `404` page.

A form that serves the creation and the edition reads the `editing` attribute of the model to
write its title and its help text, and posts to the `action` attribute:
`POST /employees` creates a collaborator and `POST /employees/{id}` edits it. The *Annuler*
button takes its URL from the `cancel` attribute, because the creation goes back to the listing
and the edition to the sheet of the collaborator.

---

## 3. Dependency choices and their rationale

This is the "pourquoi ces dépendances" part of the soutenance.

### `spring-boot-starter-webmvc`
The application is a server-rendered MVC application. Spring MVC gives the dispatcher, the
`@Controller`/`@Model`/`@View` cycle, and Thymeleaf integration.

> In Spring Boot 4 the starter was renamed: `spring-boot-starter-webmvc`, not
> `spring-boot-starter-web`. The old name still resolves but the new one is the intended one.

### `spring-boot-starter-thymeleaf`
Thymeleaf is chosen over JSP because:

- it is the supported option in Spring Boot (JSP support is deprecated and absent in Boot 4);
- templates are HTML files that stay valid and readable outside the framework;
- it is a first-class citizen, with layout fragments that avoid duplicating the page shell.

> A dependency that was missing at the start of the project: without it, no template can be
> resolved at all.

### `spring-boot-starter-data-jpa`
Hibernate 7 under the JPA specification, with Spring Data repositories generating the CRUD
queries. The backlog needs filtering and pagination on four lists; writing that by hand in JPQL
would be far more code for the same result.

### `spring-boot-starter-validation`
Bean Validation (Jakarta Validation). The backlog demands that a form cannot be submitted
without its mandatory fields (`@NotBlank`, `@NotNull`, `@Email`), with the messages displayed in
French.

### `spring-boot-starter-flyway`
The schema is versioned in SQL files that Flyway applies at startup. Two reasons:

1. **The same schema in both environments.** The `V1__baseline.sql` migration applies unchanged
   to H2 in development and to PostgreSQL in production.
2. **The database is never mutated by the application.** Hibernate runs with
   `spring.jpa.hibernate.ddl-auto=validate`, so an entity that drifts from the migrations fails
   the boot with an explicit message instead of silently altering the production schema.

> Added as part of the initial setup, replacing the original `ddl-auto=update`. With `update`,
> Hibernate creates the tables and no SQL migration ever existed — the schema only lived in
> Java annotations, and a PostgreSQL production database would have been built by the ORM.

### `org.flywaydb:flyway-database-postgresql`
Since Flyway 10, each supported database lives in its own module. `flyway-core` covers H2 and a
few others; PostgreSQL needs this extra artifact. Without it, Flyway starts and then fails with
`No Flyway database plugin found for PostgreSQL`.

### `spring-boot-starter-security`
The security of the application: the filter chain, the form login, the CSRF protection and the
password encoding. It replaces `spring-security-crypto`, which it pulls in transitively.

> Boot 4 starter name: `spring-boot-starter-security`, not `spring-security-boot-starter`.

Three classes carry the whole configuration, in `net.exitvert.wacdo.configurations`:

| Class | Role |
|---|---|
| `SecurityConfiguration` | the `PasswordEncoder` bean and the `SecurityFilterChain` |
| `RoleBasedAuthenticationSuccessHandler` | the landing page of each role after a login |
| `DevH2ConsoleSecurityConfiguration` | the H2 console, in the `dev` profile only |

### `spring-security-crypto`
Pulled in transitively by the starter. It provides the `BCryptPasswordEncoder`, which hashes the
collaborator passwords and compares them with the hash stored in `employee.password`.

> The encoder bean is a plain `BCryptPasswordEncoder`, **not** the delegating one of Spring
> Security. The delegating encoder expects a `{bcrypt}` prefix before the hash, and the column
> stores bare BCrypt hashes: without this bean, every login would fail with
> `There is no PasswordEncoder mapped for the id "null"`.

### `spring-boot-h2console`
The H2 web console, to inspect the development database from the browser. It is enabled in the
`dev` profile only, and explicitly disabled in `prod`.

> Renamed in Spring Boot 4: `spring-boot-h2console`, not `spring-boot-h2-console`.

> Spring Security blocks the console by default: it renders in an iframe, which
> `X-Frame-Options: DENY` forbids, and it posts forms, which the CSRF protection rejects.
> `DevH2ConsoleSecurityConfiguration` opens it in the `dev` profile only.

### `spring-boot-starter-actuator`
Exposes the endpoints of the application under `/actuator`. Four of them are published over
HTTP, and the security rules decide who reaches them:

| Endpoint | Who reaches it | What it answers |
|---|---|---|
| `/actuator/health` | everybody, without any credential | the state of the application: `200` when it is up, `503` when it is down |
| `/actuator/info` | the administrators | the version and the build date of the application |
| `/actuator/loggers` | the administrators | the level of the loggers, and the change of that level at runtime |
| `/actuator/caches` | the administrators | the names of the caches and their entries |

The health check is the probe of the container and of any load balancer or reverse proxy: it
has to answer **without a credential**, otherwise the probe would follow the redirection to the
login page and would declare a broken application healthy. The details of the checks stay
hidden (`management.endpoint.health.show-details=never`), and the information endpoint never
shows the environment (`management.info.env.enabled` is false by default), so neither of them
leaks anything about the host.

The Actuator listens on the port of the application: the reverse proxy has nothing particular
to route, and the `HEALTHCHECK` of the container keeps its target.

The build information comes from the `bootBuildInfo` task of the Spring Boot Gradle plugin,
enabled by `springBoot { buildInfo() }` in `build.gradle`: it writes
`META-INF/build-info.properties` into the jar, and the endpoint answers the artifact, the
group, the version and the build date of the running application.

### `spring-boot-starter-cache`
The cache of the application. It brings `spring-context-support`, which holds the
`ConcurrentMapCacheManager` — the provider Spring Boot picks when no other cache library is on the
classpath — and `spring-boot-cache`, which holds the auto-configuration of the cache.

The caching itself is enabled by `configurations/CacheConfiguration.java`, and not by the
application class: the slices of the tests (`@WebMvcTest`) do not load that class, and they have
no reason to hold a cache.

> In Spring Boot 4 the auto-configuration moved: the package is
> `org.springframework.boot.cache.autoconfigure`, and the starter is
> `spring-boot-starter-cache`.

### `org.postgresql:postgresql` (runtimeOnly)
The PostgreSQL JDBC driver, needed in stage and production only.

### `com.h2database:h2` (runtimeOnly)
The H2 embedded database, used in development and in the tests. Nothing is installed on the
machine: the database lives in memory.

### `org.projectlombok:lombok` (compileOnly)
Removes the boilerplate of getters and setters on the entities. Kept at `compileOnly` so it never
ships in the jar.

### `checkstyle` (Gradle plugin)
Checks the shape of the Java sources, so that a convention is a guarantee and not a habit. The
checks live in `config/checkstyle/checkstyle.xml`; the `checkstyle` plugin wires `checkstyleMain`
and `checkstyleTest` into `check`, so `./gradlew build` fails on a violation.

| Check | What it forbids |
|---|---|
| `FileTabCharacter` | A tab in a Java source, so the indentation is four spaces everywhere |
| `JavadocMethod` | A Javadoc that leaves out a `@param` or a `@return` it can carry |
| `MissingJavadocMethod` | A public member — a method, a constructor — with no Javadoc at all |

The rules are enforced by the build rather than by the editor on purpose: an editor setting is
per-machine and silently lost, while a failed build stops the commit. `.editorconfig` states the
indentation rule to the editors that read it, but it is a convenience, not the guarantee.

The Javadoc checks describe what the code does for the reader of the repository: a method that
takes parameters says what each one is for, and a method that gives something back says what. A
private method may stay undocumented when its name says everything; a public one is part of the
contract of its class, so it is documented.

Checkstyle has no rule for the explicit access modifiers, so that one is held by the review: every
member of the production code carries `public`, `protected` or `private`. The `@Bean` methods of
the security configuration are `public`, because Spring requires them to be overridable, and the
members that belong to a class alone are `private`.

### `spring-boot-devtools` (developmentOnly)
Automatic restart on classpath changes while developing. It is excluded from the production
image.

### Test dependencies
`spring-boot-starter-data-jpa-test` and `spring-boot-starter-webmvc-test` are used instead of
the umbrella `spring-boot-starter-test`, following the Spring Boot 4 modularisation. They provide
`@DataJpaTest`, `@WebMvcTest` and the AssertJ/Mockito libraries.

`spring-boot-starter-security-test` adds the test support of Spring Security: `@WithMockUser`
for the `@WebMvcTest` slices, and `csrf()` for the requests that write.

---

## 4. Persistence

### The model
`documentation/reference/wacdo.puml` is the source of truth. The JPA classes mirror it exactly:

| UML | Java | Table |
|---|---|---|
| `BaseEntity` (`@MappedSuperclass`) | `BaseEntity` | — |
| `SoftDeletableEntity` | `SoftDeletableEntity` | — |
| `Employee` | `Employee` | `employee` |
| `Restaurant` | `Restaurant` | `restaurant` |
| `JobPosition` | `JobPosition` | `job_position` |
| `Assignment` | `Assignment` | `assignment` |

`BaseEntity` carries `id`, `created_at` and `updated_at`. The timestamps are filled by Hibernate
(`@CreationTimestamp`, `@UpdateTimestamp`), so no code has to remember to set them.

`SoftDeletableEntity` adds `deleted_at`. **Nothing is ever physically deleted**: a row stays in
the database, which is what makes the assignment history possible. A row is *active* while
`deleted_at IS NULL` — the exact wording of the backlog's acceptance criteria.

The diagram declares the relation between a collaborator and his assignments in **both
directions** (`Employee "1" <--> "0..*" Assignment`), and the JPA classes mirror it: the
`Assignment` holds the foreign key (`@ManyToOne Employee`), and the `Employee` carries the
inverse side (`@OneToMany(mappedBy = "employee")`, lazy). The inverse side adds **no column** —
`assignment.employee_id` already exists — so there is no migration to write, and
`ddl-auto=validate` still passes.

> The collection stays lazy, and **no screen walks it**: every screen reads its own read model,
> so the application never runs a query per collaborator. It is there for the queries that join
> it, not for the templates that display it.

### Column naming
The entities carry an **explicit `@Column(name = …)` mapping**, one annotation per field. It is
deliberate: the column a field maps to is written next to the field, so a reader of the class
sees it without having to know the naming strategy, and the entity and the Flyway migration can
be compared line by line.

For the record, Boot 4.1.2's default physical naming strategy is Hibernate's
`PhysicalNamingStrategySnakeCaseImpl`, which turns `lastName` into `last_name`, `isAdmin` into
`is_admin`, `deletedAt` into `deleted_at` and `endDate` into `end_date` — precisely the column
names the backlog writes in its SQL snippets (`deleted_at IS NULL`, `is_admin = true`). The
annotations are therefore not load-bearing, but they are the project's convention.

The rule that goes with it: **the annotation and the migration must always agree.** When a field
is added, renamed or removed, the `@Column` and a new Flyway migration change together. Hibernate
runs with `ddl-auto=validate`, so a drift between the two fails the boot instead of reaching the
production database. The same applies to `unique = true`: it mirrors the `uk_…` constraint of the
migration, it does not create it.

### Soft delete
The rules from the backlog:

- a restaurant with at least one active assignment (`end_date IS NULL`) **cannot** be deleted;
- the same applies to a collaborator;
- otherwise `deleted_at` is set, and the row disappears from the active lists while remaining
  visible in the assignment history.

These rules are enforced in the service layer, not in the database, so that the refusal can
carry an explicit French error message.

### The uniqueness rules
Two keys are unique, and both rules are **applied by the application**, not by the database:

- the **name of a restaurant** (`hasFoldedName`);
- the **email of a collaborator** (`hasFoldedEmail`).

The comparison ignores the case and the accents, exactly like the filters: "wacdo lille -
vieux-lille" is refused when "WacDO Lille - Vieux-Lille" exists. The specifications compare
the folded value, so the check behaves the same on H2 and on PostgreSQL.

The rules only apply to the rows that are **not soft deleted**: a closed restaurant and a
collaborator who left the company release their name and their email. This is why the
`uk_employee_email` constraint has been dropped by the migration
`V2__drop_employee_email_constraint.sql` — a database constraint would refuse the duplicate
rows the application already refuses with a readable message under the field, and it would
hold the email of a deleted collaborator forever. The `unique = true` of the entity went with
it, because it only mirrors the constraint of the migration.

The `uk_job_position_title` constraint remains: a job position is never soft deleted, so the
rule and the constraint agree.

### Assignments
An `Assignment` links a collaborator, a restaurant and a job position, from `start_date` to
`end_date`. The end date is the **last day the collaborator works**: a rotation ends the day
before the assignment that replaces it.

#### The three states of an assignment
The state of an assignment is **never stored**: it is derived from its two dates and from the day
it is read on. `Assignment.stateOn(LocalDate)` holds the rule, and the specifications
`onGoing(date)`, `notEnded(date)`, `ended(date)` and `planned(date)` mirror it in SQL.

| State | Condition | Reading |
|---|---|---|
| `PLANNED` | `start_date > D` | the assignment has not started yet |
| `ONGOING` | `start_date <= D AND (end_date IS NULL OR end_date >= D)` | the collaborator works on that day |
| `ENDED` | `end_date IS NOT NULL AND end_date < D` | the period is over |

The three states share the whole space, as long as **`end_date >= start_date`**: the rule is
applied by the service when an assignment is closed. The current day comes from the **clock of
the application** — the `Clock` bean of `configurations/TimeConfiguration.java` — and never from
a direct call to the system clock: every screen and every rule reads the same day, and the
tests pin it.

> The backlog writes `end_date IS NULL` in the criteria of the stories 5, 11, 18 and 19. That
> formula reads "the assignment has not ended yet", which is the same thing as long as no
> assignment starts in the future. The application allows it — the administrator prepares a
> rotation in advance — and the distinction is then necessary: an assignment that ends on the
> 28th of February still holds its collaborator until that day, and an assignment that starts on
> the 1st of March holds nobody yet.
>
> The two predicates are named after what they answer: `notEnded(date)` for the assignments that
> still have a future, and `onGoing(date)` for the ones that are running on that day.

#### The rules
The rules of the creation live in `AssignmentService.create`, and the service checks the three
rows the assignment points at before it writes anything:

- the **restaurant** must exist and must not be soft deleted;
- the **collaborator** must exist and must not be soft deleted;
- the **job position** must exist;
- the **start date** is required, and it cannot precede the day the collaborator was hired.

A collaborator **cannot be twice in the same team on the same day**: a second assignment in the
same restaurant whose period overlaps the first one is refused, with the
`DuplicateAssignmentException`. The rule is the **overlap of the periods** and not the presence
of an open assignment: two assignments whose periods do not overlap are a rotation, and a
rotation stays valid. The story 15 closes an assignment with an end date in the future, and the
collaborator may be posted again the day after.

A collaborator may hold **several assignments at the same time**, in different restaurants: the
application does not refuse a second one, and the administrator organises the team the way he
wants. The rule that a collaborator is **available** when no assignment of his is running on the
current day is the story 11, and it is the same rule written for another question.

The list of the collaborators of the assignment screen carries the same rule: the collaborators
who hold the restaurant are **not proposed**. The query is an **anti-join**, and the conditions
sit in the `ON` clause of the join, and not in the `WHERE` clause:

```sql
FROM employee e
LEFT JOIN assignment a ON a.employee_id = e.id AND a.restaurant_id = ?
                      AND (a.end_date IS NULL OR a.end_date >= ?)
WHERE a.id IS NULL
```

> The `WHERE` clause would be a bug: a collaborator who is in post in *another* restaurant is not
> in post in this one, and the `WHERE` version would drop him from the listing. The
> `Join.on(…)` of Jakarta Persistence 3.2 is what puts the conditions in the right place.

The assignment is created from the restaurant whose team is being completed:
`/restaurants/{id}/assignments/new` opens the form, and `/restaurants/{id}/assignments` creates
the row. The restaurant comes from the path and is displayed on the form: it is the restaurant
that is pre-selected, and it cannot be changed by the request. The creation ends with the
*Post/Redirect/Get* pattern, and the browser is sent back to the restaurant, whose *Équipe en
poste* holds the new assignment.

> The paths are in English and the interface is in French: the screen is
> `/restaurants/{id}/assignments/new`, and it displays *Collaborateur*, *Fonction* and *Date de
> début*.

An assignment is edited from the sheet of its collaborator:
`/employees/{id}/assignments/{assignmentId}/edit` opens the form, and
`/employees/{id}/assignments/{assignmentId}` saves it. Only the assignments that are not over
are editable: an assignment that ended is the history of the collaborator, and the history is
read-only. The form edits the job position, the start date and the end date; the collaborator
and the restaurant belong to the assignment and cannot be changed by the request. The sheet of
the collaborator carries the **Modifier** button on the assignments that are not over, and the
browser comes back there after the edition.

#### The availability
A collaborator is **available** when no assignment of his is **running** on the current day. The
three cases of the rule are covered: a collaborator who has no assignment at all is available, a
collaborator whose assignments have not started yet is available, and a collaborator whose
assignments are all over is available.

The query is an anti-join, and its conditions sit in the `ON` clause:

```sql
FROM employee e
LEFT JOIN assignment a ON a.employee_id = e.id
                      AND a.start_date <= ?
                      AND (a.end_date IS NULL OR a.end_date >= ?)
WHERE a.id IS NULL
```

> The availability is the mirror of the rule of the assignment form: the collaborator who holds
> no running assignment may be posted, and the collaborator who runs somewhere may not be posted
> twice on the same day.

### Portable filters
Filters are built with **Specifications** (`RestaurantSpecifications`, `EmployeeSpecifications`,
`JobPositionSpecifications`), not with JPQL containing nullable parameters.

> A `(:name is null or r.name like :name)` query works on H2 but **fails on PostgreSQL** with
> `function lower(bytea) does not exist`: Hibernate binds the untyped null as `bytea`. A
> Specification skips the empty filters in Java, so the generated SQL always has the right types.

A Specification describes *how* to build a predicate — that is a persistence concern, so it
lives in the `repositories` package. The *decision* to apply it, and which criteria to combine,
is a business rule: it lives in the service, which composes the specifications. For example
`RestaurantService.search` always adds `notDeleted()` and ignores the criteria that are blank.

A searched value is **data, not a pattern**. `LikePattern` escapes the `%` and the `_` a user
may type, and declares the escape character in the generated `LIKE`. Without it, a "%" typed in
a filter would match every row of the table.

### Case and accent insensitive comparisons

A French user types "equipier" and expects to find "Équipier polyvalent"; a list sorted
alphabetically has to place "Équipier" before "Manager", although the accented characters are
compared after the others by default.

Both are handled by **folding** the text before comparing it: the accented characters are
replaced by their unaccented counterpart, and the comparison is made in lower case.

The **typographic apostrophe** is folded as well, and becomes the ASCII one. The interface
writes `’` (U+2019) — "C’est tout ce que j’affecte" — and a user types either: "Presqu'Île"
and "Presqu’Île" have to be the same name for the uniqueness rule of the restaurants, and the
same search for the filters.

- In the database, the folding is done by the `translate(string, string, string)` function, which
  **H2 and PostgreSQL both implement**, so the sort and the filter stay in the database and the
  same SQL runs in the two environments.
- In Java, the searched value is folded by `FrenchText.fold`, because it is bound as a parameter.

The two sides have to be folded the same way, so `FrenchText` holds the list of the accented
characters and computes their unaccented counterpart once and for all: the `translate` function
pairs the two lists by their position, and they must never drift apart.

**Every text comparison of the application goes through that folding**: the filters and the
sorts of the restaurants (name, postal code, city), of the collaborators (last name, first
name, email) and of the job positions (title). `FrenchText.contains` builds the predicate and
`FrenchText.folded` the expression, so a new filter has nothing to reinvent.

The **uniqueness of a job position title** goes through it as well
(`JobPositionSpecifications.hasFoldedTitle`): "equipier polyvalent" is the same title as
"Équipier polyvalent", for the user as well as for the database.

> The sort is carried by the specification (`SortSpecification`, used by
> `RestaurantSpecifications.sortByName`, `EmployeeSpecifications.sortByLastName` and
> `JobPositionSpecifications.sortByTitle`) rather than by the page request, because a page
> request can only sort on a column. The specification leaves the count query alone: an
> `ORDER BY` on an aggregate is rejected by PostgreSQL.

### The last name in upper case

The **last name of a collaborator is stored in upper case**: "Durand" is stored as "DURAND", so
that the last name is told apart from the first name at a glance, on the listing as well as on
the team of a restaurant.

It is a **domain rule**, not a display detail: it lives in `EmployeeService.create`, next to
the other rules of the collaborators (the trimming of the fields, the uniqueness of the email,
the password of an administrator). The controller passes the name the user typed, and the
service is the one that decides how it is stored.

The upper case is the French one and **the accents are kept**: "Éloïse" is stored as "ÉLOÏSE".
The `Locale.ROOT` locale is used on purpose, because the Turkish one would turn the dotless i
into another letter.

Nothing else is affected: the filters and the sorts ignore the case, so searching "durand"
still finds "DURAND", and the alphabetical order of the listing is unchanged.

### Lazy loading
`spring.jpa.open-in-view=false` is set in both profiles. This is deliberate: the interceptor
that keeps a session open during rendering hides N+1 query problems until they reach production.
Templates must receive data that is already fetched (join fetch, or a projection).

### The cache of the job positions
The **titles of the job positions** are cached. Three screens filter on a function — the listing
of the restaurants, the sheet of a collaborator and the transversal view of the assignments — and
they all read the same short list of titles. That list only changes when a job position is
created or renamed.

| | |
|---|---|
| Cache | `jobPositionTitles` |
| Filled by | `JobPositionService.findAllTitles()` — `@Cacheable` |
| Emptied by | `JobPositionService.create()` and `JobPositionService.update()` — `@CacheEvict` |

Two details are worth remembering.

**The whole cache is emptied, not a single entry.** `@CacheEvict` takes `allEntries = true`: the
default of Spring Framework 7 is `false`, and it would evict the entry whose key is built from the
arguments of the write — a key the cache never holds, since the cache holds a single entry, under
the empty key.

**The cache is filled and emptied after the commit.** `CacheConfiguration` gives the advice of the
cache the order `0`, so that it wraps the advice of the transaction: a read happening between the
eviction and the commit would fill the cache with a state the database does not hold yet, and that
stale value would stay there.

The provider is the **simple** one, a `ConcurrentMapCacheManager` holding the entries in memory:
the cache belongs to the instance of the application, and it dies with it. The `/actuator/caches`
endpoint shows its content, and it is reserved to the administrators.

---

## 5. Configuration profiles

| | `dev` (default) | `prod` |
|---|---|---|
| Database | H2 in memory | PostgreSQL |
| Connection | `jdbc:h2:mem:testdb` | `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` |
| Schema | Flyway | Flyway |
| `ddl-auto` | `validate` | `validate` |
| Demo data | loaded (`data-dev.sql`) | never (`spring.sql.init.mode=never`) |
| H2 console | enabled | disabled |
| Port | 8081 | 8080 |

`application.properties` sets `spring.profiles.active=dev`, overridden by `SPRING_PROFILES_ACTIVE`
in stage and production. **Credentials are read from the environment and are never committed.**

Because the development database is in memory, the data is lost on every restart. That is what
makes the demo dataset reappear automatically.

The demo data lives in `data-dev.sql` and is referenced **only** by `application-dev.properties`.
The production profile additionally sets `spring.sql.init.mode=never`. Two independent
safeguards: the file is not on the production classpath path, and the initialisation is
disabled.

---

## 6. Interface

The mockup `documentation/reference/wacdo_interface_example.html` is the visual reference:
a "cartoon" style with a red banner, yellow accents, rounded cards with a hard 3px border and a
4px offset shadow, and the Fredoka / Plus Jakarta Sans font pair.

The palette is defined once in `templates/fragments/layout.html` as a Tailwind configuration
(`wacdo.red`, `wacdo.yellow`, `wacdo.dark`, …), and every page reuses that fragment for the
banner and the footer. Adding a page means reusing the fragment, not copying the CSS.

**All interface text is French**, reusing the wording of the mockup and the backlog.

The **apostrophe is the typographic one**, `’` (U+2019) — "C’est tout ce que j’affecte",
"L’adresse du restaurant est obligatoire" — and not the ASCII `'`. Two reasons: it is the one
French typography uses, and it is the only one that survives a fragment call. The parameters of
a fragment are tokenized by AttoParser, which accepts literals between single quotes only: an
ASCII apostrophe closes the literal and breaks the whole page. The rule holds for the templates
and for the messages the screens display — the validation messages of the forms and the
exceptions of the services.

> The mockup is a frozen reference: it keeps its ASCII apostrophes, and the application differs
> from it on that single character. The divergence is deliberate, and it is the only one.

#### The icon and the logo

`static/favicon.svg` is the badge of the application in the tab of the browser: the red of the
palette, the dark outline, and the box of fries that titles the restaurants.
`static/favicon.ico` holds the same drawing in 48, 32 and 16 pixels, for the browsers that do not
read an SVG icon. `fragments/layout.html` declares both, and the security chain serves them to the
anonymous visitors: the browser asks for the icon on the login screen too, and without the rule it
would be answered with a redirection instead of the image.

`static/logo.svg` is the same drawing on a light tile, so that its dark outline stays legible on
the red banner **and** on the dark footer. The banner displays it at 56 px next to the wordmark,
and the footer at 40 px next to « WacDO parodique SA ». It is declared once, in the layout
fragment, and it is asked for on the login screen as well, hence its rule in the security chain.

> The three files share one drawing on purpose: the tab, the banner and the footer of the
> application must never show two different marks.

#### The main menu

The banner offers the four sections of the mockup, and **highlights the section of the page
being displayed**. The sections are described once, in the `NavBar` view helper, and the
`NavigationAdvice` controller advice builds that helper for every page from the path of the
current request.

> The template cannot read the request on its own: Thymeleaf 3.1 removed the `#request`
> expression object, which is why the active section is computed in Java.

A section stays active on its own sub-pages, so `/restaurants/12` still highlights
"Restaurants". The home page belongs to no section, and the menu highlights nothing there.

#### The filter panels

The listing screens filter through a `FilterPanel`, built by the controller and rendered by the
`fragments/filter-field.html` fragment. Each criterion shows a `✕` that removes it while keeping
the others, and the panel offers a global "Réinitialiser".

These actions are **plain links**: the application contains no JavaScript. `FilterPanel` builds
the URLs because a template cannot express "every criterion except this one" as a query string.

A criterion that is a date uses the `fragments/filter-date-field.html` fragment, which is the
same field with a date input. It keeps the same structure — the label, the input and the reset
link are siblings — and the same accessibility rules.

A criterion that is a **choice among a list** uses the `fragments/filter-select-field.html`
fragment, which is the same field with a select. The **function** is one of them: the team of
the restaurant, the sheet of the collaborator and the search of the assignments offer the
functions in a list, and the criterion carries the title of the chosen one. A select carries no
`✕`: the native arrow of the browser takes the place the link would occupy on the right of the
field, and the first option of the list — *— Toutes les fonctions —* — drops the criterion.

A criterion that is a **switch** is not a field of the panel: the availability of the
collaborators is a group of two links — *Tous les collaborateurs* and *Collaborateurs
disponibles* — in the header of the listing. They are built by the `FilterPanel` as well, with
`urlWith(name, value)` and `urlWithout(name)`, so that they keep the other criteria of the
listing.

#### The cards of the listings

A row of a listing is a **card**. The card of a row that opens a detail screen **is** the link:
the whole card carries the `href`, it lights up on hover (`hover:bg-wacdo-yellowLight`) and lifts
slightly (`hover:-translate-y-0.5`), it shows a focus ring for the keyboard
(`focus-visible:ring-4 focus-visible:ring-wacdo-yellow`), and it ends with the **"Voir la fiche →"**
label.

The name of the row is plain text: a link inside a link is invalid. The listing of the
restaurants and the listing of the collaborators follow the convention, and the two controller
tests assert it on both sides — `RestaurantControllerTests` and `EmployeeControllerTests` — so
that the two listings cannot drift apart.

A card whose only action is an edition carries the **button** instead of the label: a job
position has no detail screen. It still lights up on hover, so that the three listings feel the
same.

> The mockup `documentation/reference/wacdo_interface_example.html` draws the card of a
> collaborator as an `<article>` with a `hover:scale-[1.01]` and a row of action buttons, and it
> knows neither the label nor the background of the hover. The card of the restaurant is the
> reference of the project, and this section is the reference for the next listings.

#### The detail screens

A detail screen shows a row and what it holds: the restaurant detail displays the coordinates of
the restaurant and **the team in post**, the collaborators whose assignment has not ended yet —
the ones that are running, and the ones that have not started yet. The team is filtered like any
other listing — by function, by collaborator name and by start date — and it is paginated. The
criterion of the function is a **choice among the functions**: the panel offers them in a list,
and the criterion carries the title of the chosen one.

The team comes from `AssignmentService`, which owns the rules of the assignments and returns a
flat read model, `AssignmentSummary`: the collaborator and the job position are fetched with the
assignment, so the page does not run a query per row. The read model also carries the **state** of
the assignment and its **period**, and the team tells the two apart: *depuis le 01/01/2024* for a
collaborator who works there, *à partir du 01/03/2027* for one who is coming, and *du
01/02/2025 au 27/01/2027* for one who leaves in the future — the rotation the administrator
prepared in advance.

The *Équipe en poste* card also carries the **« + Affecter un collaborateur »** button, which
opens the form of the assignment. The form is a screen of its own, served by
`AssignmentController`, and the creation ends with a redirect to the restaurant: the detail and
the form are two screens of the same flow, not one screen.

#### The sheet of the collaborator

The **sheet of a collaborator** (`/employees/{id}`) shows his identity — email, hire date, rights
and technical timestamps — and his assignments, in three sections: **Affectations à venir**,
**Affectations en cours** and **Historique**. The three sections are the three states of an
assignment, and the criterion of the panel — the function and the start date — filters them
all at once. The history is paginated, the two others are not.

The collaborator comes from the **path of the screen**, and nothing in the request can ask for
the sheet of somebody else. A collaborator who has left the company has no sheet: the service
raises `EmployeeNotFoundException`, and the controller answers `404`, exactly like the
restaurants do.

The sheet is the **entry point of the edition of an assignment**: the *Modifier* button is
offered on the assignments that are not over, and never on the history.

It is also the entry point of the **edition of the collaborator** and of his **new assignment**:
the *Modifier* button of the header opens `GET /employees/{id}/edit`, and the *+ Affecter un
collaborateur* button opens `GET /employees/{id}/assignments/new`. The two are **two screens and two
writes**: the profile of a collaborator and his new assignment are never saved by the same
request, so a failure never leaves one of them half-done.

> The session does not follow the edition: the principal of the connected collaborator holds his
> role and his email, and it lives until the next connection.

#### The screen of the own assignments

The screen **« Mes affectations »** (`/my-assignments`) is the one a collaborator lands on
after a connection. It shows his assignments in three sections: the ones that are **à venir** —
those that have not started yet —, the ones that are **en cours** — where he works now — and the
ones that are **over**, which are his history. It is **read-only**: a collaborator consults his
assignments, he does not change them.

The read model is `CollaboratorAssignmentSummary`, the companion of `AssignmentSummary`: it
carries the restaurant and the job position instead of the collaborator, because the collaborator
is the subject of the screen and the screen knows him already. The service returns the three
lists in `CollaboratorAssignments`: the planned assignments and the current ones are lists, the
history is a page. **The sheet of the collaborator and the screen of the own assignments share
them**: the two screens display the same thing, and the sheet only adds the criteria of the
filter panel.

The three lists come from the same specifications as the team of a restaurant
(`repositories/AssignmentSpecifications.java`), with two additions: `forEmployee` restricts the
query to one collaborator, and `ended` is the symmetric of `onGoing`. The history is paginated,
the other two are not: a collaborator is in post in one or two establishments, and the list cannot
grow.

The period of an assignment is shown the same way on every screen: *depuis le 01/02/2025* when
the assignment goes on, *à partir du 01/03/2027* when it has not started yet, and *du
01/02/2025 au 26/01/2027* when it ends in the future — the administrator prepared the rotation in
advance, and the collaborator leaves the restaurant on that day.

> The identifier of the collaborator comes from the session, never from the request: the screen
> cannot display the assignments of somebody else.

#### The screen of the search of the assignments

The screen **« Recherche des affectations »** (`/affectations`) is the transversal view of the
human resources of the chain: it lists **every** assignment, whatever its state — the ones that
have not started yet, the ones that are running and the ones that are over — and filters them
on six combinable criteria: the **collaborator**, the **function**, the **start date**, the
**end date**, the **city** and the **restaurant**. It is **read-only**: an assignment is changed
from the restaurant or from the collaborator it belongs to, not from the transversal view.

It is the third point of view on an assignment, next to the team of a restaurant and to the
sheet of a collaborator, and it has its own read model: `NetworkAssignmentSummary`. It carries
**both sides** of the assignment — the collaborator and the restaurant with its city — because a
transversal view has to tell who works where. The two other read models carry one side only:
`AssignmentSummary` carries the collaborator of the team, `CollaboratorAssignmentSummary`
carries the restaurant of a career.

The criteria are the specifications of `repositories/AssignmentSpecifications.java`, and the
three texts go through `FrenchText` like every other filter of the application: *bastille*
finds *WacDO Paris - Bastille*, and *lille* finds the restaurants of Lille whatever the case
and the accents. The two dates bound the period: **« Depuis le »** keeps the assignments that
started on that day or later, and **« Jusqu’au »** keeps the assignments that ended on that
day or before. An assignment without an end date has not ended yet, and the second criterion
leaves it out.

The **function** is the fourth criterion, and the only one that is not a search: the panel offers
the functions in a list, and the criterion carries the title of the chosen one. The comparison is
the exact one, `jobPositionIs`, and not a `contains`: *Cuisinier* must not match *Cuisinier
chef*. It goes through `FrenchText` as well, so it ignores the case and the accents like every
other comparison of the application.

The **collaborator** is the first criterion of the panel, and it takes the focus. The screen is
the only one that reads the assignments of a person **across the whole chain**: the team of a
restaurant filters on a collaborator but inside one establishment, and the sheet of a
collaborator shows one person without a filter. It reuses the specification of the story 5,
`employeeNameContains`, which looks at the last name and at the first name.

The listings are sorted by their start date, the most recent one first, and the **identifier
breaks the ties**: without it, two assignments that started on the same day keep an order the
database does not guarantee, and a row may then be read twice — or not at all — when the
listing is paginated.

The assignments of a collaborator or of a restaurant that has left the company stay visible:
they are the history of the network, and the stories 18 and 19 keep them there.

> The label « Jusqu’au » holds the **typographic** apostrophe, `’` (U+2019), and not the ASCII
> one. The parameters of a fragment are tokenized by AttoParser, which only accepts literals
> between single quotes: an ASCII apostrophe closes the literal and breaks the whole page. The
> typographic apostrophe is also the one French typography uses.

#### Accessibility of the form fields

An `<input>` nested inside another element **loses its `textbox` role in the accessibility
tree**: a screen reader stops announcing it as a field. The label, the input and the reset link
are therefore siblings inside a single positioned container.

This failure is silent. axe-core and Lighthouse both keep passing, because they read the DOM
rather than the accessibility tree. Only a snapshot of the accessibility tree reveals it, which
is why `RestaurantControllerTests` asserts the structure directly.

#### The focus of the first field

The **first field of a form takes the focus when the page opens**, so that the user can type
without clicking the field first. The `autofocus` attribute of HTML is enough for that, and the
application has no JavaScript.

The filter panel passes the flag to the `filter-field` and the `filter-select-field` fragments, so
that only the first field of a panel is focused. The shared form of the creation and of the
edition carries the attribute directly.

#### The dates

Every date displayed to the user is in the **French format**: a date is `jj/mm/aaaa` and a
timestamp is `jj/mm/aaaa à hh:mm`. The format is defined once, in the `fragments/date.html`
fragment, which offers `date(value)` and `timestamp(value)`: a template never spells a pattern
of its own, so the screens cannot drift apart.

The **date inputs** stay native (`<input type="date">`), with their calendar. Their format is
the one of the browser — Chrome follows the locale of the browser and ignores the language of
the page — so a French browser shows `jj/mm/aaaa` and an English one shows `mm/dd/yyyy`. The
value they send is always the ISO one, whatever is displayed.

#### The creation and edition forms

A form screen (`templates/job-positions/form.html`, `templates/restaurants/form.html`,
`templates/employees/form.html`, `templates/assignments/form.html`) renders a single card with
the fields, the error messages and the two buttons — **« Enregistrer »** and **« Annuler »**
(the assignment form offers **« Affecter »**). The job position template serves the
creation and the edition: the controller tells it, through the `editing` model attribute, which
one it is, and which URL the form posts to. The restaurant template serves the two as well,
since the story 6, and it takes the URL of the *Annuler* button from a `cancel` attribute: the
creation goes back to the listing, the edition to the restaurant. The collaborator screen only
creates a row for now, so its template carries the creation only.

Each listing offers the button that opens its creation form — **« + Nouvelle fonction »**,
**« + Nouveau restaurant »** and **« + Nouveau collaborateur »** — and the listing displays the
confirmation message of a successful creation.

The form follows the **Post/Redirect/Get** pattern: a successful submission redirects to the
listing, which then displays a confirmation message carried by a flash attribute. The user can
therefore refresh the listing without creating a second job position.

> The label, the input and the error message are siblings inside a single container, exactly
> like the fields of a filter panel: an input wrapped in an extra element loses its `textbox`
> role.

> The choices of the assignment screen carry the **hire date** of the collaborator:
> « DURAND Camille — embauche le 15/03/2021 ». It is the date the start date of the assignment
> cannot precede, and the refusal names the collaborator and gives his hire date, so the
> administrator reads the reason of the refusal without having to look for it. An option may
> only hold text, so the date is written with the `dateText` fragment of
> `fragments/date.html`, which renders a date without any element around it.

### Performance
The application must be quick to use, so:

- every list is paginated (`PageRequest`, 10 rows per page);
- filters run in the database, never in memory;
- a page only requests the columns it displays;
- `open-in-view` is off, so no accidental N+1 query hides in a template.

---

## 7. Security

**The application is protected.** `spring-boot-starter-security` is a dependency, a filter chain
exists, and every page but the login screen requires an authenticated user.

### The four pieces

| Piece | Where | What it does |
|---|---|---|
| The `UserDetailsService` | `services/EmployeeUserDetailsService.java` | reads the `employee` table: the email is the login, the BCrypt hash is the password, and the `is_admin` flag gives the role |
| The `SecurityFilterChain` | `configurations/SecurityConfiguration.java` | the rules, the form login, the CSRF protection, the logout |
| The `PasswordEncoder` | `configurations/SecurityConfiguration.java` | a plain `BCryptPasswordEncoder`, matching the hashes of the `password` column |
| The landing page of the roles | `configurations/RoleBasedAuthenticationSuccessHandler.java` | sends an administrator to the administration space, a collaborator to their own assignments |

### The connected collaborator

The session holds a `configurations/CollaboratorPrincipal.java`, built by the
`UserDetailsService` when the connection is opened. It carries:

| What | Why |
|---|---|
| the **identifier** of the collaborator | it is the key the domain uses, and the screens about "the connected collaborator" need it — his own assignments, his own detail |
| the **email** | it is the name of the connection (`getUsername()`), and the banner displays it |
| the **role** | it gives the authorities of Spring Security, and it is the role of the application, not an authority |

The name of the collaborator is deliberately **not** in the principal: it changes, and the
session would keep the old one until the next connection. A screen that displays it reads it in
the database.

This is what makes the screen of the own assignments safe by construction: the controller takes
the identifier from the session (`@AuthenticationPrincipal CollaboratorPrincipal`), and nothing
in the request can ask for the assignments of somebody else.

> The principal lives in the session: a role that changes during a session is not seen until the
> next connection. The role does not change for the time being.

### The rules

```
/login, /error                    → public
/, /restaurants/**, /employees/**, /job-positions/**
                                  → ROLE_ADMIN
/affectations/**                  → ROLE_ADMIN, ROLE_MANAGER
/my-assignments/**              → ROLE_ADMIN, ROLE_MANAGER, ROLE_COLLAB
everything else                   → authenticated
```

The three roles are named by the `Role` enum (`models/Role.java`). `MANAGER` is used by the
chain, by the menu and by the landing pages, but nobody holds it yet: the `employee` table only
knows `is_admin`, so a manager is a future migration.

The rules are read in order and the first one that matches a request decides. `/affectations` is
the screen of the story 16 — the search of the assignments of the whole network — and it
answers `200`; `/my-assignments` is the screen of the story 17, and it answers `200` too.

The assignment of the story 7 is created from the restaurant, so its paths —
`/restaurants/{id}/assignments/new` and `/restaurants/{id}/assignments` — are covered by the
rule of the restaurants: they belong to the administrators, like the other screens of the
restaurants.

### The login

`GET /login` is served by `controllers/LoginController.java` and renders `templates/login.html`.
`POST /login` is processed by Spring Security itself: there is no controller behind it. The
credentials are read from the `email` and `password` parameters, the form carries the CSRF token
that Thymeleaf adds automatically, and an invalid login is answered by a redirect to
`/login?error`, where the page displays *"Email ou mot de passe incorrect"*.

The logout is a `POST` form on `/logout`, and it redirects to `/login?logout`.

### The H2 console

The console is a development tool, and Spring Security blocks it by default. It has its own chain
in the `dev` profile only, which opens `/h2-console/**`, ignores the CSRF token and allows the
`SAMEORIGIN` frame policy. In production the console does not exist at all
(`spring.h2.console.enabled=false`).

> In development, `/h2-console` is therefore reachable without authenticating. It is the price
> of keeping the console usable, and it does not exist in production.

### The menu follows the roles

The menu never offers what the authorisation rules refuse. Each section of `views/NavBar.java`
declares the roles that may reach it, and the advice builds the menu with the role of the
connected user:

| Section | Visible to |
|---|---|
| Restaurants, Collaborateurs, Fonctions | `ADMIN` |
| Affectations | `ADMIN`, `MANAGER` |
| Mes affectations | `ADMIN`, `MANAGER`, `COLLAB` |

A collaborator therefore reaches no section of the administration, only the screen of his own
assignments, and a manager reaches the assignments and his own ones. The role of the connected
user is read once, in `configurations/AuthenticatedRole.java`, which is the only place that
understands the `ROLE_` prefix of Spring Security.

> The *Affectations* section still leads to a placeholder: its screen comes with the story 16.

### What is left

No collaborator can be a `MANAGER` yet: the `employee` table only knows the `is_admin` boolean,
so `EmployeeUserDetailsService` can only produce an `ADMIN` or a `COLLAB`. Giving the role to a
collaborator needs the `role` column: the UML, a Flyway migration and the entity.

---

## 8. Deployment

**The production hosting method has not been decided yet.** The repository therefore ships a
reference Docker setup to be adapted, and both paths are already tested.

### Reference path: Docker Compose

```bash
docker compose up --build
```

- `Dockerfile`: multi-stage build. The first stage compiles with a JDK and produces the
  executable jar; the second stage keeps only a JRE and runs the application as a non-root
  user. It listens on `SERVER_PORT` (8080 by default) and exposes a `HEALTHCHECK` on
  `/actuator/health`, which answers `503` as soon as the application is down: the container is
  then reported as unhealthy instead of healthy.
- `docker-compose.yml`: a `db` service (PostgreSQL 16, with a health check and a named
  volume) and an `app` service that waits for the database to be healthy before starting.
- `.dockerignore` excludes the build output and the Git directory from the build context; the
  Dockerfile only copies the wrapper, the Gradle files and `src`.

The Compose file is a **reference**: it uses `wacdo`/`wacdo` as credentials, which is fine
locally but must be replaced by real secrets on the target server.

### Alternative: the jar on the server

```bash
./gradlew bootJar
java -jar build/libs/wacdo-0.0.1-SNAPSHOT.jar
```

with the environment variables `SPRING_PROFILES_ACTIVE=prod`, `DB_URL`, `DB_USERNAME` and
`DB_PASSWORD` set. A reverse proxy (nginx) would then terminate TLS in front of the
application.

### The logs

The application writes its logs **on the console and in a file**, in every profile. The console
keeps the development comfortable — `docker compose logs -f app` follows the container — and the
file keeps a history the console cannot.

The file is written by the rolling appender that Spring Boot 4 provides: a `RollingFileAppender`
driven by a `SizeAndTimeBasedRollingPolicy`. **No `logback-spring.xml` is needed** — the whole
policy is driven by properties.

| Property | Effect |
|---|---|
| `logging.file.name` | The file itself. It wins over `logging.file.path`, which is only used when the name is absent. A relative path is resolved against the working directory of the JVM. |
| `logging.logback.rollingpolicy.max-file-size` | The size above which a single day is split into several files (`10MB`). |
| `logging.logback.rollingpolicy.max-history` | The number of daily files kept (`7` in dev, `14` in prod). |
| `logging.logback.rollingpolicy.total-size-cap` | The disk space the archives may take (`100MB` in dev, `500MB` in prod). |

The pattern of the archives is the default one of Boot, `${LOG_FILE}.%d{yyyy-MM-dd}.%i.gz`:
**one compressed file per day**, named after the day it covers.

| Profile | File | Retention |
|---|---|---|
| `dev` | `logs/wacdo.log` — in the working directory of the Gradle task | 7 days, 100 MB |
| `prod` | `${WACDO_LOG_FILE:logs/wacdo.log}` | 14 days, 500 MB |

The path of the production profile comes from the environment. The Compose file sets
`WACDO_LOG_FILE=/app/logs/wacdo.log` and mounts a named volume `wacdo-logs` on `/app/logs`, so the
logs survive a `docker compose down` and a rebuild of the image.

```bash
tail -f logs/wacdo.log                    # the current file, in development
zcat logs/wacdo.log.2026-12-10.0.gz      # an archived day
docker compose exec app ls -l /app/logs   # the files of the container
```

Two details are worth remembering, because neither is obvious:

- **The parent directories are created by Logback** (`FileUtil.createMissingParentDirectories`):
  the `logs/` directory appears on its own at the first start.
- **The archives are `.gz`**, so the `*.log` rule of the `.gitignore` does not cover them: the
  `logs/` directory is ignored as a whole.

The tests write **no log file**. `src/test/resources/logback-test.xml` takes precedence over any
other Logback configuration — `LogbackLoggingSystem` looks for `logback-test.xml` before
`logback-spring.xml` — and it keeps the console appender only. The log file of the development
profile therefore holds the application runs, not the test runs.

### The levels of the logs

The level of a logger is set with the property `logging.level.<logger>`, where the logger is
named after the package it belongs to. The levels are `TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`,
`FATAL` and `OFF`, and the most specific logger wins.

| Property | Effect |
|---|---|
| `logging.level.root` | The level of everything. |
| `logging.level.net.exitvert.wacdo` | The level of the application. |
| `logging.level.org.hibernate.SQL` | The SQL that is executed. |
| `logging.level.org.hibernate.orm.jdbc.bind` | The parameters the SQL binds. |
| `logging.group.<name>` | A group of loggers that share the same level. |

| Profile | Levels |
|---|---|
| `dev` | `org.hibernate.SQL` at `DEBUG`, `org.hibernate.orm.jdbc.bind` at `TRACE` and `org.springframework.security` at `DEBUG`. The root stays at `INFO`: the rest of the framework is too verbose to be read. |
| `prod` | The default, `INFO`, everywhere. |

**The name of a logger is case sensitive**, and it is kept as it is written in a properties file
or in a command line argument. An environment variable is lowercased on the way and loses the
case: `LOGGING_LEVEL_ORG_HIBERNATE_SQL=DEBUG` sets the level of `org.hibernate.sql`, which is
not the logger Hibernate uses. **The levels are written in a properties file or passed as an
argument**, never as an environment variable.

```bash
./gradlew bootRun --args='--logging.level.org.hibernate.SQL=DEBUG'
java -jar build/libs/wacdo-0.0.1-SNAPSHOT.jar --logging.level.root=DEBUG
```

The level of a logger reaches the console and the file. An appender has its own threshold on
top of it — `logging.threshold.console` and `logging.threshold.file`, both at `TRACE` by
default — and a threshold excludes an appender, it never enables one.

### Changing a level without a restart

The actuator publishes a `loggers` endpoint, which reads the level of the loggers and changes
it at runtime. It is reserved to the administrators, like the information endpoint: the access
of the endpoint is `unrestricted` by default in Spring Boot, and it is the rule of the security
chain that closes it.

```bash
# the session, and the CSRF token of the login screen
TOKEN=$(curl -s -c cookies.txt http://localhost:8081/login \
        | grep -oP 'name="_csrf"[^>]*value="\K[^"]+')
curl -s -b cookies.txt -c cookies.txt -X POST \
     -d "email=ronald.mcroy@wacdo.fr&password=wacdo&_csrf=$TOKEN" \
     http://localhost:8081/login

# the connection renews the token: a new one is needed
TOKEN=$(curl -s -b cookies.txt http://localhost:8081/ \
        | grep -oP 'name="_csrf"[^>]*value="\K[^"]+')

# the level of a logger
curl -s -b cookies.txt http://localhost:8081/actuator/loggers/org.hibernate.SQL

# the change
curl -s -b cookies.txt -X POST -H "Content-Type: application/json" \
     -H "X-CSRF-TOKEN: $TOKEN" -d '{"configuredLevel":"DEBUG"}' \
     http://localhost:8081/actuator/loggers/org.hibernate.SQL
```

Three details are worth remembering:

- The change is **volatile**: it is lost at the next restart. A level that has to be kept goes
  into the properties of the profile.
- The logger has to **exist** to be read: a logger that does not exist yet is answered with a
  `404`. The change, on the other hand, creates it.
- The **CSRF token is renewed by the connection**: the token of the login screen is not valid
  any more once the user is connected.

### Before the deployment

- [x] Implement the authentication (stories 1 and 2) — the application is protected.
- [x] Hide the administration sections from the collaborators (story 2).
- [ ] Replace the credentials in `docker-compose.yml` by real secrets.
- [ ] Put the domain `wacdo.exitvert.net` in front of the application, with TLS.
- [ ] Back up the PostgreSQL volume.
- [ ] Check that the demo data is absent: the production profile starts with an empty database.

---

## 9. Tests

`@SpringBootTest` loads the real context: Flyway migrates and the demo dataset is seeded, so
the tests exercise the schema and the data as they will be in production. H2 is embedded, so
**no external service is required to run the tests**.

`RestaurantServiceTests` covers the business rules of the service layer: which restaurants are
visible, how the criteria combine, how a soft deletion removes a restaurant from the list, and
how the results are split across pages. `EmployeeServiceTests` covers the same ground for the
collaborators, and `JobPositionServiceTests` for the job positions. `RestaurantRepositoryTests`,
`EmployeeRepositoryTests` and `JobPositionRepositoryTests` cover the seed and the filters at the
persistence level. Each new service should come with its own test, and each new screen with a
`@WebMvcTest`.

The comparisons that ignore the case and the accents have their own tests, on both levels: the
repository tests check the filtering and the ordering of the folded columns, and the service
tests check that the listing is sorted the French way.

The **states of an assignment** have their own test as well, `AssignmentStateTests`: it checks
the three states and the days that stand between them, including the end date that falls on the
current day — the last day the collaborator works.

The **availability** of the collaborators is checked at the persistence level
(`EmployeeRepositoryTests`: the collaborators who are available are the ones who have no
assignment at all, and the ones whose assignment has not started yet) and at the service level
(`EmployeeServiceTests`: the criterion combines with the other ones). The **overlap of the
periods** is checked in `AssignmentServiceTests`: a rotation prepared in advance is accepted, and
an assignment that overlaps a planned one is refused.

The write flows are tested on the three levels as well: `JobPositionServiceTests` checks that a
job position is created, that a duplicate title is refused, that the update timestamp is
refreshed by an edition and that an unknown identifier is refused;
`JobPositionControllerTests` checks the forms, the validation messages, the redirects and the
`404` page.

The creation of a restaurant and of a collaborator follows the same flow, and is covered the
same way: `RestaurantServiceTests` and `EmployeeServiceTests` check that the row is created,
that a duplicate name or email is refused — the comparison ignores the case and the accents,
and the deleted rows are left out — and that the password is hashed; the two controller tests
check the creation button, the form, the validation messages and the redirect.

The **cache** has its own test, `JobPositionCacheTests`: it checks that the titles are served by
the cache, that the database is not read again while they are cached, and that the two writes
empty the cache. The cache does not follow the rollback of the transaction of a test — a job
position created by a test is gone from the database at the end of it, but the list of the titles
would keep it — so the test classes that read the cached list empty the caches before and after
every test.

The `@WebMvcTest` slices name the controller they cover (`@WebMvcTest(EmployeeController.class)`).
A slice that names none loads every controller of the application, and would then require a mock
for every service of the application.

The main menu is asserted as well, in every screen: `MenuAssertions` checks that the section of
the page being displayed is the one highlighted in the banner.

The screen of the own assignments is covered by `MyAssignmentControllerTests`: it checks that
the screen shows the assignments of the connected collaborator, that the service is asked for
**his** identifier, that the screen is read-only and that the menu offers no section of the
administration to a collaborator. `CollaboratorPrincipalTests` and
`EmployeeUserDetailsServiceTests` check that the session carries the identifier of the
collaborator.

The **sheet of the collaborator** is covered on the three levels as well:
`EmployeeServiceTests` checks that the sheet of an active collaborator is read, and that an
unknown or a soft deleted collaborator is refused; `AssignmentServiceTests` checks that the three
sections are separated and that the criteria of the panel filter them; `EmployeeControllerTests`
checks that the screen is served, that the *Modifier* button is only offered on the assignments
that are not over, and that the collaborator of the path is the one the service is asked for.

`SecurityConfigurationTests` covers the rules themselves on the real context and the real demo
data: an anonymous visitor is sent to the login page, an administrator lands on the
administration space, a collaborator lands on their own assignments, a wrong password is
refused, a request without the CSRF token is rejected, a collaborator gets a `403` on the
administration screens, and the logout closes the session. `LoginControllerTests` covers the
login screen.

> The `@WebMvcTest` slices sign a user in with `@WithMockUser(roles = "ADMIN")`, and their
> `POST` requests carry `csrf()`. The slice does not load the security configuration of the
> application — Spring Boot applies its own default chain — except in `LoginControllerTests`,
> which imports it, because the login screen is only served by the real rules.
> `MyAssignmentControllerTests` signs the collaborator in with `user(principal)`, because the
> screen reads his identifier in the principal.

---

## 10. Known limitations

These are deliberate, and each one is a backlog item:

| Limitation | Consequence | Story |
|---|---|---|
| No collaborator can be a manager yet | The `employee` table only knows the `is_admin` boolean | — |
| The soft deletions are not written | The logical deletion of a restaurant and of a collaborator is not written | 18, 19 |
| The UI uses Tailwind from a CDN | Requires internet access at runtime | — |
| The cache is held in memory | The cached titles belong to the instance of the application: they are lost on a restart, and they are not shared between instances | — |
