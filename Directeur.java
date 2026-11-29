package uphf.astro.modele;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Directeur extends Personne {
	private final Set<Mission> missions = Collections.synchronizedSet(new LinkedHashSet<>());

	public Directeur(int id, String nom, String prenom, String genre, String telephone) {
		super(id, nom, prenom, genre, telephone);
	}

	public void ajouterMission(Mission mission) {
		if (mission == null) {
			throw new IllegalArgumentException("La mission ne peut pas être null");
		}
		if (mission.getDirecteur() != this) {
			throw new IllegalArgumentException("Cette mission est dirigée par un autre directeur");
		}
		missions.add(mission);
	}

	public Set<Mission> getMissions() {
		synchronized (missions) {
			return Set.copyOf(missions);
		}
	}

	public int calculerNombreMissionReussies() {
		int n = 0;
		for (Mission mission : getMissions()) {
			if (mission.isReussie()) {
				n++;
			}
		}
		return n;
	}

	public double calculerBudgetTotalMissionsReussites() {
		double total = 0.0;
		for (Mission mission : getMissions()) {
			if (mission.isReussie()) {
				total += mission.getBudget();
			}
		}
		return total;
	}
}
