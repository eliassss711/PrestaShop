/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.elias.sync;

import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.classic.methods.*;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.http.message.BasicHeader;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.SAXReader;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.net.URI;
import java.util.Base64;
import org.dom4j.DocumentException;

/**
 *
 * @author elias
 */


public class PrestaShopClient {
   private final String baseUrl;
   private final CloseableHttpClient http;
   
   /**
    * Cliente para la API REST/XML de Prestashop
    */
   
   public PrestaShopClient(){
       this.baseUrl = Config.prestashopUrl();
       
       BasicCredentialsProvider creds = new BasicCredentialsProvider();
       creds.setCredentials(new AuthScope(null,-1), new UsernamePasswordCredentials(Config.prestashopKey(),"".toCharArray()));
       this.http= HttpClients.custom()
               .setDefaultCredentialsProvider(creds)
               .build();
   }
   
   //=================Operaciones más genéricas===========
   /**
    * GET que devuelve el XML como Documento
    */
   public Document get(String path) throws Exception {
    HttpGet req = new HttpGet(URI.create(baseUrl + path));
    return http.execute(req, response -> {
        int status = response.getCode();
        String body = EntityUtils.toString(response.getEntity());
        if (status >= 200 && status < 300) {
            try {
                return new SAXReader().read(new ByteArrayInputStream(body.getBytes()));
            } catch (org.dom4j.DocumentException e) {
                throw new RuntimeException("Error parsejant XML de GET " + path, e);
            }
        }
        throw new RuntimeException("GET " + path + " -> " + status + " : " + body);
    });
}

   public Document getBlankSchema(String resource) throws Exception {
        return get("/api/" + resource + "?schema=blank");
    }
   
   public Document post(String resource, Document xmlBody) throws Exception {
        HttpPost req = new HttpPost(URI.create(baseUrl + "/api/" + resource));
        req.setEntity(new StringEntity(xmlBody.asXML(), ContentType.APPLICATION_XML));
        return execAndParse(req);
    }
   
   public Document put(String resource, int id, Document xmlBody) throws Exception {
        HttpPut req = new HttpPut(URI.create(baseUrl + "/api/" + resource + "/" + id));
        req.setEntity(new StringEntity(xmlBody.asXML(), ContentType.APPLICATION_XML));
        return execAndParse(req);
    }
   
   private Document execAndParse(org.apache.hc.client5.http.classic.methods.HttpUriRequestBase req) throws Exception {
    return http.execute(req, response -> {
        int status = response.getCode();
        String body = EntityUtils.toString(response.getEntity());
        if (status >= 200 && status < 300) {
            try {
                return new SAXReader().read(new ByteArrayInputStream(body.getBytes()));
            } catch (org.dom4j.DocumentException e) {
                throw new RuntimeException("Error parsejant XML de "
                        + req.getMethod() + " " + req.getRequestUri(), e);
            }
        }
        throw new RuntimeException(req.getMethod() + " " + req.getRequestUri()
                + " -> " + status + " : " + body);
    });
}
   
    // ============ Categorias ============
   public int findCategoryByName(String name) throws Exception {
    String encodedName = java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8);
    String path = "/api/categories?filter%5Bname%5D=%5B" + encodedName + "%5D&display=%5Bid%5D";
    Document doc = get(path);
    Element idEl = (Element) doc.selectSingleNode("//category/id");
    if (idEl != null && !idEl.getText().trim().isEmpty()) {
        return Integer.parseInt(idEl.getText().trim());
    }
    return -1;
}
   
    public int createCategory(String name, String description) throws Exception {
        Document blank = getBlankSchema("categories");
        Element cat = blank.getRootElement().element("category");
        
        setLanguageField(cat, "name", name);
        setLanguageField(cat, "link_rewrite", slugify(name));
        if (description != null && !description.isEmpty()) {
            setLanguageField(cat, "description", description);
        }
        setSimple(cat, "active", "1");
        setSimple(cat, "id_parent", "2");  // 2 = Home a PrestaShop
        
        Document res = post("categories", blank);
        return Integer.parseInt(res.selectSingleNode("//category/id").getText().trim());
    }
    
    public int findProductByReference(String sku) throws Exception {
    String encodedSku = java.net.URLEncoder.encode(sku, java.nio.charset.StandardCharsets.UTF_8);
    String path = "/api/products?filter%5Breference%5D=%5B" + encodedSku + "%5D&display=%5Bid%5D";
    Document doc = get(path);
    Element idEl = (Element) doc.selectSingleNode("//product/id");
    if (idEl != null && !idEl.getText().trim().isEmpty()) {
        return Integer.parseInt(idEl.getText().trim());
    }
    return -1;
}
    
    public int createProduct(String name, String reference, double price,String description, int categoryId) throws Exception {
        Document blank = getBlankSchema("products");
        Element prod = blank.getRootElement().element("product");
        
        setLanguageField(prod, "name", name);
        setLanguageField(prod, "link_rewrite", slugify(name));
        setLanguageField(prod, "description_short", description != null ? description : "");
        setLanguageField(prod, "description", description != null ? description : "");
        
        setSimple(prod, "reference", reference);
        setSimple(prod, "price", String.format("%.6f", price).replace(",", "."));
        setSimple(prod, "active", "1");
        setSimple(prod, "state", "1");
        setSimple(prod, "id_category_default", String.valueOf(categoryId));
        setSimple(prod, "show_price", "1");
        setSimple(prod, "minimal_quantity", "1");
        setSimple(prod, "available_for_order", "1");
       
        
        // Associar a la categoria
        Element assoc = prod.element("associations");
        if (assoc != null) {
            Element cats = assoc.element("categories");
            if (cats != null) {
                cats.clearContent();
                Element c = cats.addElement("category");
                c.addElement("id").setText(String.valueOf(categoryId));
            }
        }
        removeIfExists(prod, "position_in_category");
        removeIfExists(prod, "quantity");
        removeIfExists(prod, "manufacturer_name");
        removeIfExists(prod, "id_default_image");
        removeIfExists(prod, "id_default_combination");

        Document res = post("products", blank);
        return Integer.parseInt(res.selectSingleNode("//product/id").getText().trim());
    }
  
