package com.elias.sync;

public class Main {
    public static void main(String[] args) {
        PrestaShopClient ps = null;
        try {
            OdooClient odoo = new OdooClient();
            ps = new PrestaShopClient();
            
            Sincronizador sync = new Sincronizador(odoo, ps);
            sync.run();
            
        } catch (Exception e) {
            System.err.println("Error fatal: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (ps != null) {
                try { ps.close(); } catch (Exception ignored) {}
            }
        }
    }
}