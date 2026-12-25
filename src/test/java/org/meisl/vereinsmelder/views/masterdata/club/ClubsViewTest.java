package org.meisl.vereinsmelder.views.masterdata.club;

import static org.assertj.core.api.Assertions.assertThat;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.Query;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.meisl.vereinsmelder.data.DataTest;
import org.meisl.vereinsmelder.data.entity.Club;
import org.meisl.vereinsmelder.data.passlist.PassListImportService;
import org.meisl.vereinsmelder.data.service.ClubService;
import org.springframework.beans.factory.annotation.Autowired;

class ClubsViewTest extends DataTest {

    @Autowired
    ClubService clubService;
    @Autowired
    PassListImportService importService;

    static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(ClubsViewTest::all));
    }

    static <T> T find(Component root, Class<T> type) {
        return all(root).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    @Test
    @SuppressWarnings("unchecked")
    void filtersByPartOfTheNameIgnoringCase() {
        Club club = club("SV Filterdorf");
        club("SV Anderswo");
        ClubsView view = new ClubsView(clubService, null, importService, null);
        Grid<Club> grid = find(view, Grid.class);
        TextField filter = find(view, TextField.class);

        filter.setValue(" filterDORF ");
        assertThat(grid.getDataProvider().size(new Query<>())).isEqualTo(1);
        assertThat(grid.getDataProvider().fetch(new Query<>())).extracting(Club::getId).containsExactly(club.getId());

        filter.clear();
        assertThat(grid.getDataProvider().size(new Query<>())).isEqualTo((int) clubs.count());
    }
}
