package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ZoneTest {
    @ParameterizedTest
    @ValueSource(ints = { -1, 11, 100 })
    void interetHorsBornesRefuse(int interet) {
        assertThrows(IllegalArgumentException.class,
                () -> new Zone(new Position(0, 0), TypeTerrain.PLAINE, interet));
    }

    @ParameterizedTest
    @ValueSource(ints = { 0, 5, 10 })
    void interetDansLesBornesAccepte(int interet) {
        assertEquals(interet, new Zone(new Position(0, 0), TypeTerrain.PLAINE, interet).getInteretScientifique());
    }

    @Test
    void uneSeuleExplorationParTypeDeVehicule() {
        Zone zone = new Zone(new Position(1, 1), TypeTerrain.GLACE, 7);
        Rover rover1 = new Rover(1, "R1", new Position(0, 0));
        Rover rover2 = new Rover(2, "R2", new Position(0, 0));
        Drone drone = new Drone(3, "D1", new Position(0, 0));

        Echantillon echantillon = rover1.preleverEchantillon(zone, new Random(1));
        assertNotNull(echantillon);
        assertEquals(TypeEchantillon.GLACE, echantillon.getType());

        assertFalse(zone.peutEtreExploreePar(rover2));
        assertThrows(IllegalStateException.class, () -> rover2.preleverEchantillon(zone, new Random(1)));

        assertTrue(zone.peutEtreExploreePar(drone));
        drone.cartographier(zone);
        assertTrue(zone.isCartographie());
        assertEquals(Set.of(Rover.class, Drone.class), zone.getExplorePar());
    }

    @Test
    void unEnginEnPanneNExplorePas() {
        Zone zone = new Zone(new Position(1, 1), TypeTerrain.PLAINE, 2);
        Rover rover = new Rover(1, "R1", new Position(0, 0));
        rover.mettreEnPanne();
        assertThrows(IllegalStateException.class, () -> rover.preleverEchantillon(zone, new Random()));
        assertFalse(zone.estExploree());
    }
}
