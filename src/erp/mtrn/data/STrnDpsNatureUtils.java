/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package erp.mtrn.data;

import com.fasterxml.jackson.databind.ObjectMapper;
import erp.client.SClientInterface;
import erp.data.SDataConstantsSys;
import erp.mcfg.data.SCfgUtils;
import erp.mod.SModSysConsts;
import erp.mod.trn.db.SDbMaterialRequest;
import erp.mod.trn.db.SDbMaterialRequestEntry;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import javax.swing.JOptionPane;
import sa.gui.util.SUtilConsts;
import sa.lib.gui.SGuiConsts;

/**
 * Utilerías para validar que la naturaleza de los documentos (activo fijo o no) sea consistente
 * con la de sus documentos vinculados, sus conceptos/gastos y usos de CFDI, y para notificar al usuario las inconsistencias.
 *
 * @author Rodrigo Ayala
 */
public abstract class STrnDpsNatureUtils {

    private static final int MSG_WIDTH = 500; // ancho en pixeles de los mensajes de inconsistencias, para que se ajusten las líneas largas.

    /**
     * Ítem e ítem de referencia de una partida por vincular, con su descripción para los mensajes de inconsistencias.
     */
    public static class EntryConcept {

        public String Label; // descripción de la partida, p. ej., "Partida 2".
        public String Complement; // complemento de la descripción, p. ej., ", concepto CFDI #3"; vacío si no aplica.
        public int ItemId;
        public int ItemRefId; // cero si la partida no tiene ítem de referencia.

        public EntryConcept(final String label, final String complement, final int itemId, final int itemRefId) {
            Label = label;
            Complement = complement;
            ItemId = itemId;
            ItemRefId = itemRefId;
        }
    }

    /**
     * Obtener las naturalezas de documento configuradas como de activo fijo (parámetro SIIE_PURP_DPS_NAT, llave "fix_asset").
     *
     * @param statement Statement de la base de datos de la empresa.
     * @return Lista de ID de naturalezas de documento de activo fijo, vacía si no hay configuración.
     * @throws Exception
     */
    public static ArrayList<Integer> getFixedAssetDpsNatures(final Statement statement) throws Exception {
        String value = SCfgUtils.getParamValue(statement, SDataConstantsSys.CFG_PARAM_SIIE_PURP_DPS_NAT);

        if (value == null || value.isEmpty()) {
            return new ArrayList<>();
        }

        return new ObjectMapper().readValue(value, SConfigurationPurposeDpsNature.class).getfixAsset();
    }

    /**
     * Obtener los usos de CFDI configurados como de activo fijo (parámetro SIIE_PURP_CFD_USE, llave "fix_asset").
     *
     * @param statement Statement de la base de datos de la empresa.
     * @return Lista de claves de usos de CFDI de activo fijo, vacía si no hay configuración.
     * @throws Exception
     */
    public static ArrayList<String> getFixedAssetCfdiUsages(final Statement statement) throws Exception {
        String value = SCfgUtils.getParamValue(statement, SDataConstantsSys.CFG_PARAM_SIIE_PURP_CFD_USE);

        if (value == null || value.isEmpty()) {
            return new ArrayList<>();
        }

        return new ObjectMapper().readValue(value, SConfigurationPurposeCfdUse.class).getfixAsset();
    }

