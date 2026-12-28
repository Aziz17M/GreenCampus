package com.greencampus.reward.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * Parametres metier de ms-reward.
 * Toutes les valeurs peuvent etre surchargees par le Config Server ou par variables d'environnement.
 */
@Validated
@ConfigurationProperties(prefix = "greencampus.reward")
public class RewardProperties {

    /** Nombre de points attribues par arbre plante. */
    @Min(1)
    private int pointsPerTree = 10;

    /** Regles d'attribution des badges (code, libelle, seuil en nombre cumule d'arbres). */
    private List<@Valid BadgeRule> badges = new ArrayList<>();

    public int getPointsPerTree() {
        return pointsPerTree;
    }

    public void setPointsPerTree(int pointsPerTree) {
        this.pointsPerTree = pointsPerTree;
    }

    public List<BadgeRule> getBadges() {
        return badges;
    }

    public void setBadges(List<BadgeRule> badges) {
        this.badges = badges;
    }

    public static class BadgeRule {

        @NotBlank
        private String code;

        @NotBlank
        private String name;

        @Min(1)
        private int threshold;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public int getThreshold() {
            return threshold;
        }

        public void setThreshold(int threshold) {
            this.threshold = threshold;
        }
    }
}
