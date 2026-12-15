package erp.mod.fin.utils;

import cfd.ver40.DCfdi40Catalogs;
import erp.SClientUtils;
import erp.client.SClientInterface;
import erp.data.SDataConstantsSys;
import erp.data.SDataUtilities;
import erp.mod.SModConsts;
import erp.mod.SModSysConsts;
import erp.mod.fin.db.SDbPayment;
import erp.mod.fin.db.SDbPaymentEntry;
import erp.mod.fin.db.SDbPaymentFile;
import erp.mod.fin.db.SRowPayments;
import erp.mod.fin.form.SDialogPaymentChangeStatus;
import erp.swap.SSwapConsts;
import erp.swap.form.SDocumentUtils;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.JOptionPane;
import sa.lib.SLibConsts;
import sa.lib.SLibTimeUtils;
import sa.lib.SLibUtils;
import sa.lib.gui.SGuiConsts;
import sa.lib.gui.SGuiSession;

/**
 * Utilidades para la consulta y mapeo de pagos del módulo financiero.
 *
 * @author Edwin Carmona, Rodrigo Ayala
 */
public class SPaymentUtils {
    
    public static final String SUGGESTION_SPEED_UP = "\nIMPORTANTE:\nSi urge acelerar la actualización de esta modificación, haga clic en el botón ";

    /** Atributo MetodoPago del nodo cfdi:Comprobante (CFDI 3.3 y 4.0). */
    private static final Pattern PATTERN_XML_PAY_METHOD = Pattern.compile("\\bMetodoPago\\s*=\\s*\"([^\"]*)\"");

