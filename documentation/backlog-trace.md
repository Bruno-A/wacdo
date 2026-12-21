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
| 11 | Should Have | Collaborateurs non affectés | **Done** | `controllers/EmployeeController.java`, `services/EmployeeService.java`, `repositories/EmployeeSpecifications.java`, `views/FilterPanel.java`, `templates/employees/list.html` |
| 12 | Must Have | Créer un collaborateur | **Done** | `controllers/EmployeeController.java`, `controllers/EmployeeForm.java`, `services/EmployeeService.java`, `services/DuplicateEmployeeEmailException.java`, `repositories/EmployeeSpecifications.java`, `templates/employees/list.html`, `templates/employees/form.html` |
| 13 | Must Have | Détail d'un collaborateur et historique | **Done** | `controllers/EmployeeController.java`, `services/EmployeeService.java`, `services/EmployeeDetail.java`, `services/AssignmentService.java`, `services/CollaboratorAssignments.java`, `services/CollaboratorAssignmentSummary.java`, `repositories/AssignmentSpecifications.java`, `templates/employees/detail.html`, `templates/employees/list.html` |
| 14 | Must Have | Modifier un collaborateur et l'affecter | **Done** | `controllers/EmployeeController.java`, `controllers/EmployeeForm.java`, `services/EmployeeService.java`, `services/EmployeeDetail.java`, `services/HireDateAfterFirstAssignmentException.java`, `services/DuplicateEmployeeEmailException.java`, `services/MissingAdminPasswordException.java`, `services/AssignmentService.java`, `services/RestaurantService.java`, `controllers/EmployeeAssignmentController.java`, `controllers/EmployeeAssignmentForm.java`, `repositories/EmployeeSpecifications.java`, `repositories/AssignmentSpecifications.java`, `templates/employees/form.html`, `templates/employees/detail.html`, `templates/assignments/new.html` |
| 15 | Must Have | Modifier une affectation en cours | **Done** | `controllers/EmployeeAssignmentController.java`, `controllers/AssignmentEditForm.java`, `services/AssignmentService.java`, `services/EndDateBeforeStartDateException.java`, `templates/assignments/edit.html`, `templates/employees/detail.html` |
| 16 | Should Have | Recherche des affectations | **Done** | `controllers/AssignmentSearchController.java`, `services/AssignmentService.java`, `services/NetworkAssignmentSummary.java`, `repositories/AssignmentSpecifications.java`, `views/FilterPanel.java`, `views/FilterDates.java`, `views/NavBar.java`, `templates/assignments/search.html` |
| 17 | Should Have | Mes affectations | **Done** | `controllers/MyAssignmentController.java`, `services/AssignmentService.java`, `services/CollaboratorAssignments.java`, `services/CollaboratorAssignmentSummary.java`, `repositories/AssignmentSpecifications.java`, `configurations/CollaboratorPrincipal.java`, `templates/assignments/mine.html` |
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

Beyond the criteria: the *Affectations* link leads to the search of the assignments of the
network — the screen of the story 16 — and every section of the menu points to a real page.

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
  detail. The **card is the link** — the whole card, that lights up on hover and that ends with
  the label *Voir la fiche →* — and it is the pattern the listing of the collaborators copies.
- *Liste uniquement les collaborateurs ayant une affectation active (`end_date IS NULL`) dans ce
  restaurant* — done. The team comes from `AssignmentService`, which keeps the assignments that
  are not over on the current day — the ones that are running, and the ones that have not
  started yet — and the ones of a collaborator who has not left the company. The formula of the
  backlog reads `end_date IS NULL`; it is read as *the assignment has not ended yet*, which is
  the same thing as long as no assignment starts in the future. The distinction matters since
  the story 11: see the section *The three states of an assignment* of
  `documentation/architecture.md`.
- *Liste filtrable par poste, nom de collaborateur et date de début* — done. The panel of the
  team filters by function, by collaborator name — the last name and the first name — and by
  start date. The criteria combine, each one can be dropped on its own, and the team is
  paginated. The criterion of the function is a **choice among the functions**: the panel offers
  them in a list, and the criterion carries the title of the chosen one.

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

