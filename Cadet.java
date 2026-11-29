package uphf.astro.modele;

public class Cadet extends Personne {
	public static final int MISSIONS_POUR_PROMOTION = 3;

	private volatile Operateur tuteur;
	private int missionsReussies;
	private volatile Operateur promotion;

	public Cadet(int id, String nom, String prenom, String genre, String telephone, Operateur tuteur) {
		super(id, nom, prenom, genre, telephone);
		if (tuteur == null) {
			throw new IllegalArgumentException("Un cadet a obligatoirement un tuteur");
		}
		this.tuteur = tuteur;
		tuteur.ajouterCadet(this);
	}

	public void changeTuteur(Operateur nouveauTuteur) {
		if (nouveauTuteur == null) {
			throw new IllegalArgumentException("Le tuteur ne peut pas être null");
		}
		synchronized (Mission.VERROU_AFFECTATIONS) {
			verifierNonPromu();
			if (!tuteur.estDisponible() || !nouveauTuteur.estDisponible()) {
				throw new IllegalStateException("Impossible de changer de tuteur pendant une mission en cours");
			}
			tuteur.retirerCadet(this);
			tuteur = nouveauTuteur;
			nouveauTuteur.ajouterCadet(this);
		}
	}

	public Mission getMissionEnCours() {
		return tuteur.getMissionEnCours();
	}

	synchronized void ajouterMissionReussie() {
		this.missionsReussies++;
	}

	public synchronized boolean peutDevenirOperateur() {
		return promotion == null && missionsReussies >= MISSIONS_POUR_PROMOTION;
	}

	public synchronized Operateur promouvoir() {
		if (!peutDevenirOperateur()) {
			throw new IllegalStateException(this + " n'a pas encore " + MISSIONS_POUR_PROMOTION + " missions réussies");
		}
		Operateur nouveau = new Operateur(this, tuteur.getCompetences());
		tuteur.retirerCadet(this);
		promotion = nouveau;
		return nouveau;
	}

	private void verifierNonPromu() {
		if (promotion != null) {
			throw new IllegalStateException(this + " a déjà été promu opérateur");
		}
	}

	public boolean estPromu() {
		return promotion != null;
	}

	public Operateur getTuteur() {
		return tuteur;
	}

	public synchronized int getMissionsReussies() {
		return missionsReussies;
	}
}
