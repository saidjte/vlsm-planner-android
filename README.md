# VLSM Planner — Découpage IPv4 à masque variable

Application Android pédagogique de plan d'adressage **VLSM** (*Variable Length
Subnet Masking*) : à partir d'un réseau IPv4 en notation CIDR et d'une liste de
besoins en hôtes, elle calcule le découpage optimal, explique le raisonnement
pas à pas et exporte le plan en **PDF** ou **CSV**.

## Fonctionnalités

- **Saisie CIDR stricte** — validation du format `a.b.c.d/xx`, de chaque octet
  (0–255), du préfixe (0–32) et de l'alignement des bits hôtes.
- **Liste dynamique des sous-réseaux** — ajout / renommage / suppression en
  temps réel, recalcul instantané.
- **Moteur VLSM** — tri décroissant des besoins, taille de bloc minimale
  (`2^n ≥ hôtes + 2`), attribution séquentielle sans chevauchement, arithmétique
  sur `ULong` (aucun dépassement possible).
- **Détection de dépassement** — bannière d'alerte claire quand le bloc de
  départ est trop petit, avec le décompte des adresses.
- **Tableau de bord d'efficacité** — jauge circulaire animée, capacité du bloc,
  hôtes demandés, adresses allouées, plage restante, taux d'efficacité global.
- **Explication pas-à-pas** — section dépliable qui génère dynamiquement les
  étapes du raisonnement appliquées aux données saisies.
- **Export PDF / CSV** — PDF dessiné avec `android.graphics.pdf.PdfDocument`
  (zéro dépendance lourde) et CSV UTF-8 avec BOM compatible Excel ;
  enregistrement via SAF (`CreateDocument`) et partage via `FileProvider` +
  `ACTION_SEND`.
- **Interface « glass » (v1.3.0)** — langage visuel glassmorphism calibré :
  `GlassSurface` à cinq couches de lumière (remplissage diagonal, piscine
  lumineuse, liseré spéculaire, profondeur cuite, réfraction inférieure) et
  bord dégradé 1dp, sans aucune ombre système ; bibliothèque de composants
  (`GlassCard`, `GlassButton`, `GlassIconButton`, `GlassChip`, `GlassDialog`
  avec flou système réel sur Android 12+) ; fond « aurora » ( cinq taches
  lumineuses en boucle continue de 36 s, grain de verre concassé à graine
  fixe, vignettage) ; typographie Cairo ; réglage utilisateur « intensité de
  l'effet verre » (0–100 %) et arrêt de l'animation du fond.
- **Material Design 3** — thème clair et sombre automatiques, adresses IP en
  police monospace, badges pour les masques CIDR.

## Architecture (MVVM)

```
app/src/main/java/com/vlsm/planner/
├── MainActivity.kt          # Point d'entrée, contrats SAF et partage
├── data/
│   └── VlsmCalculator.kt    # Moteur de calcul VLSM (ULong, pur Kotlin)
├── viewmodel/
│   └── MainViewModel.kt     # StateFlow réactif, validation, événements export
├── export/
│   └── ExportManager.kt     # Génération PDF (PdfDocument) et CSV
└── ui/
    ├── MainScreen.kt        # Écran Compose complet
    └── theme/               # Palette M3 claire/sombre, typographie
```

## Méthode de résolution implémentée

1. **Tri décroissant** des sous-réseaux par nombre d'hôtes requis.
2. Pour chaque besoin, recherche du plus petit `n` tel que
   `2^n ≥ hôtes + 2` (adresse réseau et broadcast réservés) ; le préfixe VLSM
   est `32 − n`, borné par le bloc de départ.
3. **Attribution séquentielle** : les blocs sont posés côte à côte depuis
   l'adresse de base, chacun aligné sur sa taille, sans chevauchement ; toute
   tentative de sortie du bloc déclenche l'alerte de dépassement.

## Compilation

Android Studio (Koala ou ultérieur), AGP 8.5, Kotlin 1.9, JDK 17 :
`File → Open…` sur le dossier du projet, puis `Run ▶`.

- `compileSdk 34`, `minSdk 26`, Jetpack Compose BOM 2024.06, Material 3.
- Aucune permission de stockage : tout passe par SAF et le cache privé.

## Qualité

- `VlsmCalculator` est du Kotlin pur, testable hors Android (aucune dépendance
  AndroidX) ; idéal pour des tests unitaires JUnit.
- Les adresses de diffusion, première/dernière IP utilisables et le gaspillage
  par bloc sont calculés en binaire, pas par concaténation de chaînes.

## Licence

MIT — libre de réutiliser pour l'enseignement et les projets.
