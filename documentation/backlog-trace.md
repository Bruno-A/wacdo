# Backlog trace — WacDO

Implementation status of the 19 user stories of `documentation/reference/backlog.html`.

Legend: **Done** · **Partial** (part of the acceptance criteria) · **Todo** · **Blocked**
(needs another story first).

| # | Priority | Story | Status | Where |
|---|---|---|---|---|
| 1 | Must Have | Se connecter avec email et mot de passe | **Done** | `configurations/SecurityConfiguration.java`, `services/EmployeeUserDetailsService.java`, `controllers/LoginController.java`, `templates/login.html` |
| 2 | Must Have | Menu principal de navigation | **Done** | `templates/fragments/layout.html`, `views/NavBar.java`, `controllers/NavigationAdvice.java` |
| 3 | Must Have | Liste des restaurants filtrable | **Done** | `controllers/RestaurantController.java`, `services/RestaurantService.java`, `repositories/RestaurantSpecifications.java`, `templates/restaurants/list.html` |
| 4 | Must Have | Créer un restaurant | **Done** | `controllers/RestaurantController.java`, `controllers/RestaurantForm.java`, `services/RestaurantService.java`, `services/DuplicateRestaurantNameException.java`, `repositories/RestaurantSpecifications.java`, `templates/restaurants/list.html`, `templates/restaurants/form.html` |
| 5 | Must Have | Détail d'un restaurant et équipe en poste | **Done** | `controllers/RestaurantController.java`, `services/RestaurantService.java`, `services/RestaurantDetail.java`, `services/RestaurantNotFoundException.java`, `services/AssignmentService.java`, `services/AssignmentSummary.java`, `repositories/AssignmentRepository.java`, `repositories/AssignmentSpecifications.java`, `templates/restaurants/detail.html`, `templates/restaurants/list.html`, `templates/fragments/filter-date-field.html` |
| 6 | Should Have | Modifier un restaurant | **Done** | `controllers/RestaurantController.java`, `controllers/RestaurantForm.java`, `services/RestaurantService.java`, `services/DuplicateRestaurantNameException.java`, `templates/restaurants/detail.html`, `templates/restaurants/form.html` |
| 7 | Must Have | Affecter un collaborateur depuis un restaurant | **Done** | `controllers/AssignmentController.java`, `controllers/AssignmentForm.java`, `services/AssignmentService.java`, `services/EmployeeNotFoundException.java`, `services/MissingStartDateException.java`, `services/StartDateBeforeHireDateException.java`, `services/DuplicateAssignmentException.java`, `services/EmployeeService.java`, `services/JobPositionService.java`, `repositories/EmployeeSpecifications.java`, `models/Employee.java`, `templates/assignments/form.html`, `templates/restaurants/detail.html` |
| 8 | Must Have | Liste des fonctions | **Done** | `controllers/JobPositionController.java`, `services/JobPositionService.java`, `services/JobPositionSummary.java`, `repositories/JobPositionSpecifications.java`, `templates/job-positions/list.html` |
| 9 | Must Have | Créer et éditer une fonction | **Done** | `controllers/JobPositionController.java`, `controllers/JobPositionForm.java`, `services/JobPositionService.java`, `templates/job-positions/form.html` |
| 10 | Must Have | Liste des collaborateurs filtrable | **Done** | `controllers/EmployeeController.java`, `services/EmployeeService.java`, `repositories/EmployeeSpecifications.java`, `templates/employees/list.html` |
| 11 | Should Have | Collaborateurs non affectés | Todo | — |
| 12 | Must Have | Créer un collaborateur | **Done** | `controllers/EmployeeController.java`, `controllers/EmployeeForm.java`, `services/EmployeeService.java`, `services/DuplicateEmployeeEmailException.java`, `repositories/EmployeeSpecifications.java`, `templates/employees/list.html`, `templates/employees/form.html` |
| 13 | Must Have | Détail d'un collaborateur et historique | Todo | — |
| 14 | Must Have | Modifier un collaborateur et l'affecter | Todo | — |
| 15 | Must Have | Modifier une affectation en cours | Todo | — |
| 16 | Should Have | Recherche des affectations | Todo | — |
| 17 | Should Have | Mes affectations | **Done** | `controllers/MyAssignmentController.java`, `services/AssignmentService.java`, `services/MyAssignments.java`, `services/MyAssignmentSummary.java`, `repositories/AssignmentSpecifications.java`, `configurations/CollaboratorPrincipal.java`, `templates/assignments/mine.html` |
| 18 | Should Have | Supprimer logiquement un restaurant | Todo | — |
| 19 | Should Have | Supprimer logiquement un collaborateur | Todo | — |

