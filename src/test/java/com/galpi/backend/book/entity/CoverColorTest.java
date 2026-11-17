package com.galpi.backend.book.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CoverColorTest {

    @Test
    void 랜덤으로_세_가지_색이_모두_나온다() {
        Random random = new Random(42);
        Set<CoverColor> picked = EnumSet.noneOf(CoverColor.class);

        for (int i = 0; i < 100; i++) {
            picked.add(CoverColor.random(random));
        }

        assertThat(picked).containsExactlyInAnyOrder(CoverColor.GREEN, CoverColor.SAGE, CoverColor.CREAM);
    }
}