A collaborator **cannot be twice in the same team on the same day**: a second assignment in the
same restaurant whose period overlaps the first one is refused, with the
`DuplicateAssignmentException` — « Le collaborateur « LAITUE Alice » a déjà une affectation dans le
restaurant « WacDO Bordeaux - Lac » sur cette période. » Two assignments whose periods do not
overlap are a rotation, and a rotation stays valid: the collaborator leaves the restaurant and
comes back. The collaborators who hold the restaurant are **not proposed** in the list of the form
either, and the query that builds it is an anti-join whose conditions sit in the `ON` clause of
the join.

> The rule is the **overlap of the periods**, and not the presence of an open assignment: a
> collaborator whose assignment ends on the 28th of February may be posted again on the 1st of
> March, and the application accepts the rotation. It is the story 15 that makes it possible to
> close an assignment in advance.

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
`FilterPanel` and `fragments/filter-field.html` as the restaurant screen. The demo set holds 15
collaborators, so the listing spans two pages and the pagination is exercised rather than merely
implemented.

The filters and the sort ignore the case **and the accents**: "chloe" finds Chloé GIRARD, and
the listing is sorted by last name, the French way.

The three separate criteria of the backlog were preferred over the single "Recherche globale"
field of the mockup: the acceptance criteria are the contract, and the mockup is the reference
for the layout and the wording. The lines of the mockup that show the restaurant, the job
position and the assignment of a collaborator need the join of the stories 5, 11 and 13; they
are not on this screen yet.

### 11. Collaborateurs non affectés — Done

`controllers/EmployeeController.java`, `services/EmployeeService.java`,
`repositories/EmployeeSpecifications.java`, `views/FilterPanel.java` and
`templates/employees/list.html`.

Acceptance criteria:

- *Bouton dédié « Collaborateurs non affectés » sur la vue liste* — done. The listing carries a
  group of two links, **« Tous les collaborateurs »** and **« Collaborateurs disponibles »**, on
  the right of the section header. The second one is the dedicated button: it is a plain link
  towards `/employees?available=true`, because the application has no JavaScript. The other
  criteria are kept by the link, and the link that drops the availability is the one of the
  first button.
- *Retourne uniquement les collaborateurs actifs n'ayant aucune affectation en cours
  (`end_date IS NULL`)* — done, with the criterion read as the availability of the collaborator.
  A collaborator is **available** when no assignment of his is **running** on the current day, and
  an assignment runs when it has started and it has not ended yet. The three cases of the rule
  are therefore covered: a collaborator who has no assignment at all is available, a collaborator
  whose assignments have not started yet is available, and a collaborator whose assignments are
  all over is available.

Beyond the criteria: the availability is a **criterion of the listing** like the other ones, so
it combines with the name, the first name and the email, and the pagination still works. The
listing of the available collaborators shows the badge **🟡 Disponible** instead of the badge
**🟢 Actif**, which tells the administrator at a glance that the collaborator has no team yet.

> The button is named « Collaborateurs disponibles » rather than « Collaborateurs non affectés »:
> a collaborator with a rotation prepared for next month is not in post, and he is not
> "non affecté" either — he is available. The mockup already carried the two words: *« Non
> affecté / Dispo 🟡 »*.
>
> The query is an **anti-join**, and the conditions sit in the `ON` clause of the join:
>
> ```sql
> FROM employee e
> LEFT JOIN assignment a ON a.employee_id = e.id
>                       AND a.start_date <= :today
>                       AND (a.end_date IS NULL OR a.end_date >= :today)
> WHERE a.id IS NULL AND e.deleted_at IS NULL
> ```
>
> The `WHERE` clause would be a bug: an assignment that ends in the future still holds the
> collaborator, and the version that reads it as a running assignment would hide him from the
> listing. See the section *The three states of an assignment* of `documentation/architecture.md`.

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

### 13. Détail d'un collaborateur et historique — Done

`controllers/EmployeeController.java`, `services/EmployeeService.java`,
`services/EmployeeDetail.java`, `services/AssignmentService.java`,
`services/CollaboratorAssignments.java`, `services/CollaboratorAssignmentSummary.java`,
`repositories/AssignmentSpecifications.java`, `templates/employees/detail.html` and
`templates/employees/list.html`.

Acceptance criteria:

- *Vue détaillée accessible au clic sur la liste* — done. The sheet is served by
  `GET /employees/{id}`, and the **card of the collaborator is a link** in the listing, like the
  card of a restaurant: the whole card lights up on hover and ends with the label
  *Voir la fiche →*. The name is plain text, a link inside a link being invalid. The sheet
  displays his email, his hire date, his rights and his technical timestamps.
