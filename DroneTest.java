package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DroneTest {
    private Drone drone;

    @BeforeEach
    void setUp() {
        drone = new Drone(7, "Ingenuity", new Position(0, 0));
    }

    @Test
    void cartographierMarqueLaZone() {
        Zone zone = new Zone(new Position(2, 3), TypeTerrain.FALAISE, 7);
        assertFalse(zone.isCartographie());

        drone.cartographier(zone);

        assertTrue(zone.isCartographie());
    }

    @Test
    void droneEstUnCartographe() {
        assertTrue(drone instanceof Cartographe);
    }

    @Test
    void droneEstUnEngin() {
        assertTrue(drone instanceof Engin);
    }
}
