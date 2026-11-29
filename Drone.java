package uphf.astro.modele;

import java.util.Random;

public class Drone extends Engin implements Cartographe {
	public Drone(int id, String nom, Position position) {
		super(id, nom, position);
	}

	@Override
	public Competence competenceRequise() {
		return Competence.PILOTAGE_DRONE;
	}

	@Override
	public boolean peutOpererSur(CorpsCeleste corps) {
		return corps.hasAtmosphere();
	}

	@Override
	public void cartographier(Zone zone) {
		explorer(zone, null);
	}

	@Override
	protected Exploration realiserExploration(Zone zone, Random random) {
		zone.setCartographie(true);
		return new Exploration(zone, this, null);
	}
}
