package com.ina.gtms.model.audit;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Builder;
import lombok.ToString;
import lombok.AccessLevel;
import lombok.NonNull;
import lombok.experimental.FieldDefaults;


@AllArgsConstructor
@NoArgsConstructor
@Data
@EqualsAndHashCode
@Builder
@ToString
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KeyBeforeAfter implements Comparable<KeyBeforeAfter> {
	String key;
	String before;
	String after;

	@Override
	public int compareTo(@NonNull KeyBeforeAfter o) {
		return key.compareTo(((KeyBeforeAfter)o).getKey());
	}

}