- *Séparation claire entre affectation(s) en cours et historique* — done. The sheet holds three
  sections: **Affectations à venir**, **Affectations en cours** and **Historique**. The first two
  are the assignments that are not over, the third one is the past of the collaborator, and it is
  the only one that is paginated.
- *Filtres par poste et par date de début d'affectation fonctionnels* — done. The panel holds two
  criteria, and they filter the three sections at once: **Fonction**, the function the
  administrator picks in the list of the panel, and **Depuis le**, the assignments that started on
  that day or after. The two criteria combine, and an empty criterion is ignored.

Beyond the criteria: the sheet is the **entry point of the edition of an assignment** (story 15),
and it carries a **Modifier** button on every assignment that is not over — the ones that are
running and the ones that are coming. The history is read-only: the button is not there.

The collaborator comes from the **path of the screen**, and nothing in the request can ask for
the sheet of somebody else. The screen answers `404` when the identifier carries nobody: the
service raises `EmployeeNotFoundException`, and the controller turns it into the error page.

A collaborator who has left the company has **no sheet**, like a restaurant that has left the
network: he does not show up in the listings any more, and his history stays in the assignments,
which the administrator reads from the restaurant.

> The three sections are the three **states of an assignment**, derived from its dates and from
> the day it is read on: the planned ones, the running ones and the ended ones. The screen of
> the own assignments (story 17) holds the same three sections, and both screens share the same
> read model — `CollaboratorAssignments` and `CollaboratorAssignmentSummary`. See the section
> *The three states of an assignment* of `documentation/architecture.md`.

### 14. Modifier un collaborateur et l'affecter — Done

`controllers/EmployeeController.java`, `controllers/EmployeeForm.java`,
`services/EmployeeService.java`, `services/EmployeeDetail.java`,
`services/HireDateAfterFirstAssignmentException.java`,
`services/DuplicateEmployeeEmailException.java`, `services/MissingAdminPasswordException.java`,
`services/AssignmentService.java`, `services/RestaurantService.java`,
`controllers/EmployeeAssignmentController.java`, `controllers/EmployeeAssignmentForm.java`,
`repositories/EmployeeSpecifications.java`, `repositories/AssignmentSpecifications.java`,
`templates/employees/form.html`, `templates/employees/detail.html` and
`templates/assignments/new.html`.

Acceptance criteria:

