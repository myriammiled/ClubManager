package com.example.clubmanager.model;

/**
 * Modèle : un événement organisé par le club (atelier, formation, sortie...).
 * La date est au format jj/mm/aaaa et l'heure au format hh:mm.
 */
public class Evenement {

    private int id;
    private String titre;
    private String description;
    private String lieu;
    private String date;
    private String heure;
    private int places;

    public Evenement() {
    }

    public Evenement(int id, String titre, String description, String lieu,
                     String date, String heure, int places) {
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.lieu = lieu;
        this.date = date;
        this.heure = heure;
        this.places = places;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }

    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }

    public String getHeure() { return heure; }
    public void setHeure(String heure) { this.heure = heure; }

    public int getPlaces() { return places; }
    public void setPlaces(int places) { this.places = places; }
}