---

## Detail per story

### 1. Se connecter avec email et mot de passe — Done

`services/EmployeeUserDetailsService.java`, `configurations/SecurityConfiguration.java`,
`configurations/RoleBasedAuthenticationSuccessHandler.java`, `controllers/LoginController.java`
and `templates/login.html`.

Acceptance criteria:

- *Connexion autorisée uniquement si le compte possède un mot de passe valide et n'est pas
  supprimé (`deleted_at IS NULL`)* — done. The service reads the employee with
  `findByEmailAndDeletedAtIsNull` and refuses the ones whose `password` is `NULL`: they are
  staff without access to the application. The password is compared with a
  `BCryptPasswordEncoder`, the same algorithm as the hashes of the `password` column.
- *Redirection vers l'espace d'administration (si `is_admin = true`) ou vers la vue "Mes
  affectations" (si `is_admin = false`)* — done. `RoleBasedAuthenticationSuccessHandler` reads
  the role carried by the authentication and sends an administrator to `/` and a collaborator to
  `/my-assignments`.
- *Message d'erreur clair en cas d'identifiants invalides* — done. Spring Security redirects to
  `/login?error`, where the login page displays *"Email ou mot de passe incorrect. Veuillez
  réessayer."*.

Beyond the criteria: the CSRF protection stays on, the logout is a `POST` on `/logout`, and the
H2 console keeps its own chain in the `dev` profile only.

The screen "Mes affectations" exists since the story 17: a collaborator who logs in lands on it
and reads his assignments and his history.

### 2. Menu principal de navigation — Done

The four sections are in the banner (`templates/fragments/layout.html`): Restaurants,
Collaborateurs, Fonctions, Affectations. The menu **highlights the section of the page being
displayed**, and the *Fonctions* link leads to the job position list.

Acceptance criteria:

- *Le menu affiche les 4 sections* — done, in the order of the mockup. The story 17 adds a
  fifth section, **« Mes affectations »**, which is the screen of the connected collaborator:
  the four sections of the administration are untouched.
- *Ces sections sont masquées et inaccessibles pour un collaborateur non-administrateur* — done.
  Each section of `views/NavBar.java` declares the roles that may reach it, and the menu is
  built with the role of the connected user, read in `configurations/AuthenticatedRole.java`:
  the three administration sections belong to the administrators, the assignments are also open
  to the managers, and a collaborator reaches no section of the administration. The
  authorisation rules of `SecurityConfiguration` forbid them the same way. The section
  « Mes affectations » is open to everybody connected, because the administrator is a manager
  and the manager is a collaborator.
- *Bouton de déconnexion visible* — done. The banner shows a `POST` form on `/logout`, next to
  the email of the connected user (`templates/fragments/layout.html` and
  `controllers/NavigationAdvice.java`). It is a form and not a link: Spring Security only
  accepts a `POST` there, and the CSRF token has to be sent along with it.

Beyond the criteria: the *Affectations* link still leads to a placeholder, and only the
Restaurants, Collaborateurs and Fonctions links point to a real page — the story 16 gives the
assignments their screen.

### 3. Liste des restaurants filtrable — Done

`controllers/RestaurantController.java`, `services/RestaurantService.java`,
`repositories/RestaurantSpecifications.java` and `templates/restaurants/list.html`.

Acceptance criteria:

- *Affichage par défaut des restaurants actifs (`deleted_at IS NULL`)* — done, the
  `notDeleted()` specification is always applied.
- *Formulaire fonctionnel permettant de filtrer par nom, code postal et/ou ville* — done, the
  three filters combine, are case-insensitive, and are applied in the database.
