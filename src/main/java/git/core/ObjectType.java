package git.core;

/**
 * Represents the four fundamental Git object types.
 */
public enum ObjectType {
    BLOB("blob"),
    TREE("tree"),
    COMMIT("commit"),
    TAG("tag");

    private final String label;

    ObjectType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static ObjectType fromLabel(String label) {
        for (ObjectType t : values()) {
            if (t.label.equals(label)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown Git object type: " + label);
    }
}
