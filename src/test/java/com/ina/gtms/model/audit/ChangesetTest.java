package com.ina.gtms.model.audit;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChangesetTest {

    @Test
    void testChangesetBuilderAndGetters() {
        Set<KeyValue<String>> added = Set.of(new KeyValue<>("k1", "v1"));
        Set<KeyValue<String>> removed = Set.of(new KeyValue<>("k2", "v2"));
        Set<KeyBeforeAfter> changed = Set.of(new KeyBeforeAfter("k3", "vOld", "vNew"));

        Changeset changeset = Changeset.builder()
                .added(added)
                .removed(removed)
                .changed(changed)
                .build();

        assertEquals(added, changeset.getAdded());
        assertEquals(removed, changeset.getRemoved());
        assertEquals(changed, changeset.getChanged());

        Changeset allArgs = new Changeset(added, removed, changed);
        assertEquals(added, allArgs.getAdded());
        assertEquals(removed, allArgs.getRemoved());
        assertEquals(changed, allArgs.getChanged());
    }
}
