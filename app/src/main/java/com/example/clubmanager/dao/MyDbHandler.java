package com.example.clubmanager.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Création de la base de données SQLite et de ses tables
 * (même principe que la classe MyDbHandler du cours, chapitre 6).
 *
 * Remarque : la clé primaire s'appelle "_id" car le SimpleCursorAdapter
 * exige une colonne nommée "_id" dans le Cursor.
 */
public class MyDbHandler extends SQLiteOpenHelper {

    /** Version 2 : ajout de la photo de profil (onUpgrade recrée la base). */
    public static final int DATABASE_VERSION = 2;
    public static final String DATABASE_NAME = "clubmanager.db";

    public static final String COLUMN_ID = "_id";

    // ---- Table utilisateur ----
    public static final String TABLE_UTILISATEUR = "utilisateur";
    public static final String COLUMN_NOM = "nom";
    public static final String COLUMN_EMAIL = "email";
    public static final String COLUMN_MOT_DE_PASSE = "mot_de_passe";
    public static final String COLUMN_TELEPHONE = "telephone";
    public static final String COLUMN_ROLE = "role";
    public static final String COLUMN_PHOTO = "photo";

    // ---- Table evenement ----
    public static final String TABLE_EVENEMENT = "evenement";
    public static final String COLUMN_TITRE = "titre";
    public static final String COLUMN_DESCRIPTION = "description";
    public static final String COLUMN_LIEU = "lieu";
    public static final String COLUMN_DATE = "date_evenement";
    public static final String COLUMN_HEURE = "heure";
    public static final String COLUMN_PLACES = "places";
    /** Colonne calculée dans les requêtes (places - inscriptions non refusées). */
    public static final String COLUMN_RESTANTES = "restantes";
    /** Colonne calculée : statut de l'inscription du membre connecté (ou NULL). */
    public static final String COLUMN_MON_STATUT = "mon_statut";

    // ---- Table inscription ----
    public static final String TABLE_INSCRIPTION = "inscription";
    public static final String COLUMN_ID_EVENEMENT = "id_evenement";
    public static final String COLUMN_ID_MEMBRE = "id_membre";
    public static final String COLUMN_DATE_INSCRIPTION = "date_inscription";
    public static final String COLUMN_STATUT = "statut";

