# Clyosystem Mobile

Application Android professionnelle et entièrement autonome de prise de commande et de gestion de service pour restaurant (inspirée du fonctionnement d'un terminal mobile de salle et d'encaissement), fonctionnant 100 % hors connexion.

## Fonctionnalités principales

- **Authentification locale et rôles** : comptes locaux protégés par hachage salé PBKDF2 (`Administrateur`, `Serveur`, `Caissier`) avec contrôle d'accès par rôle et initialisation sécurisée du premier poste administrateur (sans inscription publique).
- **Tableau de bord adapté au rôle** : suivi en temps réel des tables occupées/disponibles, commandes en cours et prêtes, chiffre d'affaires du jour et dernières commandes issues de la base locale.
- **Zones et tables** : gestion complète des zones (salle, terrasse, étage) et des tables (nom, capacité), affichage en grille visuelle et mise à jour automatique des statuts (`Disponible`, `Occupée`, `En attente de paiement`).
- **Catalogue des produits** : catégories, produits avec prix, description, image locale facultative (via Android Photo Picker), options/suppléments, activation/désactivation de disponibilité, recherche et filtrage.
- **Prise de commande optimisée** : sélection table et couverts, navigation par catégories, personnalisation d'articles (quantité, options, commentaire cuisine), panier détaillé et validation transactionnelle.
- **Suivi des commandes** : statuts (`En attente`, `En préparation`, `Prête`, `Servie`, `Annulée`), numéro unique, ajout d'articles sur commande ouverte, annulation avec motif obligatoire et journal complet des modifications.
- **Additions et paiements** : calcul exact sans erreur d'arrondi (`BigDecimal`), taxes configurables, réductions, division d'addition sans perte de centimes/francs, paiements multiples/partiels (`Espèces`, `Mobile Money`, `Carte bancaire`, `Autre` configurable), prévention des doublons par clé d'idempotence et libération automatique de la table après règlement complet.
- **Stocks, Historique et Statistiques** : suivi initial et disponible, mouvements manuels et décrémentation automatique configurable lors des ventes, historique filtrable (commandes terminées, annulées, transactions) et statistiques journalières/hebdomadaires/mensuelles.
- **Paramètres du restaurant** : nom, logo facultatif, adresse, téléphone, devise par défaut en franc CFA (`XOF` / `FCFA`), taux de taxe et mentions d'addition.

## Technologies utilisées

- **Langage** : Kotlin
- **Interface utilisateur** : Jetpack Compose & Material Design 3 (adaptatif smartphone / tablette)
- **Navigation** : Navigation Compose avec routes typées (`kotlinx.serialization`)
- **Architecture** : MVVM (`ViewModel` + `StateFlow`) avec couche Repository et injection par constructeur (`AppContainer`)
- **Persistance locale** : Room (SQLite avec KSP et transactions atomiques) & Jetpack DataStore Preferences
- **Sécurité** : Hachage des mots de passe `PBKDF2WithHmacSHA256` avec sel aléatoire et vérification en temps constant
- **SDK minimum** : Android 8.0 (API 26) — Target / Compile SDK 36

## Architecture du projet

- `app/src/main/java/com/example/domain/` : énumérations métier, calculateur financier exact (`MoneyCalculator`), règles d'autorisation par rôle (`RolePermissions`).
- `app/src/main/java/com/example/security/` : hachage sécurisé `PasswordHasher`.
- `app/src/main/java/com/example/data/local/` : entités Room, convertisseurs, DAO et base `ClyoDatabase`.
- `app/src/main/java/com/example/data/preferences/` : `RestaurantPreferencesRepository` (DataStore).
- `app/src/main/java/com/example/data/repository/` : `AuthRepository`, `RestaurantRepository`, `PosRepository`.
- `app/src/main/java/com/example/di/` : `AppContainer` pour l'injection de dépendances.
- `app/src/main/java/com/example/ui/` : thème Material 3, navigation, écrans Compose et ViewModels (`SessionViewModel`, `OperationsViewModel`, `ManagementViewModel`).

## Instructions de compilation et génération de l'APK

1. Assurez-vous que le SDK Android (API 36) et Java 17+ sont configurés (`ANDROID_SDK_ROOT` défini).
2. Compiler le projet :
   ```bash
   gradle assembleDebug
   ```
3. Exécuter les tests unitaires et Robolectric :
   ```bash
   gradle :app:testDebugUnitTest
   ```
4. Générer l'APK de débogage :
   - L'APK généré est disponible dans : `app/build/outputs/apk/debug/app-debug.apk`
5. Pour générer un APK release signé (avec les variables d'environnement `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) :
   ```bash
   gradle assembleRelease
   ```
   - L'APK release se trouve dans : `app/build/outputs/apk/release/app-release.apk`

## Fonctionnement hors connexion

Toutes les données opérationnelles (utilisateurs, zones, tables, catalogue, commandes, additions, paiements, mouvements de stock) sont enregistrées localement dans la base SQLite Room (`clyosystem_mobile.db`) et les paramètres de l'établissement dans DataStore. Aucune connexion Internet, API externe ou serveur distant n'est requis. Les entités intègrent déjà les champs `updatedAt` et `syncStatus` pour permettre une synchronisation ultérieure optionnelle sans refonte du schéma.

## Limites de la première version

- Les paiements par carte bancaire et Mobile Money sont enregistrés manuellement à des fins de suivi de caisse ; aucune passerelle bancaire ni terminal TPE physique n'est connecté.
- L'impression ticket thermique Bluetooth/ESC-POS et la synchronisation multi-terminaux en réseau local ou serveur ne sont pas incluses dans cette première version autonome.
- Les données restent locales à l'appareil Android.
