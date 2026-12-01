package com.example.clubmanager.controller;

import android.content.Intent;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.clubmanager.R;
import com.example.clubmanager.dao.EvenementDAO;
import com.example.clubmanager.dao.InscriptionDAO;
import com.example.clubmanager.dao.MyDbHandler;
import com.example.clubmanager.dao.UtilisateurDAO;
import com.example.clubmanager.model.Evenement;
import com.example.clubmanager.model.Inscription;
import com.example.clubmanager.service.NotificationService;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Interface 2 : Espace membre (vue définie en XML : activity_membre.xml).
 *
 * Intents utilisés ici :
 * - Intent EXPLICITE AVEC réponse : ouvrir DetailEvenementActivity avec startActivityForResult().
 *   Le détail renvoie le choix du membre ("inscrire" ou "annuler") dans onActivityResult().
 * - Intent IMPLICITE AVEC réponse : ACTION_IMAGE_CAPTURE (appareil photo) pour la photo de profil.
 * - Intent IMPLICITE SANS réponse : ACTION_VIEW pour ouvrir le guide PDF.
 * - Intent EXPLICITE vers un Service : NotificationService.
 */
public class MembreActivity extends AppCompatActivity {

    /** Codes de requête pour reconnaître la réponse dans onActivityResult(). */
    private static final int REQUEST_DETAIL = 1;
    private static final int REQUEST_PHOTO = 2;

    private ImageView imgAvatar;
    private TextView txtBienvenue;
    private TextView txtConsigne;
    private Button bnOngletEvenements;
    private Button bnOngletInscriptions;
    private ListView listMembre;

    private UtilisateurDAO utilisateurDAO;
    private EvenementDAO evenementDAO;
    private InscriptionDAO inscriptionDAO;

