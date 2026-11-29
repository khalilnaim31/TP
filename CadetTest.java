package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CadetTest {
    private Directeur directeur;
    private CorpsCeleste titan;
    private Operateur tuteur;
    private Cadet cadet;

    @BeforeEach
    void setUp() {
        directeur = new Directeur(1, "Kranz", "Gene", "M", "06");
        titan = new CorpsCeleste("C4", "Titan", true, Carte.genererAleatoirement(5, 5, new Random(3)));
        tuteur = new Operateur(2, "Martin", "Claire", "F", "06", Competence.PILOTAGE_ROVER, Competence.GEOLOGIE);
        cadet = new Cadet(3, "Durand", "Paul", "M", "06", tuteur);
    }

    private void missionReussie(int numero) {
        Mission mission = new Mission(numero, "M" + numero, titan, LocalDate.of(2027, 1, numero), 100, directeur);
        Operateur pilote = cadet.getTuteur();
        Rover rover = new Rover(100 + numero, "R" + numero, new Position(0, 0));
        mission.ajouterOperateur(pilote);
        mission.ajouterEngin(rover);
        Zone zone = titan.getCarte().getZone(numero, 0);
        mission.ajouterZoneObjectif(zone);
        mission.demarrer();
        assertSame(mission, cadet.getMissionEnCours());
        mission.explorer(zone, rover, new Random(numero));
        mission.terminer(Set.of());
        assertTrue(mission.isReussie());
    }

    @Test
    void pasDeCadetSansTuteur() {
        assertThrows(IllegalArgumentException.class, () -> new Cadet(4, "A", "B", "F", "06", null));
    }

    @Test
    void leLienTuteurCadetEstMaintenuDansLesDeuxSens() {
        assertTrue(tuteur.getCadets().contains(cadet));
        Operateur autre = new Operateur(5, "Petit", "Lou", "F", "06", Competence.TELECOMMUNICATION);

        cadet.changeTuteur(autre);

        assertFalse(tuteur.getCadets().contains(cadet));
        assertTrue(autre.getCadets().contains(cadet));
        assertSame(autre, cadet.getTuteur());
    }

    @Test
    void promotionApresTroisMissionsReussiesAvecLesCompetencesDuTuteur() {
        missionReussie(1);
        missionReussie(2);
        assertFalse(cadet.peutDevenirOperateur());
        assertThrows(IllegalStateException.class, () -> cadet.promouvoir());

        missionReussie(3);
        assertTrue(cadet.peutDevenirOperateur());

        Operateur promu = cadet.promouvoir();
        assertEquals(cadet.getId(), promu.getId());
        assertEquals("Durand", promu.getNom());
        assertEquals(EnumSet.of(Competence.PILOTAGE_ROVER, Competence.GEOLOGIE), promu.getCompetences());
        assertTrue(cadet.estPromu());
        assertFalse(tuteur.getCadets().contains(cadet));
    }
}
