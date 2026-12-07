package net.aoba.module.modules.render.farm;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import net.aoba.module.modules.render.farm.FarmDetection.*;

class FarmDetectionTest {
    private static Candidate c(int x, int y, int z, Kind kind) { return new Candidate(new Point(x, y, z), kind, kind.name()); }
    @Test void isolatedBlocksAndOrdinaryTerrainDoNotQualify() {
        assertThat(FarmDetection.detect(List.of(c(0,0,0,Kind.COLLECTION), c(10,0,0,Kind.CIRCUIT)), 1)).isEmpty();
        assertThat(FarmDetection.detect(List.of(c(0,0,0,Kind.CONTEXT), c(1,0,0,Kind.CONTEXT), c(2,0,0,Kind.CONTEXT)), 1)).isEmpty();
    }
    @Test void collectionAndMachineFormAClusterWithThreshold() {
        var components = List.of(c(0,0,0,Kind.COLLECTION), c(1,0,0,Kind.COLLECTION), c(2,0,0,Kind.MACHINE));
        var structures = FarmDetection.detect(components, 8);
        assertThat(structures).hasSize(1);
        assertThat(structures.get(0).blocks()).hasSize(3);
        assertThat(FarmDetection.detect(components, 30)).isEmpty();
    }
    @Test void clusteredCollectionBlocksMeetDefaultConfidence() {
        var system = List.of(c(0,0,0,Kind.COLLECTION), c(1,0,0,Kind.COLLECTION), c(2,0,0,Kind.COLLECTION));
        assertThat(FarmDetection.detect(system, 8)).hasSize(1);
    }
    @Test void cropRowsNeedEnoughPlants() {
        List<Candidate> crops = new ArrayList<>();
        for (int i=0; i<8; i++) crops.add(c(i,0,0,Kind.CROP));
        assertThat(FarmDetection.detect(crops.subList(0, 7), 4)).isEmpty();
        assertThat(FarmDetection.detect(crops, 8)).hasSize(1);
    }
    @Test void separateStructuresStaySeparate() {
        var components = List.of(c(0,0,0,Kind.MACHINE), c(1,0,0,Kind.CIRCUIT), c(2,0,0,Kind.CIRCUIT),
                c(30,0,0,Kind.MACHINE), c(31,0,0,Kind.CIRCUIT), c(32,0,0,Kind.CIRCUIT));
        assertThat(FarmDetection.detect(components, 8)).hasSize(2);
    }
}
