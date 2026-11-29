package uphf.astro.modele;

public record ParametresSimulation(long tempsParZoneMs, double probaExploration, double probaPanne) {
	public static final ParametresSimulation PAR_DEFAUT = new ParametresSimulation(200, 0.8, 0.1);

	public ParametresSimulation {
		if (tempsParZoneMs < 0) {
			throw new IllegalArgumentException("Le temps par zone ne peut pas être négatif");
		}
		verifierProba(probaExploration, "probaExploration");
		verifierProba(probaPanne, "probaPanne");
	}

	private static void verifierProba(double p, String nom) {
		if (p < 0.0 || p > 1.0) {
			throw new IllegalArgumentException(nom + " doit être entre 0 et 1");
		}
	}

	public long dureeMs(int nombreZones, int nombreEngins) {
		if (nombreEngins <= 0) {
			throw new IllegalArgumentException("Il faut au moins un engin");
		}
		return nombreZones * tempsParZoneMs / nombreEngins;
	}

	public ParametresSimulation avecTempsParZone(long ms) {
		return new ParametresSimulation(ms, probaExploration, probaPanne);
	}
}