private void removeIfExists(Element parent, String fieldName) {
    Element e = parent.element(fieldName);
    if (e != null) {
        parent.remove(e);
    }
}
    
    public void updateProduct(int productId, String name, double price, String description) throws Exception {
        Document doc = get("/api/products/" + productId);
        Element prod = (Element) doc.selectSingleNode("//product");
        
        setLanguageField(prod, "name", name);
        setLanguageField(prod, "description_short", description != null ? description : "");
        setLanguageField(prod, "description", description != null ? description : "");
        setSimple(prod, "price", String.format("%.6f", price).replace(",", "."));
        
        // Eliminar nodes que PrestaShop no admite a PUT
        removeReadOnlyNodes(prod);
        
        put("products", productId, doc);
    }
    
    public void uploadProductImage(int productId, String base64Image) throws Exception {
        byte[] bytes = Base64.getDecoder().decode(base64Image);
        
        // Guarda temporal 
        File tmp = File.createTempFile("ps_img_", ".jpg");
        try (FileOutputStream fos = new FileOutputStream(tmp)) {
            fos.write(bytes);
        }
        
        // POST multipart  a /api/images/products/{id}
        HttpPost req = new HttpPost(URI.create(baseUrl + "/api/images/products/" + productId));
        
        org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder builder = 
                org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder.create();
        builder.addBinaryBody("image", tmp, ContentType.IMAGE_JPEG, tmp.getName());
        req.setEntity(builder.build());
        
        http.execute(req, response -> {
            int status = response.getCode();
            String body = EntityUtils.toString(response.getEntity());
            if (status < 200 || status >= 300) {
                System.err.println("  ⚠ Imatge no pujada (" + status + "): " + body);
            }
            return null;
        });
        
        tmp.delete();
    }
    
    // ============ Utilidadess internas ============
     private void setLanguageField(Element parent, String fieldName, String value) {
        Element field = parent.element(fieldName);
        if (field == null) field = parent.addElement(fieldName);
        field.clearContent();
        Element lang = field.addElement("language");
        lang.addAttribute("id", "1");  
        // El 1 es por defecto
        lang.setText(value != null ? value : "");
    }
     
    private void setSimple(Element parent, String fieldName, String value) {
        Element field = parent.element(fieldName);
        if (field == null) field = parent.addElement(fieldName);
        field.setText(value);
    }
   
    
    private void removeReadOnlyNodes(Element prod) {
        String[] readOnly = {"manufacturer_name", "quantity", "position_in_category",
                "id_default_image", "id_default_combination"};
        for (String f : readOnly) {
            Element e = prod.element(f);
            if (e != null) prod.remove(e);
        }
    }
    
    private String slugify(String s) {
        return s.toLowerCase()
                .replaceAll("[àáâã]", "a")
                .replaceAll("[èéêë]", "e")
                .replaceAll("[ìíîï]", "i")
                .replaceAll("[òóôõ]", "o")
                .replaceAll("[ùúûü]", "u")
                .replaceAll("ç", "c")
                .replaceAll("ñ", "n")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }
    
    public void close() throws Exception {
        http.close();
    }
    

    
}

