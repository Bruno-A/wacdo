# WacDO

Application de gestion du personnel et des affectations de la enseigne de restauration
WacDO. Projet de validation Spring Boot.

- **Démonstration** : <https://wacdo.exitvert.net>
- **Documentation technique** : [`documentation/architecture.md`](documentation/architecture.md)
- **Suivi du backlog** : [`documentation/backlog-trace.md`](documentation/backlog-trace.md)
- **Consignes pour les agents** : [`AGENTS.md`](AGENTS.md)

---

## Fonctionnalités

| Module | Description |
|---|---|
| Restaurants | Liste paginée, filtrable par nom, code postal et ville |
| Collaborateurs | Liste paginée, filtrable par nom, prénom et email |
| Fonctions | Liste paginée des intitulés des fonctions, filtrable par intitulé, avec création et modification |
| Affectations | Affectation d'un collaborateur sur une fonction et un restaurant, de sa date de début à sa date de fin |

Les filtres et les tris ignorent la casse et les accents : « orleans » trouve les restaurants
d'Orléans, « chloe » trouve Chloé Girard, et les listes sont triées à la française. L'intitulé
d'une fonction est unique à la casse et aux accents près : « equipier polyvalent » désigne
déjà « Équipier polyvalent ».

Les données ne sont jamais supprimées physiquement : une ligne porte un `deleted_at` et reste
visible dans l'historique des affectations.

---

## Stack technique

| Élément | Choix | Raison |
|---|---|---|
| Framework | Spring Boot 4.1.2 (Java 21) | Spring MVC, Thymeleaf et Spring Data JPA |
| Base de données | H2 (dev) / PostgreSQL 16 (prod) | Un seul schéma SQL pour les deux environnements |
| Persistance | Spring Data JPA + Hibernate 7 | Repositories et requêtes de pagination générées |
| Schéma | Flyway 12 | Le schéma est versionné en SQL, jamais créé par l'ORM |
| Interface | Thymeleaf + Tailwind (CDN) | Pages HTML rendues côté serveur, sans JavaScript métier |
| Sécurité | BCrypt (`spring-security-crypto`) | Hachage des mots de passe et authentification par email et mot de passe |
| Supervision | Spring Boot Actuator | `/actuator/health` (public, pour le conteneur et le reverse proxy) et `/actuator/info` (administrateurs) |
| Logs | Logback (via Spring Boot) | Sortie console et fichier tourné chaque jour, conservé 7 jours en dev et 14 jours en prod |
| Build | Gradle 9.8.2 | Wrapper fourni, build reproductible |
| Couverture | JaCoCo | Rapport de couverture des tests, en HTML et XML |

Le détail des choix et leur justification se trouvent dans
[`documentation/architecture.md`](documentation/architecture.md).

---

## Démarrage en local

Prérequis : un JDK 21. Rien d'autre — ni PostgreSQL, ni serveur web externe.

```bash
./gradlew bootRun
```

L'application est disponible sur **http://localhost:8081** (le port 8081 est défini dans
`application-dev.properties`).

La base H2 est **en mémoire** : les données sont perdues à chaque redémarrage, et le jeu de
démonstration est rechargé automatiquement.

### Jeu de démonstration

| Collaborateur | Email | Mot de passe | Rôle |
|---|---|---|---|
| Ronald McRoy | `ronald.mcroy@wacdo.fr` | `wacdo` | Administrateur |
| Alice Laitue | `alice.laitue@wacdo.fr` | `collaborateur` | Collaborateur |
| Pierre Patate | `pierre.patate@wacdo.fr` | — | Collaborateur (disponible) |
| Julie Frite | `julie.frite@wacdo.fr` | `collaborateur` | Collaborateur |

