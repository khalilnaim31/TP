package uphf.astro.modele;

@FunctionalInterface
public interface MissionListener {
	void missionTerminee(Mission mission, RapportMission rapport);
}
