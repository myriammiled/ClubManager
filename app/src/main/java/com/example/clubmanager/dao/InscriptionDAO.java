package com.example.clubmanager.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import com.example.clubmanager.model.Inscription;

/**
 * DAO : gestion des inscriptions des membres aux événements.
 */
public class InscriptionDAO {

    private MyDbHandler dbHandler;
    private Context context;
    private SQLiteDatabase database;

    public InscriptionDAO(Context c) {
        context = c;
    }

    public InscriptionDAO open() throws SQLException {
        dbHandler = new MyDbHandler(context);
        database = dbHandler.getWritableDatabase();
        return this;
    }

    public void close() {
        if (dbHandler != null) {
            dbHandler.close();
        }
    }

    public long insert(Inscription inscription) {
        ContentValues content = new ContentValues();
        content.put(MyDbHandler.COLUMN_ID_EVENEMENT, inscription.getIdEvenement());
        content.put(MyDbHandler.COLUMN_ID_MEMBRE, inscription.getIdMembre());
        content.put(MyDbHandler.COLUMN_DATE_INSCRIPTION, inscription.getDateInscription());
        content.put(MyDbHandler.COLUMN_STATUT, inscription.getStatut());
        return database.insert(MyDbHandler.TABLE_INSCRIPTION, null, content);
    }

    /** Annulation d'une inscription par le membre. */
    public int delete(long idInscription) {
        return database.delete(MyDbHandler.TABLE_INSCRIPTION,
                MyDbHandler.COLUMN_ID + " = " + idInscription, null);
    }

    /** Vrai si le membre est déjà inscrit à cet événement. */
    public boolean existe(long idEvenement, int idMembre) {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_ID
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION
                + " WHERE " + MyDbHandler.COLUMN_ID_EVENEMENT + " = " + idEvenement
                + " AND " + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre, null);
        boolean trouve = c.getCount() > 0;
        c.close();
        return trouve;
    }

    /** Toutes les inscriptions avec le nom du membre et le titre de l'événement (responsable). */
    public Cursor fetchAll() {
        return database.rawQuery("SELECT i." + MyDbHandler.COLUMN_ID + ", "
                + "u." + MyDbHandler.COLUMN_NOM + ", "
                + "e." + MyDbHandler.COLUMN_TITRE + ", "
                + "e." + MyDbHandler.COLUMN_DATE + ", "
                + "i." + MyDbHandler.COLUMN_STATUT
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION + " i, "
                + MyDbHandler.TABLE_UTILISATEUR + " u, "
                + MyDbHandler.TABLE_EVENEMENT + " e"
                + " WHERE i." + MyDbHandler.COLUMN_ID_MEMBRE + " = u." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " ORDER BY i." + MyDbHandler.COLUMN_ID + " DESC", null);
    }

    /**
     * Les inscriptions d'un membre avec les informations de l'événement.
     * Le "_id" du Cursor est l'identifiant de l'ÉVÉNEMENT (pour ouvrir son détail).
     */
    public Cursor fetchByMembre(int idMembre) {
        return database.rawQuery("SELECT e." + MyDbHandler.COLUMN_ID + ", "
                + "i." + MyDbHandler.COLUMN_STATUT + ", "
                + "e." + MyDbHandler.COLUMN_TITRE + ", "
                + "e." + MyDbHandler.COLUMN_LIEU + ", "
                + "e." + MyDbHandler.COLUMN_DATE + ", "
                + "e." + MyDbHandler.COLUMN_HEURE
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION + " i, "
                + MyDbHandler.TABLE_EVENEMENT + " e"
                + " WHERE i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre
                + " ORDER BY i." + MyDbHandler.COLUMN_ID + " DESC", null);
    }

    /** Statut de l'inscription d'un membre à un événement, ou null s'il n'est pas inscrit. */
    public String getStatutMembre(long idEvenement, int idMembre) {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_STATUT
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION
                + " WHERE " + MyDbHandler.COLUMN_ID_EVENEMENT + " = " + idEvenement
                + " AND " + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre, null);
        String statut = null;
        if (c.moveToFirst()) {
            statut = c.getString(0);
        }
        c.close();
        return statut;
    }

    /** Annulation de l'inscription d'un membre à un événement. */
    public int deleteParMembre(long idEvenement, int idMembre) {
        return database.delete(MyDbHandler.TABLE_INSCRIPTION,
                MyDbHandler.COLUMN_ID_EVENEMENT + " = " + idEvenement
                        + " AND " + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre, null);
    }

    public int compterParMembre(int idMembre) {
        Cursor c = database.rawQuery("SELECT COUNT(*) FROM " + MyDbHandler.TABLE_INSCRIPTION
                + " WHERE " + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre, null);
        int nb = 0;
        if (c.moveToFirst()) {
            nb = c.getInt(0);
        }
        c.close();
        return nb;
    }

    public int compterParStatut(String statut) {
        Cursor c = database.rawQuery("SELECT COUNT(*) FROM " + MyDbHandler.TABLE_INSCRIPTION
                + " WHERE " + MyDbHandler.COLUMN_STATUT + " = ?", new String[]{statut});
        int nb = 0;
        if (c.moveToFirst()) {
            nb = c.getInt(0);
        }
        c.close();
        return nb;
    }

    public String getStatut(long idInscription) {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_STATUT
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION
                + " WHERE " + MyDbHandler.COLUMN_ID + " = " + idInscription, null);
        String statut = null;
        if (c.moveToFirst()) {
            statut = c.getString(0);
        }
        c.close();
        return statut;
    }

    public int updateStatut(long idInscription, String statut) {
        ContentValues content = new ContentValues();
        content.put(MyDbHandler.COLUMN_STATUT, statut);
        return database.update(MyDbHandler.TABLE_INSCRIPTION, content,
                MyDbHandler.COLUMN_ID + " = " + idInscription, null);
    }

    /** Nom du membre et titre de l'événement, pour le texte de la notification. */
    public String getResume(long idInscription) {
        Cursor c = database.rawQuery("SELECT u." + MyDbHandler.COLUMN_NOM + ", e." + MyDbHandler.COLUMN_TITRE
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION + " i, " + MyDbHandler.TABLE_UTILISATEUR + " u, "
                + MyDbHandler.TABLE_EVENEMENT + " e"
                + " WHERE i." + MyDbHandler.COLUMN_ID_MEMBRE + " = u." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_ID + " = " + idInscription, null);
        String resume = "";
        if (c.moveToFirst()) {
            resume = c.getString(0) + " - " + c.getString(1);
        }
        c.close();
        return resume;
    }

    /** Numéro de téléphone du membre qui a fait l'inscription. */
    public String getTelephoneMembre(long idInscription) {
        Cursor c = database.rawQuery("SELECT u." + MyDbHandler.COLUMN_TELEPHONE
                + " FROM " + MyDbHandler.TABLE_INSCRIPTION + " i, " + MyDbHandler.TABLE_UTILISATEUR + " u"
                + " WHERE i." + MyDbHandler.COLUMN_ID_MEMBRE + " = u." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_ID + " = " + idInscription, null);
        String telephone = null;
        if (c.moveToFirst()) {
            telephone = c.getString(0);
        }
        c.close();
        return telephone;
    }
}
