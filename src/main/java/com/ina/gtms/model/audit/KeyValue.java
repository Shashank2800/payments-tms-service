package com.ina.gtms.model.audit;

import lombok.Builder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;

import java.util.Objects;

@Getter
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class KeyValue<T extends Comparable<T>> implements Comparable<KeyValue<T>> {

	private T key;
	private T value;

	public KeyValue(T key, T value) {
		this.key = key;
		this.value = value;
	}

	@Override
	public int compareTo(KeyValue<T> o) {
		if (this.key == null && o.key == null) {
			return 0;
		}
		if (this.key == null) {
			return -1;
		}
		if (o.key == null) {
			return 1;
		}
		return this.key.compareTo(o.key);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) return true;
		if (obj == null || getClass() != obj.getClass()) return false;
		KeyValue<?> other = (KeyValue<?>) obj;
		return Objects.equals(key, other.key);
	}

	@Override
	public int hashCode() {
		return key != null ? key.hashCode() : 0;
	}
}
