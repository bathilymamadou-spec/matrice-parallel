/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package parallel;

import java.util.Scanner;
import sequentiel.MatrixProduct_Sequentiel;

/**
 *
 * @author sicap
 */
public class MatrixProduct_Parallel {
    private static final int M = 32;
    private static final int N = 32;
    private static final int P = 16;

    private double[][] A, B, C;

    public MatrixProduct_Parallel(double[][] A, double[][] B, double[][] C) {
        this.A = A;
        this.B = B;
        this.C = C;
    }

    public void initialize() {
        for (int i = 0; i < M; i++)
            for (int j = 0; j < N; j++)
                this.A[i][j] = 1.0;

        for (int i = 0; i < N; i++)
            for (int j = 0; j < P; j++)
                this.B[i][j] = 1.0;

        for (int i = 0; i < M; i++)
            for (int j = 0; j < P; j++)
                this.C[i][j] = 0.0;
    }

    public static int saisie(){
        Scanner sc = new Scanner(System.in);
        int nbrThreads = 0;
        while (nbrThreads < 1) {
            System.out.print("Entrez le nombre de threads : ");
            if (sc.hasNextInt()) {
                nbrThreads = sc.nextInt();
                if (nbrThreads < 1) {
                    System.out.println("Erreur : le nombre de threads doit être supérieur ou égal à 1.");
                }
            } else {
                System.out.println("Erreur : entrez un nombre entier.");
                sc.next();
            }
        }
        sc.close();
        return nbrThreads;
    }

    private class Task implements Runnable {
        private final int debut;
        private final int fin;

        Task(int debut, int fin) {
            this.debut = debut;
            this.fin = fin;
        }

        @Override
        public void run() {
            for (int i = debut; i < fin; i++) {
                for (int j = 0; j < P; j++) {
                    for (int k = 0; k < N; k++) {
                        C[i][j] += A[i][k] * B[k][j];
                    }
                }
            }
        }
    }

    public void multiplierMatrice(int nbrThreads) throws InterruptedException {
        if (nbrThreads > M) {
            nbrThreads = M;
        }

        Thread[] threads = new Thread[nbrThreads];
        for (int i = 0; i < nbrThreads; i++) {
            int debut = i * M / nbrThreads;
            int fin = (i + 1) * M / nbrThreads;
            threads[i] = new Thread(new Task(debut, fin));
        }
        for (int i = 0; i < nbrThreads; i++) {
            threads[i].start();
        }
        for (int i = 0; i < nbrThreads; i++) {
            threads[i].join();
        }
    }

    public double[][] getC() {
        return this.C;
    }

    //Procedure pour afficher le resultat du produit de matrice C=A*B
    public void print(){
        for (int i=0;i<M;i++){            
            for(int j=0;j<P;j++){
                System.out.print(C[i][j]+" ");
            }
            System.out.println();        
        }                   
    }
    
    public static void main(String args[]) throws InterruptedException {
        int nbrThreads = saisie();
        double [][] A= new double[M][N];   
        double [][] B= new double[N][P];
        double [][] C= new double[M][P];
        MatrixProduct_Parallel matrixProduct= new MatrixProduct_Parallel(A,B,C);
        matrixProduct.initialize();
        long debut = System.nanoTime();
        matrixProduct.multiplierMatrice(nbrThreads);
        long fin = System.nanoTime();
        double time = (fin - debut) / 1_000_000_000.0;
        System.out.printf(java.util.Locale.US,"Temps parallele (s) : %.3fs avec %d threads%n", time, nbrThreads);
        ///matrixProduct.print();

        // Verification de la coherence sequentielle (question d), uniquement
        // si le programme est lance avec l'argument "verifier".
        // Elle est volontairement hors du timer : les runs de mesure de
        // temps (question e) restent inchanges, et la verification se lance
        // une seule fois. A et B sont deja initialisees, C sequentielle est
        // initialisee a 0 par Java. Les dimensions M, N, P doivent etre
        // identiques dans les deux classes.
        if (args.length > 0 && args[0].equalsIgnoreCase("verifier")) {
            System.out.println("Verification de la coherence sequentielle...");
            double[][] cSequentiel = new double[M][P];
            MatrixProduct_Sequentiel sequentiel =
                    new MatrixProduct_Sequentiel(A, B, cSequentiel);
            sequentiel.multiplierMatrice();
            VerificationResultats.comparerMatrices(cSequentiel, C);
        }
                
    }    
}
