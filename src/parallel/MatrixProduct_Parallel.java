/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package parallel;

import java.util.Scanner;

/**
 *
 * @author sicap
 */
public class MatrixProduct_Parallel {
    private static final int M = 4096;
    private static final int N = 2048;
    private static final int P = 2048;

    //Retourne la valeur de M, N et P
    public static int getM() { 
        return M; 
    }
    public static int getN() { 
        return N; 
    }
    public static int getP() { 
        return P; 
    }

    private double[][] A, B, C;

    public MatrixProduct_Parallel(double[][] A, double[][] B, double[][] C) {
        this.A = A;
        this.B = B;
        this.C = C;
    }

    //Initialisation des matrices A, B, et C
    public void initialize() {
        //initialisation de la matrice A
        for (int i = 0; i < M; i++)
            for (int j = 0; j < N; j++)
                this.A[i][j] = 1.0;

        //initialisation de la matrice B
        for (int i = 0; i < N; i++)
            for (int j = 0; j < P; j++)
                this.B[i][j] = 1.0;

        //initialisation de la matrice C
        for (int i = 0; i < M; i++)
            for (int j = 0; j < P; j++)
                this.C[i][j] = 0.0;
    }

    // fonction de saisie pour recuperer le nombre de threads à utiliser pour la multiplication de matrices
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

    //Classe interne pour effectuer la multiplication de matrices en parallèle
    private class Task implements Runnable {
        private final int debut;
        private final int fin;

        Task(int debut, int fin) {
            this.debut = debut;
            this.fin = fin;
        }

        //Méthode run pour effectuer la multiplication de matrices pour une plage de lignes donnée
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

    //procedure pour multiplier les matrice A et B pour obtenir la matrice C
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

                
    }    
}
