# Nasser Outfit v2.0

Dressing virtuel complet pour Android (Kotlin + Jetpack Compose) : **mannequin 3D hors ligne à 360°**, **bibliothèque de plus de 150 vêtements et accessoires (dont une collection marocaine)**, **numérisation de votre garde-robe**, **planning & météo Open-Meteo**, **statistiques, valise & liste d'envies**, **essayage photo IA optionnel** (avec consentement et protection enfant), et **interface trilingue Français / Arabe (RTL) / Anglais** avec **7 thèmes + système + noir AMOLED**.

## Fonctionnalités v2

- **Langues & RTL** : Français (par défaut), Arabe (droite à gauche automatique), Anglais.
- **Thèmes** : Obsidienne, Porcelaine, Majorelle, Zellige, Rose de Damas, Street, Dynamique (Android 12+), Suivre le système, et Noir AMOLED pur.
- **Menu flottant** : Barre pilule (Dressing, Garde-robe, Looks, Planning, Plus), bouton `+` en éventail (pièce, photo de base, import web, import en masse, tenue au hasard, capture 3D), et bulle d'actions rapides déplaçable à position mémorisée.
- **Début interactif (9 étapes)** : Langue, présentation, profil/âge avec mannequin en direct, apparence, styles, thème/décor, météo facultative, récapitulatif et visite express (relançable depuis *Plus*).
- **Dressing 3D hors ligne** :
  - 6 profils anatomiques (Homme, Femme, Garçon 8 ans, Fille 8 ans, Homme senior, Femme senior).
  - 8 teints, 6 coiffures par sexe, 7 couleurs de cheveux (dont gris/argent), 4 morphologies, taille ±10 %, 4 poses, respiration désactivable.
  - Rotation libre 360° au doigt (dessus/dessous), flèches, vues rapides, pincement pour zoomer, double-tap pour recentrer, mode plein écran.
  - 15 décors (studio sombre/clair, dégradé, podium, boutique, dressing, riad, rue, jardin, plage, montagne, nuit néon, couleur libre, photo galerie, transparent).
  - Option d'import de fichier `.glb` (ex. export **MakeHuman** sous licence CC0 ; ajustement des vêtements approximatif). *Ready Player Me a fermé le 31 janvier 2026 et n'est pas utilisé.*
- **Bibliothèque 3D (> 150 types)** : Tête, visage, oreilles, cou, épaules/dos, hauts, pulls, vestes/manteaux, tenues, **collection marocaine** (djellaba, caftan, takchita, gandoura, jabador, selham, balgha, tarbouche, chachia), mains/poignets, taille, bas, jambes, pieds, sacs, divers, bain (adultes uniquement). 24 couleurs + hex libre, 8 motifs (uni, rayures, carreaux, pois, fleuri, camouflage, **zellige**, **broderie sfifa**), 8 matières, règles de superposition et annuler/rétablir.
- **Modules supplémentaires** : Planning & météo (**Open-Meteo**, CC BY 4.0, usage non commercial, attribution affichée dans l'application), Statistiques (coût par port, top/flop, catégories, couleurs), Valise intelligente avec liste à cocher, Liste d'envies avec suggestions, Export JSON local.
- **Essayage photo IA (optionnel)** : Consentement explicite avant tout envoi, désactivé pour les profils enfant (Garçon/Fille), support Firebase AI / FASHN / fal.ai / Replicate / endpoint personnalisé / Mode Démo.

## Compilation & Secrets GitHub Actions

Le workflow se trouve dans `.github/workflows/android-apk.yml`.

### Secrets recommandés sur GitHub
| Secret | Utilité |
|---|---|
| `DEBUG_KEYSTORE_BASE64` | Conserve la même signature entre deux builds GitHub afin de **mettre à jour l'APK sans désinstaller** (pas de perte de données). |
| `GOOGLE_SERVICES_JSON_BASE64` | Active Firebase / App Check sur les builds CI. Sans ce secret, l'app bascule automatiquement en mode local / REST sans bloquer. |
| `TRY_ON_API_KEY` | (Optionnel) Clé REST injectée via `.env` / `BuildConfig` pour l'essayage photo IA. |
| `RELEASE_KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` | (Optionnels) Signature de l'APK Release. |

> **Note sur Firebase AI** : Les modèles d'image (Nano Banana) nécessitent le forfait **Firebase Blaze** et **App Check** actif. Le Dressing 3D, la garde-robe, le planning, les statistiques, la valise et la liste d'envies fonctionnent **100 % hors ligne** sans ces services.

## Build local

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Aucune clé API n'est codée en dur dans le dépôt.