- Beyond the criteria: the list is paginated (10 rows per page), the count comes from the
  same query rather than from a second count over the whole table, and each criterion can be
  removed on its own with a `✕` link, plus a global "Réinitialiser".
  The demo set holds 24 restaurants, so the listing spans three pages and the pagination is
  exercised rather than merely implemented.

The filters and the sort ignore the case **and the accents**: "orleans" finds the restaurants of
Orléans, "chateau" finds "WacDO Angers - Château", and the listing is sorted the French way.
See the section *Case and accent insensitive comparisons* of `documentation/architecture.md`.

### 4. Créer un restaurant — Done

`controllers/RestaurantController.java`, `controllers/RestaurantForm.java`,
`services/RestaurantService.java`, `services/DuplicateRestaurantNameException.java`,
`repositories/RestaurantSpecifications.java`, `templates/restaurants/list.html` and
`templates/restaurants/form.html`.

Acceptance criteria:

- *Bouton "Créer" accessible depuis la liste des restaurants* — done, the listing offers a
  **« + Nouveau restaurant »** button, leading to the creation form of a restaurant.
- *Validation des champs obligatoires (nom, adresse, code postal, ville)* — done, the four
  fields are mandatory (`@NotBlank`), and the French message of the refusal is displayed
  under the field the user left empty.
- *Enregistrement en base avec created_at et updated_at auto-générés* — done, the persistence
  layer fills both technical timestamps on its own.

Beyond the criteria: the form is a plain `RestaurantForm` bound by the controller, the values
are trimmed, and the creation ends with a redirect to the listing — the *Post/Redirect/Get*
pattern — which displays a confirmation message.

The **name of a restaurant is unique**, and the comparison ignores the case and the accents:
"wacdo lille - vieux-lille" is refused when "WacDO Lille - Vieux-Lille" exists, and the
refusal is displayed under the name field, with the values the user typed kept. The rule only
applies to the **active** restaurants: a restaurant that is soft deleted releases its name.

> The uniqueness is checked in the application, with the same folding as the filters: the
> `hasFoldedName` specification compares the folded name. The restaurant table carries no
> `uk_…` constraint, because the rule is about the active rows only — a constraint would
> refuse the name of a closed restaurant forever.

### 5. Détail d'un restaurant et équipe en poste — Done

`controllers/RestaurantController.java`, `services/RestaurantService.java`,
`services/RestaurantDetail.java`, `services/RestaurantNotFoundException.java`,
`services/AssignmentService.java`, `services/AssignmentSummary.java`,
`repositories/AssignmentRepository.java`, `repositories/AssignmentSpecifications.java`,
`templates/restaurants/detail.html`, `templates/restaurants/list.html` and
`templates/fragments/filter-date-field.html`.

Acceptance criteria:

- *Affiche les coordonnées complètes du restaurant* — done. The screen `/restaurants/{id}` shows
  the name, the address, the postal code and the city, and the technical timestamps of the row
  (*Créé le* and *Modifié le*). Every restaurant of the listing is a link: clicking it opens its
  detail.
- *Liste uniquement les collaborateurs ayant une affectation active (`end_date IS NULL`) dans ce
  restaurant* — done. The team comes from `AssignmentService`, which keeps the assignments that
  have no end date, and the ones of a collaborator who has not left the company.
- *Liste filtrable par poste, nom de collaborateur et date de début* — done. The panel of the
  team filters by job position, by collaborator name — the last name and the first name — and by
  start date. The criteria combine, each one can be dropped on its own, and the team is
  paginated.

Beyond the criteria: the detail has its own read model, `RestaurantDetail`, which carries the
coordinates and the timestamps, while the listing keeps its own `RestaurantSummary`: the two
screens do not share their data. A restaurant that is **soft deleted** has no screen: the service
raises `RestaurantNotFoundException` and the controller answers `404` with the French error page,
exactly like the functions do. The section *Restaurants* stays highlighted in the banner, the
detail being a sub-page of the listing.

The rules of the assignments live in their own service, `AssignmentService`, and not in the
service of the restaurants: the stories 13 and 16 need them too. The collaborator and the job
position are **fetched with the assignment**, so the page does not run a query per row, and the
read model `AssignmentSummary` is flat, so the template never follows a lazy association.

