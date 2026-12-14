/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.swap.form;

import com.fasterxml.jackson.databind.JsonNode;
import erp.lib.SLibConstants;
import erp.mfin.data.SDataTax;
import erp.mod.cfg.utils.SAuthJsonUtils;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

/**
 * Datos de los impuestos (nombre y tasa) leídos del catálogo de impuestos (erp.finu_tax), con caché por instancia.
 * Permite que los traslados y retenciones de los movimientos de semana no dependan de qué impuesto se configuró
 * en cada posición (traslado 1, 2, 3; retención 1, 2): todo se decide por el impuesto seleccionado.
 */
public class SWeekTaxCatalog {

    private final Statement moStatement;
    private final HashMap<String, SDataTax> moTaxes;

    /**
     * @param statement Statement de la sesión para leer el catálogo.
     */
    public SWeekTaxCatalog(final Statement statement) {
        moStatement = statement;
        moTaxes = new HashMap<>();
    }

    /**
     * @param taxKey Llave del impuesto ([impuesto básico, impuesto]).
     * @return Impuesto del catálogo, o null si la llave no es válida o no se pudo leer.
     */
    public SDataTax getTax(final int[] taxKey) {
        if (!isTaxKeyValid(taxKey)) {
            return null;
        }

        String key = taxKey[0] + "_" + taxKey[1];

        if (!moTaxes.containsKey(key)) {
            SDataTax tax = new SDataTax();

            if (tax.read(new int[] { taxKey[0], taxKey[1] }, moStatement) != SLibConstants.DB_ACTION_READ_OK) {
                System.err.println("[SWeekTaxCatalog] No se pudo leer el impuesto " + key + ".");
                tax = null;
            }

            moTaxes.put(key, tax); // también se guarda null, para no reintentar en cada renglón
        }

        return moTaxes.get(key);
    }

    /**
     * @param taxKey Llave del impuesto.
     * @param defaultName Nombre a usar si el impuesto no se puede leer.
     * @return Nombre del impuesto en el catálogo.
     */
    public String getTaxName(final int[] taxKey, final String defaultName) {
        SDataTax tax = getTax(taxKey);
        return tax != null && tax.getTax() != null && !tax.getTax().trim().isEmpty() ? tax.getTax().trim() : defaultName;
    }

    /**
     * @param taxKey Llave del impuesto.
     * @return Tasa del impuesto como fracción (p. ej., 0.16), o 0 si no se puede leer.
     */
    public double getPercentage(final int[] taxKey) {
        SDataTax tax = getTax(taxKey);
        return tax != null ? tax.getPercentage() : 0d;
    }

    /**
     * @param taxKey Llave del impuesto.
     * @return true si el impuesto existe y su tasa es 0 (p. ej., tasa 0% o exento): no tiene importe de traslado, solo base gravable.
     */
    public boolean isZeroRate(final int[] taxKey) {
        SDataTax tax = getTax(taxKey);
        return tax != null && tax.getPercentage() == 0d;
    }

    /**
     * Lee todas las llaves de impuesto de un objeto de la configuración del servicio AVO, p. ej.:
     * "cfg-tax-trans-acc": { "1": [1, 1], "2": [1, 2], "3": [1, 3] }
     * Toma cualquier llave nueva que se agregue al JSON.
     * @param config JSON de configuración.
     * @param parentKey Nombre del objeto (cfg-tax-trans-acc o cfg-tax-ret-acc).
     * @return Llaves [impuesto básico, impuesto], en el orden del JSON.
     */
    public static ArrayList<int[]> readConfiguredTaxKeys(final JsonNode config, final String parentKey) {
        ArrayList<int[]> keys = new ArrayList<>();
        Iterator<String> names = config.path(parentKey).fieldNames();

        while (names.hasNext()) {
            String name = names.next();
            ArrayList<String> values = SAuthJsonUtils.getValueOfElementAsTextArray(config, parentKey, name);

            try {
                if (values.size() >= 2) {
                    keys.add(new int[] { Integer.parseInt(values.get(0).trim()), Integer.parseInt(values.get(1).trim()) });
                }
                else {
                    //System.err.println("[SWeekTaxCatalog] La configuración '" + parentKey + "' no tiene la llave de impuesto '" + name + "' completa: " + values);
                }
            }
            catch (NumberFormatException e) {
                //System.err.println("[SWeekTaxCatalog] La configuración '" + parentKey + "' tiene una llave de impuesto '" + name + "' inválida: " + values);
            }
        }

        return keys;
    }

    /**
     * @param taxKey Llave del impuesto.
     * @return true si la llave tiene impuesto básico e impuesto (no es la opción "(Seleccionar…)").
     */
    public static boolean isTaxKeyValid(final int[] taxKey) {
        return taxKey != null && taxKey.length >= 2 && taxKey[0] != 0;
    }
}
