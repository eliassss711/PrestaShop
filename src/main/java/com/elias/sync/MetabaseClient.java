package com.elias.sync;
import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;



public class MetabaseClient {
    private final String baseUrl;
    private final HttpClient http;
    private String token;

    public MetabaseClient(){
        this.baseUrl=Config.metabaseUrl();
        this.http=HttpClient.newHttpClient();
    }

    public void login()throws Exception{
        JSONObject credentials = new JSONObject()
                .put("username",Config.metabaseUser())
                .put("password",Config.metabasePassword());

        String response = post("/api/session", credentials.toString(), false);
        this.token=new JSONObject(response).getString("id");
        System.out.println("Autenticat a Metabase");
    }

    private String get(String path)throws Exception{
        Client client = ClientBuilder.newClient();
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl+path))
                .header("X-Metabase-Session", token)
                .GET()
                .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String post(String path, String jsonBody, boolean withAuth) throws Exception{
        HttpRequest.Builder builder= HttpRequest.newBuilder()
                .uri(URI.create(baseUrl+path))
                .header("Content-Type","application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));

        if (withAuth) builder.header("X-Metabase-Session",token);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString()).body();
    }
    private String put(String path, String jsonBody) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .header("X-Metabase-Session", token)
                .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }

    private String delete(String path) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .header("X-Metabase-Session", token)
                .DELETE()
                .build();
        return http.send(req, HttpResponse.BodyHandlers.ofString()).body();
    }


    // ============ DASHBOARDS ============

    public JSONArray listDashboards() throws Exception {
        return new JSONArray(get("/api/dashboard"));
    }
    // ============ CARDS (informes) ============

    public JSONArray listCards() throws Exception {
        return new JSONArray(get("/api/card"));
    }

    public JSONObject createCardWithSql(String name, String sql, int databaseId) throws Exception {
        JSONObject body = new JSONObject()
                .put("name", name)
                .put("display", "table")
                .put("visualization_settings", new JSONObject())
                .put("dataset_query", new JSONObject()
                        .put("type", "native")
                        .put("database", databaseId)
                        .put("native", new JSONObject().put("query", sql)));

        return new JSONObject(post("/api/card", body.toString(), true));
    }

    // ============ BASES DE DADES ============

    public JSONArray listDatabases() throws Exception {
        return new JSONObject(get("/api/database")).getJSONArray("data");
    }

    // ============ USUARIS ============

    public JSONArray listUsers() throws Exception {
        return new JSONObject(get("/api/user")).getJSONArray("data");
    }

    public JSONObject createUser(String firstName, String lastName, String email) throws Exception {
        JSONObject body = new JSONObject()
                .put("first_name", firstName)
                .put("last_name", lastName)
                .put("email", email);

        return new JSONObject(post("/api/user", body.toString(), true));
    }

    // ============ GRUPS ============

    public JSONArray listGroups() throws Exception {
        return new JSONArray(get("/api/permissions/group"));
    }

    public JSONObject createGroup(String name) throws Exception {
        JSONObject body = new JSONObject().put("name", name);
        return new JSONObject(post("/api/permissions/group", body.toString(), true));
    }

    public void addUserToGroup(int userId, int groupId) throws Exception {
        JSONObject body = new JSONObject()
                .put("user_id", userId)
                .put("group_id", groupId);

        // L'API retorna un array o text, no un JSONObject.
        post("/api/permissions/membership", body.toString(), true);
    }
// ============ COL·LECCIONS ============

    public JSONArray listCollections() throws Exception {
        return new JSONArray(get("/api/collection"));
    }

    public JSONObject createCollection(String name, String description) throws Exception {
        JSONObject body = new JSONObject()
                .put("name", name)
                .put("description", description != null ? description : "")
                .put("color", "#509EE3");

        return new JSONObject(post("/api/collection", body.toString(), true));
    }

    public void setCollectionPermissions(int collectionId, int groupId, String permission) throws Exception {
        // 1. Llegir el graf actual
        JSONObject graph = new JSONObject(get("/api/collection/graph"));
        JSONObject groups = graph.getJSONObject("groups");

        // 2. Modificar
        if (!groups.has(String.valueOf(groupId))) {
            groups.put(String.valueOf(groupId), new JSONObject());
        }
        groups.getJSONObject(String.valueOf(groupId))
                .put(String.valueOf(collectionId), permission);

        // 3. Enviar de tornada
        put("/api/collection/graph", graph.toString());
    }
// ============ PUBLICAR DASHBOARDS ============

    public String publishDashboardPublicly(int dashboardId) throws Exception {
        String response = post("/api/dashboard/" + dashboardId + "/public_link", "{}", true);
        return new JSONObject(response).getString("uuid");
    }

    public void unpublishDashboard(int dashboardId) throws Exception {
        delete("/api/dashboard/" + dashboardId + "/public_link");
    }




}
