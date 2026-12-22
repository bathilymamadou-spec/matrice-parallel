# Parallélisation d'un produit matriciel en Java

**UAM : Polytech Diamniadio**  
**Filière :** Licence 2 DSTI (Licence-2-INFO), Année académique 2025-2026  
**Module :** Parallélisme et Concurrence  
**Membres du groupe :** Oulimata BADJI, Mamadou BATHILY, Cheikh Ahmadou Bamba MBOW

## Objectif

Calculer en Java le produit matriciel `C = A × B` pour `M = 4096`, `N = 2048` et `P = 2048`, paralléliser la boucle externe `for (int i = 0; i < M; i++)` de `multiplierMatrice()`, vérifier la cohérence séquentielle par comparaison des matrices `C`, puis évaluer les temps d'exécution et l'accélération de parallélisme pour 2, 4, 6, 8, 10, 12, 20 et 30 threads.

## Arborescence du dépôt

```text
matrice-parallel/
├── src/
│   ├── sequentiel/
│   │   └── MatrixProduct_Sequentiel.java   # Programme séquentiel (dimensions M=4096, N=2048, P=2048)
│   └── parallel/
│       ├── MatrixProduct_Parallel.java     # Programme parallèle (argument "verifier" : comparaison de cohérence, hors timer)
│       └── VerificationResultats.java      # Vérification de la cohérence séquentielle (question d)
├── build.xml / manifest.mf / nbproject/    # Configuration du projet NetBeans
├── rapport/
│   └── Rapport_Parallelisme_Produit_Matriciel.docx
└── courbe/
    ├── mesures.json                        # Relevés matériels et temps mesurés
    └── generer_courbe.py                   # Vérification des accélérations, loi d'Amdahl et courbe 300 DPI
```
