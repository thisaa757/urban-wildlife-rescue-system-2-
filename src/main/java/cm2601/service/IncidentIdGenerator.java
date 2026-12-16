package cm2601.service;

import cm2601.exception.DuplicateIncidentIdException;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Issues INC-0001, INC-0002, and so on. Callers must use this from the coordinator lock.
 * An id is reserved as soon as it is issued. If the save is rolled back, {@link #release(String)}
 * frees it so the same id can be used again. Loaded ids are registered so a restart cannot reuse them.
 */
public final class IncidentIdGenerator {

    private final Set<String> used = new HashSet<>();

    public String nextId() {
        int candidate = 1;
        String id;
        do {
            id = String.format(Locale.ROOT, "INC-%04d", candidate);
            candidate++;
        } while (used.contains(id));
        used.add(id);
        return id;
    }

    public void register(String id) throws DuplicateIncidentIdException {
        if (!used.add(id)) {
            throw new DuplicateIncidentIdException("Incident ID " + id + " already exists.");
        }
    }

    public void release(String id) {
        used.remove(id);
    }

    public void clear() {
        used.clear();
    }
}
