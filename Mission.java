package uphf.astro.modele;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

public class Mission implements Comparable<Mission> {
	public static final int SEUIL_REUSSITE_POURCENT = 70;

	static final Object VERROU_AFFECTATIONS = new Object();

	public static final Comparator<Mission> PAR_BUDGET_DECROISSANT =
			Comparator.comparingDouble(Mission::getBudget).reversed()
					.thenComparing(Comparator.naturalOrder());

	private static final Comparator<Mission> ORDRE_NATUREL =
			Comparator.comparing(Mission::getDateLancement)
					.thenComparing(Mission::getNom)
					.thenComparingInt(Mission::getId);

	private final int id;
	private final String nom;
	private final CorpsCeleste corpsCeleste;
	private final LocalDate dateLancement;
	private final double budget;
	private final Directeur directeur;

	private final Set<Operateur> operateurs = new LinkedHashSet<>();
	private final Set<Engin> engins = new LinkedHashSet<>();
	private final Set<Zone> zonesObjectifs = new LinkedHashSet<>();

	private final Map<Engin, Operateur> pilotes = new LinkedHashMap<>();
	private final Set<Cadet> cadetsParticipants = new LinkedHashSet<>();
	private final Set<Zone> zonesExplorees = new LinkedHashSet<>();
	private final List<Echantillon> echantillons = new ArrayList<>();

	private final List<MissionListener> observateurs = new CopyOnWriteArrayList<>();

	private volatile EtatMission etat = EtatMission.PLANIFIEE;
	private volatile boolean reussie;
	private volatile RapportMission rapport;

	public Mission(int id, String nom, CorpsCeleste corpsCeleste, LocalDate dateLancement, double budget,
			Directeur directeur) {
		if (nom == null || nom.isBlank()) {
			throw new IllegalArgumentException("Une mission doit avoir un nom");
		}
		if (budget < 0) {
			throw new IllegalArgumentException("Le budget ne peut pas être négatif");
		}
		this.id = id;
		this.nom = nom;
		this.corpsCeleste = Objects.requireNonNull(corpsCeleste, "Une mission vise un corps céleste");
		this.dateLancement = Objects.requireNonNull(dateLancement, "La date de lancement est obligatoire");
		this.budget = budget;
		this.directeur = Objects.requireNonNull(directeur, "Pas de mission sans directeur");
		directeur.ajouterMission(this);
	}

	public synchronized void ajouterOperateur(Operateur operateur) {
		if (operateur == null) {
			throw new IllegalArgumentException("L'opérateur ne peut pas être null");
		}
		verifierPlanifiee();
		operateurs.add(operateur);
	}

	public synchronized void ajouterEngin(Engin engin) {
		if (engin == null) {
			throw new IllegalArgumentException("L'engin ne peut pas être null");
		}
		verifierPlanifiee();
		if (!engin.peutOpererSur(corpsCeleste)) {
			throw new IllegalArgumentException(engin.getNom() + " ne peut pas opérer sur " + corpsCeleste);
		}
		engins.add(engin);
	}

	public synchronized void ajouterZoneObjectif(Zone zone) {
		if (zone == null) {
			throw new IllegalArgumentException("La zone ne peut pas être null");
		}
		verifierPlanifiee();
		Carte carte = corpsCeleste.getCarte();
		if (carte == null || !carte.contient(zone)) {
			throw new IllegalArgumentException(zone + " n'appartient pas à la carte de " + corpsCeleste.getNom());
		}
		zonesObjectifs.add(zone);
	}

	private void verifierPlanifiee() {
		if (etat != EtatMission.PLANIFIEE) {
			throw new IllegalStateException("La mission " + nom + " n'est plus modifiable (" + etat + ")");
		}
	}

	void demarrer() {
		synchronized (VERROU_AFFECTATIONS) {
			synchronized (this) {
				verifierConditionsDeDemarrage();
				Map<Engin, Operateur> affectation = affecterPilotes();

				pilotes.putAll(affectation);
				for (Engin engin : engins) {
					engin.affecterAMission();
				}
				for (Operateur operateur : operateurs) {
					operateur.setMissionEnCours(this);
					cadetsParticipants.addAll(operateur.getCadets());
				}
				etat = EtatMission.EN_COURS;
			}
		}
	}

	private void verifierConditionsDeDemarrage() {
		if (etat != EtatMission.PLANIFIEE) {
			throw new MissionImpossibleException("Seule une mission planifiée peut démarrer");
		}
		if (engins.isEmpty()) {
			throw new MissionImpossibleException(nom + " : aucun engin");
		}
		if (zonesObjectifs.isEmpty()) {
			throw new MissionImpossibleException(nom + " : aucune zone objectif");
		}
		for (Engin engin : engins) {
			if (!engin.peutOpererSur(corpsCeleste)) {
				throw new MissionImpossibleException(engin.getNom() + " ne peut pas opérer sur " + corpsCeleste);
			}
			if (engin.getEtat() != EtatEngin.DISPONIBLE) {
				throw new MissionImpossibleException(engin.getNom() + " n'est pas disponible (" + engin.getEtat() + ")");
			}
		}
		for (Operateur operateur : operateurs) {
			if (!operateur.estDisponible()) {
				throw new MissionImpossibleException(operateur + " est déjà engagé sur "
						+ operateur.getMissionEnCours().getNom());
			}
		}
	}