24 restaurants, 3 fonctions, 15 collaborateurs et 24 affectations (13 en cours, 3 planifiées et 8
dans l'historique) sont insérés par `src/main/resources/data-dev.sql`.

Les 24 restaurants et les 15 collaborateurs ne sont pas un hasard : les listes sont paginées
par 10, il faut donc plusieurs pages pour que la pagination soit visible et testable.

Les 3 affectations planifiées sont les rotations préparées en avance : Alice LAITUE et Julie
FRITE ont un compte et montrent la section « Affectations à venir » de l'écran *Mes
affectations*, et Sylvie VACQUIN montre l'état sur le roster du restaurant.

### Console H2

Disponible sur <http://localhost:8081/h2-console> en développement uniquement.

- URL JDBC : `jdbc:h2:mem:testdb`
- Utilisateur : `sa` — mot de passe vide

### Logs

Les logs sont écrits **sur la console et dans un fichier**, dans tous les profils. Le fichier
tourne **chaque jour** : une archive compressée par jour, conservée 7 jours en développement.

```bash
tail -f logs/wacdo.log                # le fichier courant
zcat logs/wacdo.log.2026-12-10.0.gz  # une journée archivée
```

Le répertoire `logs/` est créé au premier démarrage, à la racine du projet. En production, le
chemin vient de la variable d'environnement `WACDO_LOG_FILE` : le conteneur Docker écrit dans
`/app/logs`, sur un volume nommé.

```bash
docker compose exec app ls -l /app/logs
```

#### Niveaux de log

Le niveau d'un logger se règle avec `logging.level.<logger>`, le nom du logger étant celui du
paquet. Le profil `dev` montre le SQL, ses paramètres et la chaîne de sécurité ; le profil
`prod` reste à `INFO`.

```bash
./gradlew bootRun --args='--logging.level.org.hibernate.SQL=DEBUG'
```

Pour changer un niveau **sans redémarrer**, l'endpoint `loggers` de l'actuator est réservé aux
administrateurs :

```bash
curl -s -b cookies.txt http://localhost:8081/actuator/loggers/org.hibernate.SQL
curl -s -b cookies.txt -X POST -H "Content-Type: application/json" \
     -H "X-CSRF-TOKEN: $TOKEN" -d '{"configuredLevel":"DEBUG"}' \
     http://localhost:8081/actuator/loggers/org.hibernate.SQL
```

Le mécanisme complet, et le piège de la casse des noms de logger, sont décrits dans
[`documentation/architecture.md`](documentation/architecture.md).

---

## Tests

```bash
./gradlew test
```

Les tests sont autonomes : H2 est embarqué, Flyway migre le schéma et le jeu de démonstration
est chargé. Aucun service externe n'est requis.

Pour générer le rapport de couverture des tests (JaCoCo) :

```bash
./gradlew test jacocoTestReport
```

Le rapport est écrit dans `build/reports/jacoco/test/` : la version HTML se lit dans
`html/index.html`, la version XML (`jacocoTestReport.xml`) sert aux outils d'intégration
continue.

---

## Structure du projet

```
src/main/java/net/exitvert/wacdo/
├── WacdoApplication.java     point d'entrée
├── models/                   entités JPA (Employee, Restaurant, JobPosition, Assignment)
├── repositories/             repositories Spring Data + Specifications
├── services/                 couche métier (@Service)
├── controllers/              contrôleurs MVC (@Controller)
└── views/                    aides à la construction des vues (FilterPanel)

src/main/resources/
├── application.properties            configuration commune
├── application-dev.properties        H2 en mémoire, console H2, données de démonstration
├── application-prod.properties       PostgreSQL via les variables d'environnement
├── data-dev.sql                      jeu de démonstration (développement uniquement)
├── db/migration/                     migrations Flyway
└── templates/                        vues Thymeleaf (interface en français)

config/checkstyle/checkstyle.xml    règles de style vérifiées par le build

documentation/
├── architecture.md          architecture et justification des dépendances
├── backlog-trace.md         état d'avancement des 19 user stories
└── reference/               spécification d'origine (seul le diagramme de classes est mis à jour)

.editorconfig                conventions d'indentation pour les éditeurs
LICENSE                      licence MIT du code source
```

L'application suit un découpage en trois couches, où les dépendances ne vont que dans un seul
sens :

```
controllers (@Controller)  →  services (@Service)  →  repositories (Spring Data)  →  base de données
```

`models` et `views` sont des paquets d'appui, pas des couches : `models` porte les données que
les trois couches manipulent, `views` porte les aides dont un contrôleur a besoin pour remplir
sa vue. **Chaque paquet feuille est au pluriel** (`models`, `repositories`, `services`,
`controllers`, `views`) ; seul le paquet racine `net.exitvert.wacdo` reste au singulier, car il
contient des sous-paquets.

**La logique métier est dans la couche `services`.** Un contrôleur ne fait que lire la requête,
appeler un service et choisir la vue ; une règle métier (par exemple « un restaurant qui a une
affectation en cours ne peut pas être supprimé ») ne s'écrit jamais dans un contrôleur. Les
services renvoient des modèles de lecture (`RestaurantSummary`) et non les entités JPA, afin que
les gabarits Thymeleaf ne dépendent pas du modèle de persistance.

---

## Profils de configuration

| | `dev` (défaut) | `prod` |
|---|---|---|
| Base de données | H2 en mémoire | PostgreSQL |
| Connexion | `jdbc:h2:mem:testdb` | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |
| Schéma | Flyway (`ddl-auto=validate`) | Flyway (`ddl-auto=validate`) |
| Données de démonstration | oui | non (`spring.sql.init.mode=never`) |
| Console H2 | activée | désactivée |

Le profil se change avec `SPRING_PROFILES_ACTIVE=prod`.

---

## Exécution avec PostgreSQL

```bash
docker compose up --build
```

Le fichier `docker-compose.yml` lance un PostgreSQL 16 et l'application dans un conteneur.
C'est le chemin de référence : **la méthode d'hébergement de production n'est pas encore
arrêtée**, ce fichier sert de base à adapter.

Manuellement :

```bash
DB_URL=jdbc:postgresql://localhost:5432/wacdo DB_USERNAME=wacdo DB_PASSWORD=wacdo \
  ./gradlew bootRun --args='--spring.profiles.active=prod'
```

---

## État d'avancement

Le projet est en cours de développement. Sur les 19 user stories du backlog, 17 sont
terminées : l'authentification (story 1) et le menu principal (story 2), les restaurants
(stories 3 à 6), les fonctions (stories 8 et 9), les collaborateurs (stories 10 à 14) et
les affectations (stories 7, 15, 16 et 17). Restent à implémenter la suppression logique
d'un restaurant (story 18) et celle d'un collaborateur (story 19).
Le détail est dans [`documentation/backlog-trace.md`](documentation/backlog-trace.md).

---

## Licence

Le code source est distribué sous licence [MIT](LICENSE) — Copyright (c) 2026 Bruno Arliguy.
