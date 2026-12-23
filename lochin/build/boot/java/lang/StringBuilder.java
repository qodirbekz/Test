package java.lang;

/** Compile-time stand-in: CLDC has no StringBuilder. Build.java turns it into StringBuffer. */
public final class StringBuilder {
	public StringBuilder() { }
	public StringBuilder(String s) { }
	public StringBuilder append(String s) { return this; }
	public StringBuilder append(Object s) { return this; }
	public StringBuilder append(int s) { return this; }
	public StringBuilder append(char s) { return this; }
	public StringBuilder append(long s) { return this; }
	public StringBuilder append(float s) { return this; }
	public StringBuilder append(boolean s) { return this; }
	public String toString() { return null; }
}
