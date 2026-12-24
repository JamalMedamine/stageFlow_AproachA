# StageFlow Lite

Application web de gestion des offres de stage et des candidatures, en français. Elle utilise Java 21, Spring Boot 3, Spring Security, Spring Data JPA, Thymeleaf et H2.

## Démarrer

Prérequis : JDK 21 et Maven 3.9 ou ultérieur.

```powershell
mvn spring-boot:run
```

Ouvrir ensuite <http://localhost:8080>. La base H2 de développement est créée sous `data/` et les comptes/offres fictifs sont initialisés automatiquement si la base ne contient aucun compte. Les mots de passe sont stockés sous forme BCrypt. Pour repartir des données initiales, arrêter l'application puis supprimer uniquement le fichier `data/stageflow.mv.db`.

## Comptes de démonstration

Tous les comptes de démonstration utilisent le mot de passe `DemoStage2026!`.

| Rôle | Identifiant | Filière / entreprise |
|---|---|---|
| Étudiant | `etudiant.info` | Informatique |
| Étudiant | `etudiant.gi` | Génie industriel |
| Tuteur entreprise | `tuteur.nova` | NovaTech |
| Tuteur entreprise | `tuteur.atelier` | Atelier Vert |
| Responsable de filière | `responsable.info` | Informatique |
| Responsable de filière | `responsable.gi` | Génie industriel |

Ces comptes et ce mot de passe sont réservés aux démonstrations locales. Ne pas les utiliser en production.

## Tests et couverture

```powershell
mvn verify
```

La suite comprend des tests unitaires des règles métier, des tests d'intégration HTTP/Spring Security et un test de bout en bout avec navigateur HtmlUnit. `mvn verify` impose une couverture de lignes d'au moins 60 % pour le paquet métier `fr.stageflow.lite.service`. Le rapport détaillé est produit sous `target/site/jacoco/index.html`.

## Stockage

H2 fichier est utilisé par défaut. PostgreSQL est facultatif : fournir une URL JDBC et des identifiants par variables d'environnement, par exemple dans PowerShell :

```powershell
$env:DATABASE_URL = "jdbc:postgresql://localhost:5432/stageflow"
$env:DATABASE_USERNAME = "stageflow"
$env:DATABASE_PASSWORD = "mot-de-passe-local"
mvn spring-boot:run
```

La configuration de la base se trouve dans `src/main/resources/application.properties`. Ne pas enregistrer les identifiants de base de données dans le dépôt.

## Parcours et règles appliquées

- Les offres suivent brouillon → soumise → publiée → pourvue. Le responsable peut refuser une offre soumise avec un motif ; elle retourne alors au brouillon.
- Le tuteur examine une candidature soumise, la passe en étude, puis la retient ou la refuse.
- Un étudiant peut avoir au plus cinq candidatures actives et une candidature par offre. Il peut retirer une candidature avant qu'elle soit retenue.
- À l'acceptation d'une candidature retenue, les autres candidatures actives de l'étudiant sont retirées. Une sélection ne peut pas dépasser le nombre de postes disponibles ; le verrouillage transactionnel protège aussi l'attribution contre les accès concurrents.
- Chaque changement d'état conserve l'acteur, la date, l'ancien état et le nouvel état. Les historiques sont consultables depuis les espaces utilisateurs.
- Les droits sont contrôlés par rôle sur les routes et par propriétaire/filière dans la couche métier. Les formulaires POST conservent la protection CSRF de Spring Security.

## Hypothèses et limites de démonstration

- Les candidatures soumise, en étude et retenue comptent comme actives. Les candidatures acceptée, refusée ou retirée ne comptent plus dans la limite de cinq.
- La contrainte « une seule candidature par offre » s'applique aussi après retrait ou refus ; une même personne ne peut donc pas déposer une seconde candidature au même stage.
- Les durées admises sont de 1 à 104 semaines, les postes de 1 à 100, et les champs texte ont des limites raisonnables adaptées aux formulaires et à la base.
- Le tuteur ne peut cibler qu'une filière possédant déjà un responsable de filière.
- Le taux de placement utilise les étudiants fictifs présents dans la filière, et les étudiants ayant une candidature acceptée comme numérateur. Les comptes ne sont pas administrables depuis l'application, conformément au périmètre du client.
- Une offre publiée est visible dans sa filière tant qu'elle n'est pas entièrement pourvue. Les étudiants et responsables peuvent consulter son historique lorsqu'ils appartiennent à cette filière.
- Les comptes de démonstration sont créés au premier démarrage d'une base vide. L'ajout d'autres filières ou utilisateurs nécessite une modification des données initiales ou une base remise à zéro ; la gestion de comptes est hors périmètre.

## Conformité du périmètre

L'application n'implémente pas les conventions, signatures, rapports, notifications, e-mails, imports de fichiers ni la gestion d'utilisateurs par administrateur.
