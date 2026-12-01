package com.example.clubmanager.controller;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.Resources;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.clubmanager.R;
import com.example.clubmanager.dao.EvenementDAO;
import com.example.clubmanager.model.Evenement;

import java.util.Calendar;
import java.util.Locale;

/**
 * Interface 5 : Formulaire d'ajout / de modification d'un événement
 * (vue définie en XML : activity_formulaire.xml).
 *
 * C'est une "sub-activity" lancée par ResponsableActivity avec startActivityForResult() :
 * - si l'Intent reçu contient un id d'événement → mode "Modifier", sinon mode "Ajouter" ;
 * - après l'enregistrement : setResult(RESULT_OK, intent avec un message) puis finish() ;
 * - bouton retour : setResult(RESULT_CANCELED) puis finish().
 *
 * La date et l'heure sont choisies avec DatePickerDialog et TimePickerDialog
 * (écouteurs = classes anonymes), donc pas de faute de format possible.
 */
public class FormulaireEvenementActivity extends AppCompatActivity {

    public static final String EXTRA_ID_EVENEMENT = "id_evenement";
    public static final String EXTRA_MESSAGE = "message";

    private TextView txtTitreEcran;
    private EditText txtTitre;
    private EditText txtDescription;
    private EditText txtLieu;
    private EditText txtDate;
    private EditText txtHeure;
    private EditText txtPlaces;
    private Button bnEnregistrer;
    private Button bnSupprimer;

