package org.mysite.ticketing.venue.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class SectionTest {
    @Test
    void 지정석_구역을_만들면_타입은_SEATED이고_수용인원과_등급은_없다() {
        //given
        Venue venue = Venue.create("올림픽홀", "서울 송파구");

        //when
        Section section = Section.createSeated(venue, "1층", "A구역");

        //then
        assertThat(section.getVenue()).isSameAs(venue);
        assertThat(section.getType()).isEqualTo(SectionType.SEATED);
        assertThat(section.getCapacity()).isNull();
        assertThat(section.getGrade()).isNull();
    }

    @Test
    void 스탠딩_구역을_만들면_타입은_STANDING이고_수용인원과_등급이_저장된다() {
        //given
        Venue venue = Venue.create("올림픽홀", "서울 송파구");

        //when
        Section section = Section.createStanding(venue, "1층", "A구역",
                100, Grade.VIP);

        //then
        assertThat(section.getVenue()).isSameAs(venue);
        assertThat(section.getType()).isEqualTo(SectionType.STANDING);
        assertThat(section.getCapacity()).isEqualTo(100);
        assertThat(section.getGrade()).isSameAs(Grade.VIP);
    }

}