> The demo rows are inserted with plain SQL, so the persistence layer does not manage their audit
> timestamps: `data-dev.sql` fills `created_at` and `updated_at` itself. The application fills
> them on its own for every row it creates.

> The date criterion is a date input, which needs its own fragment:
> `fragments/filter-date-field.html` is the same field as `fragments/filter-field.html`, with a
> date input. It keeps the same structure — the label, the input and the reset link are siblings
> — and the same accessibility rules.

### 6. Modifier un restaurant — Done

`controllers/RestaurantController.java`, `controllers/RestaurantForm.java`,
`services/RestaurantService.java`, `services/DuplicateRestaurantNameException.java`,
`templates/restaurants/detail.html` and `templates/restaurants/form.html`.

Acceptance criteria:

- *Bouton "Modifier" sur la vue détail* — done. The detail of a restaurant carries a
  **« ✏️ Modifier »** button, which opens the form of that restaurant.
- *Édition et validation des champs du restaurant avec mise à jour de updated_at* — done. The
  form holds the four fields of the restaurant — name, address, postal code and city — and they
  are mandatory. The technical update timestamp of the row is refreshed by the persistence
  layer, as the creation already does.

Beyond the criteria: the form of the creation and the form of the edition are the same screen:
the controller tells it, through the `editing` model attribute, which one it is, and which URL
it posts to. The name of a restaurant stays unique, and the comparison still ignores the case
and the accents — a restaurant may keep its own name, and the name of another restaurant is
refused with the reason under the field.

The edition ends with the *Post/Redirect/Get* pattern, and the browser is sent back to the
restaurant, whose detail shows the new coordinates and confirms the change.

### 7. Affecter un collaborateur depuis un restaurant — Done

`controllers/AssignmentController.java`, `controllers/AssignmentForm.java`,
`services/AssignmentService.java`, `services/EmployeeNotFoundException.java`,
`services/MissingStartDateException.java`, `services/StartDateBeforeHireDateException.java`,
`services/EmployeeService.java`, `services/JobPositionService.java`,
`templates/assignments/form.html` and `templates/restaurants/detail.html`.

Acceptance criteria:

- *Sélection d'un collaborateur actif, d'une fonction et d'une date de début* — done. The form
  offers the active collaborators — the ones who have not left the company — the job positions
  and the start date, and the three fields are mandatory.
- *Le restaurant courant est pré-sélectionné* — done. The restaurant is the one of the path,
  `/restaurants/{id}/assignments/new`: it is displayed on the form, it cannot be changed, and
  the assignment is created in that restaurant.
- *L'affectation apparaît dans les postes en cours du restaurant* — done. The creation ends with
  a redirect to the restaurant, whose *Équipe en poste* holds the new assignment.

Beyond the criteria: the rules live in `services/AssignmentService.java`, which refuses an
unknown or a soft deleted restaurant, an unknown or a soft deleted collaborator, an unknown job
position, and a start date that precedes the hire date of the collaborator. The refusal is a
domain exception, and the controller puts it under the field it concerns. A collaborator may
hold several assignments at the same time, in **different** restaurants: the administrator
organises the team the way he wants.

A collaborator is **in post in a restaurant once**: a second assignment in the same restaurant is
refused, with the `DuplicateAssignmentException` — « Le collaborateur « LAITUE Alice » a déjà une
affectation en poste dans le restaurant « WacDO Bordeaux - Lac ». » Only the assignments that
are still running count, so a rotation — a collaborator who left the restaurant and came back —
stays valid. The collaborators who are already in post in the restaurant are **not proposed** in
the list of the form either, and the query that builds it is an anti-join whose conditions sit
in the `ON` clause of the join.

The list of the collaborators carries their **hire date** — « DURAND Camille — embauche le
15/03/2021 » — and the refusal of a start date that precedes it names the collaborator and
gives his hire date: « La date de début ne peut pas précéder la date d'embauche de PATATE
Pierre : 10/01/2026. » The administrator reads the reason of the refusal without having to look
for it in the list.

