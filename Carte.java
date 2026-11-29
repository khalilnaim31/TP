package uphf.astro.modele;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

public class Carte {
    private final int largeur;
    private final int hauteur;
    private final Map<Position, Zone> zones = new LinkedHashMap<>();

    public Carte(int largeur, int hauteur) {
        if (largeur <= 0 || hauteur <= 0) {
            throw new IllegalArgumentException("Les dimensions de la carte doivent être positives");
        }
        this.largeur = largeur;
        this.hauteur = hauteur;
    }

    public static Carte genererAleatoirement(int largeur, int hauteur, Random random) {
        Carte carte = new Carte(largeur, hauteur);
        TypeTerrain[] terrains = TypeTerrain.values();
        for (int x = 0; x < largeur; x++) {
            for (int y = 0; y < hauteur; y++) {
                TypeTerrain terrain = terrains[random.nextInt(terrains.length)];
                int interet = random.nextInt(Zone.INTERET_MAX + 1);
                carte.ajouterZone(new Zone(new Position(x, y), terrain, interet));
            }
        }
        return carte;
    }

    public void ajouterZone(Zone zone) {
        if (zone == null) {
            throw new IllegalArgumentException("La zone ne peut pas être null");
        }
        Position p = zone.getPosition();
        if (p.x() < 0 || p.x() >= largeur || p.y() < 0 || p.y() >= hauteur) {
            throw new IllegalArgumentException(p + " est hors de la carte " + largeur + "x" + hauteur);
        }
        if (zones.containsKey(p)) {
            throw new IllegalArgumentException("Il existe déjà une zone en " + p);
        }
        zones.put(p, zone);
    }

    public Optional<Zone> getZone(Position position) {
        return Optional.ofNullable(zones.get(position));
    }

    public Zone getZone(int x, int y) {
        return getZone(new Position(x, y))
                .orElseThrow(() -> new IllegalArgumentException("Aucune zone en (" + x + ", " + y + ")"));
    }

    public boolean contient(Zone zone) {
        return zone != null && zones.get(zone.getPosition()) == zone;
    }

    public Collection<Zone> getZones() {
        return Collections.unmodifiableCollection(zones.values());
    }

    public List<Zone> getZonesExplorees() {
        return zones.values().stream()
                .filter(Zone::estExploree)
                .sorted(Zone.PAR_INTERET_PUIS_COORDONNEES)
                .toList();
    }

    public double getTauxExploration() {
        if (zones.isEmpty()) {
            return 0.0;
        }
        long explorees = zones.values().stream().filter(Zone::estExploree).count();
        return (double) explorees / zones.size();
    }

    public int getNombreZones() {
        return zones.size();
    }

    public int getLargeur() {
        return largeur;
    }

    public int getHauteur() {
        return hauteur;
    }
}
