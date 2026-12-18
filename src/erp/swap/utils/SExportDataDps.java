/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.swap.utils;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import erp.mod.trn.api.data.SWebDps;

/**
 * Clase que representa la estructura de datos para exportar información de referencias en formato JSON.
 * Utilizada para el intercambio de datos con sistemas externos.
 * 
 * Incluye anotaciones de Jackson para controlar la serialización/deserialización JSON.
 *
 * @author Edwin Carmona
 */
public class SExportDataDps implements SExportData {

    public SExportDataDps() {
        this.authzAuthorization = 1;
    }
    
    /**
     * ID de la empresa del documento en el sistema externo.
     */
    public int company;

    /**
     * ID YEAR del documento en el sistema externo.
     */
    @JsonProperty("id_year")
    public int idYear;

    /**
     * ID DOC del documento en el sistema externo.
     */
    @JsonProperty("id_doc")
    public int idDoc;
    
    /**
     * ID de la categoría de la transacción del documento (1 = Compras; 2 = Ventas).
     */
    @JsonProperty("transaction_class")
    public int transactionClass;
    
    /**
     * ID del socio de negocios en el sistema externo.
     */
    public int partner;
    
    /**
     * Serie del folio del documento.
     */
    public String series;
    
    /**
     * Número del folio del documento.
     */
    public int number;
    
    /**
     * Naturaleza del documento.
     */
    public String nature;
    
    /**
     * Código de moneda (ISO 4217) del monto del documento.
     */
    public String currency;
    
    /**
     * Monto del documento.
     */
    public double amount;

    /**
     * Tipo de cambio del documento.
     */
    @JsonProperty("exchange_rate")
    public double exchangeRate;

    /**
     * ID del área funcional del documento en el sistema externo.
     */
    @JsonProperty("functional_area")
    public int functionalArea;
    
    /**
     * Uso de CFDI
     */
    @JsonProperty("fiscal_use")
    public String fiscalUse;
    
    /**
     * Método de pago
     */
    @JsonProperty("payment_method")
    public String paymentMethod;
    
    /**
     * Conceptos de gasto de las partidas del documento
     */
    public String concepts;
    
    /**
     * Centros de costo de las partidas del documento
     */
    @JsonProperty("cost_profit_center")
    public String costProfitCenter;
    
    /**
     * Notas del documento a nivel encabezado.
     */
    public String notes;

    /**
     * Fecha del documento.
     */
    public String date;
    
    /**
     * Fecha de entrega.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("date_doc_delivery")
    public String dateDocDelivery;
    
    /**
     * Fecha de última entrega.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("date_doc_lapsing")
    public String dateDocLapsing;
    
    /**
     * Etiqueta contable
     */
    @JsonProperty("account_tag")
    public String accountTag;
    
    /**
     * Indicador de borrada del documento.
     */
    @JsonProperty("is_deleted")
    public boolean isDeleted;
    
    /**
     * Prioridad de la autorización
     */
    public int priority;
    
    /**
     * Modelo de flujo para la autorización del recurso
     */
    @JsonProperty("id_flow_model")
    public int idFlowModel;
    
    /**
     * Estatus de autorización para el sistema externo
     */
    @JsonProperty("authz_authorization")
    public int authzAuthorization;
    
    /**
     * Notas de quien inició el proceso de autorización
     */
    @JsonProperty("authz_notes")
    public String authzNotes;
    
    /**
     * JSON de la OC para el portal de compras.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonProperty("document_json")
    public SWebDps documentJson;
}
