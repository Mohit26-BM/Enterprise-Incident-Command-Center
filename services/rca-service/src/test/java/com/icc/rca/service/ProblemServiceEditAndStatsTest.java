package com.icc.rca.service;

import com.icc.common.error.ConflictException;
import com.icc.rca.dto.AddActionRequest;
import com.icc.rca.dto.ProblemStatsResponse;
import com.icc.rca.dto.UpdateProblemRequest;
import com.icc.rca.entity.ActionStatus;
import com.icc.rca.entity.ProblemAction;
import com.icc.rca.entity.ProblemRef;
import com.icc.rca.entity.ProblemStatus;
import com.icc.rca.entity.ResolutionCode;
import com.icc.rca.itsm.ProblemStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Editing a problem, the corrective actions and the numbers of the dashboard. The setup is in ProblemServiceFixture. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProblemServiceEditAndStatsTest extends ProblemServiceFixture {

    // ------------------------------------------------------------------ edit, actions, stats

    @Test
    void aClosedProblem_cannotBeEdited_andGetsNoNewActions() {
        when(store.find("p7")).thenReturn(Optional.of(closed(ResolutionCode.CANCELED)));

        assertThrows(ConflictException.class, () -> service.update(7L, new UpdateProblemRequest(1, null, null, null, null, null, null), admin));
        assertThrows(ConflictException.class,
                () -> actions.addAction(7L, new AddActionRequest("x", 3L, LocalDate.now().plusDays(1)), admin));
        verify(store, never()).edit(any(), any());
    }

    @Test
    void update_sendsOnlyWhatChanged_andNeverTheState() {
        when(store.edit(eq("p7"), any())).thenReturn(record("p7", ProblemStatus.ROOT_CAUSE_ANALYSIS));

        service.update(7L, new UpdateProblemRequest(2, null, 3L, null, "Add memory", "Capacity", null), admin);

        ArgumentCaptor<ProblemStore.ProblemEdit> edit = ArgumentCaptor.forClass(ProblemStore.ProblemEdit.class);
        verify(store).edit(eq("p7"), edit.capture());
        assertEquals(2, edit.getValue().impact());
        assertNull(edit.getValue().urgency());
        assertEquals("sn-sai", edit.getValue().assignedToSn());
        assertEquals("Add memory", edit.getValue().fixNotes());
        verify(refs).save(any(ProblemRef.class));
    }

    @Test
    void stats_areCountedByServiceNow_andTheOpenActionsByICC() {
        when(store.countByStatus()).thenReturn(Map.of(ProblemStatus.NEW, 2L, ProblemStatus.CLOSED, 3L));
        when(actionDao.countByStatus(ActionStatus.OPEN)).thenReturn(4L);

        ProblemStatsResponse result = stats.stats();

        assertEquals(5, result.total());
        assertEquals(2, result.open());
        assertEquals(4, result.openActions());
        assertEquals(2L, result.byStatus().get("NEW"));
        assertTrue(!result.byStatus().containsKey("ASSESS"));
    }

    @Test
    void stats_areRememberedForAFewSeconds_butAChangeOfICCShowsAtOnce() {
        when(store.countByStatus()).thenReturn(Map.of(ProblemStatus.NEW, 2L));
        when(store.press(eq("p7"), eq(ProblemAction.CONFIRM), any())).thenReturn(record("p7", ProblemStatus.ROOT_CAUSE_ANALYSIS));

        stats.stats();
        stats.stats();
        verify(store, org.mockito.Mockito.times(1)).countByStatus();

        service.confirm(7L, admin);
        stats.stats();
        verify(store, org.mockito.Mockito.times(2)).countByStatus();
    }
}
