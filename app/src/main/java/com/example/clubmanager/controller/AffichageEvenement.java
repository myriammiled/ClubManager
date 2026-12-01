package com.example.clubmanager.controller;

import android.content.res.Resources;

import com.example.clubmanager.R;
import com.example.clubmanager.model.Inscription;

/**
 * Petites fonctions d'affichage partagées par plusieurs écrans
 * (pour ne pas répéter le même code dans chaque activité).
 */
public class AffichageEvenement {

    /** "05/12/2026" → "05" */
    public static String jour(String date) {
        if (date == null || date.length() < 2) {
            return "";
        }
        return date.substring(0, 2);
    }

    /** "05/12/2026" → "DÉC" (ressource string-array "mois_courts", dans la langue du téléphone) */
    public static String mois(Resources res, String date) {
        try {
            int numeroMois = Integer.parseInt(date.substring(3, 5));
            String[] mois = res.getStringArray(R.array.mois_courts);
            return mois[numeroMois - 1];
        } catch (Exception e) {
            return "";
        }
    }

    /** Fond coloré (pastille) qui correspond au statut d'une inscription. */
    public static int fondStatut(String statut) {
        if (Inscription.STATUT_CONFIRMEE.equals(statut)) {
            return R.drawable.fond_statut_confirmee;
        } else if (Inscription.STATUT_REFUSEE.equals(statut)) {
            return R.drawable.fond_statut_refusee;
        }
        return R.drawable.fond_statut_attente;
    }

    /** Message expliqué au membre selon le statut de son inscription. */
    public static String messageStatut(Resources res, String statut) {
        if (Inscription.STATUT_CONFIRMEE.equals(statut)) {
            return res.getString(R.string.message_confirmee);
        } else if (Inscription.STATUT_REFUSEE.equals(statut)) {
            return res.getString(R.string.message_refusee);
        }
        return res.getString(R.string.message_attente);
    }
}
