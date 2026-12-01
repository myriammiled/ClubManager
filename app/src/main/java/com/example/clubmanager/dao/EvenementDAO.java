package com.example.clubmanager.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import com.example.clubmanager.model.Evenement;
import com.example.clubmanager.model.Inscription;

/**
 * DAO : opérations CRUD sur la table "evenement".
 */
public class EvenementDAO {

    private MyDbHandler dbHandler;
    private Context context;
    private SQLiteDatabase database;

    public EvenementDAO(Context c) {
        context = c;
    }

    public EvenementDAO open() throws SQLException {
        dbHandler = new MyDbHandler(context);
        database = dbHandler.getWritableDatabase();
        return this;
    }

    public void close() {
        if (dbHandler != null) {
            dbHandler.close();
        }
    }

    public long insert(Evenement e) {
        return database.insert(MyDbHandler.TABLE_EVENEMENT, null, contenu(e));
    }

    public int update(Evenement e) {
        return database.update(MyDbHandler.TABLE_EVENEMENT, contenu(e),
                MyDbHandler.COLUMN_ID + " = " + e.getId(), null);
    }

    /** Supprime l'événement et toutes ses inscriptions. */
    public int delete(int id) {
        database.delete(MyDbHandler.TABLE_INSCRIPTION,
                MyDbHandler.COLUMN_ID_EVENEMENT + " = " + id, null);
        return database.delete(MyDbHandler.TABLE_EVENEMENT,
                MyDbHandler.COLUMN_ID + " = " + id, null);
    }

    private ContentValues contenu(Evenement e) {
        ContentValues content = new ContentValues();
        content.put(MyDbHandler.COLUMN_TITRE, e.getTitre());
        content.put(MyDbHandler.COLUMN_DESCRIPTION, e.getDescription());
        content.put(MyDbHandler.COLUMN_LIEU, e.getLieu());
        content.put(MyDbHandler.COLUMN_DATE, e.getDate());
        content.put(MyDbHandler.COLUMN_HEURE, e.getHeure());
        content.put(MyDbHandler.COLUMN_PLACES, e.getPlaces());
        return content;
    }

    /**
     * Tous les événements, triés par date, avec le nombre de places restantes
     * (colonne calculée "restantes"). Utilisé par le SimpleCursorAdapter.
     */
    public Cursor fetch() {
        return database.rawQuery("SELECT e.*, (e." + MyDbHandler.COLUMN_PLACES
                + " - (SELECT COUNT(*) FROM " + MyDbHandler.TABLE_INSCRIPTION + " i"
                + " WHERE i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_STATUT + " != ?)) AS " + MyDbHandler.COLUMN_RESTANTES
                + " FROM " + MyDbHandler.TABLE_EVENEMENT + " e"
                // la date est au format jj/mm/aaaa : on trie sur aaaa puis mm puis jj
                + " ORDER BY substr(e." + MyDbHandler.COLUMN_DATE + ", 7, 4), substr(e."
                + MyDbHandler.COLUMN_DATE + ", 4, 2), substr(e." + MyDbHandler.COLUMN_DATE + ", 1, 2)",
                new String[]{Inscription.STATUT_REFUSEE});
    }

    /**
     * Les événements pour l'espace membre : en plus des places restantes,
     * la colonne "mon_statut" contient le statut de l'inscription du membre (ou NULL).
     */
    public Cursor fetchPourMembre(int idMembre) {
        return database.rawQuery("SELECT e.*, (e." + MyDbHandler.COLUMN_PLACES
                + " - (SELECT COUNT(*) FROM " + MyDbHandler.TABLE_INSCRIPTION + " i"
                + " WHERE i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_STATUT + " != ?)) AS " + MyDbHandler.COLUMN_RESTANTES + ", "
                + "(SELECT i2." + MyDbHandler.COLUMN_STATUT + " FROM " + MyDbHandler.TABLE_INSCRIPTION + " i2"
                + " WHERE i2." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i2." + MyDbHandler.COLUMN_ID_MEMBRE + " = " + idMembre + ") AS " + MyDbHandler.COLUMN_MON_STATUT
                + " FROM " + MyDbHandler.TABLE_EVENEMENT + " e"
                + " ORDER BY substr(e." + MyDbHandler.COLUMN_DATE + ", 7, 4), substr(e."
                + MyDbHandler.COLUMN_DATE + ", 4, 2), substr(e." + MyDbHandler.COLUMN_DATE + ", 1, 2)",
                new String[]{Inscription.STATUT_REFUSEE});
    }

    /** Retourne un événement à partir de son identifiant, ou null. */
    public Evenement getEvenement(long id) {
        Cursor c = database.rawQuery("SELECT * FROM " + MyDbHandler.TABLE_EVENEMENT
                + " WHERE " + MyDbHandler.COLUMN_ID + " = " + id, null);
        Evenement e = null;
        if (c.moveToFirst()) {
            e = new Evenement(
                    c.getInt(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_ID)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_TITRE)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_DESCRIPTION)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_LIEU)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_DATE)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_HEURE)),
                    c.getInt(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_PLACES)));
        }
        c.close();
        return e;
    }

    /** Nombre de places encore disponibles pour un événement. */
    public int placesRestantes(long idEvenement) {
        Cursor c = database.rawQuery("SELECT e." + MyDbHandler.COLUMN_PLACES
                + " - (SELECT COUNT(*) FROM " + MyDbHandler.TABLE_INSCRIPTION + " i"
                + " WHERE i." + MyDbHandler.COLUMN_ID_EVENEMENT + " = e." + MyDbHandler.COLUMN_ID
                + " AND i." + MyDbHandler.COLUMN_STATUT + " != ?)"
                + " FROM " + MyDbHandler.TABLE_EVENEMENT + " e"
                + " WHERE e." + MyDbHandler.COLUMN_ID + " = " + idEvenement,
                new String[]{Inscription.STATUT_REFUSEE});
        int restantes = 0;
        if (c.moveToFirst()) {
            restantes = c.getInt(0);
        }
        c.close();
        return restantes;
    }

    public int compterEvenements() {
        Cursor c = database.rawQuery("SELECT COUNT(*) FROM " + MyDbHandler.TABLE_EVENEMENT, null);
        int nb = 0;
        if (c.moveToFirst()) {
            nb = c.getInt(0);
        }
        c.close();
        return nb;
    }
}