    private int idMembre;
    private String nomMembre;
    /** true = onglet "Événements", false = onglet "Mes inscriptions". */
    private boolean ongletEvenements = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_membre);

        // Récupération des données envoyées par l'Intent explicite (sans réponse) du Login
        Intent intent = getIntent();
        idMembre = intent.getIntExtra(LoginActivity.EXTRA_ID_UTILISATEUR, -1);
        nomMembre = intent.getStringExtra(LoginActivity.EXTRA_NOM_UTILISATEUR);

        imgAvatar = (ImageView) findViewById(R.id.img_avatar);
        txtBienvenue = (TextView) findViewById(R.id.txt_bienvenue);
        txtConsigne = (TextView) findViewById(R.id.txt_consigne);
        bnOngletEvenements = (Button) findViewById(R.id.bn_onglet_evenements);
        bnOngletInscriptions = (Button) findViewById(R.id.bn_onglet_inscriptions);
        listMembre = (ListView) findViewById(R.id.list_membre);
        listMembre.setEmptyView(findViewById(R.id.txt_liste_vide));

        txtBienvenue.setText(nomMembre);
        // Coins ronds de la photo (la forme vient du fond "fond_avatar")
        imgAvatar.setClipToOutline(true);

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
        afficherPhoto(utilisateurDAO.getPhoto(idMembre));

        // ---------- Écouteurs explicites (classes anonymes) ----------

        bnOngletEvenements.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ongletEvenements = true;
                rafraichir();
            }
        });

        bnOngletInscriptions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ongletEvenements = false;
                rafraichir();
            }
        });

        // Clic sur un événement : Intent EXPLICITE AVEC réponse vers le détail
        listMembre.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Intent i = new Intent(MembreActivity.this, DetailEvenementActivity.class);
                i.putExtra(DetailEvenementActivity.EXTRA_ID_EVENEMENT, id);
                i.putExtra(LoginActivity.EXTRA_ID_UTILISATEUR, idMembre);
                i.putExtra(LoginActivity.EXTRA_NOM_UTILISATEUR, nomMembre);
                startActivityForResult(i, REQUEST_DETAIL);
            }
        });

        // Clic sur la photo : Intent IMPLICITE AVEC réponse vers l'appareil photo
        imgAvatar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent photoIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                if (photoIntent.resolveActivity(getPackageManager()) != null) {
                    startActivityForResult(photoIntent, REQUEST_PHOTO);
                } else {
                    afficherMessage(R.string.msg_action_impossible);
                }
            }
        });

        rafraichir();
    }

    /**
     * Traitement de la réponse des activités lancées avec startActivityForResult()
     * (même principe que l'exemple "Intent explicite avec réponse" du cours).
     */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_DETAIL) {
            if (resultCode == RESULT_OK && data != null) {
                long idEvenement = data.getLongExtra(DetailEvenementActivity.EXTRA_ID_EVENEMENT, -1);
                String choix = data.getStringExtra(DetailEvenementActivity.EXTRA_CHOIX);
                if (DetailEvenementActivity.CHOIX_INSCRIRE.equals(choix)) {
                    sInscrire(idEvenement);
                } else if (DetailEvenementActivity.CHOIX_ANNULER.equals(choix)) {
                    annulerInscription(idEvenement);
                }
            }
            if (resultCode == RESULT_CANCELED) {
                // Le membre est revenu sans rien choisir : rien à faire
                afficherMessage(R.string.msg_aucune_modification);
            }
        }

        if (requestCode == REQUEST_PHOTO && resultCode == RESULT_OK && data != null) {
            // L'appareil photo renvoie une miniature dans l'extra "data"
            Bitmap photo = (Bitmap) data.getExtras().get("data");
            if (photo != null) {
                ByteArrayOutputStream flux = new ByteArrayOutputStream();
                photo.compress(Bitmap.CompressFormat.PNG, 100, flux);
                byte[] octets = flux.toByteArray();
                utilisateurDAO.updatePhoto(idMembre, octets);
                afficherPhoto(octets);
                afficherMessage(R.string.msg_photo_ok);
            }
        }
    }

    private void afficherPhoto(byte[] octets) {
        if (octets != null) {
            imgAvatar.setImageBitmap(BitmapFactory.decodeByteArray(octets, 0, octets.length));
            imgAvatar.setPadding(0, 0, 0, 0);
            imgAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        }
    }

    private void afficherMessage(int idTexte) {
        Toast.makeText(getApplicationContext(), getResources().getString(idTexte), Toast.LENGTH_SHORT).show();
    }

    /** Met à jour les onglets et la liste affichée. */
    private void rafraichir() {
        Resources res = getResources();
        Button actif = bnOngletInscriptions;
        Button inactif = bnOngletEvenements;
        if (ongletEvenements) {
            actif = bnOngletEvenements;
            inactif = bnOngletInscriptions;
        }
        actif.setBackgroundResource(R.drawable.fond_segment_actif);
        actif.setTextColor(ContextCompat.getColor(this, R.color.blanc));
        inactif.setBackgroundResource(android.R.color.transparent);
        inactif.setTextColor(ContextCompat.getColor(this, R.color.primaire));

        int nb = inscriptionDAO.compterParMembre(idMembre);
        bnOngletInscriptions.setText(res.getString(R.string.onglet_inscriptions, nb));

        if (ongletEvenements) {
            txtConsigne.setText(res.getString(R.string.consigne_evenements));
            listerEvenements();
        } else {
            txtConsigne.setText(res.getString(R.string.consigne_inscriptions));
            listerInscriptions();
        }
    }

    private void listerEvenements() {
        Cursor cursor = evenementDAO.fetchPourMembre(idMembre);
        SimpleCursorAdapter adapter = new SimpleCursorAdapter(MembreActivity.this,
                R.layout.item_evenement, cursor,
                new String[]{MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_TITRE,
                        MyDbHandler.COLUMN_LIEU, MyDbHandler.COLUMN_HEURE, MyDbHandler.COLUMN_RESTANTES,
                        MyDbHandler.COLUMN_MON_STATUT},
                new int[]{R.id.jour_evenement, R.id.mois_evenement, R.id.titre_evenement,
                        R.id.lieu_evenement, R.id.heure_evenement, R.id.restantes_evenement,
                        R.id.statut_evenement}, 0);
        adapter.setViewBinder(creerViewBinder());
        listMembre.setAdapter(adapter);
    }

    private void listerInscriptions() {
        Cursor cursor = inscriptionDAO.fetchByMembre(idMembre);
        SimpleCursorAdapter adapter = new SimpleCursorAdapter(MembreActivity.this,
                R.layout.item_evenement, cursor,
                new String[]{MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_DATE, MyDbHandler.COLUMN_TITRE,
                        MyDbHandler.COLUMN_LIEU, MyDbHandler.COLUMN_HEURE, MyDbHandler.COLUMN_STATUT},
                new int[]{R.id.jour_evenement, R.id.mois_evenement, R.id.titre_evenement,
                        R.id.lieu_evenement, R.id.heure_evenement, R.id.statut_evenement}, 0);
        adapter.setViewBinder(creerViewBinder());
        listMembre.setAdapter(adapter);
    }

    /** ViewBinder (classe anonyme) : badge de date, places restantes et statut coloré. */
    private SimpleCursorAdapter.ViewBinder creerViewBinder() {
        return new SimpleCursorAdapter.ViewBinder() {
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
                    int restantes = cursor.getInt(columnIndex);
                    if (restantes <= 0) {
                        tv.setText(getResources().getString(R.string.complet));
                        tv.setTextColor(ContextCompat.getColor(MembreActivity.this, R.color.statut_refusee));
                    } else {
                        tv.setText(getResources().getString(R.string.places_restantes, restantes));
                        tv.setTextColor(ContextCompat.getColor(MembreActivity.this, R.color.statut_confirmee));
                    }
                    tv.setVisibility(View.VISIBLE);
                    return true;
                }
                if (view.getId() == R.id.statut_evenement) {
                    // NULL = le membre n'est pas inscrit : on cache la pastille
                    if (cursor.isNull(columnIndex)) {
                        tv.setVisibility(View.GONE);
                    } else {
                        String statut = cursor.getString(columnIndex);
                        tv.setText(statut);
                        tv.setBackgroundResource(AffichageEvenement.fondStatut(statut));
                        tv.setVisibility(View.VISIBLE);
                    }
                    return true;
                }
                return false;
            }
        };
    }

    /** Inscription demandée depuis le détail (réponse RESULT_OK + choix "inscrire"). */
    private void sInscrire(long idEvenement) {
        Resources res = getResources();
        Evenement evenement = evenementDAO.getEvenement(idEvenement);
        if (evenement == null || inscriptionDAO.existe(idEvenement, idMembre)) {
            return;
        }
        if (evenementDAO.placesRestantes(idEvenement) <= 0) {
            afficherMessage(R.string.msg_complet);
            return;
        }
        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(new Date());
        if (inscriptionDAO.insert(new Inscription((int) idEvenement, idMembre, date)) == -1) {
            afficherMessage(R.string.msg_erreur);
            return;
        }

        jouerSonConfirmation();

        // Intent explicite vers le Service qui affiche la notification
        Intent intentService = new Intent(MembreActivity.this, NotificationService.class);
        intentService.putExtra(NotificationService.EXTRA_TITRE, res.getString(R.string.notif_titre_inscription));
        intentService.putExtra(NotificationService.EXTRA_MESSAGE,
                evenement.getTitre() + " (" + evenement.getDate() + ") : "
                        + res.getString(R.string.notif_inscription_envoyee));
        startService(intentService);

        Toast.makeText(getApplicationContext(),
                res.getString(R.string.msg_inscription_ok) + " " + evenement.getTitre(),
                Toast.LENGTH_LONG).show();
        rafraichir();
    }

    /** Annulation demandée depuis le détail (réponse RESULT_OK + choix "annuler"). */
    private void annulerInscription(long idEvenement) {
        inscriptionDAO.deleteParMembre(idEvenement, idMembre);
        afficherMessage(R.string.msg_inscription_annulee);
        rafraichir();
    }

    /** Ressource audio : res/raw/confirmation.wav */
    private void jouerSonConfirmation() {
        MediaPlayer mediaPlayer = MediaPlayer.create(this, R.raw.confirmation);
        if (mediaPlayer == null) {
            return;
        }
        mediaPlayer.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
            @Override
            public void onCompletion(MediaPlayer mp) {
                mp.release();
            }
        });
        mediaPlayer.start();
    }

    /** Écouteur implicite : android:onClick="ouvrirGuide". Intent IMPLICITE SANS réponse. */
    public void ouvrirGuide(View v) {
        Intent pdfIntent = new Intent(Intent.ACTION_VIEW,
                Uri.parse(getResources().getString(R.string.url_manuel)));
        if (pdfIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(pdfIntent);
        } else {
            afficherMessage(R.string.msg_action_impossible);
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
