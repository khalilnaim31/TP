package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CarteTest {
    private Carte carte;

    @BeforeEach
    void setUp() {
        carte = new Carte(100, 50);
    }

    @Test
    void largeurEtHauteurCorrectes() {
        assertEquals(100, carte.getLargeur());
        assertEquals(50, carte.getHauteur());
    }

    @Test
    void ajouterZonePuisLaRecupererParSesCoordonnees() {
        Zone zone = new Zone(new Position(1, 2), TypeTerrain.PLAINE, 5);
        carte.ajouterZone(zone);

        assertSame(zone, carte.getZone(1, 2));
        assertTrue(carte.contient(zone));
    }

    @Test
    void lesZonesGardentLeurOrdre() {
        Zone z1 = new Zone(new Position(0, 0), TypeTerrain.PLAINE, 1);
        Zone z2 = new Zone(new Position(3, 4), TypeTerrain.CRATERE, 8);
        carte.ajouterZone(z1);
        carte.ajouterZone(z2);

        assertEquals(List.of(z1, z2), List.copyOf(carte.getZones()));
    }

    @Test
    void getZoneInexistanteLanceException() {
        assertThrows(IllegalArgumentException.class, () -> carte.getZone(0, 0));
    }

    @Test
    void zoneHorsCarteOuEnDoubleRefusee() {
        carte.ajouterZone(new Zone(new Position(1, 1), TypeTerrain.GLACE, 3));
        assertThrows(IllegalArgumentException.class,
                () -> carte.ajouterZone(new Zone(new Position(100, 0), TypeTerrain.PLAINE, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> carte.ajouterZone(new Zone(new Position(1, 1), TypeTerrain.PLAINE, 1)));
    }

    @Test
    void generationAleatoireRemplitToutLeRectangle() {
        Carte generee = Carte.genererAleatoirement(6, 5, new Random(42));
        assertEquals(30, generee.getNombreZones());
        assertEquals(0.0, generee.getTauxExploration(), 0.0001);
    }

    @Test
    void zonesExploreesTrieesParInteretPuisCoordonnees() {
        Zone a = new Zone(new Position(2, 0), TypeTerrain.PLAINE, 5);
        Zone b = new Zone(new Position(0, 1), TypeTerrain.PLAINE, 9);
        Zone c = new Zone(new Position(1, 0), TypeTerrain.PLAINE, 5);
        Zone pasExploree = new Zone(new Position(3, 3), TypeTerrain.PLAINE, 10);
        for (Zone z : List.of(a, b, c, pasExploree)) {
            carte.ajouterZone(z);
        }
        Drone drone = new Drone(1, "D", new Position(0, 0));
        drone.cartographier(a);
        drone.cartographier(b);
        drone.cartographier(c);

        assertEquals(List.of(b, c, a), carte.getZonesExplorees());
        assertEquals(0.75, carte.getTauxExploration(), 0.0001);
    }
}
