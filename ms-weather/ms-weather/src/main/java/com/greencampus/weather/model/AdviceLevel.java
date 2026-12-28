package com.greencampus.weather.model;

public enum AdviceLevel {
    FAVORABLE, MOYEN, DEFAVORABLE;

    public static AdviceLevel of(int favorableRate) {
        if (favorableRate >= 75) return FAVORABLE;
        return favorableRate >= 50 ? MOYEN : DEFAVORABLE;
    }
}
