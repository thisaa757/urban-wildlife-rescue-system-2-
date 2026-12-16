package cm2601.service;

import cm2601.exception.AssignmentRejectedException;
import cm2601.model.IncidentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConcurrencyTest {

    @TempDir
    Path temp;

    @Test
    void onlyOneAssignmentSucceedsWhenTheTeamHasCapacityOne() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.registerTeam(birdTeam("TEAM-A", 1));
        coordinator.reportIncident(bird("North roof", 1));
        coordinator.reportIncident(bird("South yard", 2));

        AtomicReference<Exception> first = new AtomicReference<>();
        AtomicReference<Exception> second = new AtomicReference<>();
        CyclicBarrier barrier = new CyclicBarrier(2);
        Thread firstThread = worker(barrier, first, () -> coordinator.assignTeam("INC-0001", "TEAM-A"));
        Thread secondThread = worker(barrier, second, () -> coordinator.assignTeam("INC-0002", "TEAM-A"));
        firstThread.start();
        secondThread.start();
        firstThread.join(10000);
        secondThread.join(10000);

        assertFalse(firstThread.isAlive());
        assertFalse(secondThread.isAlive());
        int successes = (first.get() == null ? 1 : 0) + (second.get() == null ? 1 : 0);
        assertEquals(1, successes);
        Exception failure = first.get() == null ? second.get() : first.get();
        assertInstanceOf(AssignmentRejectedException.class, failure);
        assertEquals(1, coordinator.activeAssignments("TEAM-A"));
        long assigned = coordinator.incidents().stream()
                .filter(incident -> incident.getStatus() == IncidentStatus.ASSIGNED)
                .count();
        assertEquals(1, assigned);
    }

    @Test
    void onlyOneAssignmentSucceedsWhenTwoThreadsTargetTheSameIncident() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.registerTeam(birdTeam("TEAM-A", 2));
        coordinator.registerTeam(birdTeam("TEAM-B", 2));
        coordinator.reportIncident(bird("North roof", 1));

        AtomicReference<Exception> first = new AtomicReference<>();
        AtomicReference<Exception> second = new AtomicReference<>();
        CyclicBarrier barrier = new CyclicBarrier(2);
        Thread firstThread = worker(barrier, first, () -> coordinator.assignTeam("INC-0001", "TEAM-A"));
        Thread secondThread = worker(barrier, second, () -> coordinator.assignTeam("INC-0001", "TEAM-B"));
        firstThread.start();
        secondThread.start();
        firstThread.join(10000);
        secondThread.join(10000);

        assertFalse(firstThread.isAlive());
        assertFalse(secondThread.isAlive());
        int successes = (first.get() == null ? 1 : 0) + (second.get() == null ? 1 : 0);
        assertEquals(1, successes);
        Exception failure = first.get() == null ? second.get() : first.get();
        assertInstanceOf(AssignmentRejectedException.class, failure);
        String teamId = coordinator.incidents().get(0).getAssignedTeamId();
        assertTrue(teamId.equals("TEAM-A") || teamId.equals("TEAM-B"));
        assertEquals(IncidentStatus.ASSIGNED, coordinator.incidents().get(0).getStatus());
    }

    @Test
    void concurrentReportsReceiveDistinctIds() throws Exception {
        RescueCoordinator coordinator = start();
        int reporters = 8;
        CyclicBarrier barrier = new CyclicBarrier(reporters);
        List<AtomicReference<Exception>> errors = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < reporters; i++) {
            int hour = i + 1;
            AtomicReference<Exception> error = new AtomicReference<>();
            errors.add(error);
            threads.add(worker(barrier, error, () -> coordinator.reportIncident(bird("Place " + hour, hour))));
        }
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join(10000);
            assertFalse(thread.isAlive());
        }
        for (AtomicReference<Exception> error : errors) {
            if (error.get() != null) {
                throw error.get();
            }
        }
        Set<String> ids = coordinator.incidents().stream().map(incident -> incident.getId()).collect(Collectors.toSet());
        assertEquals(reporters, ids.size());
        RescueCoordinator reloaded = new RescueCoordinator(temp);
        reloaded.load();
        assertEquals(reporters, reloaded.incidents().size());
    }

    @Test
    void batchProcessingReturnsPriorityOrderAndNamesTheWorkerThreads() throws Exception {
        RescueCoordinator coordinator = start();
        coordinator.reportIncident(bird("Low case", 1, "abandoned", false, "low"));
        coordinator.reportIncident(bird("Critical case", 2, "injured", true, "high"));
        List<BatchResult> results = coordinator.processPendingConcurrently();
        assertEquals(List.of("INC-0002", "INC-0001"),
                results.stream().map(result -> result.getIncident().getId()).toList());
        for (BatchResult result : results) {
            assertTrue(result.isSuccess());
            assertTrue(result.getThreadName().startsWith("rescue-batch-"));
        }
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, coordinator.incidents().get(0).getStatus());
    }

    private static Thread worker(CyclicBarrier barrier, AtomicReference<Exception> error, Action action) {
        return new Thread(() -> {
            try {
                barrier.await(5, TimeUnit.SECONDS);
                action.run();
            } catch (Exception ex) {
                error.set(ex);
            }
        });
    }

    private RescueCoordinator start() throws Exception {
        RescueCoordinator coordinator = new RescueCoordinator(temp);
        coordinator.load();
        return coordinator;
    }

    private static TeamDraft birdTeam(String id, int capacity) {
        return new TeamDraft(id, List.of("Amara Silva"), List.of("bird"), List.of(), List.of(), capacity, false, "");
    }

    private static IncidentDraft bird(String location, int hour) {
        return bird(location, hour, "injured", false, "low");
    }

    private static IncidentDraft bird(String location, int hour, String condition, boolean danger, String risk) {
        return new IncidentDraft("bird", condition, location, 1, danger, risk, "",
                "Amara Silva", "+44 7700 900123", "public", LocalDateTime.of(2026, 12, 2, hour, 0));
    }

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }
}
