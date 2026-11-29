package uphf.astro.modele;

import java.util.Objects;

public abstract class Personne {
	private final int id;
	private String nom;
	private String prenom;
	private String genre;
	private String telephone;

	protected Personne(int id, String nom, String prenom, String genre, String telephone) {
		this.id = id;
		this.nom = exigerTexte(nom, "nom");
		this.prenom = exigerTexte(prenom, "prénom");
		this.genre = Objects.requireNonNull(genre, "Le genre est obligatoire");
		this.telephone = Objects.requireNonNull(telephone, "Le téléphone est obligatoire");
	}

	protected Personne(Personne autre) {
		this(autre.id, autre.nom, autre.prenom, autre.genre, autre.telephone);
	}

	private static String exigerTexte(String valeur, String champ) {
		if (valeur == null || valeur.isBlank()) {
			throw new IllegalArgumentException("Le " + champ + " est obligatoire");
		}
		return valeur;
	}

	public int getId() {
		return id;
	}

	public String getNom() {
		return nom;
	}

	public String getPrenom() {
		return prenom;
	}

	public String getGenre() {
		return genre;
	}

	public String getTelephone() {
		return telephone;
	}

	public void setNom(String nom) {
		this.nom = exigerTexte(nom, "nom");
	}

	public void setPrenom(String prenom) {
		this.prenom = exigerTexte(prenom, "prénom");
	}

	public void setGenre(String genre) {
		this.genre = Objects.requireNonNull(genre);
	}

	public void setTelephone(String telephone) {
		this.telephone = Objects.requireNonNull(telephone);
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " #" + id + " " + prenom + " " + nom;
	}
}
