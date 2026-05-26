package com.elias.sync;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainMetabase {
    public static void main(String[] args) {
        try {
            MetabaseClient mb = new MetabaseClient();
            mb.login();

            System.out.println("LLISTA DE LES BASES DE DADES");
            JSONArray dbs = mb.listDatabases();
            int odooDbId = -1;
            for (int i= 0 ; i<dbs.length();i++){
                JSONObject db = dbs.getJSONObject(i);
                System.out.println("  [" + db.getInt("id") + "] " + db.getString("name"));
                if (db.getString("name").toLowerCase().contains("odoo")){
                    odooDbId=db.getInt("id");
                }
            }
            //Fem la llistr dels dashboards
            System.out.println("LLISTA DE DASHBOARDS");
            JSONArray dashboards = mb.listDashboards();
            for (int i= 0; i< dashboards.length();i++){
                JSONObject d = dashboards.getJSONObject(i);
                System.out.println("  [" + d.getInt("id") + "] " + d.getString("name"));
            }
            //Fem la llista de les cards
            System.out.println("LLISTA DE CARDS");
            JSONArray cards= mb.listCards();
            for (int i=0; i< cards.length();i++){
                JSONObject c = cards.getJSONObject(i);
                System.out.println("  [" + c.getInt("id") + "] " + c.getString("name"));
            }
            //Consulta BD
            System.out.println("CREANT CARD");
            String sql = "SELECT DATE_TRUNC('day', date_order) AS dia, "
                    + "COUNT(*) AS comandes, "
                    + "SUM(amount_total) AS total "
                    + "FROM sale_order "
                    + "WHERE state IN ('sale', 'done') "
                    + "GROUP BY dia ORDER BY dia DESC LIMIT 30;";

            JSONObject newCard = mb.createCardWithSql(
                    "Vendes per dia (via API) - " + System.currentTimeMillis(),
                    sql,
                    odooDbId
            );

            System.out.println(" Card creada: ID=" + newCard.getInt("id"));
            System.out.println(" URL: " + Config.metabaseUrl() + "/question/" + newCard.getInt("id"));

        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
