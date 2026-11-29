# AstroUPHF – planification et simulation de missions d'exploration

TP Programmation Orientée Objet Avancée – L3 Informatique.

## Prérequis

- JDK **21**
- Maven **3.9+** (ou un IDE qui importe un projet Maven : IntelliJ, Eclipse, VS Code)
- Une connexion internet au premier lancement (téléchargement de Hibernate, H2 et JUnit 5)

## Ouvrir le projet

- **Eclipse :** File > Import > Maven > Existing Maven Projects, puis choisir le dossier qui contient `pom.xml`.
- **IntelliJ :** File > Open, choisir `pom.xml`, puis "Open as Project".

Tout le code est dans un seul package : `uphf.astro.modele`.

## Lancer le programme principal

```bash
mvn compile exec:java
```

Depuis un IDE : exécuter la classe `uphf.astro.modele.Main`.

La démonstration crée quatre corps célestes, des personnes et des engins, puis planifie huit missions.
Elle les lance (3 en parallèle au maximum) et affiche les rapports, les listes demandées et les rapports
enregistrés en base.

La base H2 est créée dans le dossier de lancement : `./data/astro.mv.db`.
Les rapports s'accumulent d'une exécution à l'autre ; supprimer le dossier `data/` pour repartir de zéro.

## Lancer les tests

```bash
mvn test
```

56 tests JUnit 5 sont fournis :
- tests simples, paramétrés (`@ValueSource`, `@CsvSource`, `@MethodSource`) et d'exception (`assertThrows`) ;
- `@BeforeEach` / `@AfterEach` ;
- concurrence (4 lancements simultanés) ;
- persistance sur une base H2 en mémoire.

Dans les tests, la simulation utilise une graine fixe et un temps par zone très court.

## Organisation

```
src/main/java/uphf/astro/modele/              toutes les classes, dont Main
src/main/resources/META-INF/persistence.xml   unité JPA "astro" (H2 fichier)
src/test/java/uphf/astro/modele/              tests JUnit 5
docs/dossier-conception.pdf                   dossier de conception (2 pages)
```

Pour modifier le dossier de conception (noms du binôme...), éditer `docs/dossier-conception.html`.
Ouvrir ensuite ce fichier dans un navigateur et l'imprimer en PDF.

## Réglages de la simulation

`ParametresSimulation.PAR_DEFAUT` : 200 ms par zone, 80 % de chances d'explorer une zone, 10 % de risque de panne.
La durée d'une mission vaut (zones objectifs × temps par zone) ÷ nombre d'engins.