> The paths are in English and the interface is in French: the screen is
> `/restaurants/{id}/assignments/new`, and it displays *Collaborateur*, *Fonction* and
> *Date de début*. The entry point is the **« + Affecter un collaborateur »** button of the
> *Équipe en poste* card of the restaurant.

### 8. Liste des fonctions — Done

`controllers/JobPositionController.java`, `services/JobPositionService.java`,
`services/JobPositionSummary.java`, `repositories/JobPositionSpecifications.java` and
`templates/job-positions/list.html`.

Acceptance criteria:

- *Affichage de la liste complète des intitulés de postes (ex: équipier polyvalent, manager)* —
  done, the listing shows the title of every job position, ten per page like the two other
  listings.

Beyond the criteria: the listing is filtered by title, the filter and the sort ignore the case
**and the accents** — "equipier" finds "Équipier polyvalent", and "Équipier polyvalent" comes
before "Manager de Restaurant". The panel is the very same `FilterPanel` and
`fragments/filter-field.html` as the two other screens, and the *Fonctions* link of the banner
now leads to this page.

The entry points were wired as well: the *Fonctions* link of the banner and the *Fonctions*
button of the home page lead to the listing.

> The accents are folded by the database, with the `translate` function that H2 and PostgreSQL
> both implement, and by the Java side for the searched value. The same folding applies to the
> two other listings. See `repositories/FrenchText.java` and the section *Case and accent
> insensitive comparisons* of `documentation/architecture.md`.

### 9. Créer et éditer une fonction — Done

`controllers/JobPositionController.java`, `controllers/JobPositionForm.java`,
`services/JobPositionService.java`, `services/DuplicateJobPositionTitleException.java`,
`services/JobPositionNotFoundException.java`, `repositories/JobPositionSpecifications.java`,
`templates/job-positions/list.html` and `templates/job-positions/form.html`.

Acceptance criteria:

- *Bouton de création et bouton d'édition sur chaque fonction* — done, the listing offers a
  **« + Nouvelle fonction »** button, and every card carries a **« Modifier »** button leading to
  the edition form of that job position.
- *Champ title obligatoire et unique* — done, the title is mandatory (`@NotBlank`) and unique.
  The uniqueness **ignores the case and the accents**: "equipier polyvalent" is refused when
  "Équipier polyvalent" exists, and the refusal is displayed under the field, with the title
  the user typed kept.
- *Mise à jour de updated_at lors de l'édition* — done, the persistence layer refreshes the
  technical update timestamp of the row on every edition.

Beyond the criteria: the form is a plain `JobPositionForm` bound by the controller, the
validation messages are French, and the creation and the edition end with a redirect to the
listing — the *Post/Redirect/Get* pattern — which displays a confirmation message. The
titles are trimmed, and an unknown identifier answers `404` with a French error page
(`templates/error/404.html`).

> The uniqueness is checked in the database, with the same folding as the filters: the
> `hasFoldedTitle` specification compares the folded title, so the check behaves the same on
> H2 and on PostgreSQL. The `uk_job_position_title` constraint remains the last line of
> defence.

### 10. Liste des collaborateurs filtrable — Done

`controllers/EmployeeController.java`, `services/EmployeeService.java`,
`repositories/EmployeeSpecifications.java` and `templates/employees/list.html`.

Acceptance criteria:

- *Affichage par défaut des collaborateurs actifs (`deleted_at IS NULL`)* — done, the
  `notDeleted()` specification is always applied.
- *Formulaire de recherche multi-critères (nom, prénom, email) opérationnel* — done, the three
  criteria combine, are case-insensitive, and are applied in the database.

Beyond the criteria: the listing is paginated (10 rows per page), each criterion can be removed
on its own with a `✕` link, plus a global "Réinitialiser", and the panel is the very same
`FilterPanel` and `fragments/filter-field.html` as the restaurant screen. The demo set holds 14
collaborators, so the listing spans two pages and the pagination is exercised rather than merely
implemented.

The filters and the sort ignore the case **and the accents**: "chloe" finds Chloé GIRARD, and
the listing is sorted by last name, the French way.

The three separate criteria of the backlog were preferred over the single "Recherche globale"
field of the mockup: the acceptance criteria are the contract, and the mockup is the reference
for the layout and the wording. The lines of the mockup that show the restaurant, the job
position and the assignment of a collaborator need the join of the stories 5, 11 and 13; they
are not on this screen yet.

