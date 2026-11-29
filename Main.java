package uphf.astro.modele;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {
    private static final long GRAINE = 2026;
    private static final long DELAI_RAPPORT_SECONDES = 10;

    private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");

    public static void main(String[] args) throws Exception {
        LOG_HIBERNATE.setLevel(Level.SEVERE);
        decollage();

        Random random = new Random(GRAINE);
        try (RapportRepository base = new RapportRepository();
             Agence agence = new Agence(ParametresSimulation.PAR_DEFAUT, GRAINE, base)) {
            titre("1. Le monde");
            CorpsCeleste lune = new CorpsCeleste("C1", "Lune", false, Carte.genererAleatoirement(5, 5, random));
            CorpsCeleste mars = new CorpsCeleste("C2", "Mars", true, Carte.genererAleatoirement(8, 8, random));
            CorpsCeleste europe = new CorpsCeleste("C3", "Europe", true, Carte.genererAleatoirement(6, 6, random));
            CorpsCeleste titan = new CorpsCeleste("C4", "Titan", true, Carte.genererAleatoirement(6, 6, random));
            for (CorpsCeleste corps : List.of(lune, mars, europe, titan)) {
                agence.ajouterCorpsCeleste(corps);
                System.out.println("  " + corps + " : carte " + corps.getCarte().getLargeur() + "x"
                        + corps.getCarte().getHauteur());
            }

            titre("2. Les personnes");
            Directeur dupont = new Directeur(1, "Dupont", "Jean", "M", "0600000001");
            Directeur moreau = new Directeur(2, "Moreau", "Sophie", "F", "0600000002");
            Operateur claire = new Operateur(10, "Martin", "Claire", "F", "0611111111",
                    Competence.PILOTAGE_ROVER, Competence.GEOLOGIE);
            Operateur hugo = new Operateur(11, "Leroy", "Hugo", "M", "0611111112",
                    Competence.PILOTAGE_DRONE, Competence.TELECOMMUNICATION);
            Operateur lina = new Operateur(12, "Bernard", "Lina", "F", "0611111113",
                    Competence.PILOTAGE_ROVER, Competence.PILOTAGE_DRONE, Competence.ENERGIE);
            Operateur omar = new Operateur(13, "Petit", "Omar", "M", "0611111114", Competence.PILOTAGE_ROVER);
            Cadet paul = new Cadet(20, "Durand", "Paul", "M", "0622222221", claire);
            Cadet emma = new Cadet(21, "Roux", "Emma", "F", "0622222222", hugo);
            Cadet nils = new Cadet(22, "Faure", "Nils", "M", "0622222223", lina);
            for (var p : List.of(dupont, moreau, claire, hugo, lina, omar, paul, emma, nils)) {
                agence.ajouterPersonne(p);
            }
            agence.getOperateurs().forEach(op -> System.out.println("  " + op + " " + op.getCompetences()
                    + (op.getCadets().isEmpty() ? "" : " tuteur de " + op.getCadets())));
            System.out.println("  Changement de tuteur : " + emma.getPrenom() + " passe de "
                    + emma.getTuteur().getPrenom() + " à " + claire.getPrenom());
            emma.changeTuteur(claire);

            titre("3. Les engins");
            Rover curiosity = new Rover(1, "Curiosity", new Position(0, 0));
            Rover yutu = new Rover(2, "Yutu", new Position(0, 0));
            Drone ingenuity = new Drone(3, "Ingenuity", new Position(0, 0));
            Drone dragonfly = new Drone(4, "Dragonfly", new Position(0, 0));
            for (Engin e : List.of(curiosity, yutu, ingenuity, dragonfly)) {
                agence.ajouterEngin(e);
                System.out.println("  " + e + " (piloté par un opérateur " + e.competenceRequise() + ")");
            }

            titre("4. Planification des missions");
            Mission artemis = mission(1, "Artemis", lune, LocalDate.of(2027, 1, 15), 8_000, dupont,
                    List.of(claire), List.of(curiosity), 5);
            try {
                artemis.ajouterEngin(ingenuity);
            } catch (IllegalArgumentException refus) {
                System.out.println("  Refusé : " + refus.getMessage());
            }
            List<Mission> toutes = new ArrayList<>(List.of(
                    artemis,
                    mission(2, "Ares", mars, LocalDate.of(2027, 2, 1), 25_000, moreau,
                            List.of(hugo), List.of(ingenuity), 6),
                    mission(3, "Clipper", europe, LocalDate.of(2027, 3, 10), 18_000, dupont,
                            List.of(omar), List.of(yutu), 5),
                    mission(4, "Huygens", titan, LocalDate.of(2027, 4, 2), 12_000, moreau,
                            List.of(lina), List.of(dragonfly), 4),
                    mission(5, "Olympus", mars, LocalDate.of(2027, 5, 20), 30_000, dupont,
                            List.of(claire, hugo), List.of(curiosity, ingenuity), 8),
                    mission(6, "Tranquility", lune, LocalDate.of(2027, 7, 1), 6_000, moreau,
                            List.of(claire), List.of(curiosity), 4),
                    mission(7, "Kraken", titan, LocalDate.of(2027, 9, 9), 15_000, dupont,
                            List.of(claire, lina), List.of(yutu, dragonfly), 6),
                    mission(8, "Valles", mars, LocalDate.of(2027, 11, 30), 22_000, moreau,
                            List.of(claire), List.of(curiosity), 5)));

            for (int i = toutes.size() - 1; i >= 0; i--) {
                agence.planifierMission(toutes.get(i));
            }
            System.out.println("  Missions planifiées (la plus proche d'abord) :");
            agence.getMissionsPlanifiees().forEach(m -> System.out.println("    " + m.getDateLancement() + "  " + m.getNom()));

            titre("5. Lancement et simulation (3 missions en parallèle au maximum)");
            executerToutesLesMissions(agence);

            titre("6. Bilan");
            System.out.println("  Missions terminées (de la plus chère à la moins chère) :");
            agence.getMissionsTerminees().forEach(m -> System.out.printf("    %-12s %8.0f   %s%n",
                    m.getNom(), m.getBudget(), m.isReussie() ? "réussie" : "échouée"));

            System.out.println("  Engins par état :");
            agence.getEnginsParEtat().forEach((etat, liste) -> System.out.println("    " + etat + " : " + liste));

            System.out.println("  Opérateurs disponibles : " + agence.getOperateursDisponibles());
            System.out.println("  Opérateurs occupés     : " + agence.getOperateursOccupes());

            System.out.println("  Zones explorées de Mars (intérêt décroissant, puis coordonnées) :");
            for (Zone zone : agence.getZonesExplorees(mars)) {
                System.out.println("    " + zone + (zone.isCartographie() ? " [cartographiée]" : ""));
            }

            Mission olympus = toutes.get(4);
            System.out.println("  Échantillons de " + olympus.getNom() + " par type :");
            Map<TypeEchantillon, List<Echantillon>> parType = agence.getEchantillonsParType(olympus);
            parType.forEach((type, liste) -> System.out.println("    " + type + " : " + liste));

            System.out.println("  Taux d'exploration :");
            for (CorpsCeleste corps : agence.getCorpsCelestes()) {
                System.out.printf("    %-7s %5.1f %%%n", corps.getNom(), 100 * agence.getTauxExploration(corps));
            }

            System.out.println("  Directeurs (budget total des missions réussies) :");
            for (Directeur d : agence.getDirecteurs()) {
                System.out.printf("    %s : %d mission(s) réussie(s), %.0f%n", d,
                        d.calculerNombreMissionReussies(), d.calculerBudgetTotalMissionsReussites());
            }

            System.out.println("  Cadets :");
            for (Cadet cadet : List.of(paul, emma, nils)) {
                System.out.println("    " + cadet.getPrenom() + " : " + cadet.getMissionsReussies()
                        + " mission(s) réussie(s)" + (cadet.estPromu() ? " -> PROMU OPÉRATEUR" : ""));
            }
            agence.getPromotions().forEach(op -> System.out.println("    Nouvel opérateur : " + op + " " + op.getCompetences()));

            titre("7. Rapports en base H2 (./data/astro)");
            List<RapportMission> tous = agence.getRapports();
            System.out.println("  " + tous.size() + " rapport(s) en base (les exécutions précédentes sont conservées)");
            System.out.println("  Rapports de Mars :");
            agence.getRapports(mars).forEach(r -> System.out.println("    " + r));
        }
        System.out.println();
        System.out.println("Pool de simulation fermé, base fermée. Fin de transmission.");
    }

    private static void executerToutesLesMissions(Agence agence) throws InterruptedException {
        while (!agence.getMissionsPlanifiees().isEmpty()) {
            List<Mission> lancees = new ArrayList<>();
            boolean bloquee = false;
            while (!bloquee && !agence.getMissionsPlanifiees().isEmpty()) {
                try {
                    Mission m = agence.lancerProchaineMission();
                    lancees.add(m);
                    System.out.println("  >> Lancement de " + m.getNom() + " sur " + m.getCorpsCeleste().getNom()
                            + " (pilotes : " + m.getPilotes().values().stream().map(Operateur::getPrenom).toList() + ")");
                } catch (MissionImpossibleException attente) {
                    System.out.println("  .. " + agence.getMissionsPlanifiees().get(0).getNom()
                            + " attend : " + attente.getMessage());
                    bloquee = true;
                }
            }
            if (lancees.isEmpty()) {
                System.out.println("  Plus aucune mission ne peut partir.");
                return;
            }

            System.out.println("  Pendant ce temps, missions en cours : " + agence.getMissionsEnCours().stream()
                    .map(m -> m.getNom() + "=" + m.getEtat()).toList()
                    + ", opérateurs occupés : " + agence.getOperateursOccupes().size());

            for (Mission m : lancees) {
                try {
                    RapportMission rapport = agence.attendreRapport(m, DELAI_RAPPORT_SECONDES, TimeUnit.SECONDS);
                    System.out.printf("  << %-12s %s : %d/%d zones, %d échantillon(s), intérêt %d%n",
                            m.getNom(), rapport.isReussite() ? "RÉUSSIE" : "échouée",
                            rapport.getNombreZonesExplorees(), m.getZonesObjectifs().size(),
                            rapport.getNombreEchantillons(), rapport.getInteretScientifiqueTotal());
                } catch (java.util.concurrent.TimeoutException e) {
                    System.out.println("  !! " + m.getNom() + " ne répond pas dans le délai");
                }
            }
            for (Engin engin : agence.getEnginsParEtat().get(EtatEngin.EN_PANNE)) {
                System.out.println("  Houston, nous avons un problème : " + engin.getNom()
                        + " est en panne -> remise en service");
                engin.remettreEnService();
            }
        }
    }

    private static Mission mission(int id, String nom, CorpsCeleste corps, LocalDate date, double budget,
            Directeur directeur, List<Operateur> operateurs, List<? extends Engin> engins, int nombreZones) {
        Mission mission = new Mission(id, nom, corps, date, budget, directeur);
        operateurs.forEach(mission::ajouterOperateur);
        engins.forEach(mission::ajouterEngin);

        List<Zone> zones = new ArrayList<>(corps.getCarte().getZones());
        Collections.shuffle(zones, new Random(GRAINE + id));
        zones.stream().limit(nombreZones).forEach(mission::ajouterZoneObjectif);
        return mission;
    }

    private static void titre(String texte) {
        System.out.println();
        System.out.println("=== " + texte + " ===");
    }

    private static void decollage() {
        System.out.println("""
                       /\\
                      /  \\        AstroUPHF - planification et simulation de missions
                     | ** |       "Votre mission, si vous l'acceptez..."
                     |    |
                    /| ** |\\
                   /_|____|_\\
                     /_\\/_\\
                     ^^^^^^   3... 2... 1... Décollage !""");
    }
}