    private EvenementDAO evenementDAO;
    /** -1 = nouvel événement ; sinon identifiant de l'événement à modifier. */
    private long idEvenement = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_formulaire);

        txtTitreEcran = (TextView) findViewById(R.id.txt_titre_ecran);
        txtTitre = (EditText) findViewById(R.id.txt_titre);
        txtDescription = (EditText) findViewById(R.id.txt_description);
        txtLieu = (EditText) findViewById(R.id.txt_lieu);
        txtDate = (EditText) findViewById(R.id.txt_date);
        txtHeure = (EditText) findViewById(R.id.txt_heure);
        txtPlaces = (EditText) findViewById(R.id.txt_places);
        bnEnregistrer = (Button) findViewById(R.id.bn_enregistrer);
        bnSupprimer = (Button) findViewById(R.id.bn_supprimer);

        evenementDAO = new EvenementDAO(this);
        try {
            evenementDAO.open();
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        // Récupération de l'Intent : un id présent = mode "Modifier"
        idEvenement = getIntent().getLongExtra(EXTRA_ID_EVENEMENT, -1);
        if (idEvenement != -1) {
            remplirFormulaire();
        }

        // ---------- Écouteurs explicites (classes anonymes) ----------

        txtDate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choisirDate();
            }
        });

        txtHeure.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                choisirHeure();
            }
        });

        bnEnregistrer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                enregistrer();
            }
        });

        bnSupprimer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                confirmerSuppression();
            }
        });
    }

    /** Mode "Modifier" : on affiche les valeurs actuelles de l'événement. */
    private void remplirFormulaire() {
        Evenement e = evenementDAO.getEvenement(idEvenement);
        if (e == null) {
            idEvenement = -1;
            return;
        }
        txtTitreEcran.setText(getResources().getString(R.string.titre_modifier_evenement));
        txtTitre.setText(e.getTitre());
        txtDescription.setText(e.getDescription());
        txtLieu.setText(e.getLieu());
        txtDate.setText(e.getDate());
        txtHeure.setText(e.getHeure());
        txtPlaces.setText(String.valueOf(e.getPlaces()));
        bnEnregistrer.setText(getResources().getString(R.string.bn_enregistrer_modifications));
        bnSupprimer.setVisibility(View.VISIBLE);
    }

    /** Boîte de dialogue de choix de la date (DatePickerDialog). */
    private void choisirDate() {
        Calendar calendrier = Calendar.getInstance();
        DatePickerDialog dialogue = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int annee, int mois, int jour) {
                        // Attention : les mois commencent à 0 (janvier = 0)
                        txtDate.setText(String.format(Locale.US, "%02d/%02d/%04d", jour, mois + 1, annee));
                    }
                },
                calendrier.get(Calendar.YEAR), calendrier.get(Calendar.MONTH),
                calendrier.get(Calendar.DAY_OF_MONTH));
        // On ne peut pas créer un événement dans le passé
        dialogue.getDatePicker().setMinDate(calendrier.getTimeInMillis());
        dialogue.show();
    }

    /** Boîte de dialogue de choix de l'heure (TimePickerDialog, format 24 h). */
    private void choisirHeure() {
        TimePickerDialog dialogue = new TimePickerDialog(this,
                new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int heure, int minute) {
                        txtHeure.setText(String.format(Locale.US, "%02d:%02d", heure, minute));
                    }
                }, 14, 0, true);
        dialogue.show();
    }

    /** Vérifie le formulaire, enregistre, puis renvoie la réponse à l'activité source. */
    private void enregistrer() {
        Resources res = getResources();
        String titre = txtTitre.getText().toString().trim();
        String description = txtDescription.getText().toString().trim();
        String lieu = txtLieu.getText().toString().trim();
        String date = txtDate.getText().toString().trim();
        String heure = txtHeure.getText().toString().trim();
        String places = txtPlaces.getText().toString().trim();

        if (titre.compareTo("") == 0 || lieu.compareTo("") == 0 || date.compareTo("") == 0
                || heure.compareTo("") == 0 || places.compareTo("") == 0) {
            afficherMessage(R.string.msg_champs_vides);
            return;
        }
        int nbPlaces;
        try {
            nbPlaces = Integer.parseInt(places);
        } catch (NumberFormatException e) {
            afficherMessage(R.string.msg_places_invalide);
            return;
        }
        if (nbPlaces <= 0) {
            afficherMessage(R.string.msg_places_invalide);
            return;
        }

        Evenement e = new Evenement(0, titre, description, lieu, date, heure, nbPlaces);
        String message;
        if (idEvenement == -1) {
            idEvenement = evenementDAO.insert(e);
            if (idEvenement == -1) {
                afficherMessage(R.string.msg_erreur);
                return;
            }
            message = res.getString(R.string.msg_evenement_ajoute) + " : " + titre;
        } else {
            // On ne peut pas avoir moins de places que d'inscrits
            Evenement ancien = evenementDAO.getEvenement(idEvenement);
            int prises = ancien.getPlaces() - evenementDAO.placesRestantes(idEvenement);
            if (nbPlaces < prises) {
                Toast.makeText(this, res.getString(R.string.msg_places_insuffisantes, prises),
                        Toast.LENGTH_LONG).show();
                return;
            }
            e.setId((int) idEvenement);
            evenementDAO.update(e);
            message = res.getString(R.string.msg_evenement_modifie) + " : " + titre;
        }
        renvoyerResultat(message);
    }

    /** Boîte de dialogue de confirmation avant la suppression (AlertDialog). */
    private void confirmerSuppression() {
        new AlertDialog.Builder(this)
                .setTitle(getResources().getString(R.string.titre_confirmer_suppression))
                .setMessage(getResources().getString(R.string.message_confirmer_suppression))
                .setPositiveButton(getResources().getString(R.string.bn_supprimer),
                        new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                String titre = txtTitre.getText().toString().trim();
                                evenementDAO.delete((int) idEvenement);
                                idEvenement = -1;
                                renvoyerResultat(getResources().getString(R.string.msg_evenement_supprime)
                                        + " : " + titre);
                            }
                        })
                .setNegativeButton(getResources().getString(R.string.bn_annuler), null)
                .show();
    }

    /**
     * Renvoi de la réponse (cours : "Intent explicite avec réponse") :
     * Intent de retour + setResult(RESULT_OK, intent) + finish().
     */
    private void renvoyerResultat(String message) {
        Intent retour = new Intent();
        retour.putExtra(EXTRA_MESSAGE, message);
        retour.putExtra(EXTRA_ID_EVENEMENT, idEvenement);
        setResult(RESULT_OK, retour);
        finish();
    }

    /** Écouteur implicite : android:onClick="annuler" (bouton retour). */
    public void annuler(View v) {
        setResult(RESULT_CANCELED);
        finish();
    }

    private void afficherMessage(int idTexte) {
        Toast.makeText(getApplicationContext(), getResources().getString(idTexte), Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (evenementDAO != null) {
            evenementDAO.close();
        }
    }
}
