package uphf.astro.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class OperateurTest {
    static Stream<Arguments> competencesInvalides() {
        return Stream.of(
                Arguments.of(EnumSet.noneOf(Competence.class)),
                Arguments.of(EnumSet.of(Competence.PILOTAGE_ROVER, Competence.PILOTAGE_DRONE,
                        Competence.GEOLOGIE, Competence.ENERGIE)),
                Arguments.of(EnumSet.allOf(Competence.class)));
    }

    @ParameterizedTest
    @MethodSource("competencesInvalides")
    void unOperateurAUneATroisCompetences(Set<Competence> competences) {
        assertThrows(IllegalArgumentException.class,
                () -> new Operateur(1, "Martin", "Claire", "F", "06", competences));
    }

    @Test
    void pasDeQuatriemeCompetence() {
        Operateur op = new Operateur(1, "Martin", "Claire", "F", "06",
                Competence.PILOTAGE_ROVER, Competence.GEOLOGIE, Competence.ENERGIE);
        assertThrows(IllegalStateException.class, () -> op.ajouterCompetence(Competence.PILOTAGE_DRONE));
        assertEquals(3, op.getCompetences().size());
    }

    @Test
    void onNePeutPasRetirerLaDerniereCompetence() {
        Operateur op = new Operateur(1, "Martin", "Claire", "F", "06", Competence.PILOTAGE_DRONE);
        assertThrows(IllegalStateException.class, () -> op.retirerCompetence(Competence.PILOTAGE_DRONE));
    }

    @Test
    void lesCompetencesRenvoyeesSontUneCopie() {
        Operateur op = new Operateur(1, "Martin", "Claire", "F", "06", Competence.PILOTAGE_ROVER);
        op.getCompetences().add(Competence.ENERGIE);
        assertEquals(Set.of(Competence.PILOTAGE_ROVER), op.getCompetences());
        assertTrue(op.estDisponible());
    }
}
