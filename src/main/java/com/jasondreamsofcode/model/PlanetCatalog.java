package com.jasondreamsofcode.model;

import javafx.scene.paint.Color;

public enum PlanetCatalog {
    SUN("Sun", 10, Color.ORANGE, 25.0),
    MERCURY("Mercury", 199, Color.GRAY, 5.0),
    VENUS("Venus", 299, Color.YELLOW, 7.0),
    EARTH("Earth", 399, Color.BLUE, 8.0),
    MARS("Mars", 499, Color.RED, 6.0),
    JUPITER("Jupiter", 599, Color.rgb(187, 153, 110), 20.0),
    SATURN("Saturn", 699, Color.rgb(227, 227, 192), 18.0),
    URANUS("Uranus", 799, Color.rgb(204, 230, 255), 12.0),
    NEPTUNE("Neptune", 899, Color.rgb(128, 153, 255), 10.0);

    private final String name;
    private final int code;
    private final Color defaultColor;
    private final double defaultRadius;

    PlanetCatalog(String name, int code, Color defaultColor, double defaultRadius) {
        this.name = name;
        this.code = code;
        this.defaultColor = defaultColor;
        this.defaultRadius = defaultRadius;
    }

    public String getName() { return name; }
    public int getCode() { return code; }
    public Color getDefaultColor() { return defaultColor; }
    public double getDefaultRadius() { return defaultRadius; }

}