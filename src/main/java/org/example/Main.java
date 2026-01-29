package org.example;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class Main {


    private static final String API_KEY = "2baa385e-96d8-43fa-bc7c-4921a91e7235"; 
    
    private static final String BASE_URL = "https://api4.thetvdb.com/v4";
    private static final HttpClient client = HttpClient.newHttpClient();
    private static final Gson gson = new Gson();
    
    private static String bearerToken = null;

    public static void main(String[] args) {
        if (API_KEY.equals("TU_API_KEY_AQUI")) {
            System.err.println("ERROR: Debes configurar tu API_KEY en la clase Main.java");
            return;
        }

        try {
            System.out.println("Iniciando Modo Berserker... ⚔️");
            
            // 0. Autenticación
            System.out.println("Autenticando...");
            login();
            if (bearerToken == null) {
                System.err.println("No se pudo obtener el token de autenticación.");
                return;
            }
            System.out.println("Autenticación exitosa.");

            Scanner scanner = new Scanner(System.in);
            boolean exit = false;

            while (!exit) {
                System.out.println("\n=============================================");
                System.out.println("       MENÚ MODO BERSERKER - THETVDB       ");
                System.out.println("=============================================");
                System.out.println("1. Contar series de 'Dragon Ball'");
                System.out.println("2. Poster de la serie más antigua (1986)");
                System.out.println("3. Primer episodio de la 3ª temporada");
                System.out.println("4. Actor de Goku en Dragonball Evolution");
                System.out.println("5. Mejor película de USA del 2005");
                System.out.println("0. Salir");
                System.out.print("Selecciona una opción: ");

                if (scanner.hasNextInt()) {
                    int option = scanner.nextInt();
                    scanner.nextLine(); // Consumir salto de línea

                    switch (option) {
                        case 1:
                            System.out.println("\n--- 1. Series de 'Dragon Ball' ---");
                            searchDragonBallSeries();
                            break;
                        case 2:
                            System.out.println("\n--- 2. Poster de la serie más antigua (1986) ---");
                            getOldestSeriesPosterAndReturnId();
                            break;
                        case 3:
                            System.out.println("\n--- 3. Primer episodio de la 3ª temporada ---");
                            // Necesitamos el ID de la serie primero. Lo buscamos internamente.
                            String seriesId = getDragonBallSeriesId();
                            if (seriesId != null) {
                                getThirdSeasonFirstEpisode(seriesId);
                            } else {
                                System.out.println("No se pudo encontrar la serie para buscar el episodio.");
                            }
                            break;
                        case 4:
                            System.out.println("\n--- 4. Actor de Goku en Dragonball Evolution ---");
                            getGokuActor();
                            break;
                        case 5:
                            System.out.println("\n--- 5. Mejor película de USA del 2005 ---");
                            getBestUSAMovie2005();
                            break;
                        case 0:
                            exit = true;
                            System.out.println("Saliendo... ¡Hasta luego!");
                            break;
                        default:
                            System.out.println("Opción no válida.");
                    }
                } else {
                    System.out.println("Por favor, introduce un número.");
                    scanner.next(); // Limpiar entrada incorrecta
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void login() throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("apikey", API_KEY);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() == 200) {
            JsonObject jsonResponse = gson.fromJson(response.body(), JsonObject.class);
            if (jsonResponse.has("data") && jsonResponse.getAsJsonObject("data").has("token")) {
                bearerToken = jsonResponse.getAsJsonObject("data").get("token").getAsString();
            }
        } else {
            System.err.println("Error Login: " + response.statusCode() + " " + response.body());
        }
    }

    private static JsonObject makeRequest(String endpoint) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + endpoint))
                .header("Authorization", "Bearer " + bearerToken)
                .header("Content-Type", "application/json")
                .header("Accept-Language", "spa") 
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        if (response.statusCode() != 200) {
            if (!endpoint.contains("/translations/")) {
                System.err.println("Error en la petición (" + endpoint + "): " + response.statusCode());
                System.err.println("Response Body: " + response.body());
            }
            return null;
        }

        return gson.fromJson(response.body(), JsonObject.class);
    }

    private static void searchDragonBallSeries() throws IOException, InterruptedException {
        String query = "/search?query=Dragon%20Ball&type=series";
        JsonObject response = makeRequest(query);
        
        if (response != null && response.has("data")) {
            JsonArray data = response.getAsJsonArray("data");
            int count = 0;
            System.out.println("Listado de series encontradas:");
            for (JsonElement element : data) {
                JsonObject series = element.getAsJsonObject();
                boolean isDragonBall = false;
                String displayName = "";

                // 1. Chequear nombre principal
                if (series.has("name")) {
                    String name = series.get("name").getAsString();
                    displayName = name;
                    if (name.toLowerCase().contains("dragon ball")) {
                        isDragonBall = true;
                    }
                }

                // 2. Chequear aliases
                if (!isDragonBall && series.has("aliases") && !series.get("aliases").isJsonNull()) {
                    JsonArray aliases = series.getAsJsonArray("aliases");
                    for (JsonElement alias : aliases) {
                        if (alias.getAsString().toLowerCase().contains("dragon ball")) {
                            isDragonBall = true;
                            break;
                        }
                    }
                }

                // 3. Chequear traducciones (translations)
                if (!isDragonBall && series.has("translations") && !series.get("translations").isJsonNull()) {
                    JsonObject translations = series.getAsJsonObject("translations");
                    Set<Map.Entry<String, JsonElement>> entries = translations.entrySet();
                    for (Map.Entry<String, JsonElement> entry : entries) {
                        if (entry.getValue().getAsString().toLowerCase().contains("dragon ball")) {
                            isDragonBall = true;
                            // Si el nombre principal no era Dragon Ball, usamos la traducción para mostrar
                            if (!displayName.toLowerCase().contains("dragon ball")) {
                                displayName = entry.getValue().getAsString() + " (" + displayName + ")";
                            }
                            break;
                        }
                    }
                }

                if (isDragonBall) {
                    count++;
                    System.out.println("- " + displayName);
                }
            }
            System.out.println("\nTotal de series registradas que contienen 'Dragon Ball': " + count);
        }
    }

    // Método auxiliar para obtener el ID sin imprimir todo (usado en opción 3)
    private static String getDragonBallSeriesId() throws IOException, InterruptedException {
        String query = "/search?query=Dragon%20Ball&type=series&year=1986";
        JsonObject response = makeRequest(query);
        if (response != null && response.has("data")) {
            JsonArray data = response.getAsJsonArray("data");
            if (data.size() > 0) {
                JsonObject searchResult = data.get(0).getAsJsonObject();
                if (searchResult.has("tvdb_id")) {
                    return searchResult.get("tvdb_id").getAsString();
                } else if (searchResult.has("id")) {
                    return searchResult.get("id").getAsString();
                }
            }
        }
        return null;
    }

    private static String getOldestSeriesPosterAndReturnId() throws IOException, InterruptedException {
        String query = "/search?query=Dragon%20Ball&type=series&year=1986";
        JsonObject response = makeRequest(query);

        if (response != null && response.has("data")) {
            JsonArray data = response.getAsJsonArray("data");
            if (data.size() > 0) {
                JsonObject searchResult = data.get(0).getAsJsonObject();
                String id = searchResult.has("tvdb_id") ? searchResult.get("tvdb_id").getAsString() : 
                           (searchResult.has("id") ? searchResult.get("id").getAsString() : "");
                
                String imageUrl = searchResult.has("image_url") ? searchResult.get("image_url").getAsString() : "No image URL found";
                String name = searchResult.get("name").getAsString();

                // 🇪🇸 Intentamos obtener la traducción explícita al español (spa)
                if (!id.isEmpty()) {
                    String transUrl = "/series/" + id + "/translations/spa";
                    JsonObject transResponse = makeRequest(transUrl);
                    if (transResponse != null && transResponse.has("data")) {
                        JsonObject transData = transResponse.getAsJsonObject("data");
                        if (transData.has("name") && !transData.get("name").isJsonNull() && !transData.get("name").getAsString().isEmpty()) {
                            name = transData.get("name").getAsString();
                        }
                    }
                }

                System.out.println("Serie: " + name);
                System.out.println("Poster URL: " + imageUrl);
                
                return id;
            }
        }
        return null;
    }

    private static void getThirdSeasonFirstEpisode(String seriesId) throws IOException, InterruptedException {
        String episodesUrl = "/series/" + seriesId + "/episodes/default/spa?season=3";
        JsonObject episodesResponse = makeRequest(episodesUrl);

        if (episodesResponse != null && episodesResponse.has("data")) {
            JsonObject data = episodesResponse.getAsJsonObject("data");
            if (data.has("episodes")) {
                JsonArray episodes = data.getAsJsonArray("episodes");
                
                for (JsonElement ep : episodes) {
                    JsonObject episode = ep.getAsJsonObject();
                    int seasonNumber = episode.has("seasonNumber") ? episode.get("seasonNumber").getAsInt() : -1;
                    int episodeNumber = episode.has("number") ? episode.get("number").getAsInt() : -1;

                    if (seasonNumber == 3 && episodeNumber == 1) {
                         System.out.println("Nombre: " + (episode.has("name") ? episode.get("name").getAsString() : "N/A"));
                         System.out.println("Fecha de emisión: " + (episode.has("aired") ? episode.get("aired").getAsString() : "N/A"));
                         System.out.println("Descripción: " + (episode.has("overview") ? episode.get("overview").getAsString() : "N/A"));
                         return;
                    }
                }
                System.out.println("No se encontró el episodio 1 de la temporada 3.");
            }
        }
    }

    private static void getGokuActor() throws IOException, InterruptedException {
        String query = "/search?query=Dragonball%20Evolution&type=movie&year=2009";
        JsonObject response = makeRequest(query);
        String movieId = "";

        if (response != null && response.has("data")) {
            JsonArray data = response.getAsJsonArray("data");
            if (data.size() > 0) {
                movieId = data.get(0).getAsJsonObject().get("tvdb_id").getAsString();
            }
        }

        if (movieId.isEmpty()) {
            System.out.println("No se encontró la película Dragonball Evolution");
            return;
        }

        String movieUrl = "/movies/" + movieId + "/extended";
        JsonObject movieResponse = makeRequest(movieUrl);

        if (movieResponse != null && movieResponse.has("data")) {
            JsonObject data = movieResponse.getAsJsonObject("data");
            if (data.has("characters")) {
                JsonArray characters = data.getAsJsonArray("characters");
                for (JsonElement charEl : characters) {
                    JsonObject character = charEl.getAsJsonObject();
                    String charName = character.has("name") ? character.get("name").getAsString() : "";
                    
                    if (charName.contains("Goku")) {
                        String actorName = "Desconocido";
                        if (character.has("peopleName")) {
                            actorName = character.get("peopleName").getAsString();
                        } else if (character.has("personName")) {
                            actorName = character.get("personName").getAsString();
                        }
                        
                        if (actorName.equals("Desconocido")) {
                            System.out.println("DEBUG - Personaje encontrado (sin nombre de actor claro): " + character);
                        }

                        String peopleId = character.has("peopleId") ? character.get("peopleId").getAsString() : "";
                        
                        System.out.println("Actor que interpreta a Goku: " + actorName);
                        
                        if (!peopleId.isEmpty()) {
                            getActorCredits(peopleId);
                        }
                        return;
                    }
                }
            }
        }
    }

    private static void getActorCredits(String peopleId) throws IOException, InterruptedException {
        String peopleUrl = "/people/" + peopleId + "/extended";
        JsonObject response = makeRequest(peopleUrl);
        
        if (response != null && response.has("data")) {
            JsonObject data = response.getAsJsonObject("data");
            if (data.has("characters")) {
                JsonArray roles = data.getAsJsonArray("characters");
                System.out.println("Ha participado en " + roles.size() + " producciones (según registros de personajes).");
            }
        }
    }

    private static void getBestUSAMovie2005() throws IOException, InterruptedException {
        System.out.println("Buscando películas de USA del 2005 (usando /movies/filter)...");
        
        String query = "/movies/filter?country=usa&year=2005&sort=score";
        
        JsonObject response = makeRequest(query);
        
        if (response != null && response.has("data")) {
            JsonArray data = response.getAsJsonArray("data");
            if (data.size() > 0) {
                JsonObject movie = data.get(0).getAsJsonObject();
                String name = movie.has("name") ? movie.get("name").getAsString() : "Desconocido";
                String score = movie.has("score") ? movie.get("score").getAsString() : "N/A";
                System.out.println("Mejor película encontrada: " + name + " con score: " + score);
            } else {
                System.out.println("No se encontraron resultados.");
            }
        }
    }
}
