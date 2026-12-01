package com.example.clubmanager.controller;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.clubmanager.R;
import com.example.clubmanager.dao.EvenementDAO;
import com.example.clubmanager.dao.InscriptionDAO;
import com.example.clubmanager.dao.UtilisateurDAO;
import com.example.clubmanager.model.Evenement;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Interface 3 : Détail d'un événement.
 * Cette vue est construite ENTIÈREMENT dans le code Java (aucun fichier XML) :
 * LinearLayout, TextView, ImageView, ProgressBar, Button... créés avec "new" puis addView(),
 * comme l'exemple "ActivityFromCode" du cours (chapitre 4).
 *
 * C'est une "sub-activity" : elle est lancée par MembreActivity avec startActivityForResult().
 * - Bouton principal : setResult(RESULT_OK, intent avec le choix) puis finish().
 * - Bouton retour    : setResult(RESULT_CANCELED) puis finish().
 *
 * Intents implicites SANS réponse : ACTION_CALL, ACTION_SENDTO (SMS), ACTION_SEND (partage),
 *                                   ACTION_INSERT (agenda), ACTION_VIEW (itinéraire).
 * Intent implicite AVEC réponse   : ACTION_PICK (choisir un contact à inviter).
 */
public class DetailEvenementActivity extends AppCompatActivity {

    public static final String EXTRA_ID_EVENEMENT = "id_evenement";
    public static final String EXTRA_CHOIX = "choix";
    public static final String CHOIX_INSCRIRE = "inscrire";
    public static final String CHOIX_ANNULER = "annuler";

    private static final int REQUEST_CONTACT = 10;
    private static final int MY_PERMISSIONS_REQUEST_CALL_PHONE = 3;

    private EvenementDAO evenementDAO;
    private InscriptionDAO inscriptionDAO;
    private UtilisateurDAO utilisateurDAO;

    private long idEvenement;
    private int idMembre;
    private String nomMembre;
    private Evenement evenement;
    private String statutMembre;
    private int restantes;
    private String telephoneResponsable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Récupération de l'Intent envoyé par l'activité source
        Intent intent = getIntent();
        idEvenement = intent.getLongExtra(EXTRA_ID_EVENEMENT, -1);
        idMembre = intent.getIntExtra(LoginActivity.EXTRA_ID_UTILISATEUR, -1);
        nomMembre = intent.getStringExtra(LoginActivity.EXTRA_NOM_UTILISATEUR);

        evenementDAO = new EvenementDAO(this);
        inscriptionDAO = new InscriptionDAO(this);
        utilisateurDAO = new UtilisateurDAO(this);
        try {
            evenementDAO.open();
            inscriptionDAO.open();
            utilisateurDAO.open();
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        evenement = evenementDAO.getEvenement(idEvenement);
        if (evenement == null) {
            finish();
            return;
        }
        statutMembre = inscriptionDAO.getStatutMembre(idEvenement, idMembre);
        restantes = evenementDAO.placesRestantes(idEvenement);
        telephoneResponsable = utilisateurDAO.getTelephoneResponsable();

        construireInterface();
    }

