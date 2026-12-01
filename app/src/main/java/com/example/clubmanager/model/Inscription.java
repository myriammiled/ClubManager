package com.example.clubmanager.model;

/**
 * Modèle : l'inscription d'un membre à un événement.
 * Le responsable fait évoluer le statut : En attente → Confirmée → Refusée → En attente...
 */
public class Inscription {

    public static final String STATUT_EN_ATTENTE = "En attente";
    public static final String STATUT_CONFIRMEE = "Confirmée";
    public static final String STATUT_REFUSEE = "Refusée";

    private int id;
    private int idEvenement;
    private int idMembre;
    private String dateInscription;
    private String statut;

    public Inscription() {
        this.statut = STATUT_EN_ATTENTE;
    }

    public Inscription(int idEvenement, int idMembre, String dateInscription) {
        this.idEvenement = idEvenement;
        this.idMembre = idMembre;
        this.dateInscription = dateInscription;
        this.statut = STATUT_EN_ATTENTE;
    }

    /** Statut suivant quand le responsable touche une inscription. */
    public static String statutSuivant(String statutActuel) {
        if (STATUT_EN_ATTENTE.equals(statutActuel)) {
            return STATUT_CONFIRMEE;
        } else if (STATUT_CONFIRMEE.equals(statutActuel)) {
            return STATUT_REFUSEE;
        }
        return STATUT_EN_ATTENTE;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdEvenement() { return idEvenement; }
    public void setIdEvenement(int idEvenement) { this.idEvenement = idEvenement; }

    public int getIdMembre() { return idMembre; }
    public void setIdMembre(int idMembre) { this.idMembre = idMembre; }

    public String getDateInscription() { return dateInscription; }
    public void setDateInscription(String dateInscription) { this.dateInscription = dateInscription; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
}
