package com.ina.gtms.model.audit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.util.Set;

@AllArgsConstructor
@Builder
@Getter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Changeset {
    private Set<KeyValue<String>> added;
    private Set<KeyValue<String>> removed;
    private Set<KeyBeforeAfter> changed;
}