/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.elias.sync;

import org.apache.xmlrpc.client.XmlRpcClient;
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl;

import java.net.URL;
import java.util.*;

/**
 * 
 * @author elias
 */
/**
 * Constructor de toda la vida
 * Client XML-RPC para conectar con Odoo
 * Con esto leo categorias y productes con la imagen en base64
 */
public class OdooClient {
    private final XmlRpcClient client;
    private final String db;
    private final String password;
    private int uid = -1;
    
    public OdooClient()throws Exception{
        this.db=Config.odooDb();
        this.password=Config.odooPassword();
       XmlRpcClientConfigImpl config = new XmlRpcClientConfigImpl();
       config.setServerURL(new URL(Config.odooUrl() + "/xmlrpc/2/object"));
       this.client= new XmlRpcClient();
       this.client.setConfig(config);
       
       authenticate();
    }
    /**
     * Con esta funcion lo que hago es autenticar el server /common y guardo la UID
     */
    private void authenticate()throws Exception{
        XmlRpcClientConfigImpl commonCfg=new XmlRpcClientConfigImpl();
        commonCfg.setServerURL(new URL(Config.odooUrl()+"/xmlrpc/2/common"));
        XmlRpcClient commonClient= new XmlRpcClient();
        commonClient.setConfig(commonCfg);
        
 Object result = commonClient.execute("authenticate",
                Arrays.asList(db, Config.odooUser(), password, Collections.emptyMap()));
        
        if (result instanceof Integer) {
            this.uid = (Integer) result;
            System.out.println("✓ Autenticat a Odoo (UID=" + uid + ")");
        } else {
            throw new RuntimeException("Autenticació fallida a Odoo. Revisa config.properties.");
        }
}
    /**
     * Llamada para ejecutar
     */
    public Object execute(String model, String method, List<Object> args, Map<String, Object> kwargs) throws Exception {
        return client.execute("execute_kw",
                Arrays.asList(db, uid, password, model, method,
                        args, kwargs != null ? kwargs : Collections.emptyMap()));
    }
    
    /**
     * Lee todas las categorias de los productos
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> readCategories() throws Exception {
        Map<String, Object> kwargs = new HashMap<>();
        kwargs.put("fields", Arrays.asList("id", "name", "parent_id"));
        
        Object[] result = (Object[]) execute("product.category", "search_read",
                Arrays.asList(Collections.emptyList()), kwargs);
        
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object o : result) list.add((Map<String, Object>) o);
        return list;
    }
    
    /**
     * Lee los productos que tienen el default_code
     */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> readProducts() throws Exception {
        Map<String, Object> kwargs = new HashMap<>();
        kwargs.put("fields", Arrays.asList(
                "id", "name", "default_code", "list_price",
                "description_sale", "categ_id", "image_1920"));
        
       
        List<Object> domain = Arrays.asList(
                Arrays.asList("default_code", "!=", false)
        );
        
        Object[] result = (Object[]) execute("product.template", "search_read",
                Arrays.asList(domain), kwargs);
        
        List<Map<String, Object>> list = new ArrayList<>();
        for (Object o : result) list.add((Map<String, Object>) o);
        return list;
    }
    
}
