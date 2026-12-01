package com.example.clubmanager.controller;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.clubmanager.R;
import com.example.clubmanager.dao.EvenementDAO;
import com.example.clubmanager.dao.InscriptionDAO;
import com.example.clubmanager.dao.MyDbHandler;
import com.example.clubmanager.dao.UtilisateurDAO;
import com.example.clubmanager.model.Inscription;
import com.example.clubmanager.service.NotificationService;

/**
 * Interface 4 : Espace responsable du club (vue définie en XML : activity_responsable.xml).
 *
 * - Onglet "Inscriptions" : un clic change le statut (+ notification),
 *   un appui long appelle le membre (Intent implicite SANS réponse : ACTION_CALL).
 * - Onglet "Événements" : un clic ouvre le formulaire de modification,
 *   le bouton "+ Nouvel événement" ouvre le formulaire d'ajout.
 *   Les deux utilisent un Intent EXPLICITE AVEC réponse (startActivityForResult) :
 *   le formulaire renvoie RESULT_OK + un message, ou RESULT_CANCELED.
 */
public class ResponsableActivity extends AppCompatActivity {

    private static final int REQUEST_AJOUTER = 1;
    private static final int REQUEST_MODIFIER = 2;
    private static final int MY_PERMISSIONS_REQUEST_CALL_PHONE = 2;

    private Button bnOngletInscriptions;
    private Button bnOngletEvenements;
    private Button bnNouvelEvenement;
    private TextView txtConsigne;
    private ListView listResponsable;
    private TextView txtStatMembres;
    private TextView txtStatEvenements;
    private TextView txtStatAttente;

    private UtilisateurDAO utilisateurDAO;
    private EvenementDAO evenementDAO;
    private InscriptionDAO inscriptionDAO;

