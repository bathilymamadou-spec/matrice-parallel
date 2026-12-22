package parallel;

/**
 * Verification de la coherence sequentielle (question d du projet).
 *
 * Compare la matrice C obtenue par le programme sequentiel a celle
 * obtenue par le programme parallele, element par element.
 *
 * Les deux matrices doivent avoir exactement les memes dimensions.
 * La comparaison se fait avec une tolerance EPSILON : les calculs en
 * double peuvent produire de minuscules ecarts d'arrondi selon l'ordre
 * des additions, un ecart inferieur a EPSILON n'est donc pas une erreur.
 */
public class VerificationResultats {

    // Tolerance acceptee pour l'ecart entre deux elements correspondants
    private static final double EPSILON = 1e-9;

    /**
     * Compare deux matrices element par element.
     *
     * @param cSequentiel matrice C du programme sequentiel
     * @param cParallele  matrice C du programme parallele
     * @return true si les deux matrices sont identiques (a EPSILON pres),
     *         false sinon
     */
    public static boolean comparerMatrices(double[][] cSequentiel, double[][] cParallele) {

        // 1. Verification des dimensions
        if (cSequentiel.length != cParallele.length) {
            System.out.println("ERREUR : nombre de lignes different ("
                    + cSequentiel.length + " contre " + cParallele.length + ")");
            return false;
        }

        int nbDifferences = 0;
        double ecartMax = 0.0;
        int premiereLigne = -1;
        int premiereColonne = -1;

        // 2. Comparaison element par element
        for (int i = 0; i < cSequentiel.length; i++) {
            if (cSequentiel[i].length != cParallele[i].length) {
                System.out.println("ERREUR : nombre de colonnes different a la ligne " + i
                        + " (" + cSequentiel[i].length + " contre " + cParallele[i].length + ")");
                return false;
            }
            for (int j = 0; j < cSequentiel[i].length; j++) {
                double ecart = Math.abs(cSequentiel[i][j] - cParallele[i][j]);
                if (ecart > ecartMax) {
                    ecartMax = ecart;
                }
                if (ecart > EPSILON) {
                    nbDifferences++;
                    if (premiereLigne == -1) {
                        premiereLigne = i;
                        premiereColonne = j;
                    }
                }
            }
        }

        // 3. Verdict
        if (nbDifferences == 0) {
            System.out.println("Verification OK : les deux matrices C sont identiques ("
                    + cSequentiel.length + " x " + cSequentiel[0].length
                    + ", ecart maximal = " + ecartMax + ").");
            System.out.println("La coherence sequentielle est respectee.");
            return true;
        } else {
            System.out.println("Verification ECHOUEE : " + nbDifferences
                    + " element(s) different(s) sur "
                    + (cSequentiel.length * cSequentiel[0].length) + ".");
            System.out.println("Premiere difference en C[" + premiereLigne + "][" + premiereColonne
                    + "] : sequentiel = " + cSequentiel[premiereLigne][premiereColonne]
                    + ", parallele = " + cParallele[premiereLigne][premiereColonne]);
            System.out.println("Ecart maximal = " + ecartMax);
            return false;
        }
    }

    /**
     * Petit test autonome avec de petites matrices, pour valider le
     * comparateur avant de l'utiliser sur les grandes tailles.
     */
    public static void main(String[] args) {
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

        System.out.println("Test 1 - matrices identiques :");
        comparerMatrices(cSeq, cPar);

        System.out.println();
        System.out.println("Test 2 - une valeur fausse (C[1][1] = 2 au lieu de 3) :");
        comparerMatrices(cSeq, cFaux);
    }
}
