# StageFlow Lite –- Expression du besoin
Version 1.0 –- document du client. Il ne doit pas être modifié par l’équipe de développement.
Toute question ou ambiguïté est adressée au client (l’enseignant), dont la réponse est
consignée par l’équipe.
## 1. Contexte
Les offres de stage de l’établissement circulent aujourd’hui par e-mail. Les étudiants ne
savent pas quelles offres sont encore ouvertes, les entreprises reçoivent des candidatures en
vrac, et le responsable de filière n’a aucune vue d’ensemble. StageFlow Lite centralise la
publication des offres et le suivi des candidatures, jusqu’à l’attribution des postes.
## 2. Acteurs
| Acteur | Rôle dans StageFlow Lite |
|---|---|
| Étudiant | Consulte les offres de sa filière, candidate, accepte un stage |
| Tuteur entreprise | Publie des offres et traite les candidatures reçues |
| Responsable de filière | Valide les offres de sa filière et suit les indicateurs |
Chaque utilisateur a un seul rôle et appartient à une filière (étudiant, responsable) ou à une
entreprise (tuteur).
## 3. Exigences fonctionnelles
- EF-01. Les utilisateurs se connectent avec un identifiant et un mot de passe. Des comptes de
démonstration fictifs existent pour chaque rôle, dans au moins deux filières et deux
entreprises.
- EF-02. Chacun n’accède qu’à ce qui le concerne : un étudiant à ses propres candidatures ; un
tuteur aux offres de son entreprise et aux candidatures qu’elles reçoivent ; un responsable
aux offres de sa filière. Toute autre tentative d’accès est refusée.
- EF-03. Un tuteur crée et modifie une offre : titre, description, filière ciblée, durée en
semaines, lieu, nombre de postes. Une offre créée est en brouillon ; le tuteur la soumet
quand elle est prête.
- EF-04. Le responsable de la filière ciblée publie une offre soumise, ou la refuse avec un
motif ; une offre refusée revient en brouillon.
- EF-05. Un étudiant consulte les offres publiées de sa filière, avec une recherche par mot-clé
et par lieu.
- EF-06. Un étudiant candidate à une offre publiée avec une lettre de motivation (texte). Une
seule candidature par offre ; au plus 5 candidatures actives par étudiant.
- EF-07. Le tuteur fait passer une candidature de « soumise » à « en étude », puis à « retenue
» ou « refusée ».
- EF-08. Un étudiant accepte une candidature retenue : ses autres candidatures actives sont
retirées automatiquement, un poste de l’offre lui est attribué, et l’offre devient « pourvue
» quand tous ses postes sont attribués.
- EF-09. Un étudiant retire une candidature tant qu’elle n’est pas retenue.
- EF-10. Le responsable de filière dispose d’un tableau de bord : nombre d’offres par statut,
nombre de candidatures, et taux de placement de la filière (étudiants ayant accepté un stage
/ étudiants de la filière).
## 4. Règles de gestion
- RG-01. Cycle de vie d’une offre : brouillon → soumise → publiée → pourvue. Aucun autre
passage n’est permis.
- RG-02. Chaque changement de statut d’une offre ou d’une candidature est historisé : qui,
quand, ancien et nouveau statut.
- RG-03. On ne candidate qu’à une offre publiée de sa propre filière.
## 5. Exigences non fonctionnelles
- ENF-01. Sécurité : les droits sont vérifiés côté serveur, sur chaque requête ; aucun mot de
passe en clair ni secret dans le dépôt.
- ENF-02. Qualité : quality gate SonarQube du cours respectée ; couverture des tests d’au moins
60 % sur la logique métier.
- ENF-03. Démarrage : l’application démarre avec une seule commande, avec ses données de
démonstration fictives.
- ENF-04. Interface web en français, utilisable au clavier.
## 6. Contraintes imposées par le client
- Java 21, Spring Boot 3, Spring Security, Spring Data JPA.
- Interface web rendue côté serveur (Thymeleaf).
- Base de données : H2 en développement ; PostgreSQL facultatif.
- Le client ne fournit aucun autre document que celui-ci.
## 7. Hors périmètre
Conventions de stage, signatures, rapports, notifications, e-mails, import de fichiers, gestion
des comptes par un administrateur