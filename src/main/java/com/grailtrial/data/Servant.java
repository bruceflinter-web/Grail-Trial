package com.grailtrial.data;

import java.util.List;

public record Servant(String id, String name, String title, ServantClass cls, int color, String flavor,
					  List<Ability> abilities) {
}