	private Map<Engin, Operateur> affecterPilotes() {
		Map<Operateur, Engin> enginDe = new HashMap<>();
		List<Operateur> candidats = new ArrayList<>(operateurs);
		for (Engin engin : engins) {
			if (!chercherPilote(engin, candidats, enginDe, new HashSet<>())) {
				throw new MissionImpossibleException(nom + " : aucun opérateur " + engin.competenceRequise()
						+ " disponible pour " + engin.getNom());
			}
		}
		Map<Engin, Operateur> piloteDe = new HashMap<>();
		enginDe.forEach((operateur, engin) -> piloteDe.put(engin, operateur));
		Map<Engin, Operateur> resultat = new LinkedHashMap<>();
		for (Engin engin : engins) {
			resultat.put(engin, piloteDe.get(engin));
		}
		return resultat;
	}

	private static boolean chercherPilote(Engin engin, List<Operateur> candidats, Map<Operateur, Engin> enginDe,
			Set<Operateur> dejaVus) {
		for (Operateur op : candidats) {
			if (op.possede(engin.competenceRequise()) && dejaVus.add(op)) {
				Engin actuel = enginDe.get(op);
				if (actuel == null || chercherPilote(actuel, candidats, enginDe, dejaVus)) {
					enginDe.put(op, engin);
					return true;
				}
			}
		}
		return false;
	}

	public synchronized Exploration explorer(Zone zone, Engin engin, Random random) {
		if (etat != EtatMission.EN_COURS) {
			throw new IllegalStateException("La mission " + nom + " n'est pas en cours");
		}
		if (!zonesObjectifs.contains(zone)) {
			throw new IllegalArgumentException(zone + " n'est pas un objectif de " + nom);
		}
		if (!engins.contains(engin)) {
			throw new IllegalArgumentException(engin.getNom() + " ne participe pas à " + nom);
		}
		Exploration exploration = engin.explorer(zone, random);
		zonesExplorees.add(zone);
		exploration.getEchantillon().ifPresent(echantillons::add);
		return exploration;
	}

	public RapportMission terminer(Collection<? extends Engin> enginsEnPanne) {
		RapportMission nouveauRapport;
		synchronized (VERROU_AFFECTATIONS) {
			synchronized (this) {
				if (etat != EtatMission.EN_COURS) {
					throw new IllegalStateException("Seule une mission en cours peut être terminée");
				}
				reussie = zonesObjectifs.size() > 0
						&& zonesExplorees.size() * 100 >= SEUIL_REUSSITE_POURCENT * zonesObjectifs.size();

				for (Engin engin : engins) {
					engin.libererApresMission(enginsEnPanne != null && enginsEnPanne.contains(engin));
				}
				for (Operateur operateur : operateurs) {
					operateur.setMissionEnCours(null);
				}
				if (reussie) {
					for (Cadet cadet : cadetsParticipants) {
						cadet.ajouterMissionReussie();
					}
				}
				int interetTotal = zonesExplorees.stream().mapToInt(Zone::getInteretScientifique).sum();
				nouveauRapport = new RapportMission(nom, dateLancement, corpsCeleste.getNom(),
						zonesExplorees.size(), echantillons.size(), interetTotal, reussie, budget);
				rapport = nouveauRapport;
				etat = EtatMission.TERMINEE;
			}
		}

		for (MissionListener observateur : observateurs) {
			observateur.missionTerminee(this, nouveauRapport);
		}
		return nouveauRapport;
	}

	public void ajouterObservateur(MissionListener observateur) {
		observateurs.add(Objects.requireNonNull(observateur));
	}

	public int getId() {
		return id;
	}

	public String getNom() {
		return nom;
	}

	public CorpsCeleste getCorpsCeleste() {
		return corpsCeleste;
	}

	public LocalDate getDateLancement() {
		return dateLancement;
	}

	public double getBudget() {
		return budget;
	}

	public Directeur getDirecteur() {
		return directeur;
	}

	public EtatMission getEtat() {
		return etat;
	}

	public boolean isReussie() {
		return reussie;
	}

	public Optional<RapportMission> getRapport() {
		return Optional.ofNullable(rapport);
	}

	public synchronized List<Operateur> getOperateurs() {
		return List.copyOf(operateurs);
	}

	public synchronized List<Engin> getEngins() {
		return List.copyOf(engins);
	}

	public synchronized List<Zone> getZonesObjectifs() {
		return List.copyOf(zonesObjectifs);
	}

	public synchronized Set<Zone> getZonesExplorees() {
		return Collections.unmodifiableSet(new LinkedHashSet<>(zonesExplorees));
	}

	public synchronized List<Echantillon> getEchantillons() {
		return List.copyOf(echantillons);
	}

	public synchronized Map<Engin, Operateur> getPilotes() {
		return Collections.unmodifiableMap(new LinkedHashMap<>(pilotes));
	}

	public synchronized Set<Cadet> getCadetsParticipants() {
		return Collections.unmodifiableSet(new LinkedHashSet<>(cadetsParticipants));
	}

	public synchronized Map<TypeEchantillon, List<Echantillon>> getEchantillonsParType() {
		return echantillons.stream().collect(Collectors.groupingBy(Echantillon::getType,
				() -> new EnumMap<>(TypeEchantillon.class), Collectors.toList()));
	}

	@Override
	public int compareTo(Mission autre) {
		return ORDRE_NATUREL.compare(this, autre);
	}

	@Override
	public String toString() {
		return "Mission " + nom + " (" + corpsCeleste.getNom() + ", " + dateLancement + ", " + etat
				+ (etat == EtatMission.TERMINEE ? (reussie ? ", réussie" : ", échouée") : "") + ")";
	}
}
