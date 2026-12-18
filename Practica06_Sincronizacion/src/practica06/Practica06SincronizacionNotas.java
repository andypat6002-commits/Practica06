package practica06;

import java.util.Locale;
import java.util.concurrent.locks.ReentrantLock;

public class Practica06SincronizacionNotas {

    private static final int NUM_DOCENTES = 5;
    private static final int NUM_ESTUDIANTES = 30;
    private static final int NUM_NOTAS = 10;

    private static final ReentrantLock consolaLock = new ReentrantLock();

    static class ResultadoDocente {
        final int docenteId;
        final double[][] notas = new double[NUM_ESTUDIANTES][NUM_NOTAS];
        final double[] promediosSobre100 = new double[NUM_ESTUDIANTES];
        final int[] estados = new int[NUM_ESTUDIANTES]; // 1: Aprobado, 2: Suspenso, 3: Reprobado
        final int[] recuperaciones = new int[NUM_ESTUDIANTES];
        double promedioTotalSobre100;
        double pctAprobados;
        double pctSuspensos;
        double pctReprobados;

        ResultadoDocente(int docenteId) {
            this.docenteId = docenteId;
        }
    }

    static class RegistroDocenteTask implements Runnable {
        private final ResultadoDocente resultado;
        private final Object lockEvaluacion;

        RegistroDocenteTask(ResultadoDocente resultado, Object lockEvaluacion) {
            this.resultado = resultado;
            this.lockEvaluacion = lockEvaluacion;
        }

        @Override
        public void run() {
            for (int est = 0; est < NUM_ESTUDIANTES; est++) {
                double sumaNotas = 0.0;

                for (int n = 0; n < NUM_NOTAS; n++) {
                    double nota = generarNotaSobre10();

                    while (nota <= 2.0) {
                        resultado.recuperaciones[est]++;
                        nota = generarNotaSobre10();
                    }

                    resultado.notas[est][n] = nota;
                    sumaNotas += nota;
                }

                double promedioSobre10 = sumaNotas / NUM_NOTAS;
                double promedioSobre100 = promedioSobre10 * 10.0;

                synchronized (lockEvaluacion) {
                    resultado.promediosSobre100[est] = promedioSobre100;
                    resultado.estados[est] = determinarEstado(promedioSobre100);
                }
            }

            calcularResumenDocente();
            imprimirTablaDocente();
        }

        private double generarNotaSobre10() {
            return Math.round((Math.random() * 10.0) * 10.0) / 10.0;
        }

        private int determinarEstado(double promedioSobre100) {
            if (promedioSobre100 >= 70.0) {
                return 1;
            } else if (promedioSobre100 >= 65.0) {
                return 2;
            } else {
                return 3;
            }
        }

        private String textoEstado(int estado) {
            switch (estado) {
                case 1:
                    return "APROBADO";
                case 2:
                    return "SUSPENSO";
                default:
                    return "REPROBADO";
            }
        }

        private void calcularResumenDocente() {
            double sumaPromedios = 0.0;
            int aprobados = 0;
            int suspensos = 0;
            int reprobados = 0;

            for (int est = 0; est < NUM_ESTUDIANTES; est++) {
                sumaPromedios += resultado.promediosSobre100[est];
                switch (resultado.estados[est]) {
                    case 1:
                        aprobados++;
                        break;
                    case 2:
                        suspensos++;
                        break;
                    default:
                        reprobados++;
                        break;
                }
            }

            resultado.promedioTotalSobre100 = sumaPromedios / NUM_ESTUDIANTES;
            resultado.pctAprobados = (aprobados * 100.0) / NUM_ESTUDIANTES;
            resultado.pctSuspensos = (suspensos * 100.0) / NUM_ESTUDIANTES;
            resultado.pctReprobados = (reprobados * 100.0) / NUM_ESTUDIANTES;
        }

        private void imprimirTablaDocente() {
            consolaLock.lock();
            try {
                System.out.println("=========================================================================================================================");
                System.out.printf(Locale.US, "DOCENTE %d%n", resultado.docenteId);

                System.out.printf("%-14s", "ESTUDIANTE");
                for (int n = 1; n <= NUM_NOTAS; n++) {
                    System.out.printf("%-7s", "NOTA" + n);
                }
                System.out.printf("%-10s %-12s %-6s%n", "PROMEDIO", "ESTADO", "RECUP.");

                for (int est = 0; est < NUM_ESTUDIANTES; est++) {
                    String nombre = "estudiante" + (est + 1);
                    System.out.printf(Locale.US, "%-14s", nombre);

                    for (int n = 0; n < NUM_NOTAS; n++) {
                        System.out.printf(Locale.US, "%-7.1f", resultado.notas[est][n]);
                    }

                    double prom = resultado.promediosSobre100[est];
                    String estado = textoEstado(resultado.estados[est]);
                    int rec = resultado.recuperaciones[est];

                    System.out.printf(Locale.US, "%-10.1f %-12s %-6d%n", prom, estado, rec);
                }

                System.out.println("-------------------------------------------------------------------------------------------------------------------------");
                System.out.printf(Locale.US, "Promedio total: %.1f/100%n", resultado.promedioTotalSobre100);
                System.out.printf(Locale.US, "%% de Aprobados:  %.1f%%%n", resultado.pctAprobados);
                System.out.printf(Locale.US, "%% de Suspensos:  %.1f%%%n", resultado.pctSuspensos);
                System.out.printf(Locale.US, "%% de Reprobados: %.1f%%%n", resultado.pctReprobados);
                System.out.println("=========================================================================================================================\n");
            } finally {
                consolaLock.unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] hilos = new Thread[NUM_DOCENTES];
        Object lockEvaluacion = new Object();

        for (int i = 0; i < NUM_DOCENTES; i++) {
            ResultadoDocente res = new ResultadoDocente(i + 1);
            hilos[i] = new Thread(new RegistroDocenteTask(res, lockEvaluacion), "Hilo-Docente-" + (i + 1));
            hilos[i].start();
        }

        for (Thread hilo : hilos) {
            hilo.join();
        }
    }
}