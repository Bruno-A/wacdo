# AGENTS.md — WacDO

Educational project: a Spring Boot application to manage WacDO restaurant staff and their
assignments. Built for a jury, deployed at `wacdo.exitvert.net`.

Root package: `net.exitvert.wacdo` · Java 21 · Gradle 9.8.2 · Spring Boot 4.1.2.

## Reference material (read before designing anything)

`documentation/reference/` holds the specification. It is **input, not output** — do not edit it.

| File | What it defines |
|---|---|
| `backlog.html` | 19 user stories with acceptance criteria. Acceptance criteria are the contract — implement them literally |
| `wacdo.puml` | **Authoritative class diagram.** Mirrors the JPA model in `net.exitvert.wacdo.models` |
| `wacdo_interface_example.html` | UI mockup: layout, colours, and French wording to reuse |

Generated documentation goes in `documentation/`, **not** in `documentation/reference/`.

| Generated file | What it holds |
|---|---|
| `documentation/architecture.md` | Architecture, dependency rationale, deployment notes. **Update it when the architecture changes** — it is the jury's defence sheet |
| `documentation/backlog-trace.md` | Status of the 19 user stories. **Update the table and the detail section after every story** |

### The model must stay in sync with the UML

`wacdo.puml` is the source of truth for the data model. When you add, rename or remove a
field, an entity or a relation:

1. Update `documentation/reference/wacdo.puml`.
2. Add a new Flyway migration — never edit an existing one.
3. Update the JPA class so `spring.jpa.hibernate.ddl-auto=validate` still passes.

The PNG next to the `.puml` is generated. PlantUML is not installed; fetch the jar once and
regenerate it:

```bash
curl -sSLo /tmp/plantuml.jar https://repo.maven.apache.org/maven2/net/sourceforge/plantuml/plantuml/1.2024.7/plantuml-1.2024.7.jar
java -jar /tmp/plantuml.jar -tpng documentation/reference/wacdo.puml
mv documentation/reference/WacDO_Model_Diagram.png documentation/reference/wacdo_class_diagram.png
```

Do **not** pass `-o documentation/reference`: PlantUML resolves that path relative to the source
file, which creates a nested `documentation/reference/documentation/reference/` directory.
PlantUML names the output after the `@startuml` diagram, hence the `mv`.

## Commands

Use `./gradlew`, never the system `gradle` (it is 4.4.1 and cannot build this project).

```bash
./gradlew bootRun              # run on http://localhost:8081
./gradlew test                 # run the test suite
./gradlew build                # compile + test
./gradlew bootJar              # executable jar in build/libs/
```

Single test: `./gradlew test --tests "net.exitvert.wacdo.RestaurantRepositoryTests"`.

The dev server runs on **port 8081**, not 8080. `bootRun` with devtools restarts on classpath
changes; logs show `restartedMain`.

### Port 8081 is reserved for the user

**Do not start the application on port 8081.** Bruno runs it himself when he needs it.

If port 8081 is already busy during your own checks, **stop and ask him to free it** — do not
kill his process and do not silently move to another port without telling him. To verify
something without touching 8081, use a `@WebMvcTest` (MockMvc, no server) or a
`@DataJpaTest`; both run entirely in-process. If you do need a real server, run it on an
unused port and say which one you used.

### Docker

```bash
docker build -t wacdo .            # multi-stage: JDK build -> JRE runtime, non-root user
docker compose up --build          # app + PostgreSQL 16
```

Both are verified to work: the container migrates PostgreSQL and serves the application.
`docker-compose.yml` uses `wacdo`/`wacdo` as credentials — **replace them with real secrets**
before using it anywhere but locally.

### Running against PostgreSQL

```bash
DB_URL=jdbc:postgresql://localhost:5432/wacdo DB_USERNAME=wacdo DB_PASSWORD=wacdo \
  ./gradlew bootRun --args='--spring.profiles.active=prod'
```

## Spring Boot 4 — do not write Boot 3 code

This is Boot **4.1.2**. Boot 4 moved packages and deleted APIs. Boot-3 snippets found online
will not compile.

