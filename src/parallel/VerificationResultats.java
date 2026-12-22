package parallel;

import java.util.Scanner;
import sequentiel.MatrixProduct_Sequentiel;

/**
 * Verification de la coherence sequentielle (question d du projet).
 *
 * Compare la matrice C obtenue par le programme sequentiel a celle
 * obtenue par le programme parallele, element par element.
 *
 * Programme separe des programmes sequentiel et parallele : il lance
 * les deux multiplications sur les memes matrices A et B, puis compare
 * les deux matrices C obtenues. Lancement :
 *   java parallel.VerificationResultats [nombre de threads]
 * Sans argument, le nombre de threads est demande au clavier.
 * Avec l'argument "test", seul le comparateur est teste sur de
 * petites matrices.
 *
 * Les deux matrices doivent avoir exactement les memes dimensions.
 * La comparaison est elle aussi parallelisee : les lignes de C sont
 * reparties entre les threads, chaque thread compare son bloc de
 * lignes et note ses resultats partiels (nombre de differences, ecart
 * maximal, premiere difference), puis les resultats partiels sont
 * fusionnes. Aucun thread n'ecrit dans la case d'un autre, donc pas
 * de conflit d'acces.
 * La comparaison se fait avec une tolerance EPSILON : les calculs en
 * double peuvent produire de minuscules ecarts d'arrondi selon l'ordre
 * des additions, un ecart inferieur a EPSILON n'est donc pas une erreur.
 */
public class VerificationResultats {

    // Tolerance acceptee pour l'ecart entre deux elements correspondants
    private static final double EPSILON = 1e-9;

    /**
     * Compare deux matrices element par element, en sequentiel.
     *
     * @param cSequentiel matrice C du programme sequentiel
     * @param cParallele  matrice C du programme parallele
     * @return true si les deux matrices sont identiques (a EPSILON pres),
     *         false sinon
     */
    public static boolean comparerMatrices(double[][] cSequentiel, double[][] cParallele) {
        return comparerMatrices(cSequentiel, cParallele, 1);
    }

    /**
     * Compare deux matrices element par element, en repartissant les
     * lignes entre nbrThreads threads : chaque thread compare son bloc
     * de lignes et note ses resultats partiels dans sa propre case des
     * tableaux ci-dessous, puis les resultats partiels sont fusionnes
     * (somme des differences, plus grand ecart, premiere difference).
     *
     * @param cSequentiel matrice C du programme sequentiel
     * @param cParallele  matrice C du programme parallele
     * @param nbrThreads  nombre de threads pour la comparaison
     * @return true si les deux matrices sont identiques (a EPSILON pres),
     *         false sinon
     */
    public static boolean comparerMatrices(double[][] cSequentiel, double[][] cParallele,
                                           int nbrThreads) {

        // 1. Verification des dimensions
        if (cSequentiel.length != cParallele.length) {
            System.out.println("ERREUR : nombre de lignes different ("
                    + cSequentiel.length + " contre " + cParallele.length + ")");
            return false;
        }
        for (int i = 0; i < cSequentiel.length; i++) {
            if (cSequentiel[i].length != cParallele[i].length) {
                System.out.println("ERREUR : nombre de colonnes different a la ligne " + i
                        + " (" + cSequentiel[i].length + " contre " + cParallele[i].length + ")");
                return false;
            }
        }
        if (cSequentiel.length == 0) {
            System.out.println("Verification OK : matrices vides.");
            return true;
        }

        // 2. Comparaison parallelisee par blocs de lignes
        int nbLignes = cSequentiel.length;
        int nbThreads = Math.max(1, Math.min(nbrThreads, nbLignes));

        // Resultats partiels : une case par thread, donc aucun conflit
        long[] differencesParThread = new long[nbThreads];
        double[] ecartMaxParThread = new double[nbThreads];
        int[] premiereLigneParThread = new int[nbThreads];
        int[] premiereColonneParThread = new int[nbThreads];
        for (int t = 0; t < nbThreads; t++) {
            premiereLigneParThread[t] = -1;
            premiereColonneParThread[t] = -1;
        }

        Thread[] threads = new Thread[nbThreads];
        int lignesParThread = nbLignes / nbThreads;
        int reste = nbLignes % nbThreads;
        int debut = 0;
        for (int t = 0; t < nbThreads; t++) {
            // Les premiers threads prennent une ligne de plus si la
            // division ne tombe pas juste
            int fin = debut + lignesParThread + (t < reste ? 1 : 0);
            final int thread = t;
            final int ligneDebut = debut;
            final int ligneFin = fin;
            threads[t] = new Thread(() -> {
                long differences = 0;
                double ecartMax = 0.0;
                for (int i = ligneDebut; i < ligneFin; i++) {
                    for (int j = 0; j < cSequentiel[i].length; j++) {
                        double ecart = Math.abs(cSequentiel[i][j] - cParallele[i][j]);
                        if (ecart > ecartMax) {
                            ecartMax = ecart;
                        }
                        if (ecart > EPSILON) {
                            differences++;
                            if (premiereLigneParThread[thread] == -1) {
                                premiereLigneParThread[thread] = i;
                                premiereColonneParThread[thread] = j;
                            }
                        }
                    }
                }
                differencesParThread[thread] = differences;
                ecartMaxParThread[thread] = ecartMax;
            });
            debut = fin;
        }
        for (Thread thread : threads) {
            thread.start();
        }
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("ERREUR : comparaison interrompue.");
            return false;
        }

