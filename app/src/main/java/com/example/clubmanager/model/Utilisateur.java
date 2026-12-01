package com.example.clubmanager.model;

/**
 * Modèle (M de MVC) : un utilisateur de l'application.
 * role = "RESPONSABLE" (administrateur du club) ou "MEMBRE".
 */
public class Utilisateur {

    public static final String ROLE_RESPONSABLE = "RESPONSABLE";
    public static final String ROLE_MEMBRE = "MEMBRE";

    private int id;
    private String nom;
    private String email;
    private String motDePasse;
    private String telephone;
    private String role;
    /** Photo de profil (image PNG en octets), prise avec l'appareil photo. */
    private byte[] photo;

    public Utilisateur() {
    }

    public Utilisateur(int id, String nom, String email, String motDePasse,
                       String telephone, String role) {
        this.id = id;
        this.nom = nom;
        this.email = email;
        this.motDePasse = motDePasse;
        this.telephone = telephone;
        this.role = role;
    }

    public boolean estResponsable() {
        return ROLE_RESPONSABLE.equals(role);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }

    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }

    public byte[] getPhoto() { return photo; }
    public void setPhoto(byte[] photo) { this.photo = photo; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
