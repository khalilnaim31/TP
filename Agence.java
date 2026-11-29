package uphf.astro.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class Agence implements AutoCloseable {
	public static final int MAX_MISSIONS_EN_COURS = 3;
	private static final long DELAI_ARRET_SECONDES = 30;

	private final Map<Integer, Personne> personnes = new ConcurrentHashMap<>();

	private final Map<Integer, Engin> engins = Collections.synchronizedMap(new LinkedHashMap<>());
	private final Map<String, CorpsCeleste> corpsCelestes = Collections.synchronizedMap(new LinkedHashMap<>());

	private final PriorityQueue<Mission> missionsPlanifiees = new PriorityQueue<>();
	private final Set<Mission> missionsEnCours = ConcurrentHashMap.newKeySet();
	private final List<Mission> missionsTerminees = new CopyOnWriteArrayList<>();
	private final Map<Mission, Future<RapportMission>> simulations = new ConcurrentHashMap<>();
	private final List<Operateur> promotions = new CopyOnWriteArrayList<>();

	private final Semaphore places = new Semaphore(MAX_MISSIONS_EN_COURS);
	private final ExecutorService executor;
	private final ParametresSimulation parametres;
	private final Random random;
	private final RapportRepository rapports;

	public Agence(ParametresSimulation parametres, long graine, RapportRepository rapports) {
		this.parametres = Objects.requireNonNull(parametres);
		this.random = new Random(graine);
		this.rapports = rapports;
		AtomicInteger numero = new AtomicInteger();
		this.executor = Executors.newFixedThreadPool(MAX_MISSIONS_EN_COURS,
				tache -> new Thread(tache, "simulation-" + numero.incrementAndGet()));
	}

	public void ajouterPersonne(Personne personne) {
		Objects.requireNonNull(personne);
		if (personnes.putIfAbsent(personne.getId(), personne) != null) {
			throw new IllegalArgumentException("Une personne d'id " + personne.getId() + " existe déjà");
		}
	}

	public void ajouterEngin(Engin engin) {
		Objects.requireNonNull(engin);
		if (engins.putIfAbsent(engin.getId(), engin) != null) {
			throw new IllegalArgumentException("Un engin d'id " + engin.getId() + " existe déjà");
		}
	}

	public void ajouterCorpsCeleste(CorpsCeleste corps) {
		Objects.requireNonNull(corps);
		if (corpsCelestes.putIfAbsent(corps.getNom(), corps) != null) {
			throw new IllegalArgumentException(corps.getNom() + " existe déjà");
		}
	}

	public synchronized void planifierMission(Mission mission) {
		Objects.requireNonNull(mission);
		if (mission.getEtat() != EtatMission.PLANIFIEE) {
			throw new IllegalArgumentException(mission.getNom() + " n'est pas planifiée");
		}
		if (missionsPlanifiees.contains(mission)) {
			throw new IllegalArgumentException(mission.getNom() + " est déjà planifiée");
		}
		mission.ajouterObservateur(this::surFinDeMission);
		missionsPlanifiees.add(mission);
	}

	public synchronized Mission lancerProchaineMission() {
		if (executor.isShutdown()) {
			throw new IllegalStateException("L'agence est fermée");
		}
		Mission mission = missionsPlanifiees.peek();
		if (mission == null) {
			throw new IllegalStateException("Aucune mission planifiée");
		}
		if (!places.tryAcquire()) {
			throw new MissionImpossibleException("Déjà " + MAX_MISSIONS_EN_COURS + " missions en cours");
		}
		try {
			mission.demarrer();
		} catch (RuntimeException e) {
			places.release();
			throw e;
		}
		missionsPlanifiees.poll();
		missionsEnCours.add(mission);
		Random graineMission = new Random(random.nextLong());
		simulations.put(mission, executor.submit(new SimulateurMission(mission, parametres, graineMission)));
		return mission;
	}

	public RapportMission attendreRapport(Mission mission, long delai, TimeUnit unite)
			throws InterruptedException, TimeoutException {
		Future<RapportMission> future = simulations.get(mission);
		if (future == null) {
			return mission.getRapport()
					.orElseThrow(() -> new IllegalStateException(mission.getNom() + " n'a pas été lancée"));
		}
		try {
			return future.get(delai, unite);
		} catch (ExecutionException e) {
			throw new IllegalStateException("La simulation de " + mission.getNom() + " a échoué", e.getCause());
		}
	}

	private void surFinDeMission(Mission mission, RapportMission rapport) {
		try {
			missionsEnCours.remove(mission);
			missionsTerminees.add(mission);
			for (Cadet cadet : mission.getCadetsParticipants()) {
				if (cadet.peutDevenirOperateur()) {
					Operateur nouvelOperateur = cadet.promouvoir();
					personnes.put(nouvelOperateur.getId(), nouvelOperateur);
					promotions.add(nouvelOperateur);
				}
			}
			if (rapports != null) {
				rapports.sauvegarder(rapport);
			}
		} finally {
			places.release();
		}
	}

	public synchronized List<Mission> getMissionsPlanifiees() {
		List<Mission> liste = new ArrayList<>(missionsPlanifiees);
		Collections.sort(liste);
		return liste;
	}

	public List<Mission> getMissionsEnCours() {
		List<Mission> liste = new ArrayList<>(missionsEnCours);
		Collections.sort(liste);
		return liste;
	}

	public List<Mission> getMissionsTerminees() {
		List<Mission> liste = new ArrayList<>(missionsTerminees);
		liste.sort(Mission.PAR_BUDGET_DECROISSANT);
		return liste;
	}

	public Map<EtatEngin, List<Engin>> getEnginsParEtat() {
		Map<EtatEngin, List<Engin>> parEtat = new EnumMap<>(EtatEngin.class);
		for (EtatEngin etat : EtatEngin.values()) {
			parEtat.put(etat, new ArrayList<>());
		}
		for (Engin engin : getEngins()) {
			parEtat.get(engin.getEtat()).add(engin);
		}
		return parEtat;
	}

	public List<Operateur> getOperateursDisponibles() {
		return getOperateurs().stream().filter(Operateur::estDisponible).toList();
	}

	public List<Operateur> getOperateursOccupes() {
		return getOperateurs().stream().filter(op -> !op.estDisponible()).toList();
	}

	public List<Zone> getZonesExplorees(CorpsCeleste corps) {
		return corps.getZonesExplorees();
	}

	public Map<TypeEchantillon, List<Echantillon>> getEchantillonsParType(Mission mission) {
		return mission.getEchantillonsParType();
	}

	public double getTauxExploration(CorpsCeleste corps) {
		return corps.getTauxExploration();
	}

	public List<RapportMission> getRapports() {
		return rapports == null ? List.of() : rapports.trouverTous();
	}

	public List<RapportMission> getRapports(CorpsCeleste corps) {
		return rapports == null ? List.of() : rapports.trouverParCorpsCeleste(corps.getNom());
	}

	public List<Directeur> getDirecteurs() {
		return personnesDeType(Directeur.class);
	}

	public List<Operateur> getOperateurs() {
		return personnesDeType(Operateur.class);
	}

	public List<Cadet> getCadets() {
		return personnesDeType(Cadet.class);
	}

	private <T extends Personne> List<T> personnesDeType(Class<T> type) {
		return personnes.values().stream()
				.filter(type::isInstance)
				.map(type::cast)
				.sorted(Comparator.comparingInt(Personne::getId))
				.collect(Collectors.toList());
	}

	public List<Engin> getEngins() {
		synchronized (engins) {
			return List.copyOf(engins.values());
		}
	}

	public List<CorpsCeleste> getCorpsCelestes() {
		synchronized (corpsCelestes) {
			return List.copyOf(corpsCelestes.values());
		}
	}

	public List<Operateur> getPromotions() {
		return List.copyOf(promotions);
	}

	public int getNombreMissionsEnCours() {
		return missionsEnCours.size();
	}

	@Override
	public void close() {
		executor.shutdown();
		try {
			if (!executor.awaitTermination(DELAI_ARRET_SECONDES, TimeUnit.SECONDS)) {
				executor.shutdownNow();
				executor.awaitTermination(DELAI_ARRET_SECONDES, TimeUnit.SECONDS);
			}
		} catch (InterruptedException e) {
			executor.shutdownNow();
			Thread.currentThread().interrupt();
		}
	}

	public boolean estFermee() {
		return executor.isTerminated();
	}
}
