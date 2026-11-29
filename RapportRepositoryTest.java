package uphf.astro.persistance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import uphf.astro.modele.Agence;
import uphf.astro.modele.Carte;
import uphf.astro.modele.Competence;
import uphf.astro.modele.CorpsCeleste;
import uphf.astro.modele.Directeur;
import uphf.astro.modele.Mission;
import uphf.astro.modele.Operateur;
import uphf.astro.modele.Position;
import uphf.astro.modele.Rover;
import uphf.astro.simulation.ParametresSimulation;

/** Persistance JPA dans une base H2 en mémoire (une base neuve par test). */
class RapportRepositoryTest {

    private static int compteur;
    private RapportRepository repository;

    @BeforeEach
    void ouvrirBase() {
        repository = new RapportRepository("jdbc:h2:mem:test" + (++compteur) + ";DB_CLOSE_DELAY=-1");
    }

    @AfterEach
    void fermerBase() {
        repository.close();
    }

    @Test
    void sauvegarderPuisRetrouverTousLesRapports() {
        repository.sauvegarder(new RapportMission("Ares", LocalDate.of(2027, 1, 1), "Mars", 5, 3, 30, true, 1000));
        repository.sauvegarder(new RapportMission("Artemis", LocalDate.of(2027, 2, 1), "Lune", 1, 1, 4, false, 500));

        List<RapportMission> tous = repository.trouverTous();
        assertEquals(2, tous.size());
        assertNotNull(tous.get(0).getId()); // id généré par JPA
        assertEquals("Ares", tous.get(0).getNomMission());
    }

    @Test
    void retrouverLesRapportsDUnCorpsCeleste() {
        repository.sauvegarder(new RapportMission("Ares", LocalDate.of(2027, 1, 1), "Mars", 5, 3, 30, true, 1000));
        repository.sauvegarder(new RapportMission("Artemis", LocalDate.of(2027, 2, 1), "Lune", 1, 1, 4, false, 500));
        repository.sauvegarder(new RapportMission("Phobos", LocalDate.of(2027, 3, 1), "Mars", 2, 0, 9, false, 800));

        List<RapportMission> mars = repository.trouverParCorpsCeleste("Mars");
        assertEquals(List.of("Ares", "Phobos"), mars.stream().map(RapportMission::getNomMission).toList());
        assertTrue(repository.trouverParCorpsCeleste("Titan").isEmpty());
    }

    @Test
    void leRapportEstSauvegardeAutomatiquementEnFinDeMission() throws Exception {
        try (Agence agence = new Agence(ParametresSimulation.PAR_DEFAUT.avecTempsParZone(5), 42, repository)) {
            Directeur directeur = new Directeur(1, "Kranz", "Gene", "M", "06");
            CorpsCeleste titan = new CorpsCeleste("C4", "Titan", true, Carte.genererAleatoirement(5, 5, new Random(1)));
            Operateur pilote = new Operateur(2, "Martin", "Claire", "F", "06", Competence.PILOTAGE_ROVER);
            Rover rover = new Rover(1, "Dragonfly", new Position(0, 0));
            Mission mission = new Mission(1, "Dragonfly", titan, LocalDate.of(2028, 7, 1), 3000, directeur);
            mission.ajouterOperateur(pilote);
            mission.ajouterEngin(rover);
            mission.ajouterZoneObjectif(titan.getCarte().getZone(0, 0));
            agence.planifierMission(mission);

            agence.lancerProchaineMission();
            agence.attendreRapport(mission, 5, TimeUnit.SECONDS);

            assertEquals(1, agence.getRapports(titan).size());
            assertEquals("Titan", repository.trouverTous().get(0).getCorpsCeleste());
        }
    }
}
