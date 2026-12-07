package com.grailtrial.data;

public enum ServantClass {
	SABER("Saber", "SAB", 0x5B9BFF),
	ARCHER("Archer", "ARC", 0xE5604D),
	LANCER("Lancer", "LAN", 0x3FC7E8),
	RIDER("Rider", "RID", 0xD08BF0),
	CASTER("Caster", "CAS", 0x8F7BFF),
	ASSASSIN("Assassin", "ASN", 0x9AA3B8),
	BERSERKER("Berserker", "BSK", 0xE8843A),
	RULER("Ruler", "RUL", 0xF3E7A8),
	AVENGER("Avenger", "AVG", 0xC2283C);

	public final String label;
	public final String abbr;
	public final int color;

	ServantClass(String label, String abbr, int color) {
		this.label = label;
		this.abbr = abbr;
		this.color = color;
	}
}
