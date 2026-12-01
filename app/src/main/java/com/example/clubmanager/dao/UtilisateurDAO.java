package com.example.clubmanager.dao;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.SQLException;
import android.database.sqlite.SQLiteDatabase;

import com.example.clubmanager.model.Utilisateur;

/**
 * DAO : accès à la table "utilisateur" (même principe que DbManager du cours).
 */
public class UtilisateurDAO {

    private MyDbHandler dbHandler;
    private Context context;
    private SQLiteDatabase database;

    public UtilisateurDAO(Context c) {
        context = c;
    }

    public UtilisateurDAO open() throws SQLException {
        dbHandler = new MyDbHandler(context);
        database = dbHandler.getWritableDatabase();
        return this;
    }

    public void close() {
        if (dbHandler != null) {
            dbHandler.close();
        }
    }

    /**
     * Authentification : retourne l'utilisateur si l'email et le mot de passe
     * sont corrects, sinon retourne null.
     */
    public Utilisateur authentifier(String email, String motDePasse) {
        Cursor c = database.rawQuery("SELECT * FROM " + MyDbHandler.TABLE_UTILISATEUR
                        + " WHERE " + MyDbHandler.COLUMN_EMAIL + " = ? AND "
                        + MyDbHandler.COLUMN_MOT_DE_PASSE + " = ?",
                new String[]{email, motDePasse});

        Utilisateur utilisateur = null;
        if (c.moveToFirst()) {
            utilisateur = new Utilisateur(
                    c.getInt(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_ID)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_NOM)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_EMAIL)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_MOT_DE_PASSE)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_TELEPHONE)),
                    c.getString(c.getColumnIndexOrThrow(MyDbHandler.COLUMN_ROLE)));
        }
        c.close();
        return utilisateur;
    }

    /**
     * Création d'un compte (inscription d'un nouveau membre).
     * Retourne l'identifiant du nouveau compte, ou -1 en cas d'erreur.
     */
    public long insert(Utilisateur utilisateur) {
        ContentValues content = new ContentValues();
        content.put(MyDbHandler.COLUMN_NOM, utilisateur.getNom());
        content.put(MyDbHandler.COLUMN_EMAIL, utilisateur.getEmail());
        content.put(MyDbHandler.COLUMN_MOT_DE_PASSE, utilisateur.getMotDePasse());
        content.put(MyDbHandler.COLUMN_TELEPHONE, utilisateur.getTelephone());
        content.put(MyDbHandler.COLUMN_ROLE, utilisateur.getRole());
        return database.insert(MyDbHandler.TABLE_UTILISATEUR, null, content);
    }

    /** Vrai si un compte existe déjà avec cette adresse e-mail. */
    public boolean emailExiste(String email) {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_ID + " FROM " + MyDbHandler.TABLE_UTILISATEUR
                + " WHERE " + MyDbHandler.COLUMN_EMAIL + " = ?", new String[]{email});
        boolean existe = c.getCount() > 0;
        c.close();
        return existe;
    }

    /** Enregistre la photo de profil (image PNG en octets) dans la colonne BLOB. */
    public int updatePhoto(int idUtilisateur, byte[] photo) {
        ContentValues content = new ContentValues();
        content.put(MyDbHandler.COLUMN_PHOTO, photo);
        return database.update(MyDbHandler.TABLE_UTILISATEUR, content,
                MyDbHandler.COLUMN_ID + " = " + idUtilisateur, null);
    }

    /** Retourne la photo de profil, ou null si l'utilisateur n'en a pas encore. */
    public byte[] getPhoto(int idUtilisateur) {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_PHOTO + " FROM "
                + MyDbHandler.TABLE_UTILISATEUR + " WHERE " + MyDbHandler.COLUMN_ID + " = " + idUtilisateur, null);
        byte[] photo = null;
        if (c.moveToFirst() && !c.isNull(0)) {
            photo = c.getBlob(0);
        }
        c.close();
        return photo;
    }

    /** Nombre de membres du club. */
    public int compterMembres() {
        Cursor c = database.rawQuery("SELECT COUNT(*) FROM " + MyDbHandler.TABLE_UTILISATEUR
                + " WHERE " + MyDbHandler.COLUMN_ROLE + " = ?", new String[]{Utilisateur.ROLE_MEMBRE});
        int nb = 0;
        if (c.moveToFirst()) {
            nb = c.getInt(0);
        }
        c.close();
        return nb;
    }

    /** Numéro de téléphone du responsable du club (pour l'appel et le SMS). */
    public String getTelephoneResponsable() {
        Cursor c = database.rawQuery("SELECT " + MyDbHandler.COLUMN_TELEPHONE
                + " FROM " + MyDbHandler.TABLE_UTILISATEUR
                + " WHERE " + MyDbHandler.COLUMN_ROLE + " = ?", new String[]{Utilisateur.ROLE_RESPONSABLE});
        String telephone = null;
        if (c.moveToFirst()) {
            telephone = c.getString(0);
        }
        c.close();
        return telephone;
    }
}
