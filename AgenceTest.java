package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AgenceTest {
    private static final long TEMPS_PAR_ZONE_MS = 20;

    private Agence agence;
    private Directeur directeur;
    private CorpsCeleste mars;

    @BeforeEach
    void setUp() {
        agence = creerAgence(TEMPS_PAR_ZONE_MS, 42);
    }

    @AfterEach
    void tearDown() {
        agence.close();
        assertTrue(agence.estFermee(), "aucun thread ne doit continuer à tourner");
    }

    private Agence creerAgence(long tempsParZone, long graine) {
        Agence nouvelle = new Agence(ParametresSimulation.PAR_DEFAUT.avecTempsParZone(tempsParZone), graine, null);
        directeur = new Directeur(1, "Kranz", "Gene", "M", "06");
        mars = new CorpsCeleste("C1", "Mars", true, Carte.genererAleatoirement(8, 8, new Random(graine)));
        nouvelle.ajouterPersonne(directeur);
        nouvelle.ajouterCorpsCeleste(mars);
        return nouvelle;
    }

    private Mission planifier(Agence cible, int numero, LocalDate date, int nombreZones) {
        Operateur pilote = new Operateur(100 + numero, "Pilote" + numero, "P", "F", "06", Competence.PILOTAGE_ROVER);
        Rover rover = new Rover(numero, "Rover" + numero, new Position(0, 0));
        cible.ajouterPersonne(pilote);
        cible.ajouterEngin(rover);
        Mission mission = new Mission(numero, "Mission" + numero, mars, date, 1000.0 * numero, directeur);
        mission.ajouterOperateur(pilote);
        mission.ajouterEngin(rover);
        for (int i = 0; i < nombreZones; i++) {
            mission.ajouterZoneObjectif(mars.getCarte().getZone(numero % 8, i));
        }
        cible.planifierMission(mission);
        return mission;
    }

    @Test
    void lancerPuisRecupererLeRapport() throws Exception {
        Mission mission = planifier(agence, 1, LocalDate.of(2027, 1, 1), 5);

        assertSame(mission, agence.lancerProchaineMission());
        assertEquals(EtatMission.EN_COURS, mission.getEtat());

        RapportMission rapport = agence.attendreRapport(mission, 5, TimeUnit.SECONDS);
        assertNotNull(rapport);
        assertEquals(EtatMission.TERMINEE, mission.getEtat());
        assertEquals("Mission1", rapport.getNomMission());
        assertEquals(List.of(mission), agence.getMissionsTerminees());
    }

    @Test
    void laMissionLaPlusProcheEstLanceeEnPremier() {
        Mission tard = planifier(agence, 1, LocalDate.of(2028, 6, 1), 1);
        Mission tot = planifier(agence, 2, LocalDate.of(2027, 2, 1), 1);
        Mission milieu = planifier(agence, 3, LocalDate.of(2027, 9, 1), 1);

        assertEquals(List.of(tot, milieu, tard), agence.getMissionsPlanifiees());
        assertSame(tot, agence.lancerProchaineMission());
    }

    @Test
    void auPlusTroisMissionsEnCours() throws Exception {
        agence.close();
        agence = creerAgence(300, 42);
        List<Mission> missions = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            missions.add(planifier(agence, i, LocalDate.of(2027, i, 1), 2));
        }
        agence.lancerProchaineMission();
        agence.lancerProchaineMission();
        agence.lancerProchaineMission();

        assertThrows(MissionImpossibleException.class, () -> agence.lancerProchaineMission());
        assertEquals(3, agence.getNombreMissionsEnCours());

        agence.attendreRapport(missions.get(0), 5, TimeUnit.SECONDS);
        assertSame(missions.get(3), agence.lancerProchaineMission());
    }

    @Test
    void deuxLancementsSimultanesNeDepassentPasTrois() throws Exception {
        agence.close();
        agence = creerAgence(300, 42);
        for (int i = 1; i <= 6; i++) {
            planifier(agence, i, LocalDate.of(2027, i, 1), 2);
        }
        CountDownLatch depart = new CountDownLatch(1);
        AtomicInteger reussis = new AtomicInteger();
        List<Thread> lanceurs = new ArrayList<>();
        for (int t = 0; t < 4; t++) {
            Thread lanceur = new Thread(() -> {
                try {
                    depart.await();
                    agence.lancerProchaineMission();
                    reussis.incrementAndGet();
                } catch (MissionImpossibleException | InterruptedException refuse) {
                }
            });
            lanceurs.add(lanceur);
            lanceur.start();
        }
        depart.countDown();
        for (Thread lanceur : lanceurs) {
            lanceur.join();
        }

        assertEquals(3, reussis.get());
        assertEquals(3, agence.getNombreMissionsEnCours());
        assertEquals(3, agence.getMissionsPlanifiees().size());
    }

    @Test
    void attenteDuRapportAvecDelaiMaximal() {
        agence.close();
        agence = creerAgence(1000, 42);
        Mission longue = planifier(agence, 1, LocalDate.of(2027, 1, 1), 1);
        agence.lancerProchaineMission();

        assertThrows(TimeoutException.class, () -> agence.attendreRapport(longue, 10, TimeUnit.MILLISECONDS));
    }

    @ParameterizedTest(name = "graine {0}")
    @ValueSource(longs = { 1, 42, 2026 })
    void memeGraineMemeResultat(long graine) throws Exception {
        RapportMission premier = simulerUneMission(graine);
        RapportMission second = simulerUneMission(graine);

        assertEquals(premier.getNombreZonesExplorees(), second.getNombreZonesExplorees());
        assertEquals(premier.getNombreEchantillons(), second.getNombreEchantillons());
        assertEquals(premier.getInteretScientifiqueTotal(), second.getInteretScientifiqueTotal());
        assertEquals(premier.isReussite(), second.isReussite());
    }

    private RapportMission simulerUneMission(long graine) throws Exception {
        try (Agence locale = creerAgence(5, graine)) {
            Mission mission = planifier(locale, 1, LocalDate.of(2027, 1, 1), 8);
            locale.lancerProchaineMission();
            return locale.attendreRapport(mission, 5, TimeUnit.SECONDS);
        }
    }

    @Test
    void apresFermetureOnNeLancePlusRien() {
        planifier(agence, 1, LocalDate.of(2027, 1, 1), 1);
        agence.close();
        assertThrows(IllegalStateException.class, () -> agence.lancerProchaineMission());
    }
}
