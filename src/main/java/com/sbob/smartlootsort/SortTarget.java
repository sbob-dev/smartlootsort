package com.sbob.smartlootsort;

public enum SortTarget {
    CONTAINER(0),
    EVERYTHING(1),
    PLAYER_INVENTORY(2);

    private final int id;

    SortTarget(int id) {
        this.id = id;
    }

    public int id() {
        return this.id;
    }

    public static SortTarget byId(int id) {
        for (SortTarget target : values()) {
            if (target.id == id) {
                return target;
            }
        }
        return CONTAINER;
    }
}