        // 3. Fusion des resultats partiels
        long nbDifferences = 0;
        double ecartMax = 0.0;
        int premiereLigne = -1;
        int premiereColonne = -1;
        for (int t = 0; t < nbThreads; t++) {
            nbDifferences += differencesParThread[t];
            if (ecartMaxParThread[t] > ecartMax) {
                ecartMax = ecartMaxParThread[t];
            }
            if (premiereLigneParThread[t] != -1
                    && (premiereLigne == -1
                        || premiereLigneParThread[t] < premiereLigne
                        || (premiereLigneParThread[t] == premiereLigne
                            && premiereColonneParThread[t] < premiereColonne))) {
                premiereLigne = premiereLigneParThread[t];
                premiereColonne = premiereColonneParThread[t];
            }
        }

        // 4. Verdict
        if (nbDifferences == 0) {
            System.out.println("Verification OK : les deux matrices C sont identiques ("
                    + cSequentiel.length + " x " + cSequentiel[0].length
                    + ", ecart maximal = " + ecartMax
                    + ", comparaison avec " + nbThreads + " thread(s)).");
            System.out.println("La coherence sequentielle est respectee.");
            return true;
        } else {
            System.out.println("Verification ECHOUEE : " + nbDifferences
                    + " element(s) different(s) sur "
                    + ((long) cSequentiel.length * cSequentiel[0].length) + ".");
            System.out.println("Premiere difference en C[" + premiereLigne + "][" + premiereColonne
                    + "] : sequentiel = " + cSequentiel[premiereLigne][premiereColonne]
                    + ", parallele = " + cParallele[premiereLigne][premiereColonne]);
            System.out.println("Ecart maximal = " + ecartMax);
            return false;
        }
    }

    /**
     * Programme de verification, separe des programmes de mesure :
     * lance la multiplication parallele puis la multiplication
     * sequentielle sur les memes matrices A et B, et compare les
     * deux matrices C.
     */
    public static void main(String[] args) throws InterruptedException {
        if (args.length > 0 && args[0].equalsIgnoreCase("test")) {
            testComparateur();
            return;
        }

        int nbrThreads;
        if (args.length > 0) {
            nbrThreads = Integer.parseInt(args[0]);
        } else {
            Scanner sc = new Scanner(System.in);
            System.out.print("Entrez le nombre de threads : ");
            nbrThreads = sc.nextInt();
            sc.close();
        }

        // Les dimensions doivent etre identiques dans les deux programmes.
        if (MatrixProduct_Parallel.getM() != MatrixProduct_Sequentiel.getM()
                || MatrixProduct_Parallel.getN() != MatrixProduct_Sequentiel.getN()
                || MatrixProduct_Parallel.getP() != MatrixProduct_Sequentiel.getP()) {
            System.out.println("ERREUR : dimensions differentes entre les programmes "
                    + "sequentiel et parallele, verification impossible.");
            return;
        }
        int m = MatrixProduct_Parallel.getM();
        int n = MatrixProduct_Parallel.getN();
        int p = MatrixProduct_Parallel.getP();

        double[][] a = new double[m][n];
        double[][] b = new double[n][p];
        double[][] cParallele = new double[m][p];
        double[][] cSequentiel = new double[m][p];

        MatrixProduct_Parallel parallele = new MatrixProduct_Parallel(a, b, cParallele);
        parallele.initialize();
        System.out.println("Multiplication parallele avec " + nbrThreads + " threads...");
        parallele.multiplierMatrice(nbrThreads);

        // A et B sont deja initialisees, cSequentiel est initialisee a 0 par Java.
        MatrixProduct_Sequentiel sequentiel = new MatrixProduct_Sequentiel(a, b, cSequentiel);
        System.out.println("Multiplication sequentielle...");
        sequentiel.multiplierMatrice();

        System.out.println("Comparaison des deux matrices C avec " + nbrThreads + " threads...");
        comparerMatrices(cSequentiel, cParallele, nbrThreads);
    }

    /**
     * Petit test autonome avec de petites matrices, pour valider le
     * comparateur avant de l'utiliser sur les grandes tailles.
     */
    private static void testComparateur() {
        double[][] cSeq = {
            {3.0, 3.0, 3.0},
            {3.0, 3.0, 3.0}
        };
        double[][] cPar = {
            {3.0, 3.0, 3.0},
            {3.0, 3.0, 3.0}
        };
        double[][] cFaux = {
            {3.0, 3.0, 3.0},
            {3.0, 2.0, 3.0}
        };

        System.out.println("Test 1 - matrices identiques, comparaison avec 2 threads :");
        comparerMatrices(cSeq, cPar, 2);

        System.out.println();
        System.out.println("Test 2 - une valeur fausse (C[1][1] = 2 au lieu de 3), 2 threads :");
        comparerMatrices(cSeq, cFaux, 2);

        // Differences reparties dans plusieurs blocs de lignes : avec
        // 4 threads sur 100 lignes, chaque bloc fait 25 lignes, les
        // differences sont donc trouvees par des threads differents.
        // Attendu : 3 differences, premiere en C[0][49], ecart maximal 2.0.
        double[][] grandSeq = new double[100][50];
        double[][] grandPar = new double[100][50];
        for (int i = 0; i < grandSeq.length; i++) {
            for (int j = 0; j < grandSeq[i].length; j++) {
                grandSeq[i][j] = 3.0;
                grandPar[i][j] = 3.0;
            }
        }
        grandPar[0][49] = 2.0;
        grandPar[57][3] = 5.0;
        grandPar[99][0] = 2.5;

        System.out.println();
        System.out.println("Test 3 - 100 x 50, 3 differences reparties, comparaison avec 4 threads :");
        comparerMatrices(grandSeq, grandPar, 4);
    }
}
