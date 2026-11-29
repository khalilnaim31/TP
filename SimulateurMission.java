package uphf.astro.modele;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Callable;

public class SimulateurMission implements Callable<RapportMission> {
	private final Mission mission;
	private final ParametresSimulation parametres;
	private final Random random;

	public SimulateurMission(Mission mission, ParametresSimulation parametres, Random random) {
		this.mission = Objects.requireNonNull(mission);
		this.parametres = Objects.requireNonNull(parametres);
		this.random = Objects.requireNonNull(random);
	}

	@Override
	public RapportMission call() {
		List<Engin> engins = mission.getEngins();
		List<Zone> zones = mission.getZonesObjectifs();

		boolean interrompue = false;
		try {
			Thread.sleep(parametres.dureeMs(zones.size(), engins.size()));
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			interrompue = true;
		}

		if (!interrompue) {
			for (Zone zone : zones) {
				if (random.nextDouble() < parametres.probaExploration()) {
					explorerParUnEnginTireAuSort(zone, engins);
				}
			}
		}

		Set<Engin> enPanne = new HashSet<>();
		for (Engin engin : engins) {
			if (random.nextDouble() < parametres.probaPanne()) {
				enPanne.add(engin);
			}
		}

		if (mission.getEtat() != EtatMission.EN_COURS) {
			return mission.getRapport().orElseThrow();
		}
		return mission.terminer(enPanne);
	}

	private void explorerParUnEnginTireAuSort(Zone zone, List<Engin> engins) {
		List<Engin> candidats = new ArrayList<>();
		for (Engin engin : engins) {
			if (engin.getEtat() != EtatEngin.EN_PANNE && zone.peutEtreExploreePar(engin)) {
				candidats.add(engin);
			}
		}
		if (candidats.isEmpty()) {
			return;
		}
		Engin choisi = candidats.get(random.nextInt(candidats.size()));
		try {
			mission.explorer(zone, choisi, random);
		} catch (IllegalStateException dejaExploree) {
		}
	}
}
