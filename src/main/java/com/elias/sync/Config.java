/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.elias.sync;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 *
 * @author elias
 */
public class Config {
    private static final Properties props = new Properties();
    
    static{
        try(InputStream is =Config.class.getClassLoader().getResourceAsStream("config.properties")){
            if (is==null) {
                throw new RuntimeException("config.properties no trobat a resources/");
              
            }
            props.load(is);
        }catch(IOException e){
            throw new RuntimeException("config.properties no trobat a resources/", e);
        }
    }
    
    public static String  get(String key){
        String value= props.getProperty(key);
                if (value==null) {
                    throw new RuntimeException("Falta la propietat: "+key);    
        }
                return value;
    }
    public static String odooUrl(){
        return get("odoo.url"); 
    }
    public static String odooDb(){
        return get("odoo.database"); 
    }
    public static String odooUser(){ 
        return get("odoo.user"); 
    }
    public static String odooPassword(){ 
        return get("odoo.password"); 
    }
    public static String prestashopUrl(){
        return get("prestashop.url"); 
    }
    public static String prestashopKey(){
        return get("prestashop.api_key"); 
    }
    public static String metabaseUrl()      {
        return get("metabase.url");
    }
    public static String metabaseUser()     {
        return get("metabase.user");
    }
    public static String metabasePassword() {
        return get("metabase.password");
    }
    
}