    /**
     * Indica si el método de pago del documento es PPD (Pago en Parcialidades o Diferido).
     * El método de pago se obtiene, en este orden de prioridad:
     * <ol>
     * <li>del CFDI emitido del documento (<code>trn_dps_cfd.pay_met</code>), si no está vacío;</li>
     * <li>del atributo <code>MetodoPago</code> del XML del CFDI asociado al documento (p. ej., CFDI de proveedor en compras), si existe y no está vacío;</li>
     * <li>del tipo de pago del documento: crédito = PPD, contado = PUE.</li>
     * </ol>
     *
     * @param statement statement de la sesión (sólo se usa para obtener la conexión)
     * @param dpsYearId año del documento
     * @param dpsDocId ID del documento
     * @return <code>true</code> si el método de pago del documento es PPD
     * @throws Exception si ocurre un error en la consulta SQL
     */
    public static boolean isDpsPaymentMethodPpd(final Statement statement, final int dpsYearId, final int dpsDocId) throws Exception {
        Connection connection = statement.getConnection();
        String sql = "SELECT d.fid_tp_pay, c.pay_met, xc.doc_xml "
                + "FROM " + SModConsts.TablesMap.get(SModConsts.TRN_DPS) + " AS d "
                + "LEFT OUTER JOIN " + SModConsts.TablesMap.get(SModConsts.TRN_DPS_CFD) + " AS c ON c.id_year = d.id_year AND c.id_doc = d.id_doc "
                + "LEFT OUTER JOIN " + SClientUtils.getComplementaryDbName(connection) + "." + SModConsts.TablesMap.get(SModConsts.TRN_CFD) + " AS xc ON xc.id_cfd = ("
                + "SELECT MAX(x.id_cfd) FROM " + SModConsts.TablesMap.get(SModConsts.TRN_CFD) + " AS x "
                + "WHERE x.fid_dps_year_n = d.id_year AND x.fid_dps_doc_n = d.id_doc) "
                + "WHERE d.id_year = " + dpsYearId + " AND d.id_doc = " + dpsDocId + ";";

        try (Statement statementAux = connection.createStatement();
                ResultSet resultSet = statementAux.executeQuery(sql)) {
            if (!resultSet.next()) {
                return false;
            }

            String paymentMethod = resultSet.getString("c.pay_met"); // CFDI emitido

            if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
                paymentMethod = getXmlPaymentMethod(resultSet.getString("xc.doc_xml")); // XML del CFDI (p. ej., de proveedor)
            }

            if (paymentMethod != null && !paymentMethod.trim().isEmpty()) {
                return DCfdi40Catalogs.MDP_PPD.equalsIgnoreCase(paymentMethod.trim());
            }

            return resultSet.getInt("d.fid_tp_pay") == SModSysConsts.TRNS_TP_PAY_CREDIT; // sin método de pago: crédito = PPD, contado = PUE
        }
    }

    /**
     * Indica si el pago de un documento requiere complemento de pago (CRP):
     * sólo si el beneficiario es nacional (los extranjeros no emiten CFDI ni CRP) y el método de pago del documento es PPD.
     *
     * @param statement statement de la sesión (sólo se usa para obtener la conexión)
     * @param isBizPartnerDomestic indica si el beneficiario es nacional
     * @param dpsYearId año del documento
     * @param dpsDocId ID del documento
     * @return <code>true</code> si el pago del documento requiere CRP
     * @throws Exception si ocurre un error en la consulta SQL
     */
    public static boolean isDpsReceiptPaymentRequired(final Statement statement, final boolean isBizPartnerDomestic, final int dpsYearId, final int dpsDocId) throws Exception {
        return isBizPartnerDomestic && isDpsPaymentMethodPpd(statement, dpsYearId, dpsDocId);
    }

    /**
     * Obtiene el atributo <code>MetodoPago</code> del XML de un CFDI.
     *
     * @param xml XML del CFDI (puede ser <code>null</code>)
     * @return método de pago, o <code>null</code> si el XML no lo contiene
     */
    private static String getXmlPaymentMethod(final String xml) {
        if (xml != null && !xml.isEmpty()) {
            Matcher matcher = PATTERN_XML_PAY_METHOD.matcher(xml);

            if (matcher.find()) {
                return matcher.group(1);
            }
        }

        return null;
    }

    /**
     * Mapea una fila del {@link ResultSet} a un objeto {@link SRowPayments}.
     *
     * @param resultSet resultado de la consulta SQL posicionado en la fila a mapear
     * @return objeto {@link SRowPayments} con los datos del pago
     * @throws Exception si ocurre un error al leer el {@link ResultSet}
     */
    private static SRowPayments mapRowPayment(ResultSet resultSet) throws Exception {
        SRowPayments row = new SRowPayments();
        row.setIdYear(resultSet.getInt("d.id_year"));
        row.setIdDoc(resultSet.getInt("d.id_doc"));
        row.setIdPayment(resultSet.getInt("p.id_pay"));
        row.setBeneficiary(resultSet.getString("b.bp"));
        row.setPayNum(resultSet.getString("folio_p"));
        row.setDocNum(resultSet.getString("folio_d"));
        row.setAmount(resultSet.getDouble("des_pay_app_ety_cur"));
        row.setCur(resultSet.getString("c.cur_key"));
        row.setExchangeRate(resultSet.getDouble("p.pay_exc_rate_app"));
        row.setAmountCurrencyToPay(resultSet.getDouble("p.pay_app_cur"));
        row.setCurToPay(resultSet.getString("cp.cur_key"));
        row.setReceptionPayReq(resultSet.getBoolean("b_rcpt_pay_req"));
        row.setFuncArea(resultSet.getInt("p.fk_func"));
        row.setFuncSubarea(resultSet.getInt("p.fk_func_sub"));
        row.setIdBeneficiary(resultSet.getInt("p.fk_ben"));
        row.setNotes(resultSet.getString("p.nts"));
        row.setOperationType(resultSet.getInt("p.pay_tp_op"));
        row.setIsDocAdvance(row.getOperationType() == SDataConstantsSys.TRNX_OPS_TYPE_OPS_PREPAY_INVOICED);
        row.setDateScheduled(resultSet.getDate("p.dt_sched_n"));
        row.setInstallment(resultSet.getInt("pe.install"));
        row.setDocBalancePrevAppCy(resultSet.getInt("pe.doc_bal_prev_app_cur"));
        row.setDocBalanceUnpayAppCy(resultSet.getInt("pe.doc_bal_unpd_app_cur_r"));
        row.setDocBalancePrevCy(resultSet.getInt("pe.doc_bal_prev_cur"));
        row.setDocBalanceUnpayCy(resultSet.getInt("pe.doc_bal_unpd_cur_r"));
        row.setSelected(false);
        
        return row;
    }

    /**
     * Consulta un pago por su identificador.
     *
     * <p>Realiza un JOIN entre las tablas de pagos, beneficiarios, monedas y
     * documentos para obtener toda la información necesaria del pago.</p>
     *
     * @param connection conexión activa a la base de datos
     * @param idPay      identificador del pago a leer
     * @return objeto {@link SRowPayments} con los datos del pago, o {@code null} si no existe
     * @throws Exception si ocurre un error en la consulta SQL
     */
    public static SRowPayments readPayment(Connection connection, int idPay) throws Exception {
        String sql = "SELECT d.id_year, d.id_doc, p.id_pay, " +
                "b.bp, " +
                "IF(p.ser <> '', CONCAT(p.ser, '-', p.num), p.num) AS folio_p, " +
                "IF(d.num_ser <> '', CONCAT(d.num_ser, '-', d.num), d.num) AS folio_d, " +
                "pe.des_pay_app_ety_cur, " +
                "c.cur_key, " +
                "p.pay_app_cur, " +
                "cp.cur_key, " +
                "p.pay_exc_rate_app, " +
                "b_rcpt_pay_req, " +
                "p.fk_func, p.fk_func_sub, " +
                "p.fk_ben, " +
                "p.nts, " +
                "p.pay_tp_op, " +
                "p.dt_sched_n, " +
                "pe.install, " +
                "pe.doc_bal_prev_app_cur, " +
                "pe.doc_bal_unpd_app_cur_r, " +
                "pe.doc_bal_prev_cur, " +
                "pe.doc_bal_unpd_cur_r " +
                "FROM fin_pay AS p " +
                "INNER JOIN fin_pay_ety AS pe ON p.id_pay = pe.id_pay " +
                "INNER JOIN erp.bpsu_bp AS b ON p.fk_ben = b.id_bp " +
                "INNER JOIN erp.cfgu_cur AS c ON pe.fk_ety_cur = c.id_cur " +
                "INNER JOIN erp.cfgu_cur AS cp ON p.fk_cur = cp.id_cur " +
                "LEFT JOIN trn_dps AS d ON pe.fk_doc_year_n = d.id_year AND pe.fk_doc_doc_n = d.id_doc " +
                "LEFT JOIN erp.bpsu_bpb AS bpb ON d.fid_bpb = bpb.id_bpb " +
                "WHERE NOT p.b_del AND p.id_pay = " + idPay;
        Statement statement = connection.createStatement();
        try (ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                return mapRowPayment(resultSet);
            }
        }
        return null;
    }
    
    public static class PurchaseDpsBalance {
        
        double dBalance;
        double dBalanceCy;
        double dPaymentsPendCy;
        double dBalanceNet;
        double dBalanceNetCy;
        double dPaymentsPendCyWithoutCurrent;
        
        public PurchaseDpsBalance(final double balance, 
                                    final double balanceCy, 
                                    final double paymentsPendCy, 
                                    final double balanceNet,
                                    final double balanceNetCy) {
            dBalance = balance;
            dBalanceCy = balanceCy;
            dPaymentsPendCy = paymentsPendCy;
            dBalanceNet = balanceNet;
            dBalanceNetCy = balanceNetCy;
            
            if (dBalance != 0) {
                dBalance *= -1; // purchases have negative balance by defect
            }

            if (dBalanceCy != 0) {
                dBalanceCy *= -1; // purchases have negative balance by defect
            }

            if (dBalanceNet != 0) {
                dBalanceNet *= -1; // purchases have negative balance by defect
            }

            if (dBalanceNetCy != 0) {
                dBalanceNetCy *= -1; // purchases have negative balance by defect
            }
        }

        public double getBalance() {
            return dBalance;
        }

        public void setBalance(double Balance) {
            this.dBalance = Balance;
        }

        public double getBalanceCy() {
            return dBalanceCy;
        }

        public void setBalanceCy(double BalanceCy) {
            this.dBalanceCy = BalanceCy;
        }

        public double getPaymentsPendCy() {
            return dPaymentsPendCy;
        }

        public void setPaymentsPendCy(double PaymentsPendCy) {
            this.dPaymentsPendCy = PaymentsPendCy;
        }

        public double getBalanceNet() {
            return dBalanceNet;
        }

        public void setBalanceNet(double BalanceNet) {
            this.dBalanceNet = BalanceNet;
        }

        public double getBalanceNetCy() {
            return dBalanceNetCy;
        }

        public void setBalanceNetCy(double BalanceNetCy) {
            this.dBalanceNetCy = BalanceNetCy;
        }

        public double getPaymentsPendCyWithoutCurrent() {
            return dPaymentsPendCyWithoutCurrent;
        }

        public void setPaymentsPendCyWithoutCurrent(double d) {
            this.dPaymentsPendCyWithoutCurrent = d;
        }
    }
    
    
    /**
     * Calcula el monto del pago en la moneda del documento (cy).
     *
     * @param miClient       cliente de sesión
     * @param fkCurrencyId   ID de la moneda del pago
     * @param fkEntryCurrencyId ID de la moneda de la partida
     * @param paymentAmountCy   monto en la moneda de la partida
     * @param paymentAmountApplication monto en moneda local
     * @param date           fecha para obtener tipo de cambio
     * @return monto calculado en la moneda del documento
     * @throws Exception si no hay tipo de cambio disponible
     */
    public static double calculatePaymentCy(SClientInterface miClient,
                                            int fkCurrencyId,
                                            int fkEntryCurrencyId,
                                            double paymentAmountCy,
                                            double paymentAmountApplication,
                                            Date date) throws Exception {
        double paymentCy = 0;

        if (miClient.getSession().getSessionCustom().isLocalCurrency(new int[] { fkCurrencyId })) {
            paymentCy = paymentAmountApplication;
        }
        else {
            if (fkCurrencyId == fkEntryCurrencyId) {
                paymentCy = paymentAmountCy;
            }
            else {
                if (miClient.getSession().getSessionCustom().isLocalCurrency(new int[] { fkEntryCurrencyId })) {
                    double excRate = SDataUtilities.obtainExchangeRate(miClient, fkCurrencyId, date);
                    if (excRate == 0d) {
                        throw new Exception("No hay tipo de cambio disponible para la moneda ID=" + fkCurrencyId + ".");
                    }
                    paymentCy = SLibUtils.roundAmount(paymentAmountCy * SLibUtils.round(1 / excRate, 6));
                }
                else {
                    double excRatePay = SDataUtilities.obtainExchangeRate(miClient, fkCurrencyId, date);
                    double excRateToPay = SDataUtilities.obtainExchangeRate(miClient, fkEntryCurrencyId, date);
                    if (excRatePay == 0d || excRateToPay == 0d) {
                        throw new Exception("No hay tipo de cambio disponible para las monedas ID=" + fkCurrencyId + " o ID=" + fkEntryCurrencyId + ".");
                    }
                    paymentCy = SLibUtils.roundAmount(paymentAmountCy * SLibUtils.round(excRateToPay / excRatePay, 6));
                }
            }
        }

        return paymentCy;
    }

    public static PurchaseDpsBalance getDpsBalance(Statement oStatement,
                                            final int idYear,
                                            final int idDoc,
                                            final boolean isDocAdvance,
                                            final int finYear,
                                            final int idPayment,
                                            final int idLayout) throws Exception {
        return getDpsBalance(oStatement, idYear, idDoc, isDocAdvance, 0d, finYear, idPayment, idLayout);
    }

    public static PurchaseDpsBalance getDpsBalance(Statement oStatement,
                                            final SClientInterface miClient,
                                            final int fkCurrencyId,
                                            final int fkEntryCurrencyId,
                                            final double paymentAmountCy,
                                            final double paymentAmountApplication,
                                            final Date date,
                                            final int idYear,
                                            final int idDoc,
                                            final boolean isDocAdvance,
                                            final int idPayment,
                                            final int idLayout) throws Exception {
        double paymentCy = calculatePaymentCy(miClient, fkCurrencyId, fkEntryCurrencyId, paymentAmountCy, paymentAmountApplication, date);
        // obtener el año del objeto Date recibido:
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        int finYear = cal.get(Calendar.YEAR);
        return getDpsBalance(oStatement, idYear, idDoc, isDocAdvance, paymentCy, finYear, idPayment, idLayout);
    }

    private static PurchaseDpsBalance getDpsBalance(Statement oStatement,
                                            final int idYear,
                                            final int idDoc,
                                            final boolean isDocAdvance,
                                            final double paymentCy,
                                            final int finYear,
                                            final int idPayment,
                                            final int idLayout) throws Exception {
        PurchaseDpsBalance dpsBalance = null;
        String sql = "";
        if (!isDocAdvance) {
            sql += "SELECT "
                    + "    SUM(re.debit - re.credit) AS f_bal, "
                    + "    SUM(IF(re.fid_cur <> d.fid_cur, "
                    + "        0.0, "
                    + "        re.debit_cur - re.credit_cur)) AS f_bal_cur, "
                    + "    COALESCE(ps.sum_pay_cur, 0.0) AS f_pay_pend_cur, "
                    + "    SUM(re.debit - re.credit) + COALESCE(ps.sum_pay, 0.0) AS f_bal_net, "
                    + "    SUM(IF(re.fid_cur <> d.fid_cur, "
                    + "        0.0, "
                    + "        re.debit_cur - re.credit_cur)) + COALESCE(ps.sum_pay_cur, 0.0) AS f_bal_net_cur, "
                    + "    COALESCE(plays.lays, 0) AS _layouts_pending "
                    + "FROM "
                    + "    fin_rec AS r "
                    + "        INNER JOIN "
                    + "    fin_rec_ety AS re ON r.id_year = re.id_year "
                    + "        AND r.id_per = re.id_per "
                    + "        AND r.id_bkc = re.id_bkc "
                    + "        AND r.id_tp_rec = re.id_tp_rec "
                    + "        AND r.id_num = re.id_num "
                    + "        AND r.b_del = 0 "
                    + "        AND re.b_del = 0 "
                    + "        AND r.id_year = " + finYear + " "
                    + "        INNER JOIN "
                    + "    trn_dps AS d ON re.fid_dps_year_n = d.id_year "
                    + "        AND re.fid_dps_doc_n = d.id_doc "
                    + "        LEFT JOIN "
                    + "    (SELECT  "
                    + "        pe.fk_doc_year_n AS id_year, "
                    + "            pe.fk_doc_doc_n AS id_doc, "
                    + "            SUM(pe.ety_pay) AS sum_pay, "
                    + "            SUM(pe.des_pay_app_ety_cur) AS sum_pay_cur "
                    + "    FROM "
                    + "        fin_pay AS p "
                    + "    INNER JOIN fin_pay_ety AS pe ON p.id_pay = pe.id_pay "
                    + "    WHERE "
                    + "        NOT p.b_del AND NOT p.b_exec_man AND p.pay_tp = '" + SDbPayment.TYPE_REQUEST + "' "
                    + "            AND p.fk_st_pay NOT IN ("
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC_P + ", "
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC + ") "
                    + "            AND p.id_pay NOT IN (SELECT  "
                    + "                r.id_pay "
                    + "            FROM "
                    + "                fin_pay AS r "
                    + "            INNER JOIN fin_pay_ety AS re ON r.id_pay = re.id_pay "
                    + "            INNER JOIN fin_pay_ety AS pe ON pe.fk_pay_req_n = r.id_pay "
                    + "            INNER JOIN fin_pay AS p ON pe.id_pay = p.id_pay "
                    + "            INNER JOIN fin_pay_lay_bank AS pl ON p.id_pay = pl.id_pay "
                    + "            INNER JOIN fin_lay_bank AS l ON pl.id_lay_bank = l.id_lay_bank "
                    + "            WHERE "
                    + "                p.b_del = 0 AND p.pay_tp = 'P' "
                    + "                    AND r.pay_tp <> 'P' "
                    + "                    AND r.b_del = 0 ";
            if (idPayment > 0) {
                sql += " AND p.id_pay <> " + idPayment + " ";
            }
            sql += " AND p.fk_st_pay NOT IN ("
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC_P + ", "
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC + ") "
                    + "                    AND l.b_del = 0 "
                    + "                    AND ((l.tra_pay = l.tra AND l.tra_pay > 0) OR l.b_clo_pay = 1)) "
                    + "    GROUP BY pe.fk_doc_year_n , pe.fk_doc_doc_n) AS ps ON ps.id_year = d.id_year "
                    + "        AND ps.id_doc = d.id_doc "
                    + "LEFT JOIN "
                    + "(SELECT  "
                    + "    pe.fk_doc_year_n AS id_year, "
                    + "    pe.fk_doc_doc_n AS id_doc, "
                    + "    COUNT(l.id_lay_bank) AS lays "
                    + "FROM "
                    + "    fin_pay_ety AS pe "
                    + "        INNER JOIN "
                    + "    fin_pay AS p ON pe.id_pay = p.id_pay "
                    + "        INNER JOIN "
                    + "    fin_pay_lay_bank AS pl ON p.id_pay = pl.id_pay "
                    + "        INNER JOIN "
                    + "    fin_lay_bank AS l ON pl.id_lay_bank = l.id_lay_bank "
                    + "WHERE "
                    + "    p.b_del = 0 AND p.pay_tp = '" + SDbPayment.TYPE_PAYMENT + "' "
                    + "        AND p.fk_st_pay NOT IN ("
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC_P + ", "
                    + "   " + SModSysConsts.FINS_ST_PAY_CANC + ") "
                    + "        AND l.b_del = 0 "
                    + "        AND l.tra_pay < l.tra "
                    + "        AND l.tra > 0 "
                    + "        AND l.b_clo_pay = 0 "
                    + "GROUP BY pe.fk_doc_year_n , pe.fk_doc_doc_n "
                    + "ORDER BY l.id_lay_bank DESC) AS plays ON plays.id_year = d.id_year "
                    + "        AND plays.id_doc = d.id_doc ";
            sql += "WHERE re.fid_ct_sys_mov_xxx = " + SDataConstantsSys.FINS_CT_SYS_MOV_BPS + " AND "
                    + "re.fid_tp_sys_mov_xxx = " + SDataConstantsSys.FINS_TP_SYS_MOV_BPS_SUP[1] + " ";
        }
        else {
            sql += "SELECT " +
                    "d.tot_r, " +
                    "COALESCE(p.payed, 0) * -1 AS _payed, " +
                    "(d.tot_r - COALESCE(p.payed, 0)) * -1 AS f_bal, " +
                    "(d.tot_cur_r - COALESCE(p.payed_cur, 0)) * -1 AS f_bal_cur, " +
                    "COALESCE(p.payed_pend_cur, 0) * -1 AS f_pay_pend_cur, " +
                    "(d.tot_r - COALESCE(p.payed, 0) - COALESCE(p.payed_pend, 0)) * -1 AS f_bal_net, " +
                    "(d.tot_cur_r - COALESCE(p.payed_cur, 0) - COALESCE(p.payed_pend_cur, 0)) * -1 AS f_bal_net_cur " +
                "FROM trn_dps AS d " +
                "LEFT JOIN (" +
                    "SELECT " +
                        "pre.fk_doc_year_n, " +
                        "pre.fk_doc_doc_n, " +
                        "SUM(CASE WHEN pr.fk_st_pay IN (" + 
                            SModSysConsts.FINS_ST_PAY_SUBR + ", " + 
                            SModSysConsts.FINS_ST_PAY_SUBR_P + 
                        ") THEN ety_pay ELSE 0 END) AS payed, " +
                        "SUM(CASE WHEN pr.fk_st_pay IN (" + 
                            SModSysConsts.FINS_ST_PAY_SUBR + ", " + 
                            SModSysConsts.FINS_ST_PAY_SUBR_P + 
                        ") THEN des_pay_app_ety_cur ELSE 0 END) AS payed_cur, " +
                        "SUM(CASE WHEN pr.fk_st_pay IN (" +
                            SModSysConsts.FINS_ST_PAY_NEW + ", " +
                            SModSysConsts.FINS_ST_PAY_IN_AUTH + ", " +
                            SModSysConsts.FINS_ST_PAY_SCHED + ", " +
                            SModSysConsts.FINS_ST_PAY_SCHED_P + ", " +
                            SModSysConsts.FINS_ST_PAY_BLOC + ", " +
                            SModSysConsts.FINS_ST_PAY_BLOC_P +
                        ") THEN des_pay_app_ety_cur ELSE 0 END) AS payed_pend_cur, " +
                        "SUM(CASE WHEN pr.fk_st_pay IN (" +
                            SModSysConsts.FINS_ST_PAY_NEW + ", " +
                            SModSysConsts.FINS_ST_PAY_IN_AUTH + ", " +
                            SModSysConsts.FINS_ST_PAY_SCHED + ", " +
                            SModSysConsts.FINS_ST_PAY_SCHED_P + ", " +
                            SModSysConsts.FINS_ST_PAY_BLOC + ", " +
                            SModSysConsts.FINS_ST_PAY_BLOC_P +
                        ") THEN ety_pay ELSE 0 END) AS payed_pend " +
                    "FROM fin_pay AS pr " +
                    "INNER JOIN fin_pay_ety AS pre ON pr.id_pay = pre.id_pay ";
            if (idLayout > 0) {
                sql += "INNER JOIN fin_pay_lay_bank AS plb ON pr.id_pay = plb.id_pay "
                                                + "AND plb.id_lay_bank <> " + idLayout + " " +
                        "INNER JOIN fin_lay_bank AS l ON l.id_lay_bank = plb.id_lay_bank "
                                                + "AND l.b_del = 0 ";
            }
            sql += "WHERE pr.b_del = 0 " +
                    "AND pr.pay_tp = '" + SDbPayment.TYPE_REQUEST + "' " +
                    "AND pr.pay_tp_op = " + SDataConstantsSys.TRNX_OPS_TYPE_OPS_PREPAY_INVOICED + " " +
                    "GROUP BY pre.fk_doc_year_n, pre.fk_doc_doc_n " +
                ") AS p ON d.id_year = p.fk_doc_year_n AND d.id_doc = p.fk_doc_doc_n ";
            sql += "WHERE EXISTS(SELECT  " +
                "            1 " +
                "        FROM " +
                "            trn_dps_ety AS tde " +
                "        WHERE " +
                "            tde.id_year = d.id_year " +
                "                AND tde.id_doc = d.id_doc " +
                "                AND tde.b_del = 0 " +
                "                AND tde.ops_type = 13 " +
                "        LIMIT 1) ";
        }
        sql += "AND d.id_year = " + idYear + " AND d.id_doc = " + idDoc + ";";
        
        try (ResultSet resultSet = oStatement.executeQuery(sql)) {
            if (resultSet.next()) {
                double balance = resultSet.getDouble("f_bal");
                double balanceCy = resultSet.getDouble("f_bal_cur");
                double balanceNet = resultSet.getDouble("f_bal_net");
                double paymentsPendCy;
                double paymentsPendCyWithoutCurrent;
                double balanceNetCy;
                if (idPayment == 0) {
                    paymentsPendCy = SLibUtils.roundAmount(resultSet.getDouble("f_pay_pend_cur") - paymentCy);
                    balanceNetCy = SLibUtils.roundAmount(resultSet.getDouble("f_bal_net_cur") - paymentCy);
                }
                else {
                    paymentsPendCy = SLibUtils.roundAmount(resultSet.getDouble("f_pay_pend_cur"));
                    balanceNetCy = SLibUtils.roundAmount(resultSet.getDouble("f_bal_net_cur"));
                }
                paymentsPendCyWithoutCurrent = SLibUtils.roundAmount(resultSet.getDouble("f_pay_pend_cur"));
                
                dpsBalance = new PurchaseDpsBalance(balance, balanceCy, paymentsPendCy, balanceNet, balanceNetCy);
                dpsBalance.setPaymentsPendCyWithoutCurrent(paymentsPendCyWithoutCurrent);
            }
        }
        
        return dpsBalance;
    }
    

    /**
     * Obtiene los pagos asociados a un documento en layouts distintos al especificado.
     * 
     * <p>Esta función realiza una consulta SQL para recuperar los pagos relacionados con un documento
     * específico, excluyendo aquellos que pertenecen al layout proporcionado. Los resultados se almacenan
     * en un HashMap donde la clave es el ID del pago y el valor es un arreglo de dos elementos:
     * [0] = ety_pay_app
     * [1] = des_pay_app_ety_cur</p>
     * 
     * @param oStatement conexión activa a la base de datos para ejecutar la consulta
     * @param idYear año fiscal del documento
     * @param idDoc ID del documento
     * @param idLayout ID del layout a excluir
     * 
     * @return HashMap con los pagos encontrados, donde la clave es el ID del pago y el valor es un arreglo de dos elementos
     */
    public static HashMap<Integer, double[]> getPaymentsInOtherLayoutsByDoc(Statement oStatement,
                                            final int idYear,
                                            final int idDoc,
                                            final int idLayout) {
        String sql = "select " +
                    "	l.id_lay_bank, " +
                    "	l.dt_lay, " +
                    "	l.dt_due, " +
                    "	l.cpt, " +
                    "	l.con, " +
                    "	l.amt, " +
                    "	l.amt_pay, " +
                    "	(l.amt - l.amt_pay) as f_amt_x_pay, " +
                    "	l.tra, " +
                    "	l.tra_pay, " +
                    "	(l.tra - l.tra_pay) as f_tra_x_pay, " +
                    "	l.b_clo_pay, " +
                    "   fp.id_pay, " +
                    "	fpe.des_pay_app_ety_cur, " +
                    "   fpe.ety_pay_app " +
                    "from " +
                    "	fin_lay_bank as l " +
                    "	inner join fin_pay_lay_bank fplb on l.id_lay_bank = fplb.id_lay_bank  " +
                    "	inner join fin_pay fp on fplb.id_pay = fp.id_pay  " +
                    "	inner join fin_pay_ety fpe on fp.id_pay = fpe.id_pay " +
                    "where " +
                    "	l.trn_tp = 2 " +
                    "	and l.b_del = 0 " +
                    "	and fp.b_del = 0 " +
                    "	and fp.pay_tp = 'R' " +
                    "	and fpe.fk_doc_year_n = " + idYear + " " +
                    "	and fpe.fk_doc_doc_n = " + idDoc + " " +
                    "	and l.id_lay_bank <> " + idLayout + " " +
                    "having " +
                    "	f_tra_x_pay <> 0 " +
                    "	and l.b_clo_pay = 0 " +
                    "order by " +
                    "	l.dt_lay, " +
                    "	l.dt_due, " +
                    "	l.id_lay_bank;";

        HashMap<Integer, double[]> paymentsInOtherLayouts = new HashMap<>();
        try (ResultSet resultSet = oStatement.executeQuery(sql)) {
            while (resultSet.next()) {
                double[] values = new double[2];
                values[0] = resultSet.getDouble("ety_pay_app");
                values[1] = resultSet.getDouble("des_pay_app_ety_cur");
                paymentsInOtherLayouts.put(resultSet.getInt("id_pay"), values);
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
            return null;
        }

        return paymentsInOtherLayouts;
    }

    /**
     * Obtiene el número de parcialidades de un documento de compra.
     *
     * <p>Este método consulta la base de datos para contar las partidas de recepción
     * relacionadas con un documento específico. Filtra solo los registros no eliminados
     * y que correspondan a movimientos de compra con débito positivo.</p>
     *
     * <p>La consulta realiza JOINs entre:</p>
     * <ul>
     *   <li><strong>fin_rec</strong> (r): Tabla de recepciones de compra</li>
     *   <li><strong>fin_rec_ety</strong> (re): Partidas de recepción</li>
     *   <li><strong>trn_dps</strong> (d): Documentos (órdenes de compra, facturas, etc.)</li>
     * </ul>
     *
     * @param oStatement     conexión activa a la base de datos para ejecutar la consulta
     * @param idYear         año fiscal del documento a consultar
     * @param idDoc          identificador único del documento de compra
     * @param finYear        año fiscal para filtrar las recepciones activas
     * @return número de cuotas/instalaciones encontradas; 0 si no hay registros
     * @throws Exception si ocurre un error al ejecutar la consulta SQL
     * 
     * @see SDataConstantsSys#FINS_CT_SYS_MOV_BPS
     * @see SDataConstantsSys#FINS_TP_SYS_MOV_BPS_SUP
     */
    public static int getDpsNumInstallments(Statement oStatement, 
                                                final int idYear, 
                                                final int idDoc, 
                                                final int finYear) throws Exception {
        int installments = 0;
        
        String sql = "SELECT  "
                + "    COUNT(*) AS installments "
                + "FROM "
                + "    fin_rec AS r "
                + "        INNER JOIN "
                + "    fin_rec_ety AS re ON r.id_year = re.id_year "
                + "        AND r.id_per = re.id_per "
                + "        AND r.id_bkc = re.id_bkc "
                + "        AND r.id_tp_rec = re.id_tp_rec "
                + "        AND r.id_num = re.id_num "
                + "        AND r.b_del = 0 "  // Solo recepciones no eliminadas
                + "        AND re.b_del = 0 "  // Solo partidas no eliminadas
                + "        AND r.id_year = " + finYear + " "  // Filtrar por año fiscal
                + "        INNER JOIN "
                // JOIN con documentos asociados a las partidas de recepción
                + "    trn_dps AS d ON re.fid_dps_year_n = d.id_year "
                + "        AND re.fid_dps_doc_n = d.id_doc "
                + "WHERE "
                // Filtrar por tipo de movimiento: Movimiento de compra (BPS = Buy Purchase Supp)
                + "    re.fid_ct_sys_mov_xxx = " + SDataConstantsSys.FINS_CT_SYS_MOV_BPS + " "
                // Filtrar por tipo específico de movimiento de compra
                + "    AND re.fid_tp_sys_mov_xxx = " + SDataConstantsSys.FINS_TP_SYS_MOV_BPS_SUP[1] + " "
                + "    AND re.debit > 0 "
                + "    AND d.id_year = " + idYear + ""
                + "    AND d.id_doc = " + idDoc + ";";

        try (ResultSet resultSet = oStatement.executeQuery(sql)) {
            if (resultSet.next()) {
                installments = resultSet.getInt("installments");
            }
        }

        return installments;
    }
    
    /**
     * Ejecuta la acción de marcar un pago como operado.
     *
     * @param miClient                   cliente de sesión
     * @param primaryKey
     * @param oDialogPaymentChangeStatus  diálogo para capturar los datos de la operación
     * @param exportButtonTooltip        tooltip del botón de exportar (para el mensaje informativo)
     * @param gridType                   tipo de grid para notificar suscriptores
     * @return {@code true} si el pago fue marcado como operado exitosamente
     * @throws Exception si ocurre un error durante el proceso
     */
    public static boolean markAsPaid(SClientInterface miClient,
                                     int[] primaryKey,
                                     SDialogPaymentChangeStatus oDialogPaymentChangeStatus,
                                     String exportButtonTooltip,
                                     int gridType) throws Exception {
        SDbPayment oPayment = (SDbPayment) miClient.getSession().readRegistry(SModConsts.FIN_PAY, primaryKey);
        int status = oPayment.getFkStatusPaymentId();

        if (status == SModSysConsts.FINS_ST_PAY_SCHED || status == SModSysConsts.FINS_ST_PAY_EXEC) {
            if (status == SModSysConsts.FINS_ST_PAY_SCHED) {
                oDialogPaymentChangeStatus.setFormCase(SDialogPaymentChangeStatus.CASE_MARK_AS_PAID);
            }
            else {
                oDialogPaymentChangeStatus.setFormCase(SDialogPaymentChangeStatus.CASE_CHANGE_BANK_ACCOUNT);
            }
            
            oDialogPaymentChangeStatus.setRegistry(oPayment);
            oDialogPaymentChangeStatus.setVisible(true);

            if (oDialogPaymentChangeStatus.getFormResult() == SGuiConsts.FORM_RESULT_OK) {
                Date date = (Date) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_DATE);
                double exchangeRate = SDocumentUtils.getExchangeRate(miClient.getSession(), oPayment.getFkCurrencyId(), date);
                double amount = (double) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_PAYMENT);
                int[] paymentBankKey = (int[]) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_PAYMENT_BANK);
                int[] benefBankKey = (int[]) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_BENEFIT_BANK);
                SDbPaymentEntry oSingleEntry = oPayment.getSingleEntry();
                boolean isAdvancePayment = oSingleEntry.getEntryType().equals(SDbPaymentEntry.TYPE_ADVANCE);
                oPayment.setAuxReloadEntries(false);
                
                if (oDialogPaymentChangeStatus.getFormCase() == SDialogPaymentChangeStatus.CASE_MARK_AS_PAID) {
                    oPayment.setAuxReloadEntries(true);
                    oPayment.setFkStatusPaymentId(SModSysConsts.FINS_ST_PAY_EXEC_P);
                    oPayment.setDateExecution_n(date);
                    oPayment.setExecutedManually(true);
                    oPayment.setFkUserExecutiondId(miClient.getSession().getUser().getPkUserId());
                    if (oDialogPaymentChangeStatus.getFormCase() == SDialogPaymentChangeStatus.CASE_MARK_AS_PAID) {
                        oPayment.processPaymentAtExecution(miClient.getSession(), amount, exchangeRate, oSingleEntry.getDocInstallment(), oSingleEntry.getDocBalancePreviousCy());
                    }
                }
                
                if (isAdvancePayment) {
                    oPayment.setReceiptPaymentRequired((Boolean) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_IS_REC_PAY_REQ));
                }

                if (paymentBankKey != null) {
                    oPayment.setFkPayerCashBizPartnerBranchId_n(paymentBankKey[0]);
                    oPayment.setFkPayerCashAccountingCashId_n(paymentBankKey[1]);
                }
                else {
                    oPayment.setFkPayerCashBizPartnerBranchId_n(0);
                    oPayment.setFkPayerCashAccountingCashId_n(0);
                }

                if (benefBankKey != null) {
                    oPayment.setFkBeneficiaryBankBizParterBranchId_n(benefBankKey[0]);
                    oPayment.setFkBeneficiaryBankAccountCashId_n(benefBankKey[1]);
                }
                else {
                    oPayment.setFkBeneficiaryBankBizParterBranchId_n(0);
                    oPayment.setFkBeneficiaryBankAccountCashId_n(0);
                }

                miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' se actualizará de manera automática en el " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                        + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");

                oPayment.save(miClient.getSession());
                miClient.getSession().notifySuscriptors(gridType);
                return true;
            }
        }
        else {
            switch (status) {
                case SModSysConsts.FINS_ST_PAY_SCHED_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' está en proceso de quedar autorizada.\n"
                            + "Intente más tarde de favor.");
                    break;
                default:
                    throw new UnsupportedOperationException(SLibConsts.ERR_MSG_OPTION_UNKNOWN);
            }
        }
        return false;
    }

    /**
     * Recalcula los montos a la solicitud del pago a partir del monto requerido en la moneda de la partida, con el tipo de cambio de la fecha indicada.
     * También marca las partidas para que se guarden.
     * @param session Sesión GUI.
     * @param payment Solicitud de pago.
     * @param entry Partida única de la solicitud de pago.
     * @param amount Monto requerido en la moneda de la partida.
     * @param date Fecha para el tipo de cambio (fecha requerida o fecha programada).
     * @throws Exception
     */
    private static void recomputePaymentAtApplication(final SGuiSession session, final SDbPayment payment, final SDbPaymentEntry entry, final double amount, final Date date) throws Exception {
        int entryCurrencyId = entry.getFkEntryCurrencyId(); // la moneda requerida es la moneda de la partida (del adeudo)
        boolean isLocalEntryCurrency = session.getSessionCustom().isLocalCurrency(new int[] { entryCurrencyId });
        boolean isLocalPaymentCurrency = session.getSessionCustom().isLocalCurrency(new int[] { payment.getFkCurrencyId() }); // la moneda de pago pudo haberse cambiado justo antes
        boolean isRequiredPaymentLoc = !isLocalEntryCurrency && isLocalPaymentCurrency; // adeudo en moneda extranjera pagado en moneda local
        double exchangeRate = SDocumentUtils.getExchangeRate(session, entryCurrencyId, date);

        payment.setAuxReloadEntries(true);
        payment.processPaymentAtApplication(session, amount, entryCurrencyId, exchangeRate, isRequiredPaymentLoc, entry.getDocInstallment(), entry.getDocBalancePreviousCy());
    }

    /**
     * Reprograma o reactiva una solicitud de pago desde la vista de pagos ({@code SViewPayment}).
     * <p>
     * Aplica a pagos con estatus <em>rechazado</em> ({@code FINS_ST_PAY_REJC}) o
     * <em>programado</em> ({@code FINS_ST_PAY_SCHED}). Abre el diálogo de cambio de estatus,
     * recoge los datos del usuario y persiste los cambios.
     * </p>
     *
     * @param miClient             cliente de sesión
     * @param gridType             tipo de grid para notificar suscriptores
     * @param primaryKey           llave primaria del pago a procesar
     * @param oDialogPaymentChangeStatus               diálogo reutilizable de cambio de estatus (el caller controla su ciclo de vida)
     * @param exportButtonTooltip  tooltip del botón de exportar (para el mensaje informativo)
     * @throws Exception si ocurre un error durante el proceso
     */
    public static void reschedulePayment(SClientInterface miClient,
                                         int gridType,
                                         int[] primaryKey,
                                         SDialogPaymentChangeStatus oDialogPaymentChangeStatus,
                                         String exportButtonTooltip) throws Exception {
        SDbPayment oPayment = (SDbPayment) miClient.getSession().readRegistry(SModConsts.FIN_PAY, primaryKey);
        int status = oPayment.getFkStatusPaymentId();
        SDbPaymentEntry oSingleEntry = oPayment.getSingleEntry();
        boolean isAdvancePayment = oSingleEntry.getEntryType().equals(SDbPaymentEntry.TYPE_ADVANCE);

        if (status == SModSysConsts.FINS_ST_PAY_REJC || status == SModSysConsts.FINS_ST_PAY_SCHED) {
            int formCase = 0;

            switch (status) {
                case SModSysConsts.FINS_ST_PAY_REJC:
                    formCase = SDialogPaymentChangeStatus.CASE_REACTIVATE;
                    break;
                case SModSysConsts.FINS_ST_PAY_SCHED:
                    formCase = SDialogPaymentChangeStatus.CASE_RESCHEDULE;
                    break;
                default:
                    // nothing
            }

            oDialogPaymentChangeStatus.setFormCase(formCase);
            oDialogPaymentChangeStatus.setRegistry(oPayment);
            oDialogPaymentChangeStatus.setVisible(true);

            if (oDialogPaymentChangeStatus.getFormResult() == SGuiConsts.FORM_RESULT_OK) {
                int newCurrencyId;

                oPayment.setAuxReloadEntries(false);

                switch (status) {
                    case SModSysConsts.FINS_ST_PAY_REJC:
                        // validate that currency can be changed, if necessary:
                        newCurrencyId = (int) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_CURRENCY);
                        if (newCurrencyId != oPayment.getFkCurrencyId()) {
                            oPayment.changePaymentCurrency(miClient.getSession(), newCurrencyId);
                        }

                        // Recalcular los montos a la solicitud con la nueva fecha requerida (también se guardan las partidas):
                        recomputePaymentAtApplication(miClient.getSession(), oPayment, oSingleEntry,
                                (double) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_PAYMENT),
                                (Date) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_DATE));

                        // complete reschedule:
                        oPayment.setFkStatusPaymentId(SModSysConsts.FINS_ST_PAY_NEW);
                        oPayment.setDateRequired((Date) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_DATE));
                        oPayment.setPriority((int) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_PRIORITY));
                        oPayment.setNotes((String) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_NOTES));
                        oPayment.setNotesAuthorization((String) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_NOTES_AUTH));

                        if (oPayment.isSystem()) {
                            miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' se enviará nuevamente a autorizar de manera automática al " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                                    + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");
                        }
                        else {
                            miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' requiere enviarse nuevamente a autorizar de manera manual.\n"
                                    + "Favor de hacerlo en la vista 'Solicitudes de pago'.");
                        }
                        break;

                    case SModSysConsts.FINS_ST_PAY_SCHED:
                        // validate that currency can be changed, if necessary:
                        if (formCase == SDialogPaymentChangeStatus.CASE_RESCHEDULE || formCase == SDialogPaymentChangeStatus.CASE_CHANGE_CURRENCY) {
                            newCurrencyId = (int) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_CURRENCY);
                            if (newCurrencyId != oPayment.getFkCurrencyId()) {
                                oPayment.changePaymentCurrency(miClient.getSession(), newCurrencyId);
                            }
                        }
                        if (formCase == SDialogPaymentChangeStatus.CASE_RESCHEDULE) {
                            // Recalcular los montos a la solicitud con la nueva fecha programada (también se guardan las partidas):
                            recomputePaymentAtApplication(miClient.getSession(), oPayment, oSingleEntry,
                                    (double) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_PAYMENT),
                                    (Date) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_DATE));
                        }
                        
                        // complete reschedule:
                        oPayment.setFkStatusPaymentId(SModSysConsts.FINS_ST_PAY_SCHED_P);
                        oPayment.setDateSchedule_n((Date) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_DATE));
                        oPayment.setRescheduled(true);
                        oPayment.setFkUserRescheduleId(miClient.getSession().getUser().getPkUserId());
                        oPayment.setNotes((String) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_NOTES));
                        if (isAdvancePayment) {
                            oPayment.setReceiptPaymentRequired((Boolean) oDialogPaymentChangeStatus.getValue(SDialogPaymentChangeStatus.VALUE_IS_REC_PAY_REQ));
                        }

                        miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' se actualizará de manera automática en el " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                                + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");
                        break;

                    default:
                        // nothing
                }

                oPayment.save(miClient.getSession());
                miClient.getSession().notifySuscriptors(gridType);
            }
        }
        else {
            switch (status) {
                case SModSysConsts.FINS_ST_PAY_REJC_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' está en proceso de quedar rechazada.\n"
                            + "Intente más tarde de favor.");
                    break;
                case SModSysConsts.FINS_ST_PAY_SCHED_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' está en proceso de quedar autorizada.\n"
                            + "Intente más tarde de favor.");
                    break;
                case SModSysConsts.FINS_ST_PAY_EXEC_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + oPayment.getFolio() + "' está en proceso de quedar operada.\n"
                            + "Intente más tarde de favor.");
                    break;
                default:
                    throw new UnsupportedOperationException(SLibConsts.ERR_MSG_OPTION_UNKNOWN);
            }
        }
    }

    /**
     * Verifica si la solicitud de pago (tipo "R") tiene pagos (tipo "P") vigentes asociados,
     * es decir, si fue operada mediante un layout bancario.
     *
     * @param statement statement de la sesión (sólo se usa para obtener la conexión)
     * @param paymentRequestId ID de la solicitud de pago
     * @return <code>true</code> si existe al menos un pago tipo "P" no eliminado asociado a la solicitud
     * @throws Exception si ocurre un error en la consulta SQL
     */
    public static boolean hasLinkedPayments(final Statement statement, final int paymentRequestId) throws Exception {
        String sql = "SELECT COUNT(*) "
                + "FROM " + SModConsts.TablesMap.get(SModConsts.FIN_PAY) + " AS p "
                + "INNER JOIN " + SModConsts.TablesMap.get(SModConsts.FIN_PAY_ETY) + " AS pe ON pe.id_pay = p.id_pay "
                + "WHERE NOT p.b_del AND p.pay_tp = '" + SDbPayment.TYPE_PAYMENT + "' AND pe.fk_pay_req_n = " + paymentRequestId + ";";

        try (Statement statementAux = statement.getConnection().createStatement();
                ResultSet resultSet = statementAux.executeQuery(sql)) {
            return resultSet.next() && resultSet.getInt(1) > 0;
        }
    }

    /**
     * Ajusta la fecha de operación y/o baja el monto pagado de una solicitud de pago operada manualmente, desde la subvista de pagos operados.
     * <p>
     * Aplica únicamente a pagos con estatus operado que hayan sido operados de forma manual ("Marcar como operado"), y que por lo tanto no tienen
     * pagos tipo "P" ni pólizas generadas por layout bancario.
     * </p>
     *
     * @param miClient             cliente de sesión
     * @param gridType             tipo de grid para notificar suscriptores
     * @param primaryKey           llave primaria del pago a procesar
     * @param dialog               diálogo reutilizable de cambio de estatus (el caller controla su ciclo de vida)
     * @param exportButtonTooltip  tooltip del botón de exportar (para el mensaje informativo)
     * @throws Exception si ocurre un error durante el proceso
     */
    public static void reschedulePaymentExecDate(SClientInterface miClient,
                                                  int gridType,
                                                  int[] primaryKey,
                                                  SDialogPaymentChangeStatus dialog,
                                                  String exportButtonTooltip) throws Exception {
        SDbPayment payment = (SDbPayment) miClient.getSession().readRegistry(SModConsts.FIN_PAY, primaryKey);
        int status = payment.getFkStatusPaymentId();
        SDbPaymentEntry singleEntry = payment.getSingleEntry();
        boolean isAdvancePayment = singleEntry.getEntryType().equals(SDbPaymentEntry.TYPE_ADVANCE);

        if (status == SModSysConsts.FINS_ST_PAY_EXEC) {
            if (!payment.isExecutedManually()) {
                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' no fue operada manualmente.\n"
                        + "Esta funcionalidad está reservada solo para esos casos.");
                return;
            }

            if (hasLinkedPayments(miClient.getSession().getStatement(), payment.getPkPaymentId())) {
                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' tiene pagos asociados generados por layout bancario.\n"
                        + "No se puede modificar su fecha de operación ni su monto pagado.");
                return;
            }

            if (payment.getDateExecution_n() != null && !SDataUtilities.isPeriodOpen(miClient, payment.getDateExecution_n())) {
                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' tiene fecha de operación "
                        + SLibUtils.DateFormatDate.format(payment.getDateExecution_n()) + ", cuyo período contable está cerrado.\n"
                        + "No se puede modificar su fecha de operación ni su monto pagado.");
                return;
            }

            dialog.setFormCase(SDialogPaymentChangeStatus.CASE_CHANGE_EXEC_DATE_OR_PAY);
            dialog.setRegistry(payment);
            dialog.setVisible(true);

            if (dialog.getFormResult() == SGuiConsts.FORM_RESULT_OK) {
                Date newDate = (Date) dialog.getValue(SDialogPaymentChangeStatus.VALUE_DATE);
                double newAmount = (double) dialog.getValue(SDialogPaymentChangeStatus.VALUE_PAYMENT);
                boolean amountChanged = !SLibUtils.compareAmount(newAmount, singleEntry.getDestinyPaymentEntryCy());
                boolean dateChanged = payment.getDateExecution_n() == null || !SLibTimeUtils.isSameDate(newDate, payment.getDateExecution_n());

                payment.setAuxReloadEntries(false);

                if (amountChanged || dateChanged) {
                    adjustExecutedPaymentAmounts(miClient, payment, singleEntry, newAmount, newDate, dateChanged);
                }

                payment.setDateExecution_n(newDate);
                payment.setFkStatusPaymentId(SModSysConsts.FINS_ST_PAY_EXEC_P);
                payment.setFkUserExecutiondId(miClient.getSession().getUser().getPkUserId());
                payment.setNotes((String) dialog.getValue(SDialogPaymentChangeStatus.VALUE_NOTES));
                if (isAdvancePayment) {
                    payment.setReceiptPaymentRequired((Boolean) dialog.getValue(SDialogPaymentChangeStatus.VALUE_IS_REC_PAY_REQ));
                }

                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' se actualizará de manera automática en el " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                        + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");

                payment.save(miClient.getSession());
                miClient.getSession().notifySuscriptors(gridType);
            }
        }
        else {
            switch (status) {
                case SModSysConsts.FINS_ST_PAY_REJC_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' está en proceso de quedar rechazada.\n"
                            + "Intente más tarde de favor.");
                    break;
                case SModSysConsts.FINS_ST_PAY_SCHED_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' está en proceso de quedar autorizada.\n"
                            + "Intente más tarde de favor.");
                    break;
                case SModSysConsts.FINS_ST_PAY_EXEC_P:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' está en proceso de quedar operada.\n"
                            + "Intente más tarde de favor.");
                    break;
                case SModSysConsts.FINS_ST_PAY_RCPT_P:
                case SModSysConsts.FINS_ST_PAY_RCPT:
                    miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' ya tiene recibido su complemento de pago.\n"
                            + "No se puede modificar su fecha de operación ni su monto pagado.");
                    break;
                default:
                    throw new UnsupportedOperationException(SLibConsts.ERR_MSG_OPTION_UNKNOWN);
            }
        }
    }

    /**
     * Quita la bandera de "requiere complemento de pago" de una solicitud de pago.
     *
     * @param miClient    cliente de sesión
     * @param gridType    tipo de grid para notificar suscriptores
     * @param primaryKey  llave primaria del pago a procesar
     * @param exportButtonTooltip  tooltip del botón de exportar (para el mensaje informativo)
     * @throws Exception si ocurre un error durante el proceso
     */
    public static void removeReceiptPaymentRequired(SClientInterface miClient, int gridType, int[] primaryKey, String exportButtonTooltip) throws Exception {
        SDbPayment payment = (SDbPayment) miClient.getSession().readRegistry(SModConsts.FIN_PAY, primaryKey);
        int status;
        
        switch (payment.getFkStatusPaymentId()) {
            case SModSysConsts.FINS_ST_PAY_SCHED:
                status = SModSysConsts.FINS_ST_PAY_SCHED;
                break;
            case SModSysConsts.FINS_ST_PAY_EXEC:
                status = SModSysConsts.FINS_ST_PAY_EXEC;
                break;
            case SModSysConsts.FINS_ST_PAY_SCHED_P:
                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' está en proceso de actualizarse.\n"
                        + "Intente más tarde de favor.");
                return;
            case SModSysConsts.FINS_ST_PAY_EXEC_P:
                miClient.showMsgBoxInformation("El pago '" + payment.getFolio() + "' está en proceso de quedar operado.\n"
                        + "Intente más tarde de favor.");
                return;
            case SModSysConsts.FINS_ST_PAY_RCPT_P:
            case SModSysConsts.FINS_ST_PAY_RCPT:
                miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' ya tiene recibido su complemento de pago.");
                return;
            default:
                miClient.showMsgBoxInformation("El estatus de la solicitud de pago '" + payment.getFolio() + "' no permite esta modificación.");
                return;
        }

        if (!payment.isReceiptPaymentRequired()) {
            miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' no requiere complemento de pago.");
            return;
        }

        boolean hasPpd = false;
        Statement statement = miClient.getSession().getStatement();

        for (SDbPaymentEntry entry : payment.getChildEntries()) {
            if (entry.getFkDocYearId_n() != 0 && entry.getFkDocDocId_n() != 0
                    && isDpsPaymentMethodPpd(statement, entry.getFkDocYearId_n(), entry.getFkDocDocId_n())) {
                hasPpd = true;
                break;
            }
        }

        String confirmMsg;

        if (hasPpd) {
            // Como al operar con layout bancario, el pago generado recalcula si requiere complemento según el método de pago de sus documentos, avisamos:
            String layoutWarning = status != SModSysConsts.FINS_ST_PAY_SCHED ? "" :
                    "<br><b>IMPORTANTE</b>:<br>Si esta solicitud de pago se opera mediante un <b>layout bancario</b>, el pago generado puede volver a requerir complemento de pago,<br> "
                    + "por lo que podría ser necesario <b>quitárselo nuevamente</b> una vez que esté <b>operado</b>.<br><br>";

            confirmMsg = "<html>La solicitud de pago '<b>" + payment.getFolio() + "</b>' tiene pagos de documentos con método de pago <b>"
                    + DCfdi40Catalogs.MDP_PPD + "</b> (pago en parcialidades o diferido).<br>"
                    + layoutWarning
                    + "¿Está seguro que desea quitar que requiera complemento de pago?</html>";
        }
        else {
            confirmMsg = "<html>¿Está seguro que desea quitar que la solicitud de pago '<b>" + payment.getFolio() + "</b>' requiera complemento de pago?</html>";
        }

        if (miClient.showMsgBoxConfirm(confirmMsg) != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "UPDATE " + SModConsts.TablesMap.get(SModConsts.FIN_PAY) + " SET "
                + "b_rcpt_pay_req = 0, "
                + "fk_st_pay = " + (status == SModSysConsts.FINS_ST_PAY_SCHED ? SModSysConsts.FINS_ST_PAY_SCHED_P : SModSysConsts.FINS_ST_PAY_EXEC_P) + ", "
                + "fk_usr_upd = " + miClient.getSession().getUser().getPkUserId() + ", "
                + "ts_usr_upd = NOW() "
                + "WHERE id_pay = " + payment.getPkPaymentId() + ";";

        try (Statement statementAux = statement.getConnection().createStatement()) {
            statementAux.executeUpdate(sql);
        }

        miClient.getSession().notifySuscriptors(gridType);

        if (!hasPpd) {
            miClient.showMsgBoxInformation("Se ha quitado que la solicitud de pago '" + payment.getFolio() + "' requiera complemento de pago.\n\n"
                    + "La solicitud de pago '" + payment.getFolio() + "' se actualizará de manera automática en el " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                            + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");
        }
        else {
            miClient.showMsgBoxInformation("La solicitud de pago '" + payment.getFolio() + "' se actualizará de manera automática en el " + SSwapConsts.PURCHASE_PORTAL + ".\n"
                            + SUGGESTION_SPEED_UP + "'" + exportButtonTooltip + "'.");
        }
    }

    /**
     * Recalcula los montos de una solicitud de pago operada al cambiar su monto pagado y/o su fecha de operación.
     *
     * @param miClient cliente de sesión
     * @param payment solicitud de pago a ajustar
     * @param singleEntry partida única de la solicitud de pago (leída antes del ajuste)
     * @param newAmount nuevo monto pagado, en la moneda a pagar
     * @param newDate nueva fecha de operación
     * @param dateChanged indica si cambió la fecha de operación (para obtener el tipo de cambio de la nueva fecha)
     * @throws Exception si ocurre un error durante el proceso (p. ej., tipo de cambio no capturado)
     */
    private static void adjustExecutedPaymentAmounts(SClientInterface miClient,
                                                     SDbPayment payment,
                                                     SDbPaymentEntry singleEntry,
                                                     double newAmount,
                                                     Date newDate,
                                                     boolean dateChanged) throws Exception {
        int paymentCurrencyId = payment.getFkCurrencyId();
        int entryCurrencyId = singleEntry.getFkEntryCurrencyId();
        boolean isLocalPaymentCurrency = miClient.getSession().getSessionCustom().isLocalCurrency(new int[] { paymentCurrencyId });
        boolean isLocalEntryCurrency = miClient.getSession().getSessionCustom().isLocalCurrency(new int[] { entryCurrencyId });
        boolean isPaymentLocForForeignEntry = isLocalPaymentCurrency && !isLocalEntryCurrency; // pago en moneda local de un documento en moneda extranjera

        // Valores originales necesarios antes de recalcular:
        int docInstallment = singleEntry.getDocInstallment();
        double docBalancePreviousApp = singleEntry.getDocBalancePreviousApplicationCy();
        double docBalancePrevious = singleEntry.getDocBalancePreviousCy();

        // Tipo de cambio al momento de la aplicación (se conserva el original):
        double exchangeRateApp;
        if (isPaymentLocForForeignEntry) {
            exchangeRateApp = singleEntry.getConversionRateApplication() != 0 ? 1 / singleEntry.getConversionRateApplication() : 1;
        }
        else {
            exchangeRateApp = payment.getPaymentExchangeRateApplication();
        }

        // Tipo de cambio al momento de la operación (el de la nueva fecha, o el actual si la fecha no cambió):
        double exchangeRateExec;
        if (dateChanged) {
            exchangeRateExec = SDocumentUtils.getExchangeRate(miClient.getSession(), isLocalPaymentCurrency ? entryCurrencyId : paymentCurrencyId, newDate);
        }
        else if (isPaymentLocForForeignEntry) {
            exchangeRateExec = singleEntry.getConversionRate() != 0 ? 1 / singleEntry.getConversionRate() : 1;
        }
        else {
            exchangeRateExec = payment.getPaymentExchangeRate();
        }

        payment.setAuxReloadEntries(true);

        // Ajustar monto de la solicitud de pago (aplicación):
        payment.processPaymentAtApplication(miClient.getSession(),
                                            newAmount,
                                            entryCurrencyId,
                                            exchangeRateApp,
                                            isPaymentLocForForeignEntry,
                                            docInstallment,
                                            docBalancePreviousApp);

        // Ajustar monto del pago (operación):
        payment.processPaymentAtExecution(miClient.getSession(),
                                          newAmount,
                                          exchangeRateExec,
                                          docInstallment,
                                          docBalancePrevious);
    }

    /**
     * Mapea un tipo de archivo de pago interno a un tipo de archivo compatible con SWAP Services.
     *
     * <p>Esta función traduce los códigos de tipo de archivo definidos en {@link SDbPaymentFile}
     * a las constantes de tipo de archivo definidas en {@link SSwapConsts} que se utilizan
     * en la integración con SWAP Services.</p>
     *
     * <p>Los mapeos son los siguientes:</p>
     * <ul>
     *   <li><strong>FILE_TP_EF</strong> (Evidencia Final) → {@link SSwapConsts#FILE_TYPE_GRAPHIC_EVIDENCE}</li>
     *   <li><strong>FILE_TP_RA</strong> (Reporte Avance) → {@link SSwapConsts#FILE_TYPE_GRAPHIC_EVIDENCE_PARTIAL}</li>
     *   <li><strong>FILE_TP_PF</strong> (Papel Fiscal) → {@link SSwapConsts#FILE_TYPE_PAY_VOUCHER}</li>
     *   <li><strong>FILE_TP_OS</strong> (Otros Soportes) → {@link SSwapConsts#FILE_TYPE_PAY_SUPP}</li>
     *   <li><strong>Otros</strong> (Defecto) → {@link SSwapConsts#FILE_TYPE_PAY_SUPP}</li>
     * </ul>
     *
     * @param paymentFileType código de tipo de archivo de pago a mapear
     * @return constante entera que representa el tipo de archivo en SWAP Services;
     *         retorna {@link SSwapConsts#FILE_TYPE_PAY_SUPP} como valor por defecto
     *         si el tipo de archivo no coincide con ninguno de los casos definidos
     * 
     * @see SDbPaymentFile
     * @see SSwapConsts
     */
    public static int mapPaymentFileType(String paymentFileType) {
        switch (paymentFileType) {
            case SDbPaymentFile.FILE_TP_EF:
                return SSwapConsts.FILE_TYPE_GRAPHIC_EVIDENCE;
            case SDbPaymentFile.FILE_TP_RA:
                return SSwapConsts.FILE_TYPE_GRAPHIC_EVIDENCE_PARTIAL;
            case SDbPaymentFile.FILE_TP_PF:
                return SSwapConsts.FILE_TYPE_PAY_VOUCHER;
            case SDbPaymentFile.FILE_TP_OS:
                return SSwapConsts.FILE_TYPE_PAY_SUPP;
            default:
                return SSwapConsts.FILE_TYPE_PAY_SUPP;
        }
    }
    
    
    /**
     * Verifica si el código de referencia del ítem indica un activo fijo.
     * Códigos válidos: ADI, AET, AMC, AME, AMM, AMU
     *
     * @param refItem código de referencia del ítem
     * @return true si el ítem indica activo fijo, false en caso contrario
     */
    private static boolean isFixedAssetItem(String refItem) {
        if (refItem == null || refItem.isEmpty()) {
            return false;
        }
        return refItem.startsWith("ADI") || refItem.startsWith("AET") || 
               refItem.startsWith("AMC") || refItem.startsWith("AME") || 
               refItem.startsWith("AMM") || refItem.startsWith("AMU");
    }
    
    /**
     * Verifica si el código de referencia del ítem indica un gasto.
     * Códigos válidos: GA, GC, GF, GO, GP, GV, HA, OA, OP, OV
     *
     * @param refItem código de referencia del ítem
     * @return true si el ítem indica gasto, false en caso contrario
     */
    private static boolean isExpenseItem(String refItem) {
        if (refItem == null || refItem.isEmpty()) {
            return false;
        }
        return refItem.startsWith("GA") || refItem.startsWith("GC") || 
               refItem.startsWith("GF") || refItem.startsWith("GO") || 
               refItem.startsWith("GP") || refItem.startsWith("GV") || 
               refItem.startsWith("HA") || refItem.startsWith("OA") || 
               refItem.startsWith("OP") || refItem.startsWith("OV");
    }
    
    /**
     * Clasifica los pagos según su tipo basado en el uso fiscal del CFDI y el código de referencia del ítem.
     * 
     * <p>Esta función implementa la lógica de clasificación de pagos en cuatro categorías:</p>
     * 
     * <h3>1. Activo Fijo (paymentClass = 1)</h3>
     * <p>Aplica a proveedores nacionales y extranjeros, cuando:</p>
     * <ul>
     *   <li>El Uso del CFDI de la factura o de la OC relacionada es "I01" - "I08"
     *       <br/><em>Nota: Los extranjeros no emiten CFDI, pero sus facturas tienen OC relacionada.</em></li>
     *   <li>O bien, la clave del ítem del concepto inicia con: ADI, AET, AMC, AME, AMM, AMU</li>
     * </ul>
     * 
     * <h3>2. Compra (paymentClass = 2)</h3>
     * <p>Aplica a proveedores nacionales y extranjeros, cuando:</p>
     * <ul>
     *   <li>El Uso del CFDI de la factura o de la OC relacionada es "G01" - "G03"
     *       <br/><em>Nota: Los extranjeros no emiten CFDI, pero sus facturas tienen OC relacionada.</em></li>
     *   <li>Y la clave del ítem NO inicia con: GA[09], GC[09], GF[09], GO[09], GP[09], GV[09], HA[09], OA[0-9], OP[0-9], OV[0-9]
     *       <br/><em>Nota: Distíngase entre las expresiones regulares [09] (dos caracteres) y [0-9] (un dígito).</em></li>
     * </ul>
     * 
     * <h3>3. Gasto (paymentClass = 3)</h3>
     * <p>Aplica a proveedores nacionales y extranjeros, cuando:</p>
     * <ul>
     *   <li>El Uso del CFDI de la factura o de la OC relacionada es "G01" - "G03"
     *       <br/><em>Nota: Los extranjeros no emiten CFDI, pero sus facturas tienen OC relacionada.</em></li>
     *   <li>Y la clave del ítem INICIA con: GA[09], GC[09], GF[09], GO[09], GP[09], GV[09], HA[09], OA[0-9], OP[0-9], OV[0-9]
     *       <br/><em>Nota: Distíngase entre las expresiones regulares [09] (dos caracteres) y [0-9] (un dígito).</em></li>
     * </ul>
     * 
     * <h3>4. Anticipo (paymentClass = 4)</h3>
     * <p>Aplica a proveedores nacionales y extranjeros, cuando:</p>
     * <ul>
     *   <li>El pago no tiene factura relacionada</li>
     * </ul>
     * 
     * @param documentFiscalUse  Uso del CFDI de la factura (ej: "G01", "I01", etc.), o {@code null}
     * @param refItem            Código de referencia del ítem del concepto, o {@code null}
     * @param hasDocument        Indica si el pago tiene documento relacionado
     * @return código de clasificación: 0 (sin clasificación/anticipo), 1 (activo fijo), 2 (compra), 3 (gasto), 4 (anticipo)
     */
    public static int mapPaymentClass(String documentFiscalUse, String refItem, boolean hasDocument) {
        int paymentClass;
        if (!hasDocument) {
            return SModSysConsts.FINS_CL_PAY_ADVANCE; // anticipo
        }
        
        // Si el uso fiscal no está disponible, verificar solo el refItem
        if (documentFiscalUse == null || documentFiscalUse.isEmpty()) {
            if (isFixedAssetItem(refItem)) {
                paymentClass = SModSysConsts.FINS_CL_PAY_ASSET; // Activo fijo
            }
            else if (isExpenseItem(refItem)) {
                paymentClass = SModSysConsts.FINS_CL_PAY_EXPENSE; // Gasto
            }
            else {
                paymentClass = 0; // Sin clasificación
            }
            return paymentClass;
        }
        
        // Si el uso fiscal está disponible, evaluar según la tabla de códigos
        switch (documentFiscalUse) {
            case "G01":
            case "G02":
            case "G03":
                // Compra o Gasto depende del refItem
                paymentClass = isExpenseItem(refItem) ? SModSysConsts.FINS_CL_PAY_EXPENSE : SModSysConsts.FINS_CL_PAY_PURCHASE;
                break;

            case "I01":
            case "I02":
            case "I03":
            case "I04":
            case "I05":
            case "I06":
            case "I07":
            case "I08":
                paymentClass = SModSysConsts.FINS_CL_PAY_ASSET; // Activo fijo
                break;

            case "D01":
            case "D02":
            case "D03":
            case "D04":
            case "D05":
            case "D06":
            case "D07":
            case "D08":
            case "D09":
            case "D10":
            case "S01":
            case "CP01":
            case "CN01":
            case "P01":
            default:
                // Para otros códigos, verificar el refItem
                paymentClass = isFixedAssetItem(refItem) ? SModSysConsts.FINS_CL_PAY_ASSET : SModSysConsts.FINS_CL_PAY_ND;
                break;
        }
        
        return paymentClass;
    }

    /**
     * Obtiene el estatus actual del pago por su identificador.
     *
     * @param connection conexión activa a la base de datos
     * @param idPay identificador del pago
     * @return identificador del estatus del pago, o 0 si no existe
     * @throws SQLException si ocurre un error al ejecutar la consulta
     */
    public static int getPaymentStatus(Connection connection, int idPay) throws SQLException {
        String sql = "SELECT fk_st_pay FROM fin_pay WHERE NOT b_del AND id_pay = " + idPay;
        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {
            if (resultSet.next()) {
                return resultSet.getInt("fk_st_pay");
            }
        }
        
        return 0;
    }
}