- *Vérification des champs obligatoires (nom, prénom, email, date d'embauche) et gestion du mot
  de passe / rôle admin* — done. The form is served by `GET /employees/{id}/edit`, and it holds
  the values the collaborator carries, so that the administrator edits what is there and not
  what he remembers of it. The four fields are mandatory (`@NotBlank`, `@NotNull`), the email is
  checked with `@Email`, and it stays **unique among the active collaborators**: the comparison
  ignores the case and the accents, and it leaves the collaborator himself aside, so he keeps
  his own email. The **admin** is a checkbox, and the form binder knows the property as `admin`,
  and not as `isAdmin`. The **password** is optional, and it is **hashed with BCrypt** when it
  is given.
- *Formulaire permettant de créer une nouvelle affectation (restaurant, poste, date de début)* —
  done. The form is served by `GET /employees/{id}/assignments/new`, and it is the mirror of
  the form of the story 7: the **restaurant** is chosen instead of the collaborator, and the
  **collaborator is displayed** — he comes from the path of the screen, and nothing in the
  request can assign somebody else. The rules are the ones of the story 7: the restaurant has
  to be active, the job position has to exist, the start date is mandatory and cannot precede
  the hire date, and the collaborator cannot be twice in the same team on the same day.

Beyond the criteria: the two forms are **two screens and two writes**, not one. The profile is
edited on one screen, and the assignment is created on another: a failure of one of them never
leaves the other half-done. The browser comes back to the sheet of the collaborator in both
cases.

A **blank password keeps the current one** at the edition: the administrator edits the profile
of a collaborator without touching his access, and he does not have to type the password again.
A collaborator without a password still has none — the blank field means "unchanged", and not
"removed". An administrator still needs a password: the refusal happens when he has neither a
new one nor an old one.

The **hire date is editable, with a guard**: it cannot be moved after the start of the first
assignment of the collaborator. A collaborator cannot be in post before the day he joined the
company, and the two dates would tell two different stories about the same career. The refusal
names the date that blocks the edition. The guard compares the **first** assignment — the one
that started the earliest — and it accepts the equality: a collaborator hired on the day his
first assignment starts is a valid beginning.

> The **session** does not follow the edition: the principal holds the role and the email of the
> connected collaborator, and it lives until the next connection. An administrator who removes
> his own rights, or who changes his own email, keeps them until he connects again.

> The **mutation** is two gestures: the new assignment is created, and the previous one is
> closed with the *Modifier* button of the sheet (story 15). The form of the new assignment does
> not close anything: it carries the restaurant, the job position and the start date, and
> nothing else.

### 15. Modifier une affectation en cours — Done

`controllers/EmployeeAssignmentController.java`, `controllers/AssignmentEditForm.java`,
`services/AssignmentService.java`, `services/EndDateBeforeStartDateException.java` and
`templates/assignments/edit.html`.

Acceptance criteria:

- *Seules les affectations en cours sont éditables depuis la fiche collaborateur* — done. Only
  the assignments that are not over are editable: the service refuses the others with a
  `ClosedAssignmentException`, and the screen answers `404`. The **entry point** is the sheet of
  the collaborator (story 13): the **Modifier** button is offered on the assignments that are
  running and on the ones that are coming, and never on the history.
- *L'ajout d'une date de fin (`end_date`) bascule l'affectation dans l'historique* — done. The
  end date closes the assignment, and the assignment leaves the team of the restaurant and the
  current assignments of the collaborator: it becomes history.

Beyond the criteria: the form edits the **job position**, the **start date** and the **end
date**. The collaborator and the restaurant are not fields of the form: they belong to the
assignment, and they cannot be changed by the request. The end date is the **last day the
collaborator works**, and it cannot precede the start date — the service refuses it with an
`EndDateBeforeStartDateException`, and the reason is displayed under the field.

The end date may be **in the future**, and that is the point of the story: the administrator
closes an assignment on the 28th of February, and posts the collaborator again on the 1st of
March. The two assignments do not overlap, and the rule of the story 7 accepts the rotation. It
is the capability that `end_date IS NULL` could not express: an assignment that ends in the
future holds its collaborator until that day.

The **Annuler** button and the redirection after the edition both go back to the **sheet of the
collaborator**: the screen is reached from there, and it comes back there.

> The dates of the assignment are the only thing that the edition changes, and they are the
> only thing the service reasons about: the state of an assignment is derived from its two dates
> and from the day it is read on. See the section *The three states of an assignment* of
> `documentation/architecture.md`.

### 16. Recherche des affectations — Done

`controllers/AssignmentSearchController.java`, `services/AssignmentService.java`,
`services/NetworkAssignmentSummary.java`, `repositories/AssignmentSpecifications.java`,
`views/FilterPanel.java`, `views/FilterDates.java`, `views/NavBar.java` and
`templates/assignments/search.html`.

Acceptance criteria:

- *Page dédiée listant toutes les affectations* — done. The screen `/affectations` lists every
  assignment of the chain, whatever its state: the ones that have not started yet, the ones
  that are running and the ones that are over. It is read-only — the collaborator and the
  restaurant of a row open their sheet, and nothing changes an assignment from here.
- *Filtres combinables par fonction, période (début/fin), ville et restaurant* — done. The five
  criteria sit in one panel, they combine, and each of them can be dropped on its own with a
  `✕` link, plus a global "Réinitialiser". The criterion of the function is the exception: it
  is a choice among the functions, and the first option of the list drops it.

Beyond the criteria: the listing is paginated (10 rows per page) and sorted by the start date,
the most recent one first — the identifier breaks the ties, so that a row never changes from
one page to the next. The two texts — the city and the restaurant — ignore the case and the
accents, like every other filter of the application, and the function is compared with the exact
title of the chosen one.

Beyond the criteria, the panel holds a **sixth criterion, the collaborator**. It is the one
the story does not name, and it is the one the administrator uses the most: the screen is the
**only** place where the assignments of a person can be read **across the whole chain** — the
team of a restaurant filters on a collaborator but inside one establishment, and the sheet of
a collaborator shows one person without a filter. The criterion reuses the specification of the
story 5, `employeeNameContains`, which looks at the last name and at the first name, ignoring
the case and the accents.

The two dates bound the period: **« Depuis le »** keeps the assignments that started on that
day or later, and **« Jusqu’au »** keeps the assignments that ended on that day or before. An
assignment without an end date has not ended yet, and the second criterion leaves it out.

The assignments of a collaborator or of a restaurant that has left the company stay visible:
they are the history of the network, and the stories 18 and 19 keep them there.

This is the third point of view on an assignment, next to the team of a restaurant and to the
sheet of a collaborator, and it has its own read model: `NetworkAssignmentSummary` carries both
sides of the assignment — the collaborator and the restaurant with its city — because a
transversal view has to tell who works where.

### 17. Mes affectations — Done

`controllers/MyAssignmentController.java`, `services/AssignmentService.java`,
`services/CollaboratorAssignments.java`, `services/CollaboratorAssignmentSummary.java`,
`repositories/AssignmentSpecifications.java`, `configurations/CollaboratorPrincipal.java` and
`templates/assignments/mine.html`.

Acceptance criteria:

- *Accessible dès la connexion pour un collaborateur disposant d'un compte* — done. The landing
  page of the role `COLLAB` is already `/my-assignments`, and the screen answers `200`: the
  `404` that the story 1 left behind is gone.
- *Affiche uniquement les affectations (actives et passées) liées au collaborateur connecté
  (lecture seule)* — done. The screen shows three sections: the assignments that are **à venir**
  — the ones that have not started yet —, the ones that are **en cours**, and the ones that are
  **over**, which are the history of the collaborator. It is read-only: no button changes an
  assignment.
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

The blocking rule is now written: a restaurant holds its team as long as one of its assignments
is **not over** — the ones that are running, and the ones that have not started yet. An
assignment that ends in the future still holds the restaurant, and its deletion is refused until
that day.

### 19. Supprimer logiquement un collaborateur — Todo

Same mechanism, with the same blocking rule. The `deleted_at IS NULL` check on login is
already part of the plan for story 1.

The blocking rule is the same as the one of the story 18: a collaborator holds his post as long
as one of his assignments is **not over**, and his deletion is refused until the day the last
of them ends.

---

## Foundations already in place

Beyond the screens, these support almost every story and are already done:

| Foundation | Benefit for the remaining stories |
|---|---|
| `V1__baseline.sql` | The four tables with their constraints and indexes already exist |
| `deleted_at` on `employee` and `restaurant` | Soft deletion, and the "active" filter the stories 3, 10, 11, 18 and 19 rely on |
| The three states of an assignment | The state is derived from the dates of the assignment and from the current day: the stories 5, 7, 11, 15, 17, 18 and 19 all read it |
| `updated_at` / `created_at` maintained by Hibernate | The acceptance criteria of stories 4, 6, 9, 12, 14, 18 and 19 |
| `is_admin` on `employee` | The role separation of stories 1, 2 and 17 |
| `uk_job_position_title` (and the folded uniqueness of the active collaborators) | The uniqueness rules of stories 9 and 12 |
| `EmployeeRepository` + `EmployeeSpecifications` | The persistence layer of the collaborators, used by stories 10 and 11, with the anti-join of the available ones |
| `AssignmentRepository` + `AssignmentSpecifications` + `AssignmentService` | The persistence layer and the rules of the assignments, used by stories 5, 7, 11, 13, 15, 16 and 17 |
| `RestaurantSpecifications` | The pattern copied by `EmployeeSpecifications` and `JobPositionSpecifications`, and by the city and the restaurant criteria of story 16 |
| `FrenchText` | The folding of the French accents, applied by the database and by the Java side, for every filter and every sort that ignores the case and the accents |
| `FilterPanel` + `fragments/filter-field.html` | The reusable filter panel with per-field and global reset, used by stories 3, 10 and 16 |
| The three-layer split (`controllers` → `services` → `repositories`) | Where the rules of stories 4, 6, 12, 14, 15, 18 and 19 must be written |
| `RestaurantService` / `EmployeeService` and their read models | The pattern to copy for every other screen: a service returning a read model |
| `JobPositionForm` + the write flow of story 9 | The pattern to copy for the forms of stories 4, 12 and 14: a form object, a domain exception, a field error |
| `AssignmentEditForm` + the write flow of story 15 | The pattern to copy for the form of story 14: a form object, a domain exception, a field error |
| Pagination on the restaurant and collaborator lists | The pattern to copy for every other list |
| `LikePattern` | The escaping of the wildcards a searched value may contain, for every filter of every screen |
| French interface and Tailwind layout fragment | The look to reuse on every new screen |
| The rolling log file and the `loggers` endpoint of the actuator | The diagnosis of a running application: the history in a file, and the levels changed without a restart |
| Docker Compose reference | The deployment path, already tested |
