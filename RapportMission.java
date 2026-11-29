package uphf.astro.modele;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;

@Entity
@Table(name = "RAPPORT_MISSION")
@NamedQueries({
		@NamedQuery(name = RapportMission.TOUS,
				query = "SELECT r FROM RapportMission r ORDER BY r.dateMission, r.id"),
		@NamedQuery(name = RapportMission.PAR_CORPS,
				query = "SELECT r FROM RapportMission r WHERE r.corpsCeleste = :corps ORDER BY r.dateMission, r.id")
})
public class RapportMission {
	public static final String TOUS = "RapportMission.tous";
	public static final String PAR_CORPS = "RapportMission.parCorps";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private String nomMission;

	@Column(name = "date_mission", nullable = false)
	private LocalDate dateMission;

	@Column(nullable = false)
	private String corpsCeleste;

	private int nombreZonesExplorees;
	private int nombreEchantillons;
	private int interetScientifiqueTotal;
	private boolean reussite;
	private double budget;

	protected RapportMission() {
	}

	public RapportMission(String nomMission, LocalDate date, String corpsCeleste, int nombreZonesExplorees,
			int nombreEchantillons, int interetScientifiqueTotal, boolean reussite, double budget) {
		this.nomMission = nomMission;
		this.dateMission = date;
		this.corpsCeleste = corpsCeleste;
		this.nombreZonesExplorees = nombreZonesExplorees;
		this.nombreEchantillons = nombreEchantillons;
		this.interetScientifiqueTotal = interetScientifiqueTotal;
		this.reussite = reussite;
		this.budget = budget;
	}

	public Long getId() {
		return id;
	}

	public String getNomMission() {
		return nomMission;
	}

	public LocalDate getDate() {
		return dateMission;
	}

	public String getCorpsCeleste() {
		return corpsCeleste;
	}

	public int getNombreZonesExplorees() {
		return nombreZonesExplorees;
	}

	public int getNombreEchantillons() {
		return nombreEchantillons;
	}

	public int getInteretScientifiqueTotal() {
		return interetScientifiqueTotal;
	}

	public boolean isReussite() {
		return reussite;
	}

	public double getBudget() {
		return budget;
	}

	@Override
	public String toString() {
		return String.format("Rapport #%s %s (%s, %s) : %d zones explorées, %d échantillons, intérêt %d, %s, budget %.0f",
				id, nomMission, corpsCeleste, dateMission, nombreZonesExplorees, nombreEchantillons,
				interetScientifiqueTotal, reussite ? "RÉUSSIE" : "ÉCHOUÉE", budget);
	}
}
