/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.elias.sync;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author elias
 */
public class Sincronizador {
    
    private final OdooClient odoo;
    private final PrestaShopClient ps;
    
    private final Map<Integer, Integer>categoryMapping = new HashMap();
    public Sincronizador(OdooClient odoo, PrestaShopClient ps){
        this.odoo=odoo;
        this.ps=ps;
    }
    
    public void run()throws Exception{
        System.out.println("\n===============================");
        System.out.println("Sincornitar de ODOO  A PRESTASHOP");
        System.out.println("==================================");
        syncCategories();
        syncProducts();
        
        System.out.println("Sincronitzacio Completada!!!!!!");
        
    }
    
    private void syncCategories() throws Exception{
        System.out.println("-------SINCORINTZANT CATEGORIES------");
        List<Map<String,Object>> cats= odoo.readCategories();
        int creat=0;
        int trobat=0;
        for (Map<String,Object> c: cats) {
            int odooId = (Integer) c.get("id");
            String name=(String) c.get("name");
            
            if (name.equalsIgnoreCase("All")) continue;
            
            int psId=ps.findCategoryByName(name);
            if (psId==-1) {
                psId=ps.createCategory(name, "Categoria importada de Odoo");
                System.out.println("  + Creada: " + name + " (PS id=" + psId + ")");
                creat++;    
            }else{
                System.out.println("  = Ja existeix: " + name + " (PS id=" + psId + ")");
                trobat++;
            }
            categoryMapping.put(odooId,psId);
            
        }
        System.out.println("Categories: " + creat + " creades, " + trobat + " ja existents.\n");
        
      
        
    }
    @SuppressWarnings("unchecked")
    private void syncProducts()throws Exception{
        System.out.println("--- SINCRONITZANT PRODUCTES ---");
        List<Map<String, Object>> prods = odoo.readProducts();
        
        int creat=0;
        int actualitzat=0;
        int errors=0;
        
        for (Map<String, Object> p : prods) {
            try {
                String name = (String) p.get("name");
                String sku = (String) p.get("default_code");
                if (name.toUpperCase().contains("DUA VAT") || name.toUpperCase().contains("VALUATION")) {
                    System.out.println("  Saltat (no és producte vendible): " + name);
                    continue;
}
                double price = ((Number) p.get("list_price")).doubleValue();
                Object descObj = p.get("description_sale");
                String desc = (descObj != null && !descObj.equals(false)) 
                        ? descObj.toString() : "";
                Object[] categArr = (Object[]) p.get("categ_id");
                int odooCatId = (Integer) categArr[0];
                Integer psCatId = categoryMapping.get(odooCatId);
                if (psCatId == null) psCatId = 2;  // Home si no la trobem
                
                int psProdId = ps.findProductByReference(sku);
                
                if (psProdId == -1) {
                    psProdId = ps.createProduct(name, sku, price, desc, psCatId);
                    System.out.println("  + Creat: " + name + " (SKU=" + sku + ", PS id=" + psProdId + ")");
                    creat++;
                } else {
                    ps.updateProduct(psProdId, name, price, desc);
                    System.out.println("  Actualitzat: " + name + " (SKU=" + sku + ", PS id=" + psProdId + ")");
                    actualitzat++;
                }
                Object img = p.get("image_1920");
                if (img != null && !img.equals(false) && !img.toString().isEmpty()) {
                    try {
                        ps.uploadProductImage(psProdId, img.toString());
                        System.out.println("    └─ Imatge pujada");
                    } catch (Exception ie) {
                        System.out.println("    └─ Imatge falla: " + ie.getMessage());
                    }
                }
                } catch (Exception e) {
                System.err.println("  Error amb producte " + p.get("name") + ": " + e.getMessage());
                errors++;
            }
        }
        System.out.println("\nProductes: " + creat + " creats, " + actualitzat + " actualitzats, " + errors + " errors.");
    }
                
    }
    
    