    public MyDbHandler(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createUtilisateur = "CREATE TABLE " + TABLE_UTILISATEUR + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_NOM + " TEXT NOT NULL, "
                + COLUMN_EMAIL + " TEXT NOT NULL UNIQUE, "
                + COLUMN_MOT_DE_PASSE + " TEXT NOT NULL, "
                + COLUMN_TELEPHONE + " TEXT, "
                + COLUMN_ROLE + " TEXT NOT NULL, "
                + COLUMN_PHOTO + " BLOB)";

        String createEvenement = "CREATE TABLE " + TABLE_EVENEMENT + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TITRE + " TEXT NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT, "
                + COLUMN_LIEU + " TEXT, "
                + COLUMN_DATE + " TEXT NOT NULL, "
                + COLUMN_HEURE + " TEXT, "
                + COLUMN_PLACES + " INTEGER NOT NULL)";

        String createInscription = "CREATE TABLE " + TABLE_INSCRIPTION + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_ID_EVENEMENT + " INTEGER NOT NULL, "
                + COLUMN_ID_MEMBRE + " INTEGER NOT NULL, "
                + COLUMN_DATE_INSCRIPTION + " TEXT, "
                + COLUMN_STATUT + " TEXT, "
                + "FOREIGN KEY(" + COLUMN_ID_EVENEMENT + ") REFERENCES "
                + TABLE_EVENEMENT + "(" + COLUMN_ID + "), "
                + "FOREIGN KEY(" + COLUMN_ID_MEMBRE + ") REFERENCES "
                + TABLE_UTILISATEUR + "(" + COLUMN_ID + "))";

        db.execSQL(createUtilisateur);
        db.execSQL(createEvenement);
        db.execSQL(createInscription);

        insererDonneesInitiales(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_INSCRIPTION);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EVENEMENT);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_UTILISATEUR);
        onCreate(db);
    }

    /** Comptes, événements et inscriptions de démonstration. */
    private void insererDonneesInitiales(SQLiteDatabase db) {
        insererUtilisateur(db, "Mohamed Gharbi", "responsable@club.tn", "admin", "98000000", "RESPONSABLE");
        insererUtilisateur(db, "Ahmed Ben Ali", "membre@club.tn", "membre", "22000000", "MEMBRE");
        insererUtilisateur(db, "Sarra Trabelsi", "sarra@club.tn", "sarra", "55000000", "MEMBRE");
        insererUtilisateur(db, "Youssef Mansouri", "youssef@club.tn", "youssef", "50000000", "MEMBRE");

        insererEvenement(db, "Atelier Arduino", "Initiation aux capteurs et aux moteurs. Le matériel est fourni par le club, venez avec votre ordinateur.",
                "Salle B12", "05/12/2026", "14:00", 20);
        insererEvenement(db, "Hackathon 24h", "24 heures pour développer une application en équipe de 4. Repas offerts et prix pour les 3 meilleures équipes.",
                "Amphi A", "12/12/2026", "09:00", 40);
        insererEvenement(db, "Formation Android", "Atelier pratique : activités, Intents, SQLite et notifications. Niveau débutant.",
                "Labo 3", "17/12/2026", "10:00", 25);
        insererEvenement(db, "Conférence IA", "Un chercheur présente l'intelligence artificielle au quotidien, suivi d'un débat avec la salle.",
                "Amphi B", "20/12/2026", "15:00", 60);
        insererEvenement(db, "Randonnée Zaghouan", "Sortie nature d'une journée. Départ en bus devant la faculté, prévoir de bonnes chaussures.",
                "Zaghouan", "27/12/2026", "08:00", 15);
        insererEvenement(db, "Assemblée générale", "Bilan du semestre, présentation des projets et élection du nouveau bureau.",
                "Salle C1", "08/01/2027", "16:00", 50);
        insererEvenement(db, "Tournoi d'échecs", "Tournoi amical ouvert à tous les niveaux. Places très limitées.",
                "Foyer", "15/01/2027", "14:30", 2);

        // Inscriptions de démonstration (Ahmed n'a encore aucune inscription)
        insererInscription(db, 2, 3, "20/11/2026 10:30", "Confirmée");
        insererInscription(db, 2, 4, "21/11/2026 16:45", "En attente");
        insererInscription(db, 3, 3, "22/11/2026 18:05", "En attente");
        // Le tournoi d'échecs est complet (2 places)
        insererInscription(db, 7, 3, "25/11/2026 09:00", "Confirmée");
        insererInscription(db, 7, 4, "25/11/2026 09:10", "Confirmée");
    }

    private void insererUtilisateur(SQLiteDatabase db, String nom, String email,
                                    String mdp, String tel, String role) {
        ContentValues content = new ContentValues();
        content.put(COLUMN_NOM, nom);
        content.put(COLUMN_EMAIL, email);
        content.put(COLUMN_MOT_DE_PASSE, mdp);
        content.put(COLUMN_TELEPHONE, tel);
        content.put(COLUMN_ROLE, role);
        db.insert(TABLE_UTILISATEUR, null, content);
    }

    private void insererEvenement(SQLiteDatabase db, String titre, String description,
                                  String lieu, String date, String heure, int places) {
        ContentValues content = new ContentValues();
        content.put(COLUMN_TITRE, titre);
        content.put(COLUMN_DESCRIPTION, description);
        content.put(COLUMN_LIEU, lieu);
        content.put(COLUMN_DATE, date);
        content.put(COLUMN_HEURE, heure);
        content.put(COLUMN_PLACES, places);
        db.insert(TABLE_EVENEMENT, null, content);
    }

    private void insererInscription(SQLiteDatabase db, int idEvenement, int idMembre,
                                    String date, String statut) {
        ContentValues content = new ContentValues();
        content.put(COLUMN_ID_EVENEMENT, idEvenement);
        content.put(COLUMN_ID_MEMBRE, idMembre);
        content.put(COLUMN_DATE_INSCRIPTION, date);
        content.put(COLUMN_STATUT, statut);
        db.insert(TABLE_INSCRIPTION, null, content);
    }
}
