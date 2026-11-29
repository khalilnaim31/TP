package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MissionDemarrageTest {
    private Directeur directeur;
    private CorpsCeleste mars;
    private CorpsCeleste lune;
    private Operateur piloteRover;
    private Operateur piloteDrone;
    private Rover rover;
    private Drone drone;
    private Mission mission;

    @BeforeEach
    void setUp() {
        directeur = new Directeur(1, "Kranz", "Gene", "M", "0600000000");
        mars = new CorpsCeleste("C1", "Mars", true, Carte.genererAleatoirement(5, 5, new Random(7)));
        lune = new CorpsCeleste("C2", "Lune", false, Carte.genererAleatoirement(5, 5, new Random(8)));
        piloteRover = new Operateur(2, "Martin", "Claire", "F", "06", Competence.PILOTAGE_ROVER);
        piloteDrone = new Operateur(3, "Leroy", "Hugo", "M", "06", Competence.PILOTAGE_DRONE, Competence.ENERGIE);
        rover = new Rover(10, "Curiosity", new Position(0, 0));
        drone = new Drone(11, "Ingenuity", new Position(0, 0));

        mission = new Mission(1, "Ares", mars, LocalDate.of(2027, 3, 1), 5000, directeur);
        mission.ajouterOperateur(piloteRover);
        mission.ajouterOperateur(piloteDrone);
        mission.ajouterEngin(rover);
        mission.ajouterEngin(drone);
        for (int x = 0; x < 5; x++) {
            mission.ajouterZoneObjectif(mars.getCarte().getZone(x, 0));
        }
    }

    @AfterEach
    void libererLesRessources() {
        if (mission.getEtat() == EtatMission.EN_COURS) {
            mission.terminer(Set.of());
        }
    }

    @Test
    void demarrageNominalReserveLesRessources() {
        mission.demarrer();

        assertEquals(EtatMission.EN_COURS, mission.getEtat());
        assertEquals(EtatEngin.EN_MISSION, rover.getEtat());
        assertSame(mission, piloteRover.getMissionEnCours());
        assertSame(piloteRover, mission.getPilotes().get(rover));
        assertSame(piloteDrone, mission.getPilotes().get(drone));
    }

    @Test
    void pasDeDroneSurUnCorpsSansAtmosphere() {
        Mission lunaire = new Mission(2, "Artemis", lune, LocalDate.of(2027, 1, 1), 1000, directeur);
        assertThrows(IllegalArgumentException.class, () -> lunaire.ajouterEngin(drone));
    }

    @Test
    void ilFautUnOperateurCompetentParEngin() {
        Rover second = new Rover(12, "Perseverance", new Position(0, 0));
        mission.ajouterEngin(second);

        assertThrows(MissionImpossibleException.class, () -> mission.demarrer());

        assertEquals(EtatMission.PLANIFIEE, mission.getEtat());
        assertEquals(EtatEngin.DISPONIBLE, rover.getEtat());
        assertTrue(piloteRover.estDisponible());
    }

    @Test
    void unEnginEnPanneNePeutPasPartir() {
        rover.mettreEnPanne();
        assertThrows(MissionImpossibleException.class, () -> mission.demarrer());
        rover.remettreEnService();
        mission.demarrer();
        assertEquals(EtatMission.EN_COURS, mission.getEtat());
    }

    @Test
    void personneNiEnginSurDeuxMissionsEnCours() {
        Mission autre = new Mission(3, "Phobos", mars, LocalDate.of(2027, 4, 1), 2000, directeur);
        autre.ajouterOperateur(piloteRover);
        autre.ajouterEngin(new Rover(13, "Sojourner", new Position(1, 1)));
        autre.ajouterZoneObjectif(mars.getCarte().getZone(0, 4));

        mission.demarrer();
        MissionImpossibleException e = assertThrows(MissionImpossibleException.class, () -> autre.demarrer());
        assertTrue(e.getMessage().contains("déjà engagé"));
    }

    @Test
    void laCompositionNEstPlusModifiableApresLeDepart() {
        mission.demarrer();
        assertThrows(IllegalStateException.class, () -> mission.ajouterEngin(new Rover(14, "X", new Position(0, 0))));
    }

    @ParameterizedTest(name = "{1} zones explorées sur 5 -> réussie = {2}")
    @CsvSource({ "5, 5, true", "5, 4, true", "5, 3, false", "5, 0, false" })
    void regleDesSoixanteDixPourCent(int objectifs, int explorees, boolean reussieAttendue) {
        mission.demarrer();
        List<Zone> zones = mission.getZonesObjectifs();
        assertEquals(objectifs, zones.size());
        for (int i = 0; i < explorees; i++) {
            mission.explorer(zones.get(i), drone, new Random(i));
        }
        mission.terminer(Set.of(rover));

        assertEquals(EtatMission.TERMINEE, mission.getEtat());
        assertEquals(reussieAttendue, mission.isReussie());
        assertEquals(reussieAttendue ? 5000.0 : 0.0, directeur.calculerBudgetTotalMissionsReussites(), 0.001);

        assertEquals(EtatEngin.EN_PANNE, rover.getEtat());
        assertEquals(EtatEngin.DISPONIBLE, drone.getEtat());
        assertTrue(piloteRover.estDisponible());
        assertEquals(explorees, mission.getRapport().orElseThrow().getNombreZonesExplorees());
        assertEquals(reussieAttendue, mission.getRapport().orElseThrow().isReussite());
    }
}