    /**
     * Obtener el nombre de la naturaleza de documento.
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param dpsNatureId ID de la naturaleza de documento.
     * @return Nombre de la naturaleza de documento, o su ID si no se encontró.
     * @throws Exception
     */
    public static String getDpsNatureName(final Statement statement, final int dpsNatureId) throws Exception {
        String name = "" + dpsNatureId;
        String sql = "SELECT dps_nat FROM erp.trnu_dps_nat WHERE id_dps_nat = " + dpsNatureId + " ";

        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                name = resultSet.getString("dps_nat");
            }
        }

        return name;
    }

    /**
     * Leer la clave, nombre y categoría del ítem.
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param itemId ID del ítem.
     * @return Arreglo de objetos: 0 = descripción "clave - nombre" (String); 1 = es de activo fijo (Boolean); 2 = categoría del ítem (Integer); 3 = requiere ítem de referencia (Boolean).
     * @throws Exception
     */
    private static Object[] readItemFixedAssetInfo(final Statement statement, final int itemId) throws Exception {
        Object[] info = new Object[] { "" + itemId, false, 0, false };
        String sql = "SELECT i.item_key, i.item, ig.fid_ct_item, ig.b_item_ref "
                + "FROM erp.itmu_item AS i "
                + "INNER JOIN erp.itmu_igen AS ig ON ig.id_igen = i.fid_igen "
                + "WHERE i.id_item = " + itemId + " ";

        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                info[0] = resultSet.getString("i.item_key") + " - " + resultSet.getString("i.item");
                info[1] = resultSet.getInt("ig.fid_ct_item") == SModSysConsts.ITMS_CT_ITEM_ASS;
                info[2] = resultSet.getInt("ig.fid_ct_item");
                info[3] = resultSet.getBoolean("ig.b_item_ref");
            }
        }

        return info;
    }

    /**
     * Validar si el ítem es de activo fijo, esto es, si la categoría de su género es 'activo'.
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param itemId ID del ítem.
     * @return <code>true</code> si el ítem es de activo fijo.
     * @throws Exception
     */
    public static boolean isFixedAssetItem(final Statement statement, final int itemId) throws Exception {
        return (Boolean) readItemFixedAssetInfo(statement, itemId)[1];
    }

    /**
     * Validar si el usuario puede continuar a pesar de las inconsistencias en la naturaleza de los documentos,
     * esto es, si tiene el rol de contador o contador auxiliar con nivel de editor o mayor.
     *
     * @param client GUI client.
     * @return <code>true</code> si el usuario solo debe ser advertido; <code>false</code> si no se le debe permitir continuar.
     */
    public static boolean canBypassNatureInconsistencies(final SClientInterface client) {
        return client.getSessionXXX().getUser().hasRight(client, SDataConstantsSys.ROL_FIN_ACCT).Level >= SUtilConsts.LEV_EDITOR ||
                client.getSessionXXX().getUser().hasRight(client, SDataConstantsSys.ROL_FIN_ACCT_AUX).Level >= SUtilConsts.LEV_EDITOR;
    }

    /**
     * Obtener las inconsistencias de naturaleza de la requisición de materiales al vincularla con un documento.
     * La naturaleza de la requisición es de activo fijo si está configurada como tal en el parámetro SIIE_PURP_DPS_NAT.
     * Si el ítem de la partida requiere ítem de referencia, la partida se valida contra su propio concepto/gasto o, si no tiene, contra el del encabezado;
     * si no lo requiere, se valida contra el ítem mismo, solo si es de activo fijo o de gastos (al importar, la partida no recibe ítem de referencia).
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param materialRequest Requisición de materiales.
     * @param entries Partidas de la requisición por vincular.
     * @param dpsNatureId ID de la naturaleza del documento destino, o cero si el documento será creado con la naturaleza de la requisición.
     * @param dpsNumber Serie y folio del documento destino, vacío si aún no tiene.
     * @return Lista de mensajes de inconsistencias, vacía si no hay inconsistencias.
     * @throws Exception
     */
    public static ArrayList<String> getMaterialRequestNatureInconsistencies(final Statement statement, final SDbMaterialRequest materialRequest,
            final ArrayList<SDbMaterialRequestEntry> entries, final int dpsNatureId, final String dpsNumber) throws Exception {
        ArrayList<String> inconsistencies = new ArrayList<>();
        String matReqNatureName = getDpsNatureName(statement, materialRequest.getFkDpsNatureId());
        boolean isMatReqNatureFixedAsset = getFixedAssetDpsNatures(statement).contains(materialRequest.getFkDpsNatureId());

        // Validar que el documento destino tenga la misma naturaleza que la requisición:

        if (dpsNatureId != 0 && dpsNatureId != materialRequest.getFkDpsNatureId()) {
            inconsistencies.add("El documento" + (dpsNumber == null || dpsNumber.isEmpty() ? "" : " " + htmlBold(dpsNumber)) + ", "
                    + "cuya naturaleza es " + htmlBold(getDpsNatureName(statement, dpsNatureId)) + ", "
                    + "<b>no coincide</b> con la naturaleza de la requisición, " + htmlBold(matReqNatureName) + ".");
        }

        // Validar que el concepto/gasto de cada partida sea consistente con la naturaleza de la requisición:

        for (SDbMaterialRequestEntry entry : entries) {
            Object[] itemInfo = readItemFixedAssetInfo(statement, entry.getFkItemId());

            if ((Boolean) itemInfo[3]) {
                // El ítem requiere ítem de referencia, el concepto/gasto es el de la partida o, si no tiene, el del encabezado:

                boolean isEntryConcept = entry.getFkItemReferenceId_n() != 0;
                int conceptId = isEntryConcept ? entry.getFkItemReferenceId_n() : materialRequest.getFkItemReferenceId_n();

                if (conceptId != 0) {
                    Object[] conceptInfo = readItemFixedAssetInfo(statement, conceptId);
                    boolean isConceptFixedAsset = (Boolean) conceptInfo[1];

                    if (isConceptFixedAsset != isMatReqNatureFixedAsset) {
                        inconsistencies.add("<b>Partida " + entry.getPkEntryId() + ":</b> el concepto/gasto <i>" + (isEntryConcept ? "de la partida" : "del encabezado") + "</i>, "
                                + htmlBold((String) conceptInfo[0]) + ", <b>" + (isConceptFixedAsset ? "es" : "no es") + "</b> de activo fijo, "
                                + "pero la naturaleza de la requisición, " + htmlBold(matReqNatureName) + ", <b>" + (isMatReqNatureFixedAsset ? "sí" : "no") + "</b> lo es.");
                    }
                }
            }
            else if ((Integer) itemInfo[2] == SModSysConsts.ITMS_CT_ITEM_ASS || (Integer) itemInfo[2] == SModSysConsts.ITMS_CT_ITEM_EXP) {
                // El ítem no requiere ítem de referencia, el ítem mismo es el concepto/gasto si es de activo fijo o de gastos:

                boolean isItemFixedAsset = (Boolean) itemInfo[1];

                if (isItemFixedAsset != isMatReqNatureFixedAsset) {
                    inconsistencies.add("<b>Partida " + entry.getPkEntryId() + ":</b> el ítem <i>de la partida</i>, "
                            + htmlBold((String) itemInfo[0]) + ", <b>" + (isItemFixedAsset ? "es" : "no es") + "</b> de activo fijo, "
                            + "pero la naturaleza de la requisición, " + htmlBold(matReqNatureName) + ", <b>" + (isMatReqNatureFixedAsset ? "sí" : "no") + "</b> lo es.");
                }
            }
        }

        return inconsistencies;
    }

    /**
     * Obtener las inconsistencias de naturaleza del pedido al vincularlo con una factura.
     * La naturaleza del pedido es de activo fijo si está configurada como tal en el parámetro SIIE_PURP_DPS_NAT.
     * Cada partida se valida contra su concepto/gasto: su ítem de referencia o, si no tiene, su propio ítem, solo si es de activo fijo o de gastos.
     * El uso de CFDI del pedido, si lo tiene, y el de la factura, si se proporciona, se validan contra los usos de CFDI de activo fijo del parámetro SIIE_PURP_CFD_USE.
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param dpsSource Pedido.
     * @param entries Partidas del pedido por vincular.
     * @param dpsNatureId ID de la naturaleza de la factura.
     * @param dpsNumber Serie y folio de la factura, vacío si aún no tiene.
     * @param cfdiUsage Uso de CFDI del XML de la factura, vacío si aún no tiene XML.
     * @return Lista de mensajes de inconsistencias, vacía si no hay inconsistencias.
     * @throws Exception
     */
    public static ArrayList<String> getOrderNatureInconsistencies(final Statement statement, final SDataDps dpsSource,
            final ArrayList<SDataDpsEntry> entries, final int dpsNatureId, final String dpsNumber, final String cfdiUsage) throws Exception {
        ArrayList<EntryConcept> entryConcepts = new ArrayList<>();

        for (SDataDpsEntry entry : entries) {
            entryConcepts.add(new EntryConcept("Partida " + entry.getSortingPosition(), "", entry.getFkItemId(), entry.getFkItemRefId_n()));
        }

        return getOrderNatureInconsistencies(statement, dpsSource, dpsNatureId, dpsNumber, cfdiUsage, entryConcepts);
    }

    /**
     * Obtener las inconsistencias de naturaleza del pedido al vincularlo con una factura.
     * La naturaleza del pedido es de activo fijo si está configurada como tal en el parámetro SIIE_PURP_DPS_NAT.
     * Cada partida se valida contra su concepto/gasto: su ítem de referencia o, si no tiene, su propio ítem, solo si es de activo fijo o de gastos.
     * El uso de CFDI del pedido, si lo tiene, y el de la factura, si se proporciona, se validan contra los usos de CFDI de activo fijo del parámetro SIIE_PURP_CFD_USE.
     *
     * @param statement Statement de la base de datos de la empresa.
     * @param dpsSource Pedido.
     * @param dpsNatureId ID de la naturaleza de la factura, o cero si no se debe validar (p. ej., cuando la naturaleza de la factura es la del pedido).
     * @param dpsNumber Serie y folio de la factura, vacío si aún no tiene.
     * @param cfdiUsage Uso de CFDI del XML de la factura, vacío si aún no tiene XML.
     * @param entryConcepts Ítems e ítems de referencia de las partidas por vincular.
     * @return Lista de mensajes de inconsistencias, vacía si no hay inconsistencias.
     * @throws Exception
     */
    public static ArrayList<String> getOrderNatureInconsistencies(final Statement statement, final SDataDps dpsSource,
            final int dpsNatureId, final String dpsNumber, final String cfdiUsage, final ArrayList<EntryConcept> entryConcepts) throws Exception {
        ArrayList<String> inconsistencies = new ArrayList<>();
        String orderNatureName = getDpsNatureName(statement, dpsSource.getFkDpsNatureId());
        boolean isOrderNatureFixedAsset = getFixedAssetDpsNatures(statement).contains(dpsSource.getFkDpsNatureId());

        // Validar que la factura tenga la misma naturaleza que el pedido:

        if (dpsNatureId != 0 && dpsNatureId != dpsSource.getFkDpsNatureId()) {
            inconsistencies.add("El documento" + (dpsNumber == null || dpsNumber.isEmpty() ? "" : " " + htmlBold(dpsNumber)) + ", "
                    + "cuya naturaleza es " + htmlBold(getDpsNatureName(statement, dpsNatureId)) + ", "
                    + "<b>no coincide</b> con la naturaleza del pedido, " + htmlBold(orderNatureName) + ".");
        }

        ArrayList<String> fixedAssetCfdiUsages = getFixedAssetCfdiUsages(statement);

        // Validar que el uso de CFDI del pedido sea consistente con su naturaleza, si lo tiene (los pedidos anteriores a 2025 no lo tienen):

        String orderCfdiUsage = dpsSource.getDbmsDataDpsCfd() == null ? "" : dpsSource.getDbmsDataDpsCfd().getCfdiUsage();

        if (orderCfdiUsage != null && !orderCfdiUsage.isEmpty()) {
            boolean isOrderCfdiUsageFixedAsset = fixedAssetCfdiUsages.contains(orderCfdiUsage);

            if (isOrderCfdiUsageFixedAsset != isOrderNatureFixedAsset) {
                inconsistencies.add("El uso de CFDI <i>del pedido</i>, " + htmlBold(orderCfdiUsage) + ", <b>" + (isOrderCfdiUsageFixedAsset ? "es" : "no es") + "</b> de activo fijo, "
                        + "pero la naturaleza del pedido, " + htmlBold(orderNatureName) + ", <b>" + (isOrderNatureFixedAsset ? "sí" : "no") + "</b> lo es.");
            }
        }

        // Validar que el uso de CFDI de la factura sea consistente con la naturaleza del pedido:

        if (cfdiUsage != null && !cfdiUsage.isEmpty()) {
            boolean isCfdiUsageFixedAsset = fixedAssetCfdiUsages.contains(cfdiUsage);

            if (isCfdiUsageFixedAsset != isOrderNatureFixedAsset) {
                inconsistencies.add("El uso de CFDI <i>del XML de la factura</i>, " + htmlBold(cfdiUsage) + ", <b>" + (isCfdiUsageFixedAsset ? "es" : "no es") + "</b> de activo fijo, "
                        + "pero la naturaleza del pedido, " + htmlBold(orderNatureName) + ", <b>" + (isOrderNatureFixedAsset ? "sí" : "no") + "</b> lo es.");
            }
        }

        // Validar que el concepto/gasto de cada partida sea consistente con la naturaleza del pedido:

        for (EntryConcept entryConcept : entryConcepts) {
            boolean isItemRefConcept = entryConcept.ItemRefId != 0;
            Object[] conceptInfo = readItemFixedAssetInfo(statement, isItemRefConcept ? entryConcept.ItemRefId : entryConcept.ItemId);

            // Sin ítem de referencia, el ítem de la partida es el concepto/gasto solo si es de activo fijo o de gastos:

            if (isItemRefConcept || (Integer) conceptInfo[2] == SModSysConsts.ITMS_CT_ITEM_ASS || (Integer) conceptInfo[2] == SModSysConsts.ITMS_CT_ITEM_EXP) {
                boolean isConceptFixedAsset = (Boolean) conceptInfo[1];

                if (isConceptFixedAsset != isOrderNatureFixedAsset) {
                    String entryDescription = "<b>" + htmlEscape(entryConcept.Label) + "</b>"
                            + (isItemRefConcept ? " (<i>" + htmlEscape((String) readItemFixedAssetInfo(statement, entryConcept.ItemId)[0]) + "</i>)" : "")
                            + htmlEscape(entryConcept.Complement) + ": "
                            + (isItemRefConcept ? "el ítem de referencia, " : "el ítem, ");

                    inconsistencies.add(entryDescription
                            + htmlBold((String) conceptInfo[0]) + ", <b>" + (isConceptFixedAsset ? "es" : "no es") + "</b> de activo fijo, "
                            + "pero la naturaleza del pedido, " + htmlBold(orderNatureName) + ", <b>" + (isOrderNatureFixedAsset ? "sí" : "no") + "</b> lo es.");
                }
            }
        }

        return inconsistencies;
    }

    /**
     * Mostrar las inconsistencias de naturaleza al usuario.
     * A los contadores y contadores auxiliares con nivel de editor o mayor se les muestra una advertencia y pueden continuar;
     * a los demás usuarios se les muestra un error y no pueden continuar.
     *
     * @param client GUI client.
     * @param header Encabezado del mensaje, en formato HTML (sin la etiqueta &lt;html&gt;).
     * @param inconsistencies Mensajes de inconsistencias, en formato HTML (sin la etiqueta &lt;html&gt;).
     * @return <code>true</code> si no hay inconsistencias o si el usuario decidió continuar; <code>false</code> en caso contrario.
     */
    public static boolean showNatureInconsistencies(final SClientInterface client, final String header, final ArrayList<String> inconsistencies) {
        if (inconsistencies.isEmpty()) {
            return true;
        }

        String msg = "<html><body style='width: " + MSG_WIDTH + "px'>" + header + "<ul>";

        for (String inconsistency : inconsistencies) {
            msg += "<li>" + inconsistency + "</li>";
        }

        msg += "</ul>";

        if (canBypassNatureInconsistencies(client)) {
            msg += "<b>¿Desea continuar?</b></body></html>";

            return JOptionPane.showConfirmDialog(client.getFrame(), msg, SGuiConsts.MSG_BOX_WARNING, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
        }
        else {
            msg += "<b>No es posible continuar.</b><br>"
                    + "<i>Solicite la corrección del documento de origen o la autorización de un contador.</i></body></html>";

            client.getSession().getClient().showMsgBoxError(msg);
            return false;
        }
    }

    /**
     * Escapar los caracteres especiales de HTML del texto.
     *
     * @param text Texto.
     * @return Texto con los caracteres especiales de HTML escapados.
     */
    public static String htmlEscape(final String text) {
        return text == null ? "" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Escapar los caracteres especiales de HTML del texto y resaltarlo en negritas.
     *
     * @param text Texto.
     * @return Texto escapado entre etiquetas &lt;b&gt;.
     */
    public static String htmlBold(final String text) {
        return "<b>" + htmlEscape(text) + "</b>";
    }
}
