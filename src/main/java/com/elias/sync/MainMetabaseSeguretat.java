package com.elias.sync;
import  org.json.JSONObject;
import org.json.JSONArray;

public class MainMetabaseSeguretat {
    public static void main(String[] args) {
        try {
            MetabaseClient mb=  new MetabaseClient();
            mb.login();
            long ts= System.currentTimeMillis();

            // 1. Crear grup
            System.out.println("\n--- CREANT GRUP ---");
            JSONObject grup = mb.createGroup("Vendes " + ts);
            int grupId = grup.getInt("id");
            System.out.println("Grup creat (id=" + grupId + ")");

            // 2. Crear usuari
            System.out.println("\n--- CREANT USUARI ---");
            JSONObject usuari = mb.createUser("Comercial", "Test", "comercial" + ts + "@institut.com");
            int usuariId = usuari.getInt("id");
            System.out.println(" Usuari creat (id=" + usuariId + ")");

            // 3. Afegir usuari al grup
            System.out.println("\n--- ASSIGNANT USUARI AL GRUP ---");
            mb.addUserToGroup(usuariId, grupId);
            System.out.println("Assignat");
            // 4. Crear col·lecció
            System.out.println("\n--- CREANT COL·LECCIÓ ---");
            JSONObject col = mb.createCollection("Informes Vendes " + ts, "Per al departament comercial");
            int colId = col.getInt("id");
            System.out.println(" Col·lecció creada (id=" + colId + ")");

            // 5. Donar permisos al grup
            System.out.println("\n--- ASSIGNANT PERMISOS ---");
            mb.setCollectionPermissions(colId, grupId, "write");
            System.out.println(" Permisos d'escriptura assignats");

            // 6. Publicar dashboard
            System.out.println("\n--- PUBLICANT DASHBOARD ---");
            JSONArray dashboards = mb.listDashboards();
            if (dashboards.length() > 0) {
                int dashId = dashboards.getJSONObject(0).getInt("id");
                String nom = dashboards.getJSONObject(0).getString("name");
                try {
                    String uuid = mb.publishDashboardPublicly(dashId);
                    System.out.println("Dashboard \"" + nom + "\" publicat");
                    System.out.println("  URL pública: " + Config.metabaseUrl() + "/public/dashboard/" + uuid);
                } catch (Exception e) {
                    System.err.println(" Activa 'Public Sharing' a Admin → Configuració → Compartir públic");
                }
            }

            // 7. Llistar usuaris finals
            System.out.println("\n--- USUARIS ---");
            JSONArray users = mb.listUsers();
            for (int i = 0; i < users.length(); i++) {
                JSONObject u = users.getJSONObject(i);
                System.out.println("  [" + u.getInt("id") + "] "
                        + u.optString("first_name") + " "
                        + u.optString("last_name") + " - "
                        + u.getString("email"));
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
