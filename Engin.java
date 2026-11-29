package uphf.astro.modele;

import java.util.Objects;
import java.util.Random;

public abstract class Engin implements Deplacement {
	private final int id;
	private final String nom;
	private volatile Position position;
	private volatile EtatEngin etat;

	protected Engin(int id, String nom, Position position) {
		if (nom == null || nom.isBlank()) {
			throw new IllegalArgumentException("Un engin doit avoir un nom");
		}
		this.id = id;
		this.nom = nom;
		this.position = Objects.requireNonNull(position, "La position ne peut pas être null");
		this.etat = EtatEngin.DISPONIBLE;
	}

	public abstract Competence competenceRequise();

	protected abstract Exploration realiserExploration(Zone zone, Random random);

	public boolean peutOpererSur(CorpsCeleste corps) {
		return true;
	}

	public final Exploration explorer(Zone zone, Random random) {
		Objects.requireNonNull(zone, "La zone ne peut pas être null");
		verifierPasEnPanne();
		if (!zone.marquerExploration(getClass())) {
			throw new IllegalStateException(zone + " a déjà été explorée par un " + getClass().getSimpleName());
		}
		deplacer(zone.getPosition());
		return realiserExploration(zone, random);
	}

	@Override
	public void deplacer(Position nouvellePosition) {
		if (nouvellePosition == null) {
			throw new IllegalArgumentException("La position ne peut pas être null");
		}
		verifierPasEnPanne();
		this.position = nouvellePosition;
	}

	protected void verifierPasEnPanne() {
		if (etat == EtatEngin.EN_PANNE) {
			throw new IllegalStateException(nom + " est en panne");
		}
	}

	public synchronized void mettreEnPanne() {
		this.etat = EtatEngin.EN_PANNE;
	}

	public synchronized void remettreEnService() {
		if (etat == EtatEngin.EN_MISSION) {
			throw new IllegalStateException(nom + " est en mission");
		}
		this.etat = EtatEngin.DISPONIBLE;
	}

	synchronized void affecterAMission() {
		if (etat != EtatEngin.DISPONIBLE) {
			throw new IllegalStateException(nom + " n'est pas disponible (" + etat + ")");
		}
		etat = EtatEngin.EN_MISSION;
	}

	synchronized void libererApresMission(boolean enPanne) {
		etat = enPanne ? EtatEngin.EN_PANNE : EtatEngin.DISPONIBLE;
	}

	public int getId() {
		return id;
	}

	public String getNom() {
		return nom;
	}

	public Position getPosition() {
		return position;
	}

	public EtatEngin getEtat() {
		return etat;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " " + nom + " [" + etat + "]";
	}
}
