package uphf.astro.modele;

import java.util.List;
import java.util.Objects;

public class CorpsCeleste {
	private final String id;
	private final String nom;
	private final boolean atmosphere;
	private Carte carte;

	public CorpsCeleste(String id, String nom, boolean atmosphere) {
		if (nom == null || nom.isBlank()) {
			throw new IllegalArgumentException("Un corps céleste doit avoir un nom");
		}
		this.id = Objects.requireNonNull(id, "L'id est obligatoire");
		this.nom = nom;
		this.atmosphere = atmosphere;
	}

	public CorpsCeleste(String id, String nom, boolean atmosphere, Carte carte) {
		this(id, nom, atmosphere);
		setCarte(carte);
	}

	public String getId() {
		return id;
	}

	public String getNom() {
		return nom;
	}

	public boolean hasAtmosphere() {
		return atmosphere;
	}

	public Carte getCarte() {
		return carte;
	}

	public void setCarte(Carte carte) {
		Objects.requireNonNull(carte, "La carte ne peut pas être null");
		if (this.carte != null && this.carte != carte) {
			throw new IllegalStateException(nom + " possède déjà une carte");
		}
		this.carte = carte;
	}

	public List<Zone> getZonesExplorees() {
		return carte == null ? List.of() : carte.getZonesExplorees();
	}

	public double getTauxExploration() {
		return carte == null ? 0.0 : carte.getTauxExploration();
	}

	@Override
	public String toString() {
		return nom + (atmosphere ? " (atmosphère)" : " (sans atmosphère)");
	}
}
