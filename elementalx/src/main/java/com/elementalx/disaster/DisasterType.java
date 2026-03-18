package com.elementalx.disaster;

public enum DisasterType {
    EARTHQUAKE("earthquake",     "Землетрясение",       new String[]{"plains","desert","mountains"}),
    FOREST_FIRE("forest_fire",   "Лесной пожар",        new String[]{"forest","taiga","jungle"}),
    TORNADO("tornado",           "Торнадо",             new String[]{"plains","ocean","desert"}),
    FLOOD("flood",               "Наводнение/Цунами",   new String[]{"ocean","river","beach"}),
    METEOR_SHOWER("meteor_shower","Метеоритный дождь",  new String[]{"*"}),
    VOLCANO("volcano",           "Извержение вулкана",  new String[]{"mountains"}),
    SANDSTORM("sandstorm",       "Песчаная буря",       new String[]{"desert","badlands","savanna"}),
    MAGNETIC_STORM("magnetic_storm","Магнитная буря",   new String[]{"*"}),
    DROUGHT("drought",           "Засуха",              new String[]{"plains","savanna","desert"}),
    BLIZZARD("blizzard",         "Ледниковый период",   new String[]{"tundra","taiga","snowy_plains"});

    private final String id;
    private final String displayName;
    private final String[] biomes;

    DisasterType(String id, String displayName, String[] biomes) {
        this.id = id;
        this.displayName = displayName;
        this.biomes = biomes;
    }

    public String getId()          { return id; }
    public String getDisplayName() { return displayName; }
    public String[] getBiomes()    { return biomes; }

    public static DisasterType fromId(String id) {
        for (DisasterType type : values()) {
            if (type.id.equalsIgnoreCase(id)) return type;
        }
        return null;
    }
}
