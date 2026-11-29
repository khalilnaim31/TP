package uphf.astro.modele;

import java.util.Objects;
import java.util.Optional;

public record Exploration(Zone zone, Engin engin, Echantillon echantillon) {
	public Exploration {
		Objects.requireNonNull(zone);
		Objects.requireNonNull(engin);
	}

	public Optional<Echantillon> getEchantillon() {
		return Optional.ofNullable(echantillon);
	}
}