    private boolean ongletInscriptions = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_responsable);

        TextView txtNom = (TextView) findViewById(R.id.txt_nom_responsable);
        txtNom.setText(getIntent().getStringExtra(LoginActivity.EXTRA_NOM_UTILISATEUR));

        bnOngletInscriptions = (Button) findViewById(R.id.bn_onglet_inscriptions);
        bnOngletEvenements = (Button) findViewById(R.id.bn_onglet_evenements);
        bnNouvelEvenement = (Button) findViewById(R.id.bn_nouvel_evenement);
        txtConsigne = (TextView) findViewById(R.id.txt_consigne);
        listResponsable = (ListView) findViewById(R.id.list_responsable);
        listResponsable.setEmptyView(findViewById(R.id.txt_liste_vide));
        txtStatMembres = (TextView) findViewById(R.id.txt_stat_membres);
        txtStatEvenements = (TextView) findViewById(R.id.txt_stat_evenements);
        txtStatAttente = (TextView) findViewById(R.id.txt_stat_attente);

        // Ouverture de la base de données
        utilisateurDAO = new UtilisateurDAO(this);
        evenementDAO = new EvenementDAO(this);
        inscriptionDAO = new InscriptionDAO(this);
        try {
            utilisateurDAO.open();
            evenementDAO.open();
            inscriptionDAO.open();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getApplicationContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }

        // ---------- Écouteurs explicites (classes anonymes) ----------

        bnOngletInscriptions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ongletInscriptions = true;
                rafraichir();
            }
        });

        bnOngletEvenements.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ongletInscriptions = false;
                rafraichir();
            }
        });

        listResponsable.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (ongletInscriptions) {
                    changerStatut(id);
                } else {
                    // Intent EXPLICITE AVEC réponse : modifier l'événement touché
                    Intent i = new Intent(ResponsableActivity.this, FormulaireEvenementActivity.class);
                    i.putExtra(FormulaireEvenementActivity.EXTRA_ID_EVENEMENT, id);
                    startActivityForResult(i, REQUEST_MODIFIER);
                }
            }
        });

        // Appui long sur une inscription : appeler le membre
        listResponsable.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                if (ongletInscriptions) {
                    String telephone = inscriptionDAO.getTelephoneMembre(id);
                    if (telephone != null) {
                        appeler(telephone);
                    }
                    return true;
                }
                return false;
            }
        });

        rafraichir();
    }

    /** Écouteur implicite : android:onClick="nouvelEvenement". Intent EXPLICITE AVEC réponse. */
    public void nouvelEvenement(View v) {
        Intent i = new Intent(ResponsableActivity.this, FormulaireEvenementActivity.class);
        startActivityForResult(i, REQUEST_AJOUTER);
    }

    /** Traitement de la réponse du formulaire (RESULT_OK + message, ou RESULT_CANCELED). */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_AJOUTER || requestCode == REQUEST_MODIFIER) {
            if (resultCode == RESULT_OK && data != null) {
                Toast.makeText(this, data.getStringExtra(FormulaireEvenementActivity.EXTRA_MESSAGE),
                        Toast.LENGTH_LONG).show();
                ongletInscriptions = false;
                rafraichir();
                // Faire défiler la liste jusqu'à l'événement ajouté ou modifié
                positionnerSur(data.getLongExtra(FormulaireEvenementActivity.EXTRA_ID_EVENEMENT, -1));
            }
            if (resultCode == RESULT_CANCELED) {
                Toast.makeText(this, getResources().getString(R.string.msg_aucune_modification),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    /** Met à jour les statistiques, les onglets et la liste. */
    private void rafraichir() {
        Resources res = getResources();
        txtStatMembres.setText(String.valueOf(utilisateurDAO.compterMembres()));
        txtStatEvenements.setText(String.valueOf(evenementDAO.compterEvenements()));
        txtStatAttente.setText(String.valueOf(inscriptionDAO.compterParStatut(Inscription.STATUT_EN_ATTENTE)));

        Button actif = bnOngletEvenements;
        Button inactif = bnOngletInscriptions;
        if (ongletInscriptions) {
            actif = bnOngletInscriptions;
            inactif = bnOngletEvenements;
        }
        actif.setBackgroundResource(R.drawable.fond_segment_actif);
        actif.setTextColor(ContextCompat.getColor(this, R.color.blanc));
        inactif.setBackgroundResource(android.R.color.transparent);
        inactif.setTextColor(ContextCompat.getColor(this, R.color.primaire));

        if (ongletInscriptions) {
            txtConsigne.setText(res.getString(R.string.titre_liste_inscriptions));
            bnNouvelEvenement.setVisibility(View.GONE);
            listerInscriptions();
        } else {
            txtConsigne.setText(res.getString(R.string.titre_liste_evenements));
            bnNouvelEvenement.setVisibility(View.VISIBLE);
            listerEvenements();
        }
    }

    private void listerInscriptions() {
        Cursor cursor = inscriptionDAO.fetchAll();
        SimpleCursorAdapter adapter = new SimpleCursorAdapter(ResponsableActivity.this,
                R.layout.item_inscription, cursor,
                new String[]{MyDbHandler.COLUMN_NOM, MyDbHandler.COLUMN_NOM, MyDbHandler.COLUMN_TITRE,
                        MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_STATUT},
                new int[]{R.id.initiale_membre, R.id.nom_membre, R.id.titre_inscription,
                        R.id.date_inscription, R.id.statut_inscription}, 0);

        // ViewBinder (classe anonyme) : initiale du membre et couleur du statut
        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                if (view.getId() == R.id.initiale_membre) {
                    String nom = cursor.getString(columnIndex);
                    ((TextView) view).setText(nom.substring(0, 1).toUpperCase());
                    return true;
                }
                if (view.getId() == R.id.statut_inscription) {
                    String statut = cursor.getString(columnIndex);
                    ((TextView) view).setText(statut);
                    view.setBackgroundResource(AffichageEvenement.fondStatut(statut));
                    return true;
                }
                return false;
            }
        });
        listResponsable.setAdapter(adapter);
    }

    private void listerEvenements() {
        Cursor cursor = evenementDAO.fetch();
        SimpleCursorAdapter adapter = new SimpleCursorAdapter(ResponsableActivity.this,
                R.layout.item_evenement_admin, cursor,
                new String[]{MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_TITRE,
                        MyDbHandler.COLUMN_LIEU, MyDbHandler.COLUMN_HEURE, MyDbHandler.COLUMN_RESTANTES},
                new int[]{R.id.jour_evenement, R.id.mois_evenement, R.id.titre_evenement,
                        R.id.lieu_evenement, R.id.heure_evenement, R.id.restantes_evenement}, 0);

        adapter.setViewBinder(new SimpleCursorAdapter.ViewBinder() {
            @Override
            public boolean setViewValue(View view, Cursor cursor, int columnIndex) {
                TextView tv = (TextView) view;
                if (view.getId() == R.id.jour_evenement) {
                    tv.setText(AffichageEvenement.jour(cursor.getString(columnIndex)));
                    return true;
                }
                if (view.getId() == R.id.mois_evenement) {
                    tv.setText(AffichageEvenement.mois(getResources(), cursor.getString(columnIndex)));
                    return true;
                }
                if (view.getId() == R.id.restantes_evenement) {
                    tv.setText(getResources().getString(R.string.places_restantes, cursor.getInt(columnIndex)));
                    return true;
                }
                return false;
            }
        });
        listResponsable.setAdapter(adapter);
    }

    /** Change le statut de l'inscription et notifie via le service. */
    private void changerStatut(long idInscription) {
        String nouveauStatut = Inscription.statutSuivant(inscriptionDAO.getStatut(idInscription));
        inscriptionDAO.updateStatut(idInscription, nouveauStatut);
        rafraichir();

        Resources res = getResources();
        Intent intentService = new Intent(ResponsableActivity.this, NotificationService.class);
        intentService.putExtra(NotificationService.EXTRA_TITRE, res.getString(R.string.notif_titre_statut));
        intentService.putExtra(NotificationService.EXTRA_MESSAGE,
                inscriptionDAO.getResume(idInscription) + " : " + nouveauStatut);
        startService(intentService);
    }

    /** Fait défiler la liste jusqu'à l'élément qui a cet identifiant. */
    private void positionnerSur(long id) {
        for (int i = 0; i < listResponsable.getCount(); i++) {
            if (listResponsable.getItemIdAtPosition(i) == id) {
                listResponsable.setSelection(i);
                return;
            }
        }
    }

    /** Intent implicite SANS réponse : appel téléphonique (cours chapitre 5). */
    private void appeler(String numero) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE},
                    MY_PERMISSIONS_REQUEST_CALL_PHONE);
            Toast.makeText(this, getResources().getString(R.string.msg_reessayer), Toast.LENGTH_LONG).show();
            return;
        }
        Intent i = new Intent();
        i.setAction(Intent.ACTION_CALL);
        i.setData(Uri.parse("tel:" + numero));
        startActivity(i);
    }

    /** Écouteur implicite : android:onClick="ouvrirGuide". Intent IMPLICITE SANS réponse. */
    public void ouvrirGuide(View v) {
        Intent pdfIntent = new Intent(Intent.ACTION_VIEW,
                Uri.parse(getResources().getString(R.string.url_manuel)));
        if (pdfIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(pdfIntent);
        } else {
            Toast.makeText(this, getResources().getString(R.string.msg_action_impossible), Toast.LENGTH_SHORT).show();
        }
    }

    /** Écouteur implicite : android:onClick="deconnecter". */
    public void deconnecter(View v) {
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (utilisateurDAO != null) {
            utilisateurDAO.close();
        }
        if (evenementDAO != null) {
            evenementDAO.close();
        }
        if (inscriptionDAO != null) {
            inscriptionDAO.close();
        }
    }
}
