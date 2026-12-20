package org.snapfx.demo.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShowcaseFilmTest {
    @Test
    void originalCutPreservesMusicTimingAndOtherCutsFitTheCompleteTrack() {
        assertEquals("anull", ShowcaseFilm.musicFilter(58));
        assertEquals("atempo=1.16,apad,atrim=duration=50", ShowcaseFilm.musicFilter(50));
        assertEquals("atempo=0.5,apad,atrim=duration=116", ShowcaseFilm.musicFilter(116));
    }

    @Test
    void retimingPreservesTheInitialStateAndTheLastVerifiedFrame() {
        for (int frames : new int[]{20, 180, 777}) {
            assertEquals(0, ShowcaseFilm.sourceFrame(0, 180, frames));
            assertEquals(frames - 1, ShowcaseFilm.sourceFrame(179, 180, frames));
            int previous = 0;
            for (int i = 1; i < 180; i++) {
                int next = ShowcaseFilm.sourceFrame(i, 180, frames);
                assertTrue(next >= previous && next < frames);
                previous = next;
            }
        }
    }

    @Test
    void cutsStayOnTheMusicGrid() {
        assertTrue(ShowcaseFilm.CHAPTERS.stream().allMatch(c -> c.seconds() > 0 && c.seconds() % 2 == 0));
        assertEquals(0, ShowcaseFilm.duration() % 2);
    }
}
