package com.example.clubmanager.controller;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.Build;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.example.clubmanager.R;
import com.example.clubmanager.dao.UtilisateurDAO;
import com.example.clubmanager.model.Utilisateur;


public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_ID_UTILISATEUR = "id_utilisateur";
    public static final String EXTRA_NOM_UTILISATEUR = "nom_utilisateur";
    private static final int MY_PERMISSIONS_REQUEST_NOTIFICATIONS = 1;

    private EditText txtNom;
    private EditText txtEmail;
    private EditText txtMotDePasse;
    private EditText txtTelephone;
    private TextView txtTitreFormulaire;
    private TextView txtSousTitreFormulaire;
    private TextView txtBasculer;
    private Button bnConnecter;
    private TextView chipAdmin;
    private TextView chipMembre;
    private UtilisateurDAO utilisateurDAO;
    private boolean modeCreation = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        txtNom = (EditText) findViewById(R.id.txt_nom);
        txtEmail = (EditText) findViewById(R.id.txt_email);
        txtMotDePasse = (EditText) findViewById(R.id.txt_mot_de_passe);
        txtTelephone = (EditText) findViewById(R.id.txt_telephone);
        txtTitreFormulaire = (TextView) findViewById(R.id.txt_titre_formulaire);
        txtSousTitreFormulaire = (TextView) findViewById(R.id.txt_sous_titre_formulaire);
        txtBasculer = (TextView) findViewById(R.id.txt_basculer);
        bnConnecter = (Button) findViewById(R.id.bn_connecter);
        chipAdmin = (TextView) findViewById(R.id.chip_admin);
        chipMembre = (TextView) findViewById(R.id.chip_membre);
        utilisateurDAO = new UtilisateurDAO(this);
        try {
            utilisateurDAO.open();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getApplicationContext(), e.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    MY_PERMISSIONS_REQUEST_NOTIFICATIONS);
        }
        bnConnecter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (modeCreation) {
                    creerCompte();
                } else {
                    seConnecter();
                }
            }
        });
        txtBasculer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                afficherMode(!modeCreation);
            }
        });
        chipAdmin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                afficherMode(false);
                txtEmail.setText("responsable@club.tn");
                txtMotDePasse.setText("admin");
            }
        });
        chipMembre.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                afficherMode(false);
                txtEmail.setText("membre@club.tn");
                txtMotDePasse.setText("membre");
            }
        });
    }
    private void afficherMode(boolean creation) {
        Resources res = getResources();
        modeCreation = creation;
        if (creation) {
            txtNom.setVisibility(View.VISIBLE);
            txtTelephone.setVisibility(View.VISIBLE);
            txtTitreFormulaire.setText(res.getString(R.string.titre_creer_compte));
            txtSousTitreFormulaire.setText(res.getString(R.string.sous_titre_creer_compte));
            bnConnecter.setText(res.getString(R.string.bn_creer_compte));
            txtBasculer.setText(res.getString(R.string.lien_se_connecter));
        } else {
            txtNom.setVisibility(View.GONE);
            txtTelephone.setVisibility(View.GONE);
            txtTitreFormulaire.setText(res.getString(R.string.titre_connexion));
            txtSousTitreFormulaire.setText(res.getString(R.string.sous_titre_connexion));
            bnConnecter.setText(res.getString(R.string.bn_connecter));
            txtBasculer.setText(res.getString(R.string.lien_creer_compte));
        }
    }
    private void afficherMessage(int idTexte) {
        Toast.makeText(getApplicationContext(), getResources().getString(idTexte), Toast.LENGTH_LONG).show();
    }
    private void seConnecter() {
        String email = txtEmail.getText().toString().trim();
        String motDePasse = txtMotDePasse.getText().toString().trim();

        if (email.compareTo("") == 0 || motDePasse.compareTo("") == 0) {
            afficherMessage(R.string.msg_champs_vides);
            return;
        }
        try {
            Utilisateur utilisateur = utilisateurDAO.authentifier(email, motDePasse);
            if (utilisateur == null) {
                afficherMessage(R.string.msg_auth_echouee);
                return;
            }
            ouvrirEspace(utilisateur);
            Toast.makeText(getApplicationContext(),
                    getResources().getString(R.string.msg_bienvenue) + " " + utilisateur.getNom(),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), "erreur : " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
    private void creerCompte() {
        String nom = txtNom.getText().toString().trim();
        String email = txtEmail.getText().toString().trim();
        String motDePasse = txtMotDePasse.getText().toString().trim();
        String telephone = txtTelephone.getText().toString().trim();
        if (nom.compareTo("") == 0 || email.compareTo("") == 0
                || motDePasse.compareTo("") == 0 || telephone.compareTo("") == 0) {
            afficherMessage(R.string.msg_champs_vides);
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            afficherMessage(R.string.msg_email_invalide);
            return;
        }
        if (motDePasse.length() < 4) {
            afficherMessage(R.string.msg_mdp_court);
            return;
        }
        if (!telephone.matches("\\d{8}")) {
            afficherMessage(R.string.msg_telephone_invalide);
            return;
        }
        try {
            if (utilisateurDAO.emailExiste(email)) {
                afficherMessage(R.string.msg_email_existe);
                return;
            }
            Utilisateur utilisateur = new Utilisateur(0, nom, email, motDePasse,
                    telephone, Utilisateur.ROLE_MEMBRE);
            long id = utilisateurDAO.insert(utilisateur);
            if (id == -1) {
                afficherMessage(R.string.msg_erreur);
                return;
            }
            utilisateur.setId((int) id);

            afficherMessage(R.string.msg_compte_cree);
            ouvrirEspace(utilisateur);
            txtNom.setText("");
            txtTelephone.setText("");
            afficherMode(false);
        } catch (Exception e) {
            Toast.makeText(getApplicationContext(), "erreur : " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
    private void ouvrirEspace(Utilisateur utilisateur) {
        Intent myIntent;
        if (utilisateur.estResponsable()) {
            myIntent = new Intent(LoginActivity.this, ResponsableActivity.class);
        } else {
            myIntent = new Intent(LoginActivity.this, MembreActivity.class);
        }
        myIntent.putExtra(EXTRA_ID_UTILISATEUR, utilisateur.getId());
        myIntent.putExtra(EXTRA_NOM_UTILISATEUR, utilisateur.getNom());
        startActivity(myIntent);
        txtMotDePasse.setText("");
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (utilisateurDAO != null) {
            utilisateurDAO.close();
        }
    }
}
