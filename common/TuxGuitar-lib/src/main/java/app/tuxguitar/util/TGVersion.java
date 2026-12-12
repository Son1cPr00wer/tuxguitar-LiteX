package app.tuxguitar.util;

public class TGVersion implements Comparable<TGVersion> {

	public static final TGVersion CURRENT = new TGVersion(0,0,4,"b");

	private int major;
	private int minor;
	private int revision;
	private String label;

	public TGVersion(int major,int minor, int revision){
		this(major, minor, revision, null);
	}

	public TGVersion(int major,int minor, int revision, String label){
		this.major = major;
		this.minor = minor;
		this.revision = revision;
		this.label = label;
	}

	public TGVersion(String version) {
		this.major = 0;
		this.minor = 0;
		this.revision = 0;
		if (version!=null ) {
			try {
				String[] subVersions = version.split("\\.");
				if (subVersions.length > 3 || subVersions.length<2) {
					throw new IllegalArgumentException();
				}
				this.major = Integer.valueOf(subVersions[0]);
				this.minor = Integer.valueOf(subVersions[1]);
				if (subVersions.length > 2) {
					// the revision may be followed by a label, e.g. "3b" in version "0.0.3b"
					String revision = subVersions[2].trim();
					int end = 0;
					while (end < revision.length() && Character.isDigit(revision.charAt(end))) {
						end++;
					}
					if (end == 0) {
						throw new IllegalArgumentException();
					}
					this.revision = Integer.valueOf(revision.substring(0, end));
					this.label = revision.substring(end);
				}
				if (this.major<0 || this.minor<0 || this.revision<0) {
					throw new IllegalArgumentException();
				}
			} catch (IllegalArgumentException e) {
				this.major=0;
				this.minor=0;
				this.revision=0;
			}
		}
	}

	public int getMajor() {
		return this.major;
	}

	public int getMinor() {
		return this.minor;
	}

	public int getRevision() {
		return this.revision;
	}

	public boolean isSameVersion(TGVersion version){
		if( version == null ){
			return false;
		}
		return ( version.getMajor() == getMajor() && version.getMinor() == getMinor() && version.getRevision() == getRevision());
	}

	public String getLabel(){
		return this.label;
	}

	public String getVersion(){
		String version = (getMajor() + "." + getMinor());
		if( getRevision() > 0 ){
			version += ("." + getRevision());
		}
		if( this.label != null && this.label.length() > 0 ){
			version += this.label;
		}
		return version;
	}

	public String toString(){
		return getVersion();
	}

	public int compareTo(TGVersion version) {
		if (this.major != version.getMajor()) return (this.major > version.getMajor() ? 1 : -1);
		if (this.minor != version.getMinor()) return (this.minor > version.getMinor() ? 1 : -1);
		if (this.revision != version.getRevision()) return (this.revision > version.getRevision() ? 1 : -1);
		return 0;
	}
}
