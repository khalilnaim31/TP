package uphf.astro.modele;

import java.util.Objects;

public class Echantillon {
    private final double masse;
    private final TypeEchantillon type;
    private final Zone zone;

    public Echantillon(double masse, TypeEchantillon type, Zone zone) {
        if (masse <= 0) {
            throw new IllegalArgumentException("La masse doit être positive");
        }
        this.masse = masse;
        this.type = Objects.requireNonNull(type, "Le type est obligatoire");
        this.zone = Objects.requireNonNull(zone, "La zone est obligatoire");
    }

    public double getMasse() {
        return masse;
    }

    public TypeEchantillon getType() {
        return type;
    }

    public Zone getZone() {
        return zone;
    }

    @Override
    public String toString() {
        return type + " " + masse + " kg " + zone.getPosition();
    }
}
