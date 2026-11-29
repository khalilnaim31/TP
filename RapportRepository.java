package uphf.astro.modele;

import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;

public class RapportRepository implements AutoCloseable {
	public static final String UNITE_PERSISTANCE = "astro";
	public static final String URL_PAR_DEFAUT = "jdbc:h2:./data/astro";

	private final EntityManagerFactory emf;

	public RapportRepository() {
		this(URL_PAR_DEFAUT);
	}

	public RapportRepository(String urlJdbc) {
		this.emf = Persistence.createEntityManagerFactory(UNITE_PERSISTANCE,
				Map.of("jakarta.persistence.jdbc.url", urlJdbc));
	}

	public RapportMission sauvegarder(RapportMission rapport) {
		EntityManager em = emf.createEntityManager();
		EntityTransaction tx = em.getTransaction();
		try {
			tx.begin();
			em.persist(rapport);
			tx.commit();
			return rapport;
		} catch (RuntimeException e) {
			if (tx.isActive()) {
				tx.rollback();
			}
			throw e;
		} finally {
			em.close();
		}
	}

	public List<RapportMission> trouverTous() {
		EntityManager em = emf.createEntityManager();
		try {
			return em.createNamedQuery(RapportMission.TOUS, RapportMission.class).getResultList();
		} finally {
			em.close();
		}
	}

	public List<RapportMission> trouverParCorpsCeleste(String nomCorps) {
		EntityManager em = emf.createEntityManager();
		try {
			return em.createNamedQuery(RapportMission.PAR_CORPS, RapportMission.class)
					.setParameter("corps", nomCorps)
					.getResultList();
		} finally {
			em.close();
		}
	}

	@Override
	public void close() {
		if (emf.isOpen()) {
			emf.close();
		}
	}
}