### 11. Collaborateurs non affectés — Todo

Needs the sub-query returning the active collaborators with no active assignment
(`end_date IS NULL`). The "non affecté" status is visible in the mockup as a distinct badge.

### 12. Créer un collaborateur — Done

`controllers/EmployeeController.java`, `controllers/EmployeeForm.java`,
`services/EmployeeService.java`, `services/DuplicateEmployeeEmailException.java`,
`repositories/EmployeeSpecifications.java`, `templates/employees/list.html` and
`templates/employees/form.html`.

Acceptance criteria:

- *Validation des champs obligatoires (nom, prénom, email unique, date d'embauche)* — done,
  the four fields are mandatory (`@NotBlank`, `@NotNull`), the email is checked with `@Email`,
  and it is unique among the **active** collaborators: the comparison ignores the case and the
  accents, so "RONALD.MCROY@WACDO.FR" is refused when "ronald.mcroy@wacdo.fr" exists. The
  refusal is displayed under the email field.
- *Possibilité de définir un mot de passe (haché en base) pour activer son compte
  collaborateur* — done, the password is optional and **hashed with BCrypt** by the service
  before it is stored. A blank password means that the collaborator has no access to the
  application, which is the case of the staff of the demo set (`password IS NULL`).
- *Possibilité de cocher is_admin pour lui donner les droits d'administration* — done, the
  form carries an **Administrateur** checkbox. The form binder knows the property as `admin`,
  and not as `isAdmin`.

Beyond the criteria: the hire date is **pre-filled with the current date**, and stays
editable; the values are trimmed; and the creation ends with a redirect to the listing — the
*Post/Redirect/Get* pattern — which displays a confirmation message.

The **last name is stored in upper case** ("Durand" becomes "DURAND"), so that the last name is
told apart from the first name at a glance. The rule belongs to the service, which stores the
name as it is written on the form, with the accents kept ("Éloïse" → "ÉLOÏSE"). The form tells
the user about it, under the field. The filters and the sorts ignore the case, so searching
"durand" still finds "DURAND".

An **administrator has to have a password**: he reaches the administration screens, and only an
authenticated user reaches them, so an administrator without a password would have no account to
connect with. The rule is applied by the service, which raises `MissingAdminPasswordException`,
and the refusal is displayed under the password field. A collaborator who is not an
administrator may have no password at all — that is the case of the staff of the demo set
(`password IS NULL`).

> The password field cannot be cleared with a cross for the time being: the application has no
> JavaScript, so a cross cannot appear according to the content of the field, and a plain link
> would lose the values already typed. The field is cleared with the keyboard (`Ctrl+A`, then
> `Suppr`).

> The uniqueness of the email is **applied by the application and not by the database**: the
> `uk_employee_email` constraint has been dropped by the migration
> `V2__drop_employee_email_constraint.sql`, because the rule only applies to the active
> collaborators. A constraint would have refused the email of a collaborator who left the
> company, when the rule says it can be given to a new one. The `hasFoldedEmail`
> specification compares the folded email, exactly like the filters do.

### 13. Détail d'un collaborateur et historique — Todo

Needs the separation between the active assignments and the history, with the filters on job
position and start date.

### 14. Modifier un collaborateur et l'affecter — Todo

Needs the form including the password and admin role, plus the creation of a new assignment.

### 15. Modifier une affectation en cours — Todo

Setting `end_date` closes the assignment and moves it to the history — the rule is already
expressed by `Assignment.isActive()`.

### 16. Recherche des affectations — Todo

Needs a dedicated page with the combinable filters: job position, start and end date period,
city and restaurant.

This is the first screen that combines several entities, so it is also the first one that
needs a **join**: the filters span the assignment, the restaurant, the job position and the
employee. The service layer will either use a specification joining the four tables, or a
projection returning a flat read model. Rendering the entities directly would drag the lazy
associations into the template, which `spring.jpa.open-in-view=false` forbids.

### 17. Mes affectations — Done

`controllers/MyAssignmentController.java`, `services/AssignmentService.java`,
`services/MyAssignments.java`, `services/MyAssignmentSummary.java`,
`repositories/AssignmentSpecifications.java`, `configurations/CollaboratorPrincipal.java` and
`templates/assignments/mine.html`.

Acceptance criteria:

- *Accessible dès la connexion pour un collaborateur disposant d'un compte* — done. The landing
  page of the role `COLLAB` is already `/my-assignments`, and the screen answers `200`: the
  `404` that the story 1 left behind is gone.
- *Affiche uniquement les affectations (actives et passées) liées au collaborateur connecté
  (lecture seule)* — done. The screen shows two sections: the assignments that are still
  running and the ones that ended, which are the history of the collaborator. It is read-only:
  no button changes an assignment.
- *Aucun accès aux données des autres collaborateurs ni aux menus d'administration* — done. The
  collaborator comes from the session, which holds his identifier
  (`configurations/CollaboratorPrincipal.java`), and nothing in the request can ask for the
  assignments of somebody else. The menu offers a collaborator the section « Mes affectations »
  and no section of the administration.

Beyond the criteria: the identifier of the connected collaborator comes from the principal of
Spring Security rather than from his email, which is the name of the connection and not a stable
key. The principal is built by `services/EmployeeUserDetailsService.java`.

> The principal lives in the session: a role that changes during a session is not seen until
> the next connection. The role does not change for the time being — it would need a migration
> of the `employee` table — and the name of the collaborator is deliberately **not** in the
> principal, because it changes and the session would keep the old one.

### 18. Supprimer logiquement un restaurant — Todo

Needs the rule "no active assignment attached". The soft-delete mechanism itself already
exists: set `deleted_at`, and the restaurant disappears from the active lists while staying
visible in the assignment history.

### 19. Supprimer logiquement un collaborateur — Todo

Same mechanism, with the same blocking rule. The `deleted_at IS NULL` check on login is
already part of the plan for story 1.

---

## Foundations already in place

Beyond the screens, these support almost every story and are already done:

| Foundation | Benefit for the remaining stories |
|---|---|
| `V1__baseline.sql` | The four tables with their constraints and indexes already exist |
| `deleted_at` on `employee` and `restaurant` | Soft deletion, and the "active" filter the stories 3, 10, 11, 18 and 19 rely on |
| `end_date IS NULL` = active assignment | The definition used by stories 5, 7, 11, 15, 18 and 19 |
| `updated_at` / `created_at` maintained by Hibernate | The acceptance criteria of stories 4, 6, 9, 12, 14, 18 and 19 |
| `is_admin` on `employee` | The role separation of stories 1, 2 and 17 |
| `uk_employee_email`, `uk_job_position_title` | The uniqueness rules of stories 9 and 12 |
| `EmployeeRepository` + `EmployeeSpecifications` | The persistence layer of the collaborators, used by story 10 and ready for story 11 |
| `AssignmentRepository` + `AssignmentSpecifications` + `AssignmentService` | The persistence layer and the rules of the assignments, used by story 5 and ready for stories 13 and 16 |
| `RestaurantSpecifications` | The pattern copied by `EmployeeSpecifications` and `JobPositionSpecifications`, and still to be copied for story 16 |
| `FrenchText` | The folding of the French accents, applied by the database and by the Java side, for every filter and every sort that ignores the case and the accents |
| `FilterPanel` + `fragments/filter-field.html` | The reusable filter panel with per-field and global reset, used by stories 3 and 10, to copy for story 16 |
| The three-layer split (`controllers` → `services` → `repositories`) | Where the rules of stories 4, 6, 12, 14, 15, 18 and 19 must be written |
| `RestaurantService` / `EmployeeService` and their read models | The pattern to copy for every other screen: a service returning a read model |
| `JobPositionForm` + the write flow of story 9 | The pattern to copy for the forms of stories 4, 12 and 14: a form object, a domain exception, a field error |
| Pagination on the restaurant and collaborator lists | The pattern to copy for every other list |
| `LikePattern` | The escaping of the wildcards a searched value may contain, for every filter of every screen |
| French interface and Tailwind layout fragment | The look to reuse on every new screen |
| Docker Compose reference | The deployment path, already tested |
