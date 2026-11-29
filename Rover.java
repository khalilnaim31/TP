package uphf.astro.modele;

import java.util.Random;

public class Rover extends Engin implements Preleveur {
	public static final double MASSE_MIN = 0.1;
	public static final double MASSE_MAX = 5.0;

	public Rover(int id, String nom, Position position) {
		super(id, nom, position);
	}

	@Override
	public Competence competenceRequise() {
		return Competence.PILOTAGE_ROVER;
	}

	@Override
	public Echantillon preleverEchantillon(Zone zone, Random random) {
		return explorer(zone, random).echantillon();
	}

	@Override
	protected Exploration realiserExploration(Zone zone, Random random) {
		Random alea = random != null ? random : new Random();
		TypeEchantillon type = switch (zone.getTypeTerrain()) {
			case GLACE -> TypeEchantillon.GLACE;
			case CRATERE, FALAISE -> TypeEchantillon.ROCHE;
			case PLAINE -> alea.nextBoolean() ? TypeEchantillon.ROCHE : TypeEchantillon.POUSSIERE;
		};
		double masse = Math.round((MASSE_MIN + alea.nextDouble() * (MASSE_MAX - MASSE_MIN)) * 100.0) / 100.0;
		return new Exploration(zone, this, new Echantillon(masse, type, zone));
	}
}
