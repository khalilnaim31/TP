package uphf.astro.modele;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class Operateur extends Personne {
	public static final int MIN_COMPETENCES = 1;
	public static final int MAX_COMPETENCES = 3;

	private final Set<Competence> competences = EnumSet.noneOf(Competence.class);

	private final Set<Cadet> cadets = ConcurrentHashMap.newKeySet();

	private volatile Mission missionEnCours;

	public Operateur(int id, String nom, String prenom, String genre, String telephone,
			Competence competence, Competence... autres) {
		this(id, nom, prenom, genre, telephone, enEnsemble(competence, autres));
	}

	public Operateur(int id, String nom, String prenom, String genre, String telephone,
			Collection<Competence> competences) {
		super(id, nom, prenom, genre, telephone);
		initialiserCompetences(competences);
	}

	Operateur(Cadet cadet, Collection<Competence> competences) {
		super(cadet);
		initialiserCompetences(competences);
	}

	private void initialiserCompetences(Collection<Competence> liste) {
		if (liste == null || liste.isEmpty() || liste.contains(null)) {
			throw new IllegalArgumentException("Un opérateur doit avoir au moins une compétence");
		}
		Set<Competence> distinctes = EnumSet.copyOf(liste);
		if (distinctes.size() > MAX_COMPETENCES) {
			throw new IllegalArgumentException("Un opérateur a au plus " + MAX_COMPETENCES + " compétences");
		}
		competences.addAll(distinctes);
	}

	private static Set<Competence> enEnsemble(Competence premiere, Competence... autres) {
		if (premiere == null) {
			throw new IllegalArgumentException("Un opérateur doit avoir au moins une compétence");
		}
		Set<Competence> set = EnumSet.of(premiere);
		for (Competence c : autres) {
			if (c == null) {
				throw new IllegalArgumentException("Compétence null");
			}
			set.add(c);
		}
		return set;
	}

	public synchronized void ajouterCompetence(Competence competence) {
		if (competence == null) {
			throw new IllegalArgumentException("Compétence null");
		}
		if (!competences.contains(competence) && competences.size() >= MAX_COMPETENCES) {
			throw new IllegalStateException("Un opérateur a au plus " + MAX_COMPETENCES + " compétences");
		}
		competences.add(competence);
	}

	public synchronized void retirerCompetence(Competence competence) {
		if (competences.contains(competence) && competences.size() <= MIN_COMPETENCES) {
			throw new IllegalStateException("Un opérateur garde au moins une compétence");
		}
		competences.remove(competence);
	}

	public synchronized boolean possede(Competence competence) {
		return competences.contains(competence);
	}

	public synchronized Set<Competence> getCompetences() {
		return EnumSet.copyOf(competences);
	}

	public boolean estDisponible() {
		return missionEnCours == null;
	}

	public Mission getMissionEnCours() {
		return missionEnCours;
	}

	public Set<Cadet> getCadets() {
		return Set.copyOf(cadets);
	}

	void ajouterCadet(Cadet cadet) {
		cadets.add(cadet);
	}

	void retirerCadet(Cadet cadet) {
		cadets.remove(cadet);
	}

	void setMissionEnCours(Mission mission) {
		this.missionEnCours = mission;
	}
}
