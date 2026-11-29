package uphf.astro.modele;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class Zone {
    public static final int INTERET_MIN = 0;
    public static final int INTERET_MAX = 10;

    public static final Comparator<Zone> PAR_INTERET_PUIS_COORDONNEES =
            Comparator.comparingInt(Zone::getInteretScientifique).reversed()
                    .thenComparing(Zone::getPosition);

    private final Position position;
    private final TypeTerrain typeTerrain;
    private final int interetScientifique;
    private boolean cartographie;
    private final Set<Class<? extends Engin>> explorePar = new HashSet<>();

    public Zone(Position position, TypeTerrain typeTerrain, int interetScientifique) {
        if (interetScientifique < INTERET_MIN || interetScientifique > INTERET_MAX) {
            throw new IllegalArgumentException("L'intérêt scientifique doit être entre "
                    + INTERET_MIN + " et " + INTERET_MAX + " (reçu : " + interetScientifique + ")");
        }
        this.position = Objects.requireNonNull(position, "La position est obligatoire");
        this.typeTerrain = Objects.requireNonNull(typeTerrain, "Le type de terrain est obligatoire");
        this.interetScientifique = interetScientifique;
    }

    synchronized boolean marquerExploration(Class<? extends Engin> typeEngin) {
        return explorePar.add(typeEngin);
    }

    synchronized void setCartographie(boolean cartographie) {
        this.cartographie = cartographie;
    }

    public synchronized boolean peutEtreExploreePar(Engin engin) {
        return !explorePar.contains(engin.getClass());
    }

    public synchronized boolean estExploree() {
        return !explorePar.isEmpty();
    }

    public synchronized Set<Class<? extends Engin>> getExplorePar() {
        return Set.copyOf(explorePar);
    }

    public Position getPosition() {
        return position;
    }

    public synchronized boolean isCartographie() {
        return cartographie;
    }

    public TypeTerrain getTypeTerrain() {
        return typeTerrain;
    }

    public int getInteretScientifique() {
        return interetScientifique;
    }

    @Override
    public String toString() {
        return "Zone" + position + " " + typeTerrain + " intérêt=" + interetScientifique;
    }
}
