package parallel;

import java.util.Scanner;
import sequentiel.MatrixProduct_Sequentiel;

public class VerificationResultats {

    // Tolerance acceptee pour l'ecart entre deux elements correspondants
    private static final double EPSILON = 1e-9;

    // Compare deux matrices element par element, en sequentiel.
    public static boolean comparerMatrices(double[][] cSequentiel, double[][] cParallele) {
        return comparerMatrices(cSequentiel, cParallele, 1);
    }

    // Compare deux matrices element par element, en repartissant les
    // lignes entre les threads. Chaque thread compare son bloc de lignes
    // et note ses resultats partiels dans sa propre case des tableaux,
    // puis on fusionne : somme des differences, plus grand ecart et
    // premiere difference.
    public static boolean comparerMatrices(double[][] cSequentiel, double[][] cParallele,
                                           int nbrThreads) {

        // Verification des dimensions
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

        // Comparaison parallelisee par blocs de lignes
        int nbLignes = cSequentiel.length;
        int nbThreads = Math.max(1, Math.min(nbrThreads, nbLignes));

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

        // Fusion des resultats partiels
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

        // Verdict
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

    // Programme de verification
    public static void main(String[] args) throws InterruptedException {
        if (args.length > 0 && args[0].equalsIgnoreCase("test")) {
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
        parallele.multiplierMatrice(nbrThreads);

        // A et B sont deja initialisees, cSequentiel est initialisee a 0 par Java.
        MatrixProduct_Sequentiel sequentiel = new MatrixProduct_Sequentiel(a, b, cSequentiel);
        sequentiel.multiplierMatrice();

        comparerMatrices(cSequentiel, cParallele, nbrThreads);
    }
}
