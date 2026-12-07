package com.grailtrial.data;

import java.util.List;

/**
 * A Servant or one of its variant forms. All forms of one character share a {@code group} (the base form's id);
 * {@code form} is the variant's short label ("Alter", "Lancer", ...), "Base" for the original.
 */
public record Servant(String id, String group, String form, String name, String title, ServantClass cls, int color,
					  String flavor, List<Ability> abilities) {
	public boolean isBase() {
		return id.equals(group);
	}
}
