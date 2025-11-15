import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.Scanner;

public class Main {

        //API key
        private static final String API_KEY = "1ee79d7cf3303af475cf365e";
        private static final String API_URL_TEMPLATE = "https://v6.exchangerate-api.com/v6/%s/latest/%s";
        private static final DecimalFormat df = new DecimalFormat("#,##0.00");

        public static void main(String[] args) {
            Scanner sc = new Scanner(System.in);
            boolean running = true;

            while (running) {
                printMenu();
                System.out.print("Seleccioná una opción (1-7): ");
                int option;
                try {
                    option = Integer.parseInt(sc.nextLine().trim());
                } catch (NumberFormatException ex) {
                    System.out.println("Entrada inválida. Ingresá un número entre 1 y 7.");
                    continue;
                }

                String source = null;
                String target = null;

                switch (option) {
                    case 1:
                        source = "ARS"; target = "USD"; break; // pesos argentinos -> dólares
                    case 2:
                        source = "USD"; target = "ARS"; break; // dólares -> pesos argentinos
                    case 3:
                        source = "BRL"; target = "USD"; break; // reales -> dólares
                    case 4:
                        source = "USD"; target = "BRL"; break; // dólares -> reales
                    case 5:
                        source = "MXN"; target = "USD"; break; // pesos mexicanos -> dólares
                    case 6:
                        source = "USD"; target = "MXN"; break; // dólares -> pesos mexicanos
                    case 7:
                        System.out.println("Saliendo... ¡hasta luego!");
                        running = false;
                        continue;
                    default:
                        System.out.println("Opción inválida. Intentá de nuevo.");
                        continue;
                }

                System.out.print("Ingresá el monto en " + source + ": ");
                double amount;
                try {
                    String line = sc.nextLine().trim().replace(",", ".");
                    amount = Double.parseDouble(line);
                    if (amount < 0) {
                        System.out.println("Ingresá un monto mayor o igual a 0.");
                        continue;
                    }
                } catch (NumberFormatException ex) {
                    System.out.println("Monto inválido. Usá por ejemplo: 1234.56");
                    continue;
                }

                try {
                    Double rate = fetchRate(source, target);
                    if (rate == null) {
                        System.out.println("No se pudo obtener la tasa de conversión. Intentá más tarde.");
                        continue;
                    }
                    double converted = amount * rate;
                    System.out.println();
                    System.out.println("Tasa " + source + " -> " + target + " = " + rate);
                    System.out.println(df.format(amount) + " " + source + " = " + df.format(converted) + " " + target);
                    System.out.println();
                } catch (Exception ex) {
                    System.out.println("Error al consultar la API: " + ex.getMessage());
                }
            }

            sc.close();
        }

        private static void printMenu() {
            System.out.println("====== CONVERSOR DE MONEDAS ======");
            System.out.println("1. Pesos argentinos (ARS) -> Dólares (USD)");
            System.out.println("2. Dólares (USD) -> Pesos argentinos (ARS)");
            System.out.println("3. Reales (BRL) -> Dólares (USD)");
            System.out.println("4. Dólares (USD) -> Reales (BRL)");
            System.out.println("5. Pesos mexicanos (MXN) -> Dólares (USD)");
            System.out.println("6. Dólares (USD) -> Pesos mexicanos (MXN)");
            System.out.println("7. Salir");
            System.out.println("=================================");
        }

        /**
         * Llama a la API de Exchange Rate utilizando como base la moneda 'source'
         * y extrae la tasa hacia 'target'.
         *
         * Ejemplo de endpoint: https://v6.exchangerate-api.com/v6/YOUR_KEY/latest/USD
         *
         * Devuelve null si no se pudo obtener la tasa o si ocurre algún problema.
         */
        private static Double fetchRate(String source, String target) throws Exception {
            String urlStr = String.format(API_URL_TEMPLATE, API_KEY, source);
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            int status = conn.getResponseCode();
            InputStream is = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();

            BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            br.close();
            conn.disconnect();

            String json = sb.toString();

            // Verificamos que el estado de la API sea "success" (forma simple)
            if (!json.contains("\"result\":\"success\"") && !json.contains("\"result\": \"success\"")) {
                // Podría ser otro formato o error; retornamos null para indicar fallo
                return null;
            }

            // Buscamos la sección "conversion_rates" y luego la clave target
            String key = "\"" + target + "\":";
            int idx = json.indexOf(key);
            if (idx == -1) {
                // No encontramos la moneda objetivo
                return null;
            }

            int start = idx + key.length();
            // desde 'start' tomamos caracteres hasta la próxima coma o cierre de llaves
            int end = start;
            while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '.' || json.charAt(end) == 'E' || json.charAt(end) == 'e' || json.charAt(end) == '-' || json.charAt(end) == '+')) {
                end++;
            }
            String numberStr = json.substring(start, end).trim();

            // Por si el número termina con coma o espacio, limpiamos
            if (numberStr.endsWith(",")) {
                numberStr = numberStr.substring(0, numberStr.length() - 1).trim();
            }

            try {
                return Double.parseDouble(numberStr);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
    }