| What you want | Boot 4 location |
|---|---|
| `@DataJpaTest` | `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest` |
| `@WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |
| `@AutoConfigureMockMvc` | `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` |
| Mocking a bean | `@MockitoBean` — `org.springframework.test.context.bean.override.mockito.MockitoBean` |

- **`@MockBean` was deleted.** Use `@MockitoBean`. It ships in `spring-test`, not `spring-boot-test`.
- The old paths `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` and
  `...autoconfigure.web.servlet.WebMvcTest` **no longer exist** in any Boot 4 jar.
- JSON uses **Jackson 3** (`tools.jackson.*`), not Jackson 2 (`com.fasterxml.jackson.databind`).
- Starter names changed: `spring-boot-starter-webmvc` (not `-web`), `spring-boot-h2console`
  (not `-h2-console`).
- `spring-boot-starter-test` is **not** a direct dependency. The split starters
  (`-data-jpa-test`, `-webmvc-test`) pull it in transitively.

Check any unfamiliar API against the actual jar rather than trusting memory:

```bash
unzip -l $(find ~/.gradle/caches/modules-2/files-2.1/org.springframework.boot/spring-boot-data-jpa-test -name '*.jar') | grep DataJpaTest
```

## Layering — the three layers are not optional

```
controllers (@Controller)  →  services (@Service)  →  repositories (Spring Data)  →  database
```

| Package | Holds | Never holds |
|---|---|---|
| `net.exitvert.wacdo.models` | `@Entity` classes, and the derived accessors that restate their own state (`Assignment.stateOn(date)`, `SoftDeletableEntity.isDeleted()`) | business rules, HTTP |
| `net.exitvert.wacdo.repositories` | Spring Data interfaces, `Specification` classes | business rules |
| `net.exitvert.wacdo.services` | `@Service` classes — **the business logic** | HTTP concerns |
| `net.exitvert.wacdo.controllers` | `@Controller` classes | business rules, repositories |
| `net.exitvert.wacdo.views` | view helpers (`FilterPanel`) | business rules, repositories |

`models` and `views` are helper packages, not layers: `models` holds the data the three layers
manipulate, and `views` holds the helpers a controller uses to fill its view.

A **derived accessor** — `Assignment.stateOn(date)`, `SoftDeletableEntity.isDeleted()` — restates
the state of the row it belongs to; it is not a business rule. The *decision* taken from it (does
this assignment block the deletion of the restaurant? does this collaborator count as
"disponible"?) belongs in `services`.

### Every leaf package is plural

A leaf package — a folder that holds classes and no sub-package — must have a **plural** name:
`models`, `repositories`, `services`, `controllers`, `views`. The root `net.exitvert.wacdo` is
the only exception: it holds sub-packages, so it is not a leaf, and it stays singular.

This is a naming convention, not a machine-checked rule. Nothing in the build fails when a
singular package appears — it is on every reviewer to hold the line.

**The business rules live in the service layer and nowhere else.** A controller must never
touch a repository — it reads the request, calls one service method, fills the model, returns
the view name. If you find yourself writing `if (…deletedAt == null)` in a controller, that
check belongs in a service.

Services return **read models** (records such as `RestaurantSummary`), not JPA entities, so the
templates never depend on the persistence model. With `spring.jpa.open-in-view=false`, an
entity with a lazy association cannot be rendered as-is.

Typical new-screen recipe:

1. `models/` — nothing to do, the entity usually exists.
2. `repositories/` — a Spring Data interface, plus a `Specification` if the screen filters.
3. `services/` — a `@Service` holding the rules, returning a read model.
4. `controllers/` — a `@Controller` calling the service.
5. `views/` — a helper building the view URLs, if the screen needs one.
6. `templates/` — the view, in French.

## Where the project stands

Stories 1 (login), 2 (main menu), 3 (restaurant list with filters), 4 (restaurant creation),
5 (restaurant detail and team in post), 6 (restaurant edition), 7 (assignment of a collaborator
from a restaurant), 8 (job position list with filters), 9 (job position creation and edition),
10 (collaborator list with filters), 11 (collaborators available), 12 (collaborator creation),
13 (collaborator detail and history), 14 (collaborator edition and new assignment),
15 (edition of an assignment), 16 (cross-network assignment search) and 17 (my assignments) are
**done**. Every other story is todo.
`documentation/backlog-trace.md` holds the per-story detail and must be kept in sync.

**Agreed next work: story 18** — the logical deletion of a restaurant, then story 19, the
logical deletion of a collaborator. Both refuse the deletion when the row still holds an
assignment in progress, and both keep the history visible in the assignments.

Story 16 (cross-network assignment search) is done: `controllers/AssignmentSearchController.java`
serves `/affectations`, the transversal view of the human resources of the chain. It lists
every assignment — the ones that are coming, the ones that are running and the ones that are
over — and filters them on six combinable criteria: the collaborator, the job position, the
start date, the end date, the city and the restaurant. It is read-only: the collaborator and
the restaurant of a row open their sheet, and nothing changes an assignment from there.

The **collaborator** is the first criterion of the panel, and it takes the focus: the screen is
the only place where the assignments of a person can be read **across the whole chain**. It
reuses `AssignmentSpecifications.employeeNameContains` of the story 5 — no new specification.

It is the third point of view on an assignment, next to the team of a restaurant and to the
sheet of a collaborator, and it has its own read model: `services/NetworkAssignmentSummary.java`
carries **both** sides of the assignment — the collaborator and the restaurant with its city —
because a transversal view has to tell who works where. The join it reads is the one of
`repositories/AssignmentSpecifications.java`: `withAllAssociations()` fetches the three
associations, and the three text criteria go through `FrenchText` like every other filter.

Two rules of the screen are worth remembering: the **« Jusqu’au »** criterion keeps the
assignments that *ended* on that day or before, so an assignment without an end date is left
out — it has not ended yet; and the listings are sorted by the start date, the most recent one
first, the **identifier breaking the ties**, so that a row never changes from one page to the
next.

Story 13 (collaborator detail) is done: `controllers/EmployeeController.java` serves
`/employees/{id}`, the sheet of a collaborator, and the name of a collaborator in the listing
opens it. The sheet shows the assignments that are coming, the ones that are running and his
history, in three sections — the three states of an assignment — and the panel filters them all
at once by job position and by start date. It is also the entry point of the edition of an
assignment (story 15): the *Modifier* button is offered on the assignments that are not over, and
never on the history.

The sheet of a collaborator and the screen of the own assignments (story 17) share their read
models: `services/CollaboratorAssignments.java` holds the three lists, and
`services/CollaboratorAssignmentSummary.java` the assignment itself. A new screen that displays
the assignments of a collaborator reuses them.

Story 14 (collaborator edition and new assignment) is done too: `GET /employees/{id}/edit`
edits the profile and `GET /employees/{id}/assignments/new` creates an assignment for the
collaborator. They are **two screens and two writes**, never one request: a failure never
leaves one of them half-done. `controllers/EmployeeForm.java` serves the creation and the
edition of a collaborator — it reads the `editing` attribute of the model, and it posts to the
`action` attribute. At the edition, a **blank password keeps the current one**, and the hire
date cannot be moved after the start of the first assignment of the collaborator.

Every text filter and every sort of the application ignores the case and the accents. The
folding is in `repositories/FrenchText.java`; a new filter has to go through it rather than
through a plain `lower(...)`.

Every screen that creates or edits a row follows the same write flow: a form object in
`controllers`, a domain exception raised by the service, and a field error displayed by the
controller. `controllers/JobPositionForm.java` and the job position screens are the pattern to
copy for the restaurants (stories 4 and 6) and the collaborators (stories 12 and 14).

A form that serves the creation and the edition reads the `editing` model attribute to write
its title, and posts to the `action` attribute: `POST /restaurants` creates a restaurant and
`POST /restaurants/{id}` edits it. The *Annuler* button takes its URL from the `cancel`
attribute, because the creation goes back to the listing and the edition to the row.

Story 2 (main menu) is done: the menu only offers the sections the connected user may reach, and
the logout button sits in the banner next to the email of the connected user.

Story 17 (my assignments) is done too: `controllers/MyAssignmentController.java` serves
`/my-assignments`, the screen a collaborator lands on after a connection. It shows the
assignations that are coming, the ones that are running and his history, and it is read-only.

Story 7 (assignment of a collaborator from a restaurant) is done too:
`controllers/AssignmentController.java` serves `/restaurants/{id}/assignments/new` and
`/restaurants/{id}/assignments`, and the rules live in `services/AssignmentService.java`. The
restaurant comes from the path and is displayed on the form, so it is the restaurant that is
pre-selected and it cannot be changed by the request. The creation ends with a redirect to the
restaurant, whose *Équipe en poste* holds the new assignment. A collaborator may hold several
assignments at the same time, in **different** restaurants: the application does not refuse a
second one. But he cannot be twice in the same team on the same day: the service refuses it
with `DuplicateAssignmentException` when the period of the new assignment overlaps the period of
the one he holds, and the collaborators who hold the restaurant are not proposed in the list of
the form either — that list is an anti-join, and the conditions sit in the `ON` clause of the
join, and not in the `WHERE` clause.

## The three states of an assignment

An assignment is a period: it starts on a day, and it ends on a day — the **last day** the
collaborator works. Its state is **never stored**: it is derived from the two dates and from the
day it is read on, by `models/Assignment.java` (`stateOn(LocalDate)`) and, in SQL, by the
specifications `onGoing(date)`, `notEnded(date)`, `ended(date)` and `planned(date)`.

| State | Condition |
|---|---|
| `PLANNED` | `start_date > today` — the assignment has not started yet |
| `ONGOING` | `start_date <= today AND (end_date IS NULL OR end_date >= today)` |
| `ENDED` | `end_date IS NOT NULL AND end_date < today` |

The three states share the whole space only if **`end_date >= start_date`**: that rule is applied
by the service when an assignment is closed, and the model assumes it everywhere.

The current day comes from the **`Clock` bean** of `configurations/TimeConfiguration.java`, and
never from a direct call to the system clock: every screen and every rule reads the same day,
and the tests pin it. A service that reasons about "today" takes the clock in its constructor.

Two rules follow from the model, and they are not the same rule:

- **who is in post** — `notEnded(today)`: the team of a restaurant holds the collaborators who
  are running, and the ones who are coming;
- **who is available** — no `onGoing(today)` assignment: a collaborator who has no assignment at
  all, whose assignments have not started yet, or whose assignments are all over.

> The backlog writes `end_date IS NULL` in the criteria of the stories 5, 11, 18 and 19. That
> formula reads "the assignment has not ended yet", and it is the same thing as long as no
> assignment starts in the future. The application allows it — the administrator prepares a
> rotation in advance — and the distinction is then necessary.

## The connected collaborator

The session holds a `configurations/CollaboratorPrincipal.java`, built by
`services/EmployeeUserDetailsService.java` when the connection is opened. It carries the
**identifier** of the collaborator, his email and his role.

- The identifier is the key the domain uses: a screen about "the connected collaborator" takes
  it with `@AuthenticationPrincipal CollaboratorPrincipal`, and **nothing in the request can ask
  for the data of somebody else**.
- The email stays the name of the connection (`getUsername()`), because the connection is opened
  with it and the banner displays it.
- The name of the collaborator is deliberately **not** in the principal: it changes, and the
  session would keep the old one until the next connection.

The role of the connected user is read in `configurations/AuthenticatedRole.java`, the only
place that understands the `ROLE_` prefix.

## Security is wired up

`spring-boot-starter-security` is a dependency and a filter chain exists: every page but the
login screen requires an authenticated user. Three classes carry the configuration, in
`net.exitvert.wacdo.configurations`:

- `SecurityConfiguration` — the `PasswordEncoder` bean and the `SecurityFilterChain`.
- `RoleBasedAuthenticationSuccessHandler` — the landing page of each role after a login.
- `DevH2ConsoleSecurityConfiguration` — the H2 console, in the `dev` profile only.

The rules to respect when adding a screen:

- A `UserDetailsService` reads `email` + BCrypt `password` from `employee`; `deleted_at IS NULL`
  and `password IS NOT NULL` decide who may log in. It is
  `services/EmployeeUserDetailsService.java`.
- The roles are named by the `Role` enum (`models/Role.java`): `ADMIN`, `COLLAB` and `MANAGER`.
  A user holds `ADMIN` or `COLLAB` for the time being: the `employee` table only knows
  `is_admin`, so a manager is a future migration. `MANAGER` is already used by the security
  chain, by the menu and by the landing pages, but nobody can hold it yet.
- A new screen has to be added to the rules of `SecurityConfiguration`, or it will answer a
  `403` to the administrators too. The two screens of the assignments are declared:
  `/affectations/**` for the `MANAGER` role (the story 16) and `/my-assignments/**` for the
  `COLLAB` role (the story 17). The hierarchy of the roles carries them: an administrator
  implies a manager, a manager implies a collaborator.
- **The menu never offers what the rules forbid.** Each section of `views/NavBar.java` declares
  the roles that may reach it, so a new section has to declare its roles too. The role of the
  connected user is read in `configurations/AuthenticatedRole.java`, the only place that
  understands the `ROLE_` prefix.
- **The `PasswordEncoder` bean is a plain `BCryptPasswordEncoder`, not the delegating one.**
  The delegating encoder expects a `{bcrypt}` prefix before the hash, and the `password` column
  stores bare BCrypt hashes: without this bean, every login fails with
  `There is no PasswordEncoder mapped for the id "null"`.
- **The H2 console is reachable without security in development.** It has its own chain in the
  `dev` profile only, and `spring.h2.console.enabled=false` stays in the prod profile.
- CSRF stays on: a form that writes carries `th:action`, and Thymeleaf adds the token. A link
  cannot log anybody out: the logout is a `POST` form on `/logout`.

## Database

The schema is owned by **Flyway** (`src/main/resources/db/migration/`). Hibernate never creates
tables — both profiles use `spring.jpa.hibernate.ddl-auto=validate`, so a mismatch between the
entities and the migrations fails the boot instead of silently corrupting data.

- Add a migration for every schema change; never edit an applied one.
- `V1__baseline.sql` creates `employee`, `restaurant`, `job_position`, `assignment`.
- `spring.jpa.open-in-view=false` — **lazy loading is not available in templates.** Fetch what a
  page needs explicitly (join fetch, or a projection). Avoid N+1 queries.
- `created_at` / `updated_at` are filled by Hibernate (`@CreationTimestamp` / `@UpdateTimestamp`);
  `deleted_at` is set manually on soft delete.

### Column naming

The entities carry an **explicit `@Column(name = …)` mapping**. It is deliberate: the column a
field maps to is written next to the field, so a reader of the class sees it without having to
know the naming strategy, and the entity and the Flyway migration can be compared line by line.

For the record, Boot 4.1.2's default physical naming strategy is Hibernate's
`PhysicalNamingStrategySnakeCaseImpl`, which maps `lastName` → `last_name`, `isAdmin` →
`is_admin`, `deletedAt` → `deleted_at`, `endDate` → `end_date` — exactly the names the
annotations carry, and exactly the column names the backlog assumes (`deleted_at IS NULL`,
`is_admin`). The annotations are therefore not load-bearing, but they are the project's chosen
convention.

**The rule:** the `@Column(name = …)` and the migration must always agree. When you add, rename
or remove a field, update the annotation **and** add a migration. `spring.jpa.hibernate.ddl-auto=validate`
fails the boot if the two drift apart. The same goes for `unique = true`: it mirrors the
`uk_…` constraint of the migration, it does not create it.

### Portable filters — use Specifications

Do **not** write JPQL with nullable parameters like `(:name is null or r.name like :name)`.
Hibernate binds an untyped null as `bytea` on PostgreSQL and the query dies with
`function lower(bytea) does not exist`. Use `RestaurantSpecifications` (see
`repositories/RestaurantSpecifications.java`), which skips empty filters in Java.

### The `isAdmin` trap

Lombok's `@Getter`/`@Setter` on `private boolean isAdmin` generates `isAdmin()` and
**`setAdmin(boolean)`** — *not* `setIsAdmin`. The entity exposes exactly these names, and they
must not change: `isAdmin()` and `setAdmin(boolean)`. SpEL resolves
both `isAdmin` and `admin`, so `th:text="${employee.isAdmin}"` is fine.

One caveat for the forms of stories 12 and 14: Spring's **form binder** knows the property as
`admin`, not `isAdmin`. A field bound with `th:field="*{admin}"` binds correctly, while
`th:field="*{isAdmin}"` fails with `NotWritablePropertyException`. The label and the checkbox
can still say "Administrateur".

## Demo data (dev only)

`src/main/resources/data-dev.sql` holds a French demo set (24 restaurants, 3 job positions,
15 collaborators, 24 assignments). It is loaded because `application-dev.properties` points
`spring.sql.init.data-locations` at it.

The 24 restaurants and the 15 collaborators are deliberate: the lists are paginated 10 rows per
page, so the datasets have to span several pages for the pagination to be exercised. The three
first restaurants are the historical demo set and the assignments refer to them by id (1, 2, 3),
so **they must keep their position** when the dataset grows. The same goes for the four first
collaborators: the assignments refer to them by id (1, 2 and 4).

The 24 assignments are deliberate too: the restaurant of Paris - Bastille holds a team of
**eleven collaborators in post** — the ten staff and Ronald MCROY — so the team of the detail
screen spans two pages. The other assignments are the past ones: the rotations of that team, and
the career of Alice LAITUE — one assignment in Bordeaux - Lac and three rotations before it,
which give the screen of the own assignments a history to show. **Pierre PATATE keeps no
assignment at all**: he is the "collaborateur disponible" of the story 11, and he is the empty
state of the screen of the own assignments.

**Three assignments have not started yet**, and they are the ones that show the state
`PLANNED`:

- **Alice LAITUE** leaves Bordeaux - Lac in two months and joins Nantes - Graslin. She has an
  account, so her screen of the own assignments shows the section *Affectations à venir*.
- **Julie FRITE** leaves Lille - Vieux-Lille in three months and joins Tours - Plumereau. She
  has an account too.
- **Sylvie VACQUIN** joins Lille - Vieux-Lille in three months, the day after Julie leaves it.
  She has no account, and she shows the state on the roster of the restaurant, which displays
  her as *à partir du …*.

The two running assignments that end in the future are the **rotation prepared in advance**: the
collaborator is still in post until that day, and he is available from that day on. The dates are
relative (`DATEADD('MONTH', 2, CURRENT_DATE)`), so that the demonstration holds whatever the day
it runs; the syntax is the one of H2, and the file is only loaded by the `dev` profile.

**It is never loaded in production**: `application-prod.properties` sets
`spring.sql.init.mode=never`. Keep it that way — verified against PostgreSQL: prod starts with
0 rows. To disable it in dev, set `spring.sql.init.mode=never` in `application-dev.properties`.

Demo credentials (BCrypt hashes of `wacdo` / `collaborateur`):

| Collaborateur | Email | Mot de passe | Rôle |
|---|---|---|---|
| Ronald MCROY | `ronald.mcroy@wacdo.fr` | `wacdo` | Administrateur |
| Alice LAITUE | `alice.laitue@wacdo.fr` | `collaborateur` | Collaborateur |
| Pierre PATATE | `pierre.patate@wacdo.fr` | — | Collaborateur (disponible) |
| Julie FRITE | `julie.frite@wacdo.fr` | `collaborateur` | Collaborateur |

The last names are in upper case, like the ones the creation form stores. The emails keep their
lower case.

The ten other collaborators of the demo set have no password: they are staff without access to
the application, which is what the `password IS NULL` case of the backlog describes. Ten of them
are the team of the restaurant of Paris - Bastille; the eleventh is Sylvie VACQUIN, who is not in
post yet.

## Profiles

| Profile | Database | Schema | Demo data | H2 console |
|---|---|---|---|---|
| `dev` (default) | H2 in-memory `jdbc:h2:mem:testdb` | Flyway | yes | enabled |
| `prod` | PostgreSQL via `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | Flyway | no | disabled |

`application.properties` sets `spring.profiles.active=dev`. Override with
`SPRING_PROFILES_ACTIVE=prod` for stage/production. Credentials come from the environment and
are never committed.

Because the dev database is in-memory, **all data is lost on restart**. That is what makes the
demo set reappear automatically.

## Language rules

- **Code** — identifiers, comments, method names, commit messages: **English**.
- **Javadoc / source documentation**: French is allowed.
- **User interface**: **always French** — every label, message and validation error, including
  `th:` text. Reuse the wording from `wacdo_interface_example.html` and the backlog.
- **The paths of the URLs stay in English**: the resources are named in English and in the
  plural (`/restaurants`, `/employees`, `/job-positions`, `/my-assignments`), and the segments
  of the actions too (`/new`, `/edit`). The interface is in French, the address bar is not.
- Dates to the user: `dd/MM/yyyy`, and the timestamps `dd/MM/yyyy à HH:mm`. The format is defined
  once, in the `fragments/date.html` fragment: `date(value)` and `timestamp(value)` are the only
  way to display a date in a template, so that every screen shows them the same way.
- The **last name of a collaborator is stored in upper case**: "Durand" is stored as "DURAND",
  so that the last name is told apart from the first name at a glance. The rule belongs to
  `services/EmployeeService.java`, and the accents are kept ("Éloïse" → "ÉLOÏSE").
- The **date inputs** stay native (`<input type="date">`), with their calendar. Their format is
  the one of the browser — Chrome ignores the language of the page — so a French browser shows
  `jj/mm/aaaa` and an English one shows `mm/dd/yyyy`. The value they send is always the ISO one,
  whatever is displayed.
- The **apostrophe of the interface is the typographic one**, `’` (U+2019) — "l’équipe", "Jusqu’au" —
  and not the ASCII `'`. Two reasons: it is the one French typography uses, and it is the only one
  that survives a fragment call. The parameters of a fragment are tokenized by AttoParser, which
  accepts literals between single quotes only: an ASCII apostrophe closes the literal and breaks
  the whole page. The rule holds for the templates and for the messages the screens display —
  the validation messages of the forms and the exceptions of the services.
  Two places keep the ASCII one on purpose: the **name of a restaurant**, which is data stored
  in the database (`WacDO Lyon - Presqu'Île`), and the **fixture of the URL encoding test**,
  which is about the ASCII apostrophe being a sub-delimiter of a query string.
  The two apostrophes are **equivalent** anyway: `repositories/FrenchText.java` folds the
  typographic one into the ASCII one, so the filters, the sorts and the uniqueness of the
  names treat them as the same character.

## Code style

**Java sources are indented with four spaces, never with tabs.** Checkstyle enforces it: the
`FileTabCharacter` check in `config/checkstyle/checkstyle.xml` fails the build on any tab, and
`./gradlew build` runs it. There is no way to commit a tab by accident.

- `.editorconfig` states the same rule for the editors that read it, such as Vim. NetBeans does
  not read it (see [NETBEANS-1287](https://issues.apache.org/jira/browse/NETBEANS-1287)), but it
  is configured globally to expand tabs to spaces, so it already produces the right shape.
- The `.editorconfig` file does not replace the Checkstyle check: an editor that ignores it
  would still produce tabs, and only the build catches that.

**Every member carries an explicit access modifier.** No method, constructor or field is left
package-private by accident: the visibility is a decision, and it is written in the code.

- `public` for the members that are part of the contract of the class — the `@Bean` methods of a
  `@Configuration` class included, since Spring requires them to be overridable.
- `private` for the members that belong to the class alone, such as the injected collaborators of
  a service and the fields of a test class.
- The `@Test` methods and the test classes themselves stay package-private: it is the JUnit 5
  idiom, and the IDE does not complain about them.

Checkstyle has no rule for this, so it is held by the review. `javap` over the compiled classes
lists every member that carries no modifier, and the list must only hold the JUnit 5 members.

**A Javadoc carries the tags it can carry.** Checkstyle enforces it: the `JavadocMethod` and
`MissingJavadocMethod` checks in `config/checkstyle/checkstyle.xml` fail the build on a missing
`@param`, a missing `@return`, or a public member with no Javadoc at all.

- `@param` for every parameter, in the order of the signature, and `@return` for every method
  that gives something back.
- A `@param` is written even when the name of the parameter says everything: the tag tells the
  reader what the parameter is for, and the missing tag tells them nothing.
- A private method may stay undocumented when its name says everything — the checks only demand
  a Javadoc on the public members.
- The Javadoc follows the language rules of the project: the code is in English, and French is
  allowed in the documentation. The Javadoc written so far is in English.

## UI conventions

The mockup defines the look: Tailwind via CDN, and the `wacdo` colour palette
(`red #C8281E`, `redDark #9E1B12`, `yellow #F5A623`, `yellowLight #FFD166`, `bg #FFF8EC`,
`surface #FFFFFF`, `dark #2B1810`, `muted #6E5A4F`, `success #4A8B2C`, `danger #D9381E`) with
the `cartoon-border` / `cartoon-shadow` / `cartoon-button` utilities. The Tailwind config and the
CSS live in `templates/fragments/layout.html`; every page reuses that fragment.

### The cards of the listings

A row of a listing is a card, and the card of the listing of the restaurants is the reference:
`bg-white rounded-2xl cartoon-border cartoon-shadow p-5 flex flex-col md:flex-row items-start
md:items-center justify-between gap-4 hover:bg-wacdo-yellowLight hover:-translate-y-0.5
focus:outline-none focus-visible:ring-4 focus-visible:ring-wacdo-yellow transition-all`.

When the row opens a detail screen, **the card is the link**: it carries the `href`, and the name
of the row is plain text — a link inside a link is invalid. The card ends with the **"Voir la
fiche →"** label. The listing of the restaurants and the listing of the collaborators follow it,
and their tests assert the same affordance on both sides.

A row whose only action is an edition carries the **button** instead of the label — a job
position has no detail screen — and it still lights up on hover.

### Filter panels

A filter panel is a `FilterPanel` (in the `views/` package, built by the controller) plus the
`fragments/filter-field.html` fragment, which renders a label, an input and its reset link.
The fragment takes five parameters — the panel, the label, the name, the placeholder and the
focus flag. The restaurant, collaborator and job position screens (stories 3, 10 and 8) reuse
them, and so does the team in post of the restaurant detail (story 5), the sheet of the
collaborator (story 13) and the search of the assignments (story 16).

A criterion that is a **date** uses `fragments/filter-date-field.html`, which is the same field
with a date input. It takes four parameters — the panel, the label, the name and the focus flag
— and keeps the same structure and the same accessibility rules.

A criterion that is a **choice among a list** uses `fragments/filter-select-field.html`, which is
the same field with a select. It takes six parameters — the panel, the label, the name, the
options, the label of the option that drops the criterion and the focus flag. The criterion of
the **function** is one of them: the team in post of the restaurant detail (story 5), the sheet of
the collaborator (story 13) and the search of the assignments (story 16) offer the functions in a
list, and the criterion carries the title of the chosen one.

**The reset actions are plain links — the application has no JavaScript.** Each field shows a
`✕` only when its criterion is applied; clicking it drops that single criterion and keeps the
others. The panel also offers a global "Réinitialiser" link. `FilterPanel` builds those URLs,
because a template cannot express "every criterion except this one" as a query string.

A select carries **no `✕`**: the native arrow of the browser takes the place the link would
occupy on the right of the field, and the first option of the list — "— Toutes les fonctions —" —
drops the criterion.

### Never nest an input inside another element

An `<input>` wrapped in a `<div>` **loses its `textbox` role in the accessibility tree**: screen
readers stop announcing it as a field. This is silent — axe-core and Lighthouse still pass,
because they read the DOM rather than the AX tree. To see it, snapshot the page and look for
`[textbox]`.

So the label, the input and the reset link must be **siblings** inside a single positioned
container. `fragments/filter-field.html` shows the correct structure, and
`RestaurantControllerTests.keepsTheInputOutOfAnyWrapperElement` fails if the input is nested.

### The first field of a form takes the focus

When a form opens, **its first field takes the focus**, so that the user can type without
clicking the field first. The `autofocus` attribute of HTML is enough for that, and the
application has no JavaScript.

The `filter-field` fragment takes the flag as its last parameter (`th:autofocus`), so only the
first field of a panel is focused. A form of its own carries the attribute directly.
`FormAssertions.assertFieldIsFocused` checks it.

### Performance

The application must stay **fast**. Keep pages small and the data exchanged minimal:

- Paginate every list (see `RestaurantController`: `PageRequest` with `PAGE_SIZE = 10`).
- Filter in the database, never in memory, and never load a whole table to count it.
- Fetch only the columns a page displays.

## Testing

`@SpringBootTest` loads the real context, so Flyway migrates and the demo data is seeded during
tests. `RestaurantRepositoryTests` asserts the seed and the three filters.

Add a test next to the class it covers. Use `@MockitoBean` for collaborators (see the Boot 4
table above). Integration tests need no external service: H2 is embedded.

## Git

The repository was initialised with `git init`. Use semantic commit prefixes
(`feat:`, `fix:`, `docs:`, `refactor:`, `test:`, `chore:`) — for example
`feat: add collaborator list with filters`. Branch first and open a merge request.

**Exception — this is a test project**: pushing to `main` is allowed on this repository, it is
only a dev version.

`build/` and `.gradle/` are ignored and must stay that way.