    /** Construction de la vue dans le code Java (sans fichier XML). */
    private void construireInterface() {
        Resources res = getResources();

        // Racine colorée : elle colore la zone de la barre d'état (Android 15)
        LinearLayout racine = new LinearLayout(this);
        racine.setOrientation(LinearLayout.VERTICAL);
        racine.setBackgroundColor(couleur(R.color.primaire));
        racine.setFitsSystemWindows(true);

        LinearLayout contenu = new LinearLayout(this);
        contenu.setOrientation(LinearLayout.VERTICAL);
        contenu.setBackgroundColor(couleur(R.color.fond));
        contenu.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        racine.addView(contenu);

        contenu.addView(creerEntete());

        // ---------- Zone défilante ----------
        ScrollView scrollView = new ScrollView(this);
        scrollView.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        LinearLayout liste = new LinearLayout(this);
        liste.setOrientation(LinearLayout.VERTICAL);
        liste.setPadding(dp(16), dp(16), dp(16), dp(16));

        liste.addView(creerCarteInformations());

        // Carte "Description"
        LinearLayout carteDescription = creerCarte();
        carteDescription.addView(creerTexte(res.getString(R.string.titre_description), 16, R.color.texte, true));
        TextView description = creerTexte(evenement.getDescription(), 14, R.color.texte_secondaire, false);
        description.setPadding(0, dp(6), 0, 0);
        description.setLineSpacing(dp(2), 1);
        carteDescription.addView(description);
        liste.addView(carteDescription);

        // Carte "Mon inscription" (seulement si le membre est inscrit)
        if (statutMembre != null) {
            liste.addView(creerCarteStatut());
        }

        // Grille d'actions : 3 lignes de 2 tuiles
        TextView titreActions = creerTexte(res.getString(R.string.titre_actions), 18, R.color.texte, true);
        titreActions.setPadding(dp(2), dp(6), 0, dp(10));
        liste.addView(titreActions);

        LinearLayout ligne1 = creerLigneTuiles();
        ligne1.addView(creerTuile(R.drawable.ic_telephone, res.getString(R.string.bn_appeler_responsable),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        appelerResponsable();
                    }
                }));
        ligne1.addView(creerTuile(R.drawable.ic_sms, res.getString(R.string.bn_sms_responsable),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        envoyerSms(telephoneResponsable,
                                getResources().getString(R.string.sms_texte) + " " + nomMembre
                                        + " (" + evenement.getTitre() + ")");
                    }
                }));
        liste.addView(ligne1);

        LinearLayout ligne2 = creerLigneTuiles();
        ligne2.addView(creerTuile(R.drawable.ic_agenda, res.getString(R.string.bn_agenda),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ajouterAgenda();
                    }
                }));
        ligne2.addView(creerTuile(R.drawable.ic_itineraire, res.getString(R.string.bn_itineraire),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ouvrirItineraire();
                    }
                }));
        liste.addView(ligne2);

        LinearLayout ligne3 = creerLigneTuiles();
        ligne3.addView(creerTuile(R.drawable.ic_inviter, res.getString(R.string.bn_inviter),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        choisirContact();
                    }
                }));
        ligne3.addView(creerTuile(R.drawable.ic_partager, res.getString(R.string.bn_partager),
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        partagerEvenement();
                    }
                }));
        liste.addView(ligne3);

        scrollView.addView(liste);
        contenu.addView(scrollView);

        // ---------- Barre du bas : bouton principal ----------
        contenu.addView(creerBarreBas());

        setContentView(racine);
    }

    /** En-tête : bouton retour, badge de date, titre, date en toutes lettres. */
    private LinearLayout creerEntete() {
        Resources res = getResources();
        LinearLayout entete = new LinearLayout(this);
        entete.setOrientation(LinearLayout.VERTICAL);
        entete.setBackgroundResource(R.drawable.fond_entete);
        entete.setPadding(dp(16), dp(12), dp(20), dp(26));

        LinearLayout ligneHaut = new LinearLayout(this);
        ligneHaut.setOrientation(LinearLayout.HORIZONTAL);
        ligneHaut.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton bnRetour = new ImageButton(this);
        bnRetour.setImageResource(R.drawable.ic_retour);
        bnRetour.setBackgroundResource(R.drawable.fond_bouton_icone);
        bnRetour.setContentDescription(res.getString(R.string.desc_retour));
        bnRetour.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        // Retour sans choix : on renvoie RESULT_CANCELED à l'activité source
        bnRetour.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });
        ligneHaut.addView(bnRetour);
        TextView titreEcran = creerTexte(res.getString(R.string.titre_detail), 15, R.color.blanc_texte_secondaire, false);
        titreEcran.setPadding(dp(14), 0, 0, 0);
        ligneHaut.addView(titreEcran);
        entete.addView(ligneHaut);

        LinearLayout ligneTitre = new LinearLayout(this);
        ligneTitre.setOrientation(LinearLayout.HORIZONTAL);
        ligneTitre.setGravity(Gravity.CENTER_VERTICAL);
        ligneTitre.setPadding(0, dp(18), 0, 0);

        LinearLayout badge = new LinearLayout(this);
        badge.setOrientation(LinearLayout.VERTICAL);
        badge.setGravity(Gravity.CENTER);
        badge.setBackgroundResource(R.drawable.fond_badge_blanc);
        badge.setLayoutParams(new LinearLayout.LayoutParams(dp(64), dp(70)));
        badge.addView(creerTexte(AffichageEvenement.jour(evenement.getDate()), 24, R.color.primaire, true));
        badge.addView(creerTexte(AffichageEvenement.mois(res, evenement.getDate()), 12, R.color.primaire, true));
        ligneTitre.addView(badge);

        LinearLayout textes = new LinearLayout(this);
        textes.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams paramsTextes = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        paramsTextes.setMargins(dp(14), 0, 0, 0);
        textes.setLayoutParams(paramsTextes);
        textes.addView(creerTexte(evenement.getTitre(), 22, R.color.blanc, true));
        TextView dateLongue = creerTexte(dateEnLettres(evenement.getDate()) + "  ·  " + evenement.getHeure(),
                13, R.color.blanc_texte_secondaire, false);
        dateLongue.setPadding(0, dp(4), 0, 0);
        textes.addView(dateLongue);
        ligneTitre.addView(textes);
        entete.addView(ligneTitre);
        return entete;
    }

    /** Carte "Informations" : lieu, heure, places + barre de progression. */
    private LinearLayout creerCarteInformations() {
        Resources res = getResources();
        LinearLayout carte = creerCarte();
        carte.addView(creerTexte(res.getString(R.string.titre_informations), 16, R.color.texte, true));
        carte.addView(creerLigneInfo(R.drawable.ic_lieu, evenement.getLieu()));
        carte.addView(creerLigneInfo(R.drawable.ic_heure, evenement.getHeure()));

        int prises = evenement.getPlaces() - restantes;
        carte.addView(creerLigneInfo(R.drawable.ic_inscriptions_petit,
                res.getString(R.string.places_prises, prises, evenement.getPlaces())));

        // Barre de progression (widget ProgressBar créé en Java)
        ProgressBar barre = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        barre.setMax(evenement.getPlaces());
        barre.setProgress(prises);
        int couleurBarre = R.color.primaire;
        if (restantes <= 0) {
            couleurBarre = R.color.statut_refusee;
        }
        barre.setProgressTintList(ColorStateList.valueOf(couleur(couleurBarre)));
        barre.setProgressBackgroundTintList(ColorStateList.valueOf(couleur(R.color.bordure)));
        LinearLayout.LayoutParams paramsBarre = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(8));
        paramsBarre.setMargins(0, dp(10), 0, dp(6));
        barre.setLayoutParams(paramsBarre);
        carte.addView(barre);

        TextView txtRestantes;
        if (restantes <= 0) {
            txtRestantes = creerTexte(res.getString(R.string.complet), 13, R.color.statut_refusee, true);
        } else {
            txtRestantes = creerTexte(res.getString(R.string.places_restantes, restantes), 13,
                    R.color.statut_confirmee, true);
        }
        carte.addView(txtRestantes);
        return carte;
    }

    /** Carte "Mon inscription" : pastille de statut + message. */
    private LinearLayout creerCarteStatut() {
        Resources res = getResources();
        LinearLayout carte = creerCarte();
        LinearLayout ligne = new LinearLayout(this);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        TextView titre = creerTexte(res.getString(R.string.titre_mon_inscription), 16, R.color.texte, true);
        titre.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        ligne.addView(titre);
        TextView pastille = creerTexte(statutMembre, 12, R.color.blanc, true);
        pastille.setBackgroundResource(AffichageEvenement.fondStatut(statutMembre));
        pastille.setPadding(dp(10), dp(4), dp(10), dp(4));
        ligne.addView(pastille);
        carte.addView(ligne);

        TextView message = creerTexte(AffichageEvenement.messageStatut(res, statutMembre), 14,
                R.color.texte_secondaire, false);
        message.setPadding(0, dp(6), 0, 0);
        carte.addView(message);
        return carte;
    }

    /** Barre du bas avec le bouton principal qui renvoie la réponse à l'activité source. */
    private LinearLayout creerBarreBas() {
        Resources res = getResources();
        LinearLayout barreBas = new LinearLayout(this);
        barreBas.setBackgroundColor(couleur(R.color.blanc));
        barreBas.setPadding(dp(16), dp(12), dp(16), dp(12));
        barreBas.setElevation(dp(8));

        Button bnPrincipal = new Button(this);
        bnPrincipal.setAllCaps(false);
        bnPrincipal.setTextSize(16);
        bnPrincipal.setTypeface(null, Typeface.BOLD);
        bnPrincipal.setStateListAnimator(null);
        bnPrincipal.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)));

        if (statutMembre != null) {
            // Déjà inscrit : proposer l'annulation
            bnPrincipal.setText(res.getString(R.string.bn_annuler_inscription));
            bnPrincipal.setTextColor(couleur(R.color.statut_refusee));
            bnPrincipal.setBackgroundResource(R.drawable.fond_bouton_danger);
            bnPrincipal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    renvoyerChoix(CHOIX_ANNULER);
                }
            });
        } else if (restantes <= 0) {
            // Complet : bouton grisé
            bnPrincipal.setText(res.getString(R.string.complet));
            bnPrincipal.setTextColor(couleur(R.color.texte_secondaire));
            bnPrincipal.setBackgroundResource(R.drawable.fond_bouton_inactif);
            bnPrincipal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Toast.makeText(getApplicationContext(), getResources().getString(R.string.msg_complet),
                            Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            bnPrincipal.setText(res.getString(R.string.bn_inscrire));
            bnPrincipal.setTextColor(couleur(R.color.blanc));
            bnPrincipal.setBackgroundResource(R.drawable.fond_bouton);
            bnPrincipal.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    renvoyerChoix(CHOIX_INSCRIRE);
                }
            });
        }
        barreBas.addView(bnPrincipal);
        return barreBas;
    }

    /**
     * Renvoi de la réponse (cours : "Intent explicite avec réponse") :
     * création de l'Intent de retour, setResult(RESULT_OK, intent) puis finish().
     */
    private void renvoyerChoix(String choix) {
        Intent retour = new Intent();
        retour.putExtra(EXTRA_ID_EVENEMENT, idEvenement);
        retour.putExtra(EXTRA_CHOIX, choix);
        setResult(RESULT_OK, retour);
        finish();
    }

    // ---------------- Intents implicites ----------------

    /** Appel téléphonique : ACTION_CALL (permission CALL_PHONE). */
    private void appelerResponsable() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE},
                    MY_PERMISSIONS_REQUEST_CALL_PHONE);
            afficherMessage(R.string.msg_reessayer);
            return;
        }
        Intent i = new Intent();
        i.setAction(Intent.ACTION_CALL);
        i.setData(Uri.parse("tel:" + telephoneResponsable));
        startActivity(i);
    }

    /** SMS via l'application de messagerie : ACTION_SENDTO. */
    private void envoyerSms(String numero, String texte) {
        Intent smsIntent = new Intent(Intent.ACTION_SENDTO);
        smsIntent.setData(Uri.parse("smsto:" + numero));
        smsIntent.putExtra("sms_body", texte);
        lancerSiPossible(smsIntent);
    }

    /** Partage du texte de l'événement : ACTION_SEND + Chooser. */
    private void partagerEvenement() {
        Intent sendIntent = new Intent();
        sendIntent.setAction(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, texteEvenement());
        sendIntent.setType("text/plain");
        if (sendIntent.resolveActivity(getPackageManager()) != null) {
            startActivity(Intent.createChooser(sendIntent, getResources().getString(R.string.bn_partager)));
        } else {
            afficherMessage(R.string.msg_action_impossible);
        }
    }

    /** Ajout de l'événement dans l'agenda du téléphone : ACTION_INSERT. */
    private void ajouterAgenda() {
        Intent agenda = new Intent(Intent.ACTION_INSERT);
        agenda.setData(CalendarContract.Events.CONTENT_URI);
        agenda.putExtra(CalendarContract.Events.TITLE, evenement.getTitre());
        agenda.putExtra(CalendarContract.Events.EVENT_LOCATION, evenement.getLieu());
        agenda.putExtra(CalendarContract.Events.DESCRIPTION, evenement.getDescription());
        try {
            Date debut = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
                    .parse(evenement.getDate() + " " + evenement.getHeure());
            agenda.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, debut.getTime());
            // Durée par défaut : 2 heures
            agenda.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, debut.getTime() + 2 * 60 * 60 * 1000);
        } catch (Exception e) {
            e.printStackTrace();
        }
        lancerSiPossible(agenda);
    }

    /** Itinéraire vers le lieu : ACTION_VIEW avec une Uri "geo:" (Google Maps). */
    private void ouvrirItineraire() {
        Intent carte = new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(evenement.getLieu())));
        if (carte.resolveActivity(getPackageManager()) != null) {
            startActivity(carte);
        } else {
            // Pas d'application de cartes : on ouvre Google Maps dans le navigateur
            lancerSiPossible(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=" + Uri.encode(evenement.getLieu()))));
        }
    }

    /** Intent implicite AVEC réponse : choisir un contact dans le répertoire (ACTION_PICK). */
    private void choisirContact() {
        Intent choix = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        if (choix.resolveActivity(getPackageManager()) != null) {
            startActivityForResult(choix, REQUEST_CONTACT);
        } else {
            afficherMessage(R.string.msg_action_impossible);
        }
    }

    /** Réponse du répertoire : on lit le nom et le numéro, puis on prépare le SMS d'invitation. */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CONTACT && resultCode == RESULT_OK && data != null) {
            Uri contact = data.getData();
            Cursor c = getContentResolver().query(contact,
                    new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER,
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME},
                    null, null, null);
            if (c != null && c.moveToFirst()) {
                String numero = c.getString(0);
                String nom = c.getString(1);
                c.close();
                String texte = getResources().getString(R.string.sms_invitation, nom, nomMembre)
                        + " " + texteEvenement();
                envoyerSms(numero, texte);
            }
        }
    }

    private void lancerSiPossible(Intent intent) {
        // Éviter que l'application crash si aucune activité ne peut traiter l'Intent
        if (intent.resolveActivity(getPackageManager()) != null) {
            startActivity(intent);
        } else {
            afficherMessage(R.string.msg_action_impossible);
        }
    }

    private String texteEvenement() {
        return evenement.getTitre() + " - " + evenement.getDate() + " " + evenement.getHeure()
                + " - " + evenement.getLieu() + ". " + getResources().getString(R.string.signature_partage);
    }

    // ---------------- Petites méthodes de construction de la vue ----------------

    private LinearLayout creerCarte() {
        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setBackgroundResource(R.drawable.fond_carte);
        carte.setPadding(dp(16), dp(14), dp(16), dp(14));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(12));
        carte.setLayoutParams(params);
        return carte;
    }

    /** Ligne d'information : petite icône + texte. */
    private LinearLayout creerLigneInfo(int icone, String texte) {
        LinearLayout ligne = new LinearLayout(this);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        ligne.setGravity(Gravity.CENTER_VERTICAL);
        ligne.setPadding(0, dp(10), 0, 0);
        ImageView image = new ImageView(this);
        image.setImageResource(icone);
        image.setLayoutParams(new LinearLayout.LayoutParams(dp(18), dp(18)));
        ligne.addView(image);
        TextView tv = creerTexte(texte, 14, R.color.texte, false);
        tv.setPadding(dp(10), 0, 0, 0);
        ligne.addView(tv);
        return ligne;
    }

    private LinearLayout creerLigneTuiles() {
        LinearLayout ligne = new LinearLayout(this);
        ligne.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, dp(10));
        ligne.setLayoutParams(params);
        return ligne;
    }

    /** Tuile cliquable : icône dans un cercle + texte. */
    private LinearLayout creerTuile(int icone, String texte, View.OnClickListener ecouteur) {
        LinearLayout tuile = new LinearLayout(this);
        tuile.setOrientation(LinearLayout.VERTICAL);
        tuile.setGravity(Gravity.CENTER);
        tuile.setBackgroundResource(R.drawable.fond_tuile);
        tuile.setPadding(dp(8), dp(14), dp(8), dp(14));
        tuile.setClickable(true);
        tuile.setOnClickListener(ecouteur);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1);
        params.setMargins(dp(5), 0, dp(5), 0);
        tuile.setLayoutParams(params);

        ImageView image = new ImageView(this);
        image.setImageResource(icone);
        image.setBackgroundResource(R.drawable.fond_icone);
        image.setPadding(dp(11), dp(11), dp(11), dp(11));
        image.setLayoutParams(new LinearLayout.LayoutParams(dp(48), dp(48)));
        tuile.addView(image);

        TextView label = creerTexte(texte, 13, R.color.texte, true);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(8), 0, 0);
        tuile.addView(label);
        return tuile;
    }

    private TextView creerTexte(String texte, int tailleSp, int couleurRes, boolean gras) {
        TextView tv = new TextView(this);
        tv.setText(texte);
        tv.setTextSize(tailleSp);
        tv.setTextColor(couleur(couleurRes));
        if (gras) {
            tv.setTypeface(null, Typeface.BOLD);
        }
        return tv;
    }

    /** "12/12/2026" → "Samedi 12 décembre 2026" (dans la langue du téléphone). */
    private String dateEnLettres(String date) {
        try {
            Date d = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).parse(date);
            String texte = new SimpleDateFormat("EEEE d MMMM yyyy", Locale.getDefault()).format(d);
            return texte.substring(0, 1).toUpperCase() + texte.substring(1);
        } catch (Exception e) {
            return date;
        }
    }

    private void afficherMessage(int idTexte) {
        Toast.makeText(getApplicationContext(), getResources().getString(idTexte), Toast.LENGTH_SHORT).show();
    }

    private int couleur(int couleurRes) {
        return ContextCompat.getColor(this, couleurRes);
    }

    /** Conversion dp → pixels (unités de mesure : chapitre 3). */
    private int dp(int valeur) {
        return (int) (valeur * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (evenementDAO != null) {
            evenementDAO.close();
        }
        if (inscriptionDAO != null) {
            inscriptionDAO.close();
        }
        if (utilisateurDAO != null) {
            utilisateurDAO.close();
        }
    }
}